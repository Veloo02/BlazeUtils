package dev.blazeutils.config;

import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.splits.SplitRecords;
import dev.blazeutils.core.state.Run;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bestzeiten und Run-Historie (config/blazeutils/runs.json). Kompakte Einträge, damit die Datei klein bleibt (P5).
 */
public final class RecordStore {
	public static final int MAX_HISTORY = 500;

	public int schemaVersion = 1;
	public Map<String, SplitRecords> records = new LinkedHashMap<>();
	public List<RunEntry> history = new ArrayList<>();
	/** L4: freigeschaltete Erfolge. */
	public java.util.Set<String> achievements = new java.util.LinkedHashSet<>();
	/** L5: Runs in Folge ohne Fail. */
	public int noFailStreak;
	public boolean rareDropEver;
	public double bestKillsPerHour;
	/** C13: HP-Verlauf der PB je Tier. */
	public java.util.Map<String, dev.blazeutils.core.splits.Ghost> ghosts = new java.util.LinkedHashMap<>();
	/** P8: Signale, die mehrere Kills lang nicht erkannt wurden. */
	public dev.blazeutils.core.perf.SignalWatch signalWatch = new dev.blazeutils.core.perf.SignalWatch();
	/** C21: Datum (yyyy-MM-dd) des letzten Tagesrückblicks. */
	public String lastRecapDay = "";
	/** L11: Zähler seit Installation. */
	public dev.blazeutils.core.stats.AllTime allTime = new dev.blazeutils.core.stats.AllTime();
	/** L3: eigene Ziele. */
	public dev.blazeutils.core.goals.Goals goals = new dev.blazeutils.core.goals.Goals();

	/** Kompakter Run für Historie, Analyse (C2) und Export (C7). */
	public static final class RunEntry {
		public long dateMillis;
		public String tier;
		public String outcome;
		public long[] segmentEnds;
		public int wrongHits;
		/** B35: Kampf-Zeitleiste, kodiert (siehe {@code FightTimeline#encode}); null bei alten Einträgen. */
		public List<String> timeline;
		/** C5: falsche Treffer je Abschnitt (null bei alten Einträgen). */
		public int[] wrongBySegment;
		public int reducedHits;
		public boolean lag;
		public boolean partial;
		public List<String> drops = new ArrayList<>();
		/** C26: Tode in diesem Run. */
		public int deaths;
		/** B24: Zerstörungszeiten der Säulen (ms), null = keine. */
		public long[] pillarMs;
		public int pillarExploded;
		/** C25: Grund fürs Ende („Zeitlimit“, „Lobbywechsel“ …), leer bei Kill. */
		public String reason = "";
		/** D2: Profit dieses Runs (null = ohne Preise). */
		public Double profit;
	}

	/** L1: Blaze-Slayer-Level (-1 = unbekannt) und XP bis zum nächsten. */
	public int slayerLevel = -1;
	public long xpToNext = -1;

	public SplitRecords forTier(Tier tier) {
		return records.computeIfAbsent(tier.name(), k -> new SplitRecords(tier.segmentNames().size()));
	}

	/**
	 * Run einrechnen.
	 *
	 * @return true bei neuer PB
	 */
	public boolean add(Run run, boolean ignoreLag) {
		RunEntry e = new RunEntry();
		e.dateMillis = System.currentTimeMillis();
		e.tier = run.tier() == null ? "?" : run.tier().name();
		e.outcome = run.outcome().name();
		e.segmentEnds = run.segmentEnds();
		e.wrongHits = run.wrongHits();
		e.wrongBySegment = run.wrongHitsBySegment();
		e.timeline = run.timeline().events().isEmpty() ? null : run.timeline().encode();
		e.reducedHits = run.reducedHits();
		e.lag = run.lag();
		e.partial = run.partial;
		e.reason = run.endReason() == null ? "" : run.endReason();
		e.deaths = run.deaths();
		if (run.outcome() == Run.Outcome.FAILED && run.deaths() > 0) e.reason = "Tod";
		for (Run.Drop d : run.drops()) e.drops.add(d.amount() + "x " + d.item());
		history.add(e);
		while (history.size() > MAX_HISTORY) history.remove(0);

		if (!run.countsForRecords() || (ignoreLag && run.lag())) return false;
		return forTier(run.tier()).add(run.segmentEnds());
	}

	/** C5: Ø falsche Treffer der getöteten Bosse eines Tiers (letzte {@code limit}), NaN ohne Daten. */
	public double meanWrongHits(String tier, int limit) {
		int n = 0;
		double sum = 0;
		for (int i = history.size() - 1; i >= 0 && n < limit; i--) {
			RunEntry e = history.get(i);
			if (!tier.equals(e.tier) || !"KILLED".equals(e.outcome)) continue;
			sum += e.wrongHits;
			n++;
		}
		return n == 0 ? Double.NaN : sum / n;
	}

	/** B24: Säulen der letzten {@code limit} Runs eines Tiers (null = alle Tiers). */
	public dev.blazeutils.core.stats.PillarStats.Summary pillarSummary(String tier, int limit) {
		List<dev.blazeutils.core.stats.PillarStats.Entry> l = new ArrayList<>();
		for (int i = history.size() - 1; i >= 0 && l.size() < limit; i--) {
			RunEntry e = history.get(i);
			if (tier != null && !tier.equals(e.tier)) continue;
			if (e.timeline == null || !("KILLED".equals(e.outcome) || "FAILED".equals(e.outcome))) continue;
			l.add(new dev.blazeutils.core.stats.PillarStats.Entry(e.pillarMs, e.pillarExploded));
		}
		return dev.blazeutils.core.stats.PillarStats.summarize(l);
	}

	/** Für {@code core.stats.RunAnalytics}. */
	public List<dev.blazeutils.core.stats.RunAnalytics.Entry> analyticsEntries() {
		List<dev.blazeutils.core.stats.RunAnalytics.Entry> out = new ArrayList<>(history.size());
		for (RunEntry e : history) out.add(new dev.blazeutils.core.stats.RunAnalytics.Entry(e.tier, e.outcome, e.reason, e.segmentEnds, e.profit));
		return out;
	}

	public static Path file() {
		return ConfigManager.dataDir().resolve("runs.json");
	}

	public static RecordStore load() {
		RecordStore s = ConfigManager.read(file(), RecordStore.class);
		return s != null ? s : new RecordStore();
	}

	public void save() {
		// A12: vor dem Überschreiben 1× pro Tag sichern (7 Tage)
		try {
			dev.blazeutils.core.export.BackupRotation.backupIfNeeded(file(), ConfigManager.dataDir().resolve("backups"), java.time.LocalDate.now(), 7);
		} catch (Exception e) {
			dev.blazeutils.BlazeUtils.LOG.warn("Sicherung fehlgeschlagen", e);
		}
		ConfigManager.save(file(), this);
	}
}
