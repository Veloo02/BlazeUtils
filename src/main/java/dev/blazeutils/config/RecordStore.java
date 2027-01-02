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
	/** P5: Detaildaten (Zeitleiste, Treffer je Abschnitt) nur für die letzten so vielen Runs. */
	public static final int DETAIL_RUNS = 200;
	/** F10: so viele Sessions bleiben im Archiv. */
	public static final int MAX_SESSIONS = 100;

	public int schemaVersion = 1;
	public Map<String, SplitRecords> records = new LinkedHashMap<>();
	public List<RunEntry> history = new ArrayList<>();
	/** E2: Restzeit des Gummys beim letzten Speichern, 0 = sicher abgelaufen, -1 = unbekannt. */
	public long gummyLeftMs = -1;
	/** E18/E19: zuletzt gesehenes Pet und Loadout, damit die Anzeige nach einem Neustart nicht leer ist. */
	public String petName = "";
	public int petLevel = -1;
	public String petRarity = "";
	public int loadout = -1;
	/** L5: Runs in Folge ohne Fail. */
	public int noFailStreak;
	public boolean rareDropEver;
	public double bestKillsPerHour;
	/** C13: HP-Verlauf der PB je Tier. */
	public java.util.Map<String, dev.blazeutils.core.splits.Ghost> ghosts = new java.util.LinkedHashMap<>();
	/** P8: Signale, die mehrere Kills lang nicht erkannt wurden. */
	public dev.blazeutils.core.perf.SignalWatch signalWatch = new dev.blazeutils.core.perf.SignalWatch();
	/** L11: Zähler seit Installation. */
	public dev.blazeutils.core.stats.AllTime allTime = new dev.blazeutils.core.stats.AllTime();
	/** C38: Zähler eines Tages (Ortszeit) – immer über {@link #today(java.time.LocalDate)} holen. */
	public dev.blazeutils.core.stats.AllTime today;
	public String todayDate = "";
	/** Zähler der anderen Slayer (Name aus {@code Slayer}), getrennt von Blaze. Immer über {@link #other} holen. */
	public Map<String, dev.blazeutils.core.stats.AllTime> otherAllTime = new LinkedHashMap<>();
	public Map<String, dev.blazeutils.core.stats.AllTime> otherToday = new LinkedHashMap<>();
	public String otherTodayDate = "";

	public dev.blazeutils.core.stats.AllTime other(dev.blazeutils.core.model.Slayer s) {
		if (otherAllTime == null) otherAllTime = new LinkedHashMap<>();
		return otherAllTime.computeIfAbsent(s.name(), k -> new dev.blazeutils.core.stats.AllTime());
	}

	public dev.blazeutils.core.stats.AllTime otherToday(dev.blazeutils.core.model.Slayer s, java.time.LocalDate date) {
		if (otherToday == null || !date.toString().equals(otherTodayDate)) {
			otherToday = new LinkedHashMap<>();
			otherTodayDate = date.toString();
		}
		return otherToday.computeIfAbsent(s.name(), k -> new dev.blazeutils.core.stats.AllTime());
	}

	/** L3: eigene Ziele. */
	public dev.blazeutils.core.goals.Goals goals = new dev.blazeutils.core.goals.Goals();
	/** F10: abgeschlossene Sessions. */
	public List<dev.blazeutils.core.stats.SessionSummary> sessions = new ArrayList<>();

	/** Kompakter Run für Historie, Analyse (C2) und Export (C7). */
	public static final class RunEntry {
		public long dateMillis;
		public String tier;
		public String outcome;
		public long[] segmentEnds;
		public int wrongHits;
		/** C5: falsche Treffer je Abschnitt (null bei alten Einträgen). */
		public int[] wrongBySegment;
		public int reducedHits;
		public boolean lag;
		public boolean partial;
		public List<String> drops = new ArrayList<>();
		/** C26: Tode in diesem Run. */
		public int deaths;
		/** C37: Boss kam in den Kokon. */
		public boolean cocoon;
		/** F8: eigene Notiz zum Run. */
		public String note = "";
		/** C25: Grund fürs Ende („Zeitlimit“, „Lobbywechsel“ …), leer bei Kill. */
		public String reason = "";
		/** D2: Profit dieses Runs (null = ohne Preise). */
		public Double profit;
	}

	/** K4: lokaler Preisverlauf, K5: Preis-Alarme. */
	public dev.blazeutils.core.loot.PriceHistory priceHistory = new dev.blazeutils.core.loot.PriceHistory();
	public dev.blazeutils.core.loot.PriceAlerts priceAlerts = new dev.blazeutils.core.loot.PriceAlerts();

	/** E14: eigene Checkliste mit Haken. */
	public dev.blazeutils.core.prep.OwnChecklist ownChecklist = new dev.blazeutils.core.prep.OwnChecklist();

	/** Schlanke Sicht für Auswertungen in core/ (D8). */
	public List<dev.blazeutils.core.stats.RunFacts> facts() {
		List<dev.blazeutils.core.stats.RunFacts> out = new ArrayList<>(history.size());
		for (RunEntry e : history) {
			boolean has = e.segmentEnds != null && e.segmentEnds.length > 0;
			out.add(new dev.blazeutils.core.stats.RunFacts(e.dateMillis, e.tier, "KILLED".equals(e.outcome),
					has ? e.segmentEnds[0] : -1, has && "KILLED".equals(e.outcome) ? e.segmentEnds[e.segmentEnds.length - 1] : -1, e.drops, ""));
		}
		return out;
	}

	/** L1: Blaze-Slayer-Level (-1 = unbekannt) und XP bis zum nächsten. */
	public int slayerLevel = -1;
	public long xpToNext = -1;
	/** Level der anderen Slayer (Name aus {@code Slayer}), soweit schon im Chat gesehen. */
	public Map<String, Integer> otherLevels = new LinkedHashMap<>();
	/** D4: RNG-Meter je Slayer (Name aus {@code Slayer}). */
	public Map<String, dev.blazeutils.core.loot.RngMeter.Save> rng = new LinkedHashMap<>();
	/** Blaze-Meter bis 0.3.43, wird einmal nach {@link #rng} übernommen. */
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
		e.reducedHits = run.reducedHits();
		e.lag = run.lag();
		e.partial = run.partial;
		e.reason = run.endReason() == null ? "" : run.endReason();
		e.deaths = run.deaths();
		e.cocoon = run.cocooned();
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
		if (e.wrongHits != 0 || e.deaths != 0) return false;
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
		} else {
			allTime.tiers = new LinkedHashMap<>();
			allTime.tiersSeeded = false;
			seedTiers();
		}
		today = null; // C38: wird beim nächsten Zugriff aus der bereinigten Historie gefüllt
		return removed;
	}

	/** L11: Nach dem Update auf diese Version die All-Time-Zähler einmal aus der vorhandenen Historie füllen. */
	public void seedAllTime() {
		seedTiers();
		if (allTime.totalKills() + allTime.totalFails() > 0) {
			seedExtras();
			return;
		}
		for (RunEntry e : history) addTo(allTime, e);
		allTime.questCosts = usualQuestCosts(allTime);
		allTime.extrasSeeded = true;
	}

	/** C41: Blaze-Stufen einmal aus der Historie füllen, dort steht jeder Run mit Stufe, Zeit und Profit (höchstens die letzten 500). */
	private void seedTiers() {
		if (allTime.tiersSeeded) return;
		for (RunEntry e : history) {
			if (!finished(e) || e.partial || e.segmentEnds == null || e.segmentEnds.length == 0) continue;
			Tier t = Tier.parse(e.tier).orElse(null);
			if (t == null) continue;
			allTime.tier(t.name()).record("KILLED".equals(e.outcome), e.segmentEnds[e.segmentEnds.length - 1],
					e.profit == null ? Double.NaN : e.profit, t.slayerXp);
		}
		allTime.tiersSeeded = true;
	}

	/** C37: Zusatzwerte für einen schon laufenden All-Time-Zähler nachtragen – Zeiten aus der Historie, Questkosten zum Normalpreis. */
	private void seedExtras() {
		if (allTime.extrasSeeded) return;
		for (RunEntry e : history) addTimes(allTime, e);
		allTime.questCosts = usualQuestCosts(allTime);
		allTime.extrasSeeded = true;
	}

	/** So hat der Profit diese Quests damals auch gerechnet (Mayor-Rabatt gibt es erst seit 0.3.32). */
	private static long usualQuestCosts(dev.blazeutils.core.stats.AllTime a) {
		long sum = 0;
		for (Tier t : Tier.values()) {
			sum += (long) t.questCost * (a.kills.getOrDefault(t.name(), 0) + a.fails.getOrDefault(t.name(), 0));
		}
		return sum;
	}

	private static boolean finished(RunEntry e) {
		return "KILLED".equals(e.outcome) || "FAILED".equals(e.outcome);
	}

	/** Einen Run aus der Historie in einen Zähler übernehmen (nur echte Ergebnisse). */
	private static void addTo(dev.blazeutils.core.stats.AllTime a, RunEntry e) {
		if (!finished(e)) return;
		long total = e.segmentEnds != null && e.segmentEnds.length > 0 ? e.segmentEnds[e.segmentEnds.length - 1] : 0;
		int xp = 0;
		for (Tier t : Tier.values()) if (t.name().equals(e.tier)) xp = t.slayerXp;
		a.record(e.tier, "KILLED".equals(e.outcome), total, 0, e.profit == null ? Double.NaN : e.profit, xp, e.drops.size(), e.deaths,
				0, 0, e.wrongHits, e.dateMillis);
		for (String d : e.drops) {
			int x = d.indexOf("x ");
			boolean counted = x > 0 && d.substring(0, x).chars().allMatch(Character::isDigit);
			a.recordDrop(counted ? d.substring(x + 2) : d, counted ? Long.parseLong(d.substring(0, x)) : 1);
		}
		addTimes(a, e);
	}

	private static void addTimes(dev.blazeutils.core.stats.AllTime a, RunEntry e) {
		if (!finished(e) || e.segmentEnds == null || e.segmentEnds.length == 0) return;
		long spawn = e.segmentEnds[0], end = e.segmentEnds[e.segmentEnds.length - 1];
		a.recordTimes(spawn, "KILLED".equals(e.outcome) && spawn >= 0 && end > spawn ? end - spawn : -1, e.reducedHits);
		if (e.cocoon) a.cocoons++;
	}

	/** C38: Zähler dieses Tages. Ein neuer Tag beginnt leer bzw. mit den Runs, die heute schon in der Historie stehen. */
	public dev.blazeutils.core.stats.AllTime today(java.time.LocalDate date) {
		String d = date.toString();
		if (today != null && d.equals(todayDate)) return today;
		today = new dev.blazeutils.core.stats.AllTime();
		todayDate = d;
		for (RunEntry e : history) {
			if (!date.equals(java.time.Instant.ofEpochMilli(e.dateMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate())) continue;
			addTo(today, e);
		}
		today.questCosts = usualQuestCosts(today);
		today.activeMillis = today.questMillis; // Pausen zwischen den Quests kennt die Historie nicht
		return today;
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
			if (e.wrongBySegment == null) continue;
			e.wrongBySegment = null;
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
		if (s.allTime == null) s.allTime = new dev.blazeutils.core.stats.AllTime();
		s.seedAllTime();
		// 0.3.3: alte Daten ohne Stückzahlen – Anzahl Drops als Menge übernehmen
		if ((s.allTime.dropAmounts == null || s.allTime.dropAmounts.isEmpty()) && s.allTime.dropItems != null) {
			s.allTime.dropAmounts = new java.util.LinkedHashMap<>();
			s.allTime.dropItems.forEach((k, v) -> s.allTime.dropAmounts.put(k, (long) v));
		}
		s.allTime.cleanDropNames();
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
