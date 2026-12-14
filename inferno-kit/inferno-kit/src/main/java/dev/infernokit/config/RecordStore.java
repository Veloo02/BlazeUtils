package dev.infernokit.config;

import dev.infernokit.core.model.Tier;
import dev.infernokit.core.splits.SplitRecords;
import dev.infernokit.core.state.Run;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bestzeiten und Run-Historie (config/infernokit/runs.json). Kompakte Einträge, damit die Datei klein bleibt (P5).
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
	public java.util.Map<String, dev.infernokit.core.splits.Ghost> ghosts = new java.util.LinkedHashMap<>();
	/** C21: Datum (yyyy-MM-dd) des letzten Tagesrückblicks. */
	public String lastRecapDay = "";

	/** Kompakter Run für Historie, Analyse (C2) und Export (C7). */
	public static final class RunEntry {
		public long dateMillis;
		public String tier;
		public String outcome;
		public long[] segmentEnds;
		public int wrongHits;
		public int reducedHits;
		public boolean lag;
		public boolean partial;
		public List<String> drops = new ArrayList<>();
		/** C26: Tode in diesem Run. */
		public int deaths;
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

	/** Für {@code core.stats.RunAnalytics}. */
	public List<dev.infernokit.core.stats.RunAnalytics.Entry> analyticsEntries() {
		List<dev.infernokit.core.stats.RunAnalytics.Entry> out = new ArrayList<>(history.size());
		for (RunEntry e : history) out.add(new dev.infernokit.core.stats.RunAnalytics.Entry(e.tier, e.outcome, e.reason, e.segmentEnds, e.profit));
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
			dev.infernokit.core.export.BackupRotation.backupIfNeeded(file(), ConfigManager.dataDir().resolve("backups"), java.time.LocalDate.now(), 7);
		} catch (Exception e) {
			dev.infernokit.InfernoKit.LOG.warn("Sicherung fehlgeschlagen", e);
		}
		ConfigManager.save(file(), this);
	}
}
