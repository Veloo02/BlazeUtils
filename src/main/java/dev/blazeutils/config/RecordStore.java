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
	/** P5: Detaildaten (Zeitleiste, Treffer je Abschnitt, Säulen) nur für die letzten so vielen Runs. */
	public static final int DETAIL_RUNS = 200;
	/** F10: so viele Sessions bleiben im Archiv. */
	public static final int MAX_SESSIONS = 100;

	public int schemaVersion = 1;
	public Map<String, SplitRecords> records = new LinkedHashMap<>();
	public List<RunEntry> history = new ArrayList<>();
	/** L4: freigeschaltete Erfolge. */
	public java.util.Set<String> achievements = new java.util.LinkedHashSet<>();
	/** M5: schon gezeigte Erstkontakt-Tipps. */
	public java.util.Set<String> tipsSeen = new java.util.LinkedHashSet<>();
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
	/** H12: beste Zeiten (seit Quest-Start) bis 25/50/75 % Spawn-Fortschritt je Tier. */
	public Map<String, long[]> spawnQuarters = new LinkedHashMap<>();
	/** L9: Aufgaben dieser Woche. */
	public dev.blazeutils.core.goals.Challenges challenges = new dev.blazeutils.core.goals.Challenges();
	/** M1: bester Trainer-Wert (Punkte, kleiner = besser), -1 = keiner. */
	public long trainerBest = -1;
	public int trainerRuns;
	/** M2: Säulen-Trainer (Punkte, kleiner = besser). */
	public long pillarTrainerBest = -1;
	public int pillarTrainerRuns;
	/** F10: abgeschlossene Sessions. */
	public List<dev.blazeutils.core.stats.SessionSummary> sessions = new ArrayList<>();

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
		/** F8: eigene Notiz zum Run. */
		public String note = "";
		/** C25: Grund fürs Ende („Zeitlimit“, „Lobbywechsel“ …), leer bei Kill. */
		public String reason = "";
		/** D2: Profit dieses Runs (null = ohne Preise). */
		public Double profit;
		/** C27/C28: Ø Reaktionszeit Säule → erster Treffer bzw. Attunement-Wechsel → erster richtiger Treffer (−1 = keine). */
		public long pillarReactMs = -1;
		public long attReactMs = -1;
		/** C30: DPS je 2-s-Fenster ab Spawn und Phasengrenzen (Fenster-Index); null bei alten/gekürzten Runs. */
		public int[] dps;
		public int[] dpsMarks;
		/** C22: Setup-Tag zum Zeitpunkt des Runs. */
		public String tag = "";
		/** H3: Gebiet der Spawnphase. */
		public String area = "";
		/** E16: Ausrüstung beim Ende (Hand, Helm, Brust, Hose, Schuhe, Pet), null bei alten Runs. */
		public List<String> gear;
	}

	/** K4: lokaler Preisverlauf, K5: Preis-Alarme. */
	public dev.blazeutils.core.loot.PriceHistory priceHistory = new dev.blazeutils.core.loot.PriceHistory();
	public dev.blazeutils.core.loot.PriceAlerts priceAlerts = new dev.blazeutils.core.loot.PriceAlerts();

	/** E14: eigene Checkliste mit Haken. */
	public dev.blazeutils.core.prep.OwnChecklist ownChecklist = new dev.blazeutils.core.prep.OwnChecklist();

	/** C22: Tag für alle folgenden Runs (leer = keiner). */
	public String currentTag = "";

	/** Schlanke Sicht für Auswertungen in core/ (D8, C22, H7, L12). */
	public List<dev.blazeutils.core.stats.RunFacts> facts() {
		return facts(false);
	}

	/** @param gearAsTag E16: statt des Setup-Tags die Ausrüstungs-Signatur als Tag verwenden */
	public List<dev.blazeutils.core.stats.RunFacts> facts(boolean gearAsTag) {
		List<dev.blazeutils.core.stats.RunFacts> out = new ArrayList<>(history.size());
		for (RunEntry e : history) {
			boolean has = e.segmentEnds != null && e.segmentEnds.length > 0;
			String tag = gearAsTag ? dev.blazeutils.core.prep.GearSnapshot.signature(e.gear) : e.tag;
			out.add(new dev.blazeutils.core.stats.RunFacts(e.dateMillis, e.tier, "KILLED".equals(e.outcome),
					has ? e.segmentEnds[0] : -1, has && "KILLED".equals(e.outcome) ? e.segmentEnds[e.segmentEnds.length - 1] : -1, e.drops, tag));
		}
		return out;
	}

	/** L1: Blaze-Slayer-Level (-1 = unbekannt) und XP bis zum nächsten. */
	public int slayerLevel = -1;
	public long xpToNext = -1;
	/** D4: RNG-Meter – gewähltes Item und gespeicherte XP (zuletzt gesehen). */
	public String rngItem = "";
	public long rngStored = -1;
	/** E7: höchste zuletzt gesehene Dolch-Stufe je Linie (TWILIGHT/FIREDUST → 1..3). */
	public java.util.Map<String, Integer> daggerTiers = new java.util.LinkedHashMap<>();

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
		e.tag = currentTag == null ? "" : currentTag;
		e.area = run.area == null ? "" : run.area;
		if (run.outcome() == Run.Outcome.FAILED && run.deaths() > 0) e.reason = "Death";
		for (Run.Drop d : run.drops()) e.drops.add(d.amount() + "x " + d.item());
		history.add(e);
		while (history.size() > MAX_HISTORY) history.remove(0);
		trimDetails(history, DETAIL_RUNS);

		if (!run.countsForRecords() || (ignoreLag && run.lag())) return false;
		return forTier(run.tier()).add(run.segmentEnds());
	}

	/** Alte Simulations-Runs (vor der Markierung) wurden einmal entfernt. */
	public boolean simCleanupDone;

	/** Anteile der Abschnittsenden am Gesamtwert, wie sie die Simulation erzeugt (Tempo-unabhängig). */
	private static final double[] SIM_SHAPE = {0.245, 0.458, 0.531, 0.734, 0.734, 1.0};

	/**
	 * Erkennt Runs aus {@code /blazeutils sim} von vor der Markierung: T4, Kill, genau ein Drop „Bundle of Magma Arrows“,
	 * kein Gebiet, keine Fehler, keine Tode und die feste Abschnitts-Form der Simulation.
	 */
	public static boolean looksLikeOldSim(RunEntry e) {
		if (e == null || !"IV".equals(e.tier) || !"KILLED".equals(e.outcome)) return false;
		if (e.drops == null || e.drops.size() != 1 || !"1x Bundle of Magma Arrows".equals(e.drops.get(0))) return false;
		if (e.area != null && !e.area.isEmpty() || e.wrongHits != 0 || e.deaths != 0) return false;
		long[] s = e.segmentEnds;
		if (s == null || s.length != SIM_SHAPE.length || s[s.length - 1] <= 0) return false;
		double total = s[s.length - 1];
		for (int i = 0; i < s.length; i++) if (Math.abs(s[i] / total - SIM_SHAPE[i]) > 0.03) return false;
		return s[3] == s[4];
	}

	/**
	 * Einmalig: alte Sim-Runs entfernen und Bestzeiten aus den echten Runs neu rechnen (Nutzerwunsch).
	 * Sicherung vorher über {@code backup} (Aufrufer). @return Anzahl entfernter Runs
	 */
	public int removeOldSims(boolean ignoreLag) {
		int before = history.size();
		boolean truncated = before >= MAX_HISTORY;
		history.removeIf(RecordStore::looksLikeOldSim);
		int removed = before - history.size();
		simCleanupDone = true;
		if (removed == 0) return 0;
		Map<String, Long> oldPb = new LinkedHashMap<>();
		for (var en : records.entrySet()) oldPb.put(en.getKey(), en.getValue().pbTotal());
		records.clear();
		for (RunEntry e : history) {
			if (!"KILLED".equals(e.outcome) || e.partial || (ignoreLag && e.lag) || e.segmentEnds == null) continue;
			Tier t;
			try {
				t = Tier.valueOf(e.tier);
			} catch (Exception ex) {
				continue;
			}
			if (e.segmentEnds.length != t.segmentNames().size()) continue;
			forTier(t).add(e.segmentEnds);
		}
		// C13: Ghost passt nicht mehr, wenn sich die PB geändert hat
		for (var en : oldPb.entrySet()) {
			SplitRecords r = records.get(en.getKey());
			if (r == null || r.pbTotal() != en.getValue()) ghosts.remove(en.getKey());
		}
		// L11: All-Time aus der Historie neu füllen, solange die Historie noch vollständig ist
		if (!truncated) {
			allTime = new dev.blazeutils.core.stats.AllTime();
			seedAllTime();
		}
		return removed;
	}

	/** L11: Nach dem Update auf diese Version die All-Time-Zähler einmal aus der vorhandenen Historie füllen. */
	public void seedAllTime() {
		if (allTime.totalKills() + allTime.totalFails() > 0 || history.isEmpty()) return;
		for (RunEntry e : history) {
			boolean killed = "KILLED".equals(e.outcome);
			if (!killed && !"FAILED".equals(e.outcome)) continue;
			long total = e.segmentEnds != null && e.segmentEnds.length > 0 ? e.segmentEnds[e.segmentEnds.length - 1] : 0;
			int xp = 0;
			for (dev.blazeutils.core.model.Tier t : dev.blazeutils.core.model.Tier.values()) if (t.name().equals(e.tier)) xp = t.slayerXp;
			allTime.record(e.tier, killed, total, 0, e.profit == null ? Double.NaN : e.profit, xp, e.drops.size(), e.deaths,
					0, 0, e.wrongHits, e.dateMillis);
			for (String d : e.drops) {
				int x = d.indexOf("x ");
				allTime.recordDrop(x > 0 && d.substring(0, x).chars().allMatch(Character::isDigit) ? d.substring(x + 2) : d);
			}
		}
	}

	/** L9: neue Woche → Aufgaben aus den bisherigen Werten bauen. */
	public void ensureChallenges(java.time.LocalDate today, long nowMillis) {
		if (challenges == null) challenges = new dev.blazeutils.core.goals.Challenges();
		long sum = 0;
		int n = 0, lastWeek = 0;
		double wrongSum = 0;
		long weekAgo = nowMillis - 7L * 24 * 3_600_000, twoWeeks = nowMillis - 14L * 24 * 3_600_000;
		for (RunEntry e : history) {
			boolean killed = "KILLED".equals(e.outcome);
			if (killed && e.dateMillis >= twoWeeks && e.dateMillis < weekAgo) lastWeek++;
			if (!killed || !"IV".equals(e.tier) || e.segmentEnds == null || e.segmentEnds.length == 0) continue;
			sum += e.segmentEnds[e.segmentEnds.length - 1];
			wrongSum += e.wrongHits;
			n++;
		}
		if (challenges.ensureWeek(today, n >= 10 ? sum / n : -1, n >= 10 ? wrongSum / n : Double.NaN, lastWeek)) save();
	}

	/** F8: Notiz an den letzten Run hängen. @return false ohne Runs */
	public boolean noteLast(String note) {
		if (history.isEmpty()) return false;
		history.get(history.size() - 1).note = note == null ? "" : note.strip();
		save();
		return true;
	}

	/** P5: bei älteren Runs Detaildaten entfernen, Kernwerte (Zeiten, Ergebnis, Drops, Profit) bleiben. @return Anzahl gekürzter Runs */
	public static int trimDetails(List<RunEntry> history, int keep) {
		int trimmed = 0;
		for (int i = 0; i < history.size() - keep; i++) {
			RunEntry e = history.get(i);
			if (e.timeline == null && e.wrongBySegment == null && e.pillarMs == null && e.dps == null) continue;
			e.dps = null;
			e.dpsMarks = null;
			e.timeline = null;
			e.wrongBySegment = null;
			e.pillarMs = null;
			trimmed++;
		}
		return trimmed;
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
		if (s == null) return new RecordStore();
		if (s.goals == null) s.goals = new dev.blazeutils.core.goals.Goals();
		if (s.sessions == null) s.sessions = new ArrayList<>();
		if (s.challenges == null) s.challenges = new dev.blazeutils.core.goals.Challenges();
		if (s.allTime == null) s.allTime = new dev.blazeutils.core.stats.AllTime();
		s.seedAllTime();
		return s;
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
