package dev.blazeutils;

import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.RecordStore;
import dev.blazeutils.core.chat.ChatFilter;
import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.state.Countdown;
import dev.blazeutils.core.state.SpawnEta;
import dev.blazeutils.core.stats.LagMeter;
import java.util.HashSet;
import java.util.Set;
import dev.blazeutils.core.state.Run;
import dev.blazeutils.core.state.Session;
import dev.blazeutils.core.state.SlayerTracker;
import dev.blazeutils.mc.ScanState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Zentrale Objekte des Mods. Alles hier ist Client-Thread-only (Tick, Chat-Event, Rendern laufen im selben Thread).
 */
public final class BlazeUtils {
	public static final String MOD_ID = "blazeutils";
	public static final Logger LOG = LoggerFactory.getLogger("BlazeUtils");
	/** R4: letzte Fehler für den Diagnose-Bericht. */
	public static final dev.blazeutils.core.perf.ErrorLog ERRORS = new dev.blazeutils.core.perf.ErrorLog();
	/** F9: letzter Reset, 30 s rückgängig machbar. */
	public static final dev.blazeutils.core.state.Undo UNDO = new dev.blazeutils.core.state.Undo();

	public static final SlayerTracker TRACKER = new SlayerTracker();
	public static final Session SESSION = new Session();
	public static final ChatFilter CHAT_FILTER = new ChatFilter();
	/** Letztes Ergebnis des Entity-Scanners (Attunement, Dämonen, Pillar …) für die HUDs. */
	public static final ScanState SCAN = new ScanState();
	/** C4/H1: Spawn-Fortschritt und ETA. */
	public static final SpawnEta SPAWN_ETA = new SpawnEta();
	/** H2: Mob-Kills dieser Spawnphase; R8: Messwerte. */
	public static final dev.blazeutils.core.state.MobCounter MOBS = new dev.blazeutils.core.state.MobCounter();
	public static long spawnXpMax = -1;
	public static final dev.blazeutils.core.perf.PerfMeter PERF = new dev.blazeutils.core.perf.PerfMeter();
	/** E2: Smoldering durch Re-heated Gummy Polar Bear (1 h pro Gummy). */
	public static final Countdown GUMMY = new Countdown();
	public static final long GUMMY_MS = 60 * 60_000L;
	/** B14/B15/B33: Live-DPS, Kill-Prognose, Trefferquote (nur eigener Boss). */
	public static final dev.blazeutils.core.stats.DpsMeter DPS = new dev.blazeutils.core.stats.DpsMeter();
	public static final dev.blazeutils.core.stats.KillForecast FORECAST = new dev.blazeutils.core.stats.KillForecast();
	public static long killEtaMs = -1;
	/** B39: nötige DPS für eine neue PB (-1 = keine PB/unbekannt, 0 = nicht mehr möglich). */
	public static double pbPaceDps = -1;
	/** Hinweis „alle Anzeigen aus“ schon gezeigt (einmal pro Spielstart). */
	private static boolean panelsHintShown;
	private static int pendingTimerLeft = -1;
	/** C8/F10: Zusatzwerte der laufenden Session für die Abschlusskarte. */
	private static int sessionPbs;
	private static String sessionBestDrop = "";
	private static double sessionBestDropValue;
	private static double sessionMfSum;
	private static int sessionMfCount;
	private static boolean mfWarned;
	/** C8: neue Session nach so langer Pause. */
	public static final long SESSION_SPLIT_MS = 30 * 60_000L;
	/** B24: Säulen des laufenden Kampfes. */
	public static final dev.blazeutils.core.state.PillarTracker PILLARS = new dev.blazeutils.core.state.PillarTracker();
	/** B9: Twilight-Arrow-Poison am Boss. */
	/** D4/D12: RNG-Meter. */
	public static final dev.blazeutils.core.loot.RngMeter RNG = new dev.blazeutils.core.loot.RngMeter();
	/** E8: aktives Pet aus dem Chat. */
	public static final dev.blazeutils.core.prep.PetCheck PETS = new dev.blazeutils.core.prep.PetCheck();
	/** H10: Combat-XP ohne Quest-Fortschritt. */
	public static final dev.blazeutils.core.state.WrongMobs WRONG_MOBS = new dev.blazeutils.core.state.WrongMobs();
	/** B38: Zeitlimit-Warnung. */
	public static final dev.blazeutils.core.stats.TimeLimitGuard TIME_GUARD = new dev.blazeutils.core.stats.TimeLimitGuard();
	public static final dev.blazeutils.core.state.PoisonTimer POISON = new dev.blazeutils.core.state.PoisonTimer();
	/** B18/B21/B25/B32/I11: kleine Kampf-Helfer. */
	public static final dev.blazeutils.core.state.CombatCues.HitFeedback HIT_FEEDBACK = new dev.blazeutils.core.state.CombatCues.HitFeedback();
	public static final dev.blazeutils.core.state.CombatCues.DemonProgress DEMON_PROGRESS = new dev.blazeutils.core.state.CombatCues.DemonProgress();
	public static final dev.blazeutils.core.state.CombatCues.PillarRescue PILLAR_RESCUE = new dev.blazeutils.core.state.CombatCues.PillarRescue();
	public static final dev.blazeutils.core.state.CombatCues.BossVisibility BOSS_VIS = new dev.blazeutils.core.state.CombatCues.BossVisibility();
	private static final dev.blazeutils.core.state.CombatCues.CountdownTick TICK_PILLAR = new dev.blazeutils.core.state.CombatCues.CountdownTick();
	private static final dev.blazeutils.core.state.CombatCues.CountdownTick TICK_TIMER = new dev.blazeutils.core.state.CombatCues.CountdownTick();
	private static long[] pendingPillarMs = new long[0];
	private static int pendingPillarExploded;
	/** C27/C28: Reaktionszeiten des laufenden Kampfes; H11 Kill-Combo; E13 letzte Purse. */
	public static final dev.blazeutils.core.state.Reactions REACTIONS = new dev.blazeutils.core.state.Reactions();
	public static final dev.blazeutils.core.state.ComboTracker COMBO = new dev.blazeutils.core.state.ComboTracker();
	public static long lastPurse = -1;
	/** E4: Quest aktiv, falsches Gebiet. */
	public static final dev.blazeutils.core.state.Debounce WRONG_AREA = new dev.blazeutils.core.state.Debounce(10_000);

	/** K4/K5: nach jedem Preis-Update (Haupt-Thread). */
	public static void onPricesUpdated() {
		if (records == null || config == null) return;
		if (records.priceHistory == null) records.priceHistory = new dev.blazeutils.core.loot.PriceHistory();
		if (records.priceAlerts == null) records.priceAlerts = new dev.blazeutils.core.loot.PriceAlerts();
		long nowMs = System.currentTimeMillis();
		boolean changed = false;
		if (config.feature("D2")) repriceSession();
		if (config.feature("K4")) {
			for (var d : dev.blazeutils.core.loot.DropTable.DROPS) {
				var p = PRICES.price(d.name());
				if (p.isPresent()) changed |= records.priceHistory.record(d.name(), p.getAsDouble(), nowMs);
			}
		}
		if (config.feature("K5")) {
			for (var a : records.priceAlerts.check(n -> PRICES.price(n).orElse(Double.NaN))) {
				Messages.info("Preis-Alarm: " + a.title() + dev.blazeutils.core.text.Fmt.shortNumber(a.price, config.germanNumbers)
						+ " – jetzt " + dev.blazeutils.core.text.Fmt.shortNumber(PRICES.price(a.item).orElse(0), config.germanNumbers));
				dev.blazeutils.mc.Sounds.play("info");
				changed = true;
			}
		}
		if (changed) records.save();
	}

	/** M10: Neuling = weniger als 25 Blaze-Kills seit Installation. */
	public static boolean newbie() {
		return records != null && records.allTime != null && records.allTime.totalKills() < 25;
	}
	private static long pendingPillarReact = -1, pendingAttReact = -1;
	private static dev.blazeutils.core.model.Attunement lastToneAtt;
	public static int correctHits;
	private static int lastHitsLeft = -1;
	private static dev.blazeutils.core.model.Attunement lastAtt;

	/** R1: letzte erkannte Signale für den Signal-Monitor. */
	public static final dev.blazeutils.core.perf.SignalLog SIGNALS = new dev.blazeutils.core.perf.SignalLog();
	/** H5: aktueller Miniboss in der Spawnphase. */
	public static final dev.blazeutils.core.state.MinibossTracker MINIBOSS = new dev.blazeutils.core.state.MinibossTracker();
	/** J: Carry-Buchhaltung (config/blazeutils/carry.json). */
	public static dev.blazeutils.core.carry.CarryBook CARRY = new dev.blazeutils.core.carry.CarryBook();
	/** D2/K11: Preise im Hintergrund. */
	public static final dev.blazeutils.mc.PriceService PRICES = new dev.blazeutils.mc.PriceService();
	/** D2: Profit der laufenden Session. */
	public static double sessionProfit;
	/** D2: Drops jedes Kills der Session – Profit wird bei jedem Preis-Update (15 s) mit aktuellen Preisen neu gerechnet. */
	public static final dev.blazeutils.core.loot.SessionProfit SESSION_PROFIT = new dev.blazeutils.core.loot.SessionProfit();

	/** D2: Session-Profit und Verlauf mit den aktuellen Preisen (Sell Offer / Lowest BIN) neu rechnen. */
	public static void repriceSession() {
		if (config == null || SESSION_PROFIT.size() == 0 || PRICES.known() == 0) return;
		var curve = SESSION_PROFIT.curve(PRICES::price, config.sellTaxPercent, config.includeDerelict);
		PROFIT_CURVE.clear();
		PROFIT_CURVE.addAll(curve);
		sessionProfit = curve.get(curve.size() - 1);
	}
	/** K13: kumulierter Profit nach jedem Kill dieser Session; Indizes mit seltenem Drop. */
	public static final java.util.List<Double> PROFIT_CURVE = new java.util.ArrayList<>();
	public static final java.util.List<Integer> PROFIT_RARE = new java.util.ArrayList<>();
	/** C30: DPS-Verlauf des laufenden Kampfes (Fenster 2 s). */
	public static final dev.blazeutils.core.stats.Sparkline.Trace DPS_TRACE = new dev.blazeutils.core.stats.Sparkline.Trace(2_000);
	private static int[] pendingDps, pendingDpsMarks;
	/** C16: geschätzte Server-TPS. */
	public static final LagMeter LAG = new LagMeter();
	/** I1 (Grundform): großer Hinweis in der Bildschirmmitte. */
	public static String alertText = "";
	public static int alertColor = 0xFFF4F4F5;
	public static long alertUntil;
	/** I5: letzte 30 Warnungen mit Uhrzeit. */
	public static final dev.blazeutils.core.perf.SignalLog ALERTS = new dev.blazeutils.core.perf.SignalLog(30);
	/** O6: Untertitel für Mod-Töne. */
	public static String subtitleText = "";
	public static long subtitleUntil;
	/** H12/H4: Spawn-Zwischenzeiten und „Miniboss möglich“. */
	public static final dev.blazeutils.core.state.SpawnSplits SPAWN_SPLITS = new dev.blazeutils.core.state.SpawnSplits();
	/** E3/E17: Erinnerungen nach dem Kill. */
	public static final dev.blazeutils.core.state.Reminders REMINDERS = new dev.blazeutils.core.state.Reminders();
	/** Einmal-Hinweise pro Run (Fire Pits, Boss gleich da …). */
	private static final Set<String> SHOWN = new HashSet<>();
	private static Run shownFor;
	/** G5: Zusammenfassung erst kurz nach dem Kill, damit die Drops schon drin sind. */
	private static final long SUMMARY_DELAY_MS = 2_500;
	private static Run pendingSummary;
	/** C13: Verlauf des laufenden Kampfes und des zuletzt beendeten (für die PB). */
	public static dev.blazeutils.core.splits.Ghost currentGhost = new dev.blazeutils.core.splits.Ghost();
	private static dev.blazeutils.core.splits.Ghost pendingGhost;
	private static long lastGhostSample;
	private static long pendingAt;

	/** P8: in diesem Run gesehene Signale. */
	private static final Set<String> SEEN_SIGNALS = new HashSet<>();
	/** P8: Ergebnis des Selbsttests beim Start (leer = alles ok), wird einmal im Spiel gemeldet. */
	private static java.util.List<String> selfTestFailures = java.util.List.of();
	private static boolean selfTestReported;
	/** P7: Hinweise auf andere Mods mit ähnlichen Funktionen (einmal je Mod-Kombination). */
	public static java.util.List<dev.blazeutils.core.rules.ModCompat.KnownMod> otherMods = java.util.List.of();
	private static boolean compatReported;

	private static BlazeConfig config;
	private static RecordStore records;
	/** Anzeige „neue PB“ / „bester Abschnitt“ für ein paar Sekunden. */
	public static String flashText = "";
	public static long flashUntil;

	private BlazeUtils() {
	}

	public static BlazeConfig config() {
		return config;
	}

	public static RecordStore records() {
		return records;
	}

	/** Beim Start entfernte alte Sim-Runs (für die Begrüßung). */
	public static int simRunsRemoved;

	static void init() {
		config = ConfigManager.loadConfig();
		// P8: Muster gegen Beispielzeilen prüfen
		selfTestFailures = dev.blazeutils.core.parse.SelfTest.run();
		if (selfTestFailures.isEmpty()) LOG.info("Selbsttest: alle {} Muster in Ordnung", dev.blazeutils.core.parse.SelfTest.size());
		else LOG.warn("Selbsttest: {} Muster erkennen ihre Beispielzeile nicht: {}", selfTestFailures.size(), selfTestFailures);
		applyTheme();
		records = RecordStore.load();
		// Alte Sim-Runs (vor 15.12. ohne Markierung) einmal entfernen – vorher Sicherung (Nutzerwunsch)
		if (!records.simCleanupDone) {
			try {
				var f = RecordStore.file();
				if (java.nio.file.Files.exists(f)) {
					var dir = ConfigManager.dataDir().resolve("backups");
					java.nio.file.Files.createDirectories(dir);
					java.nio.file.Files.copy(f, dir.resolve("runs-vor-sim-bereinigung.json"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
				}
				simRunsRemoved = records.removeOldSims(config.ignoreLagRunsForPb);
				records.save();
				if (simRunsRemoved > 0) LOG.info("{} alte Simulations-Runs entfernt, Bestzeiten neu berechnet (Sicherung: backups/runs-vor-sim-bereinigung.json)", simRunsRemoved);
			} catch (Exception e) {
				LOG.warn("Sim-Bereinigung übersprungen", e);
			}
		}
		RNG.restore(records.rngItem, records.rngStored);
		if (records.signalWatch == null) records.signalWatch = new dev.blazeutils.core.perf.SignalWatch();
		otherMods = dev.blazeutils.core.rules.ModCompat.installed(net.fabricmc.loader.api.FabricLoader.getInstance()::isModLoaded);
		if (config.feature("D2")) PRICES.start();
		var carry = ConfigManager.read(ConfigManager.dataDir().resolve("carry.json"), dev.blazeutils.core.carry.CarryBook.class);
		if (carry != null) CARRY = carry;
		if (records.sessions == null) records.sessions = new java.util.ArrayList<>();
		SESSION.setAutoSplit(SESSION_SPLIT_MS, old -> {
			archiveSession(old, true);
			if (records != null && records.ownChecklist != null) records.ownChecklist.onSessionStart(); // E14
		});
		TRACKER.addListener(SESSION);
		TRACKER.addListener(new SlayerTracker.Listener() {
			@Override
			public void onQuestStarted(Run run) {
				REACTIONS.reset();
				DPS_TRACE.reset();
				// E13: Reicht das Geld für die nächsten Quests? (einmal pro Session bei < 3)
				if (config.feature("E13") && run.tier() != null) {
					long left = dev.blazeutils.core.prep.CoinsCheck.questsLeft(lastPurse, questCost(run.tier()));
					if (left >= 0 && left < 3 && once("coins")) flash("Purse reicht nur noch für " + left + " T" + run.tier().number + "-Quests", 4_000);
				}
				SPAWN_ETA.reset();
				MOBS.reset();
				WRONG_MOBS.reset();
				// E8: Wunsch-Pet nicht aktiv?
				if (config.feature("E8")) PETS.warning(config.wishPet).ifPresent(w -> flash(w, 4_000));
				// E10: eigener Merkzettel (nach der Pet-Meldung, damit beide lesbar sind)
				if (config.feature("E10") && !config.questNote.isBlank()) later(4_200, () -> flash(config.questNote.strip(), 4_000));
				spawnXpMax = -1;
				DPS.reset();
				FORECAST.reset();
				killEtaMs = -1;
				TIME_GUARD.reset();
				correctHits = 0;
				lastHitsLeft = -1;
				currentGhost = new dev.blazeutils.core.splits.Ghost();
				SEEN_SIGNALS.clear();
				REMINDERS.onQuestStarted();
				SPAWN_SPLITS.reset();
				minibossDone(MINIBOSS.poll(now(), true));
				MINIBOSS.reset();
				PILLARS.reset();
				POISON.reset();
			}

			@Override
			public void onBossSpawned(Run run) {
				minibossDone(MINIBOSS.poll(now(), true));
				// H12: beste Spawn-Zwischenzeiten je Tier (nur vollständig gesehene Spawnphasen)
				if (run.tier() != null && !run.partial) {
					if (records.spawnQuarters == null) records.spawnQuarters = new java.util.LinkedHashMap<>();
					records.spawnQuarters.put(run.tier().name(), SPAWN_SPLITS.mergeBest(records.spawnQuarters.get(run.tier().name())));
				}
				MINIBOSS.reset();
				// I8: Fenster blinkt in der Taskleiste, wenn du gerade woanders bist
				if (config.feature("I8")) dev.blazeutils.mc.WindowAttention.requestIfUnfocused();
			}


			@Override
			public void onDemonPhase(Run run, int index, boolean started) {
				DEMON_PROGRESS.reset();
				if (run.spawnAt() >= 0) DPS_TRACE.mark(now() - run.spawnAt()); // C30: Phasengrenze
				if (started) tip("demons");
				// B34: Phasen-Tipp einmal pro Kampf und Phase
				if (config.feature("B34") && run.tier() != null) {
					int phase = started ? 0 : index + 2;
					String t = dev.blazeutils.core.coach.Tips.phaseTip(run.tier().number, phase);
					if (t != null && once("phasetip" + phase)) flash(t, 4_000);
				}
				if (!config.feature("B31")) return;
				if (started) alert("DÄMONEN", 0xFFC084FC, 1_200);
				else if (run.tier() != null) alert("PHASE " + (index + 2), 0xFFF4F4F5, 1_000);
			}

			@Override
			public void onRunFinished(Run run) {
				if (run.outcome() == Run.Outcome.KILLED) REMINDERS.onKill(now());
				SIGNALS.add(now(), "Run", run.outcome() + (run.endReason().isEmpty() ? "" : " (" + run.endReason() + ")"));
				checkSignals(run);
				// C25: Zeitlimit erkennen – Timer-Tag stand zuletzt auf ≤ 3 s
				pendingTimerLeft = SCAN.timerSeconds;
				pendingPillarMs = PILLARS.destroyTimes();
				pendingPillarExploded = PILLARS.exploded();
				pendingPillarReact = REACTIONS.pillarMean();
				pendingDps = DPS_TRACE.encode();
				pendingDpsMarks = DPS_TRACE.marks().stream().mapToInt(Integer::intValue).toArray();
				DPS_TRACE.reset();
				pendingAttReact = REACTIONS.attunementMean();
				REACTIONS.reset();
				PILLARS.reset();
				POISON.reset();
				pendingSummary = run;
				pendingGhost = currentGhost;
				pendingAt = now() + SUMMARY_DELAY_MS;
			}

			@Override
			public void onSegmentCompleted(Run run, int segment) {
				if (run.tier() != null && segment < run.tier().segmentNames().size()) {
					SIGNALS.add(now(), "Split", run.tier().segmentNames().get(segment) + " fertig");
				}
				if (!run.eligibleForRecords()) return;
				var rec = records.forTier(run.tier());
				if (rec.isGold(run.segmentEnds(), segment)) {
					flash("Bester Abschnitt  " + run.tier().segmentNames().get(segment), 4_000);
				}
			}
		});
	}

	/**
	 * P8: Nach einem Kill mit gesehenem Spawn hätten Boss-HP und Attunement erkannt werden müssen, ab T2 auch Dämonen.
	 * 20 Kills in Folge ohne ein Signal → einmaliger Hinweis.
	 */
	private static void checkSignals(Run run) {
		if (run.outcome() != Run.Outcome.KILLED || run.spawnAt() < 0 || run.tier() == null || run.killMs() < 15_000) return;
		java.util.List<String> expected = new java.util.ArrayList<>(java.util.List.of("Boss-HP", "Attunement"));
		if (run.tier().number >= 2) expected.add("Dämonen");
		for (String s : records.signalWatch.afterRun(expected, SEEN_SIGNALS)) {
			Messages.info("„" + s + "“ wurde " + dev.blazeutils.core.perf.SignalWatch.THRESHOLD
					+ " Bosse lang nicht erkannt – Hypixel hat vermutlich etwas geändert. Bitte /blazeutils dump im Kampf machen und schicken.");
		}
	}

	/** Jeden Client-Tick: verzögerte Run-Auswertung (Drops kommen nach dem Kill). */
	public static void tick() {
		// Hilfe: Blaze-Quest läuft, aber keine Anzeige ist an → einmal pro Spielstart sagen, wo man sie einschaltet
		if (!panelsHintShown && TRACKER.current() != null && TRACKER.current().blazeConfirmed() && !TRACKER.current().simulated) {
			boolean any = false;
			for (String[] e : BlazeConfig.HUD_ELEMENTS.values()) {
				if (!BlazeConfig.ALWAYS_ON.contains(e[0]) && config.feature(e[0])) {
					any = true;
					break;
				}
			}
			panelsHintShown = true;
			if (!any || !config.hudEnabled) {
				Messages.info(!config.hudEnabled ? "BlazeUtils-HUD ist ausgeschaltet – Taste I › Einstellungen › HUD (oder Taste „HUD an/aus“)."
						: "Blaze-Quest erkannt, aber alle Anzeigen sind aus. Taste I › Einstellungen › HUD › HUD-Elemente oder /blazeutils setup.");
			}
		}
		// B9: Poison-Timer (auch in der Simulation)
		POISON.observe(TRACKER.current() != null && TRACKER.state() == SlayerTracker.State.BOSS && SCAN.poison, now());
		if (config.feature("B9") && config.poisonWarn && POISON.warnDue(now(), 3)) {
			flash("ᛤ Poison läuft ab – neu auftragen", 2_000);
			dev.blazeutils.mc.Sounds.play("info");
		}
		minibossDone(MINIBOSS.poll(now(), false));
		String reminder = REMINDERS.check(now(), config.feature("E3"), config.feature("E17"));
		if (reminder != null) Messages.info(reminder);
		if (!compatReported) {
			compatReported = true;
			String key = dev.blazeutils.core.rules.ModCompat.key(otherMods);
			if (!otherMods.isEmpty() && !key.equals(config.compatHintKey)) {
				for (var m : otherMods) Messages.info(dev.blazeutils.core.rules.ModCompat.hint(m));
				config.compatHintKey = key;
				ConfigManager.saveConfig(config);
			}
		}
		if (!selfTestReported && !selfTestFailures.isEmpty()) {
			selfTestReported = true;
			Messages.info("Selbsttest: " + selfTestFailures.size() + " Muster erkennen ihre Beispielzeile nicht ("
					+ String.join(", ", selfTestFailures) + "). Erkennung kann lückenhaft sein.");
		}
		if (pendingSummary != null && now() >= pendingAt) {
			Run run = pendingSummary;
			pendingSummary = null;
			// R3: Simulierte Runs zählen nirgends (keine PB, Historie, Erfolge, Profit)
			if (run.simulated) {
				Messages.info("Simulation beendet (" + dev.blazeutils.core.text.Fmt.time(run.totalMs()) + ") – zählt nicht für Bestzeiten und Statistik.");
			} else {
				finishRun(run);
			}
		}
		Run run = TRACKER.current();
		if (run != null && run.spawnAt() >= 0 && run.lastHp() > 0 && run.maxHp() > 0 && now() - lastGhostSample >= 1_000) {
			lastGhostSample = now();
			currentGhost.add(now() - run.spawnAt(), (double) run.lastHp() / run.maxHp());
		}
		if (run != shownFor) {
			SHOWN.clear();
			shownFor = run;
		}
		if (run != null && run.tier() != null && run.maxHp() > 0 && run.lastHp() > 0 && run.tier().hasFirePits() && config.feature("B7")) {
			double f = (double) run.lastHp() / run.maxHp();
			if (f <= 0.36 && f > 1.0 / 3.0 && SHOWN.add("pits-soon")) {
				flash("Fire Pits gleich", 3_000);
				dev.blazeutils.mc.Sounds.play("info");
			}
			if (f <= 1.0 / 3.0 && SHOWN.add("pits")) {
				alert("FIRE PITS!", 0xFFF87171, 2_000);
				tip("firepits");
			}
		}
		if (run != null && TRACKER.state() == dev.blazeutils.core.state.SlayerTracker.State.SPAWNING && config.feature("H13")
				&& SPAWN_ETA.progress() >= 0.9 && SHOWN.add("spawn-soon")) {
			flash("Boss gleich da", 3_000);
			dev.blazeutils.mc.Sounds.play("info");
		}
		long g = GUMMY.remaining(now());
		if (g == 0) {
			GUMMY.clear();
			flash("Smoldering abgelaufen – neuen Gummy essen", 6_000);
		}
	}

	/** M6: Hinweise vor dem Einrechnen (Vergleich mit den bisherigen Bestwerten). */
	private static java.util.List<String> coachTips(Run run) {
		if (run.tier() == null || run.outcome() != Run.Outcome.KILLED) return java.util.List.of();
		double avgWrong = records.history.stream().filter(e -> run.tier().name().equals(e.tier) && "KILLED".equals(e.outcome))
				.mapToInt(e -> e.wrongHits).average().orElse(Double.NaN);
		long[] best = records.forTier(run.tier()).bestSegments.clone();
		return dev.blazeutils.core.coach.Coach.tips(new dev.blazeutils.core.coach.Coach.RunFacts(run.tier(), run.segmentEnds(),
				run.wrongHits(), run.reducedHits(), run.lag(), avgWrong, best, 0));
	}

	/** L4/L5: Serien und Erfolge nach jedem Run. */
	private static void updateStreaksAndAchievements(Run run) {
		if (run.outcome() == Run.Outcome.KILLED) records.noFailStreak++;
		else if (run.outcome() == Run.Outcome.FAILED) records.noFailStreak = 0;
		for (Run.Drop d : run.drops()) {
			if (dev.blazeutils.core.loot.DropTable.find(d.item()).map(x -> x.chancePercentT4() <= 0.25 && x.chancePercentT4() > 0).orElse(false)) {
				records.rareDropEver = true;
			}
		}
		if (run.outcome() == Run.Outcome.KILLED && run.tier() != null && records.xpToNext > 0) {
			records.xpToNext = dev.blazeutils.core.goals.SlayerLevel.afterKill(records.xpToNext, run.tier().slayerXp, config.slayerXpMultiplier);
		}
		if (run.outcome() == Run.Outcome.KILLED
				&& dev.blazeutils.core.goals.SessionGoal.justReached(SESSION.kills() - 1, SESSION.kills(), config.sessionGoal)) {
			alert("ZIEL ERREICHT", 0xFF4ADE80, 2_500);
			dev.blazeutils.mc.Sounds.play("rare");
		}
		if (SESSION.kills() >= 5) records.bestKillsPerHour = Math.max(records.bestKillsPerHour, SESSION.killsPerHour());
		if (!config.feature("L4")) return;
		int total = (int) records.history.stream().filter(e -> "KILLED".equals(e.outcome)).count();
		int t4 = (int) records.history.stream().filter(e -> "KILLED".equals(e.outcome) && "IV".equals(e.tier)).count();
		var facts = new dev.blazeutils.core.goals.Achievements.Facts(total, t4, run.wrongHits(), run.outcome() == Run.Outcome.KILLED,
				run.totalMs(), run.tier() == null ? 0 : run.tier().number, records.noFailStreak, records.rareDropEver, records.bestKillsPerHour);
		for (var a : dev.blazeutils.core.goals.Achievements.check(facts, records.achievements)) {
			records.achievements.add(a.id());
			Messages.info("Erfolg freigeschaltet: " + a.title() + " – " + a.description());
			flash("Erfolg: " + a.title(), 5_000);
		}
	}

	private static final dev.blazeutils.core.stats.Fatigue FATIGUE = new dev.blazeutils.core.stats.Fatigue();

	/** C35: letzte Kills deutlich langsamer als vorher in dieser Session → einmal dezent melden. */
	private static void fatigueCheck(Run run) {
		if (!config.feature("C35") || run.outcome() != Run.Outcome.KILLED || run.tier() == null) return;
		java.util.List<Long> ks = new java.util.ArrayList<>();
		for (Run r : SESSION.runs()) if (r.outcome() == Run.Outcome.KILLED && r.tier() == run.tier() && r.killMs() > 0) ks.add(r.killMs());
		int slow = FATIGUE.check(ks);
		if (slow > 0) Messages.info("Deine letzten " + dev.blazeutils.core.stats.Fatigue.RECENT + " Kills waren " + slow
				+ " % langsamer als vorher in dieser Session – kurze Pause?");
	}

	/** Run auswerten und speichern (verzögert nach dem Kill, damit Drops/Level-Zeile mit drin sind). */
	private static void finishRun(Run run) {
		fatigueCheck(run);
		java.util.List<String> tips = config.feature("M6") ? coachTips(run) : java.util.List.of();
		double profit = Double.NaN;
		if (config.feature("D2") && run.outcome() == Run.Outcome.KILLED && PRICES.known() > 0) {
			var items = run.drops().stream().map(d -> new dev.blazeutils.core.loot.ProfitCalc.Item(d.item(), d.amount())).toList();
			double mf = run.drops().stream().mapToDouble(Run.Drop::magicFind).filter(x -> x > 0).average().orElse(-1);
			var r = dev.blazeutils.core.loot.ProfitCalc.run(run.tier(), items, PRICES::price, config.sellTaxPercent,
					questCost(run), mf, config.includeDerelict);
			profit = r.profit();
			boolean rareKill = run.drops().stream().anyMatch(d -> dev.blazeutils.core.loot.DropTable.find(d.item())
					.map(x -> x.chancePercentT4() > 0 && x.chancePercentT4() <= 1.0).orElse(false));
			SESSION_PROFIT.add(new dev.blazeutils.core.loot.SessionProfit.Kill(run.tier(), items, questCost(run), mf, rareKill));
			double profitBefore = sessionProfit;
			sessionProfit += profit;
			// K17: Profit-Meilenstein der Session
			long pm = dev.blazeutils.core.goals.Milestones.profitCrossed(profitBefore, sessionProfit, config.profitStep);
			if (pm > 0 && config.feature("K17")) {
				alert(dev.blazeutils.core.text.Fmt.shortNumber(pm, config.germanNumbers) + " PROFIT", 0xFFFACC15, 2_500);
				dev.blazeutils.mc.Sounds.play("rare");
			}
			// K13: Profit-Verlauf, seltene Drops markieren
			PROFIT_CURVE.add(sessionProfit);
			if (rareKill) PROFIT_RARE.add(PROFIT_CURVE.size() - 1);
		}
		// C5: Ø falsche Treffer der bisherigen Kills (vor dem Einrechnen dieses Runs)
		double avgWrong = run.tier() == null ? Double.NaN : records.meanWrongHits(run.tier().name(), 20);
		boolean pb = records.add(run, config.ignoreLagRunsForPb);
		if (!Double.isNaN(profit) && !records.history.isEmpty()) records.history.get(records.history.size() - 1).profit = profit;
		// E16: Ausrüstung beim Ende merken (nur Namen)
		if (config.feature("E16") && !records.history.isEmpty()) records.history.get(records.history.size() - 1).gear = gearNow();
		if (run.outcome() == Run.Outcome.FAILED && run.deaths() == 0 && pendingTimerLeft >= 0 && pendingTimerLeft <= 3 && !records.history.isEmpty()) {
			records.history.get(records.history.size() - 1).reason = "Zeitlimit";
		}
		if (!records.history.isEmpty()) {
			var last = records.history.get(records.history.size() - 1);
			last.pillarMs = pendingPillarMs.length == 0 ? null : pendingPillarMs;
			last.pillarExploded = pendingPillarExploded;
			last.pillarReactMs = pendingPillarReact;
			last.dps = pendingDps != null && pendingDps.length > 0 ? pendingDps : null;
			last.dpsMarks = last.dps == null ? null : pendingDpsMarks;
			last.attReactMs = pendingAttReact;
		}
		// L11: Zähler seit Installation (nur echte Ergebnisse)
		if (run.outcome() == Run.Outcome.KILLED || run.outcome() == Run.Outcome.FAILED) {
			if (records.allTime == null) records.allTime = new dev.blazeutils.core.stats.AllTime();
			int killsBefore = records.allTime.totalKills();
			int xp = run.tier() == null ? 0 : (int) Math.round(run.tier().slayerXp * Math.max(1.0, config.slayerXpMultiplier));
			records.allTime.record(run.tier() == null ? "?" : run.tier().name(), run.outcome() == Run.Outcome.KILLED,
					run.totalMs(), run.spawnAt() < 0 ? 0 : run.endAt() - run.spawnAt(), profit, xp, run.drops().size(), run.deaths(),
					pendingPillarMs.length, pendingPillarExploded, run.wrongHits(), System.currentTimeMillis());
			for (Run.Drop d : run.drops()) records.allTime.recordDrop(d.item());
			// L6: Meilenstein-Feier
			int ms = dev.blazeutils.core.goals.Milestones.crossed(killsBefore, records.allTime.totalKills());
			if (ms > 0 && config.feature("L6")) {
				alert(ms + ". BLAZE-BOSS", 0xFFFACC15, 3_000);
				String since = java.time.Instant.ofEpochMilli(records.allTime.sinceMillis).atZone(java.time.ZoneId.systemDefault())
						.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));
				Messages.info(ms + ". Blaze-Boss! Seit " + since + " · " + dev.blazeutils.core.text.Fmt.duration(records.allTime.fightMillis) + " Kampfzeit");
			}
		}
		checkGoals();
		// L9: Wochen-Aufgaben
		if (config.feature("L9") && run.tier() != null) {
			records.ensureChallenges(java.time.LocalDate.now(), System.currentTimeMillis());
			for (var c : records.challenges.onRun(new dev.blazeutils.core.goals.Challenges.Run(run.tier().name(),
					run.outcome() == Run.Outcome.KILLED, run.totalMs(), run.wrongHits()))) {
				Messages.info("Wochen-Aufgabe geschafft: " + c.title(dev.blazeutils.core.text.Fmt::time));
				flash("Wochen-Aufgabe geschafft!", 3_000);
			}
		}
		updateStreaksAndAchievements(run);
		records.save();
		Messages.runSummary(run, pb, profit, avgWrong);
		// D4: RNG-Fortschritt unter der Zusammenfassung
		if (config.feature("D4") && run.outcome() == Run.Outcome.KILLED && !RNG.item().isEmpty() && RNG.progress(0) >= 0) {
			int left = rngBossesLeft();
			Messages.info("RNG: " + RNG.item().replace("Enchanted Book (", "").replace(")", "") + " " + Math.round(RNG.progress(0) * 100) + " %"
					+ (left >= 0 ? " · ~" + left + " Bosse" : ""));
		}
		for (String tip : tips) Messages.info("Tipp: " + tip);
		// C17: getrennte Bestzeiten (Gesamt hat Vorrang in der Anzeige)
		if (!pb && run.countsForRecords() && !(config.ignoreLagRunsForPb && run.lag())) {
			var rec = records.forTier(run.tier());
			if (rec.lastNewKillPb) flash("Neue Kill-PB T" + run.tier().number + ": " + dev.blazeutils.core.text.Fmt.time(rec.pbKill), 5_000);
			else if (rec.lastNewSpawnPb) flash("Neue Spawn-PB T" + run.tier().number + ": " + dev.blazeutils.core.text.Fmt.time(rec.pbSpawn), 4_000);
		}
		if (pb) sessionPbs++;
		for (Run.Drop d : run.drops()) {
			if (d.magicFind() > 0) {
				sessionMfSum += d.magicFind();
				sessionMfCount++;
				double usual = dev.blazeutils.core.stats.SessionSummary.usualMagicFind(records.sessions, 10);
				if (config.feature("D11") && !mfWarned && dev.blazeutils.core.stats.SessionSummary.lowMagicFind(d.magicFind(), usual)) {
					mfWarned = true;
					Messages.info("Magic Find nur " + Math.round(d.magicFind()) + " % (sonst ~" + Math.round(usual) + " %) – Pet oder Ausrüstung vergessen?");
				}
			}
			var price = PRICES.price(d.item());
			double v = price.isPresent() ? price.getAsDouble() * d.amount() : 0;
			if (records.allTime != null) records.allTime.offerBestDrop((d.amount() > 1 ? d.amount() + "x " : "") + d.item(), v, System.currentTimeMillis());
			if (sessionBestDrop.isEmpty() || v > sessionBestDropValue) {
				sessionBestDrop = (d.amount() > 1 ? d.amount() + "x " : "") + d.item();
				sessionBestDropValue = v;
			}
		}
		if (pb && config.feature("C15")) alert("NEUE PB!", 0xFFFACC15, 2_500); // C15: PB-Feier (gold, mit Ton)
		if (pb && config.webhookPb && run.tier() != null) // Q6
			dev.blazeutils.mc.Webhook.send("🏆 Neue PB T" + run.tier().number + ": " + dev.blazeutils.core.text.Fmt.time(run.totalMs()), false);
		// C14: Zielzeit erreicht → Hinweis + Vorschlag fürs nächste Ziel
		if (config.feature("C14") && run.tier() != null && run.outcome() == Run.Outcome.KILLED) {
			Long target = config.targetTimes.get(run.tier().name());
			if (target != null && dev.blazeutils.core.goals.TargetTime.reached(run.totalMs(), target)) {
				alert("ZIELZEIT GESCHAFFT", 0xFF4ADE80, 2_500);
				long next = dev.blazeutils.core.goals.TargetTime.suggest(run.totalMs());
				Messages.info("Zielzeit T" + run.tier().number + " geschafft! Vorschlag fürs nächste Ziel: " + dev.blazeutils.core.text.Fmt.time(next) + " (Menü → Splits & Session)");
			}
		}
		if (pb) {
			flash("Neue Bestzeit T" + run.tier().number + "!", 5_000);
			if (pendingGhost != null && pendingGhost.length() > 2) {
				records.ghosts.put(run.tier().name(), pendingGhost.compact());
				records.save();
			}
		}
	}

	/** Zusätzliche Auswertung einzelner Chat-Ereignisse außerhalb des Trackers. */
	public static void onChatEvent(ChatParser.ChatEvent e, long now) {
		if (e.type() == ChatParser.Type.GUMMY_EATEN) GUMMY.add(now, GUMMY_MS);
		if (e.type() == ChatParser.Type.KILL_COMBO) COMBO.onCombo(e.number(), now); // H11
		if (e.type() == ChatParser.Type.COMBO_EXPIRED) COMBO.onExpired(e.number());
		// L1: Slayer-Level aus „Blaze Slayer LVL 7 - Next LVL in … XP!“
		if (e.type() == ChatParser.Type.SLAYER_LEVEL && e.name().startsWith("Blaze:")) {
			try {
				records.slayerLevel = Integer.parseInt(e.name().substring(6));
				records.xpToNext = e.number();
			} catch (NumberFormatException ignored) {
			}
		}
		// E8: Pet-Wechsel (Beschwören, Wegschicken, Autopet)
		if (e.type() == ChatParser.Type.OTHER || e.type() == ChatParser.Type.AUTOPET) PETS.onChat(e.text());
		// D4: RNG-Meter (Zeile kommt nach jedem Slayer-Kill – nur im Blaze-Kontext übernehmen)
		if (e.type() == ChatParser.Type.RNG_METER && TRACKER.blazeContext(now)) {
			RNG.onStored(e.number());
			records.rngStored = RNG.stored();
		}
		if (e.type() == ChatParser.Type.RNG_SET) {
			RNG.onSelected(e.name());
			records.rngItem = RNG.item();
		}
		if (e.type() == ChatParser.Type.MADDOX_TALK && TRACKER.blazeContext(now)) REMINDERS.onMaddox(now);
		if (e.type() == ChatParser.Type.WRONG_ATTUNEMENT && TRACKER.current() != null) {
			HIT_FEEDBACK.onWrong(now); // B18
			tip("wrong");
		}
		if (e.type() == ChatParser.Type.LEVEL_UP && "Blaze".equals(e.name())) records.slayerLevel = (int) e.number();
		// E5: Miniboss-Alarm (Zähler läuft im Tracker, Anzeige im Spawn-Element)
		if (e.type() == ChatParser.Type.MINIBOSS_SPAWNED && TRACKER.current() != null) {
			minibossDone(MINIBOSS.poll(now, true));
			MINIBOSS.onSpawned(e.name(), now);
			SPAWN_SPLITS.onMiniboss();
			tip("miniboss");
			if (records.allTime != null) records.allTime.recordMiniboss(e.name()); // H6
		}
		if (e.type() == ChatParser.Type.MINIBOSS_SPAWNED && config.feature("E5") && TRACKER.current() != null) {
			alert("MINIBOSS", 0xFFFBBF24, 1_500);
			if (!e.name().isBlank()) flash(e.name(), 2_500);
		}
		// D3: Rare-Drop-Feier mit „nach X Bossen“
		if (e.type() == ChatParser.Type.DROP && config.feature("D3") && TRACKER.blazeContext(now)) {
			var drop = dev.blazeutils.core.loot.DropTable.find(e.name());
			if (drop.isPresent() && drop.get().chancePercentT4() > 0 && drop.get().chancePercentT4() <= 0.25) {
				int since = 0;
				for (int i = records.history.size() - 1; i >= 0; i--) {
					var h = records.history.get(i);
					if (h.drops.stream().anyMatch(d -> d.endsWith(drop.get().name()))) break;
					if ("KILLED".equals(h.outcome)) since++;
				}
				alert(drop.get().name().toUpperCase(java.util.Locale.ROOT) + "!", 0xFFFACC15, 3_500);
				flash("nach " + (since + 1) + " Bossen", 5_000);
				if (config.webhookDrop) dev.blazeutils.mc.Webhook.send("🔥 " + drop.get().name() + " nach " + (since + 1) + " Bossen!", false); // Q6
				// D16: Screenshot kurz danach, damit die Feier mit drauf ist
				if (config.feature("D16")) {
					String item = drop.get().name();
					later(600, () -> dev.blazeutils.mc.DropScreenshot.take(item));
				}
			}
		}
	}

	/** C21: Rückblick auf gestern beim ersten SkyBlock-Login des Tages. */
	public static void dailyRecap() {
		if (!config.feature("C21")) return;
		String today = java.time.LocalDate.now().toString();
		if (today.equals(records.lastRecapDay)) return;
		records.lastRecapDay = today;
		java.time.LocalDate yesterday = java.time.LocalDate.now().minusDays(1);
		int kills = 0;
		long bestT4 = -1;
		double profit = 0;
		for (var e : records.history) {
			var day = java.time.Instant.ofEpochMilli(e.dateMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate();
			if (!day.equals(yesterday) || !"KILLED".equals(e.outcome)) continue;
			kills++;
			if (e.profit != null) profit += e.profit;
			if ("IV".equals(e.tier) && e.segmentEnds != null && e.segmentEnds.length > 0) {
				long t = e.segmentEnds[e.segmentEnds.length - 1];
				if (t > 0 && (bestT4 < 0 || t < bestT4)) bestT4 = t;
			}
		}
		records.save();
		if (kills == 0) return;
		Messages.info("Gestern: " + kills + " Bosse" + (bestT4 > 0 ? " · beste T4 " + dev.blazeutils.core.text.Fmt.time(bestT4) : "")
				+ (profit != 0 ? " · Profit " + dev.blazeutils.core.text.Fmt.shortNumber(profit, config.germanNumbers) : ""));
	}

	private static String trendKey = "";
	private static java.util.List<Double> trendCache = java.util.List.of();

	/** H7: XP/min der letzten Spawnphasen dieses Tiers (zwischengespeichert bis zum nächsten Run). */
	public static java.util.List<Double> spawnTrend(dev.blazeutils.core.model.Tier tier) {
		if (records == null || tier == null) return java.util.List.of();
		String key = tier.name() + ":" + records.history.size();
		if (!key.equals(trendKey)) {
			trendKey = key;
			trendCache = dev.blazeutils.core.stats.SpawnTrend.xpPerMinute(records.facts(), tier.name(), tier.spawnCombatXp);
		}
		return trendCache;
	}

	/** C22: Setup-Tag setzen. */
	public static String setTag(String raw) {
		records.currentTag = dev.blazeutils.core.stats.TagStats.clean(raw);
		records.save();
		return records.currentTag;
	}

	/** M5: Erstkontakt-Tipp einmal überhaupt (gemerkt in runs.json). */
	static void tip(String key) {
		if (config == null || records == null || !config.feature("M5")) return;
		if (records.tipsSeen == null) records.tipsSeen = new java.util.LinkedHashSet<>();
		String t = dev.blazeutils.core.coach.Tips.firstContact(key, records.tipsSeen);
		if (t != null) Messages.info("Tipp: " + t);
	}

	/** Einmaliger Hinweis pro Run, z. B. Smoldering-Warnung beim Betreten des Gebiets. */
	public static boolean once(String key) {
		return SHOWN.add(key);
	}

	/** Farben neu anwenden (Palette, Kontrast, eigene HUD-Farben). */
	public static void applyTheme() {
		dev.blazeutils.hud.Theme.apply(config.palette, config.highContrast, config.hudColors);
	}

	/** K10: Coins von normalen Mobs in der Spawnphase. */
	public static final dev.blazeutils.core.loot.MobCoins MOB_COINS = new dev.blazeutils.core.loot.MobCoins();

	/** K6: echte Abbuchung, sonst Tier-Preis (mit Aatrox „Slashed Pricing“ halbiert). */
	public static long questCost(Run run) {
		if (run.questCost() >= 0) return run.questCost();
		if (run.tier() == null) return -1;
		return questCost(run.tier());
	}

	public static long questCost(dev.blazeutils.core.model.Tier tier) {
		return config.feature("K6") && config.slashedPricing ? tier.questCost / 2 : tier.questCost;
	}

	/** K2: Wert des Blaze-Loots im Inventar (1×/s neu berechnet). */
	/** K15: Inventar-Stapel vom letzten Scan (1×/s). */
	public static volatile java.util.List<dev.blazeutils.core.loot.SellAdvice.Stack> INV_STACKS = java.util.List.of();
	public static volatile dev.blazeutils.core.loot.SellAdvice.Worth INV_WORTH = new dev.blazeutils.core.loot.SellAdvice.Worth(0, java.util.List.of(), 0);
	private static long lastWorthAt;

	public static void inventoryTick(net.minecraft.client.Minecraft mc) {
		if (config == null || mc.player == null) return;
		boolean worth = config.feature("K2") || config.feature("K19"), daggers = config.feature("E7"), plan = config.feature("K15");
		if (!worth && !daggers && !plan) return;
		long now = System.currentTimeMillis();
		if (now - lastWorthAt < 1_000) return;
		lastWorthAt = now;
		java.util.List<dev.blazeutils.core.loot.SellAdvice.Stack> stacks = new java.util.ArrayList<>();
		java.util.List<String> names = new java.util.ArrayList<>();
		var inv = mc.player.getInventory();
		for (int i = 0; i < 36; i++) {
			var st = inv.getItem(i);
			if (st == null || st.isEmpty()) continue;
			String n = dev.blazeutils.core.text.Text.clean(st.getHoverName().getString());
			names.add(n);
			stacks.add(new dev.blazeutils.core.loot.SellAdvice.Stack(n, st.getCount()));
		}
		// E7: Dolch-Stufen merken (nur Linien, die gerade im Inventar sind)
		if (daggers) {
			if (records.daggerTiers == null) records.daggerTiers = new java.util.LinkedHashMap<>();
			dev.blazeutils.core.prep.DaggerTiers.owned(names).forEach((line, tier) -> records.daggerTiers.put(line.name(), tier));
		}
		INV_STACKS = stacks;
		if (!worth) return;
		double tax = 1 - config.sellTaxPercent / 100.0;
		INV_WORTH = dev.blazeutils.core.loot.SellAdvice.worth(stacks, n -> dev.blazeutils.core.loot.DropTable.find(n).isPresent(),
				n -> {
					var p = PRICES.price(n);
					return p.isPresent() ? p.getAsDouble() * tax : Double.NaN;
				});
		// K19: Verkaufs-Erinnerung (einmal je Überschreiten)
		if (config.feature("K19") && dev.blazeutils.mc.SidebarReader.onSkyBlock(mc) && SELL_REMINDER.observe(INV_WORTH.total(), config.sellReminderAt)) {
			Messages.info("Blaze-Loot im Inventar: " + dev.blazeutils.core.text.Fmt.shortNumber(INV_WORTH.total(), config.germanNumbers)
					+ " – Zeit zum Verkaufen? Verkaufsplan: Menü › Statistik › Profit");
			dev.blazeutils.mc.Sounds.play("info");
		}
	}

	private static final dev.blazeutils.core.loot.SellReminder SELL_REMINDER = new dev.blazeutils.core.loot.SellReminder();

	/** Kleine Warteschlange für verzögerte Aktionen im Client-Thread (z. B. Töne nacheinander anhören). */
	private static final java.util.List<Object[]> LATER = new java.util.ArrayList<>();

	public static void later(long delayMs, Runnable r) {
		synchronized (LATER) {
			LATER.add(new Object[]{System.currentTimeMillis() + delayMs, r});
		}
	}

	/** Jeden Tick aufrufen. */
	public static void runLater() {
		java.util.List<Runnable> due = new java.util.ArrayList<>();
		synchronized (LATER) {
			long now = System.currentTimeMillis();
			for (var it = LATER.iterator(); it.hasNext(); ) {
				Object[] e = it.next();
				if ((long) e[0] <= now) {
					due.add((Runnable) e[1]);
					it.remove();
				}
			}
		}
		for (Runnable r : due) {
			try {
				r.run();
			} catch (Exception ex) {
				LOG.warn("Verzögerte Aktion fehlgeschlagen", ex);
			}
		}
	}

	public static void alert(String text, int color, long durationMs) {
		// Ton nur für echte Warnungen (rot/gelb) und seltene Drops (gold), nicht für Phasen-Banner
		if (config.feature("I1") && (color == 0xFFFACC15 || color == 0xFFF87171 || color == 0xFFFBBF24)) {
			dev.blazeutils.mc.Sounds.play(color == 0xFFFACC15 ? "rare" : "warn");
		}
		ALERTS.add(System.currentTimeMillis(), "Warnung", text);
		alertText = text;
		alertColor = color;
		alertUntil = System.currentTimeMillis() + durationMs;
	}

	public static void flash(String text, long durationMs) {
		flashText = text;
		flashUntil = System.currentTimeMillis() + durationMs;
	}

	/** F4: Text für die Zwischenablage aus dem letzten Run und der Session. */
	/** O6: Untertitel zu einem Mod-Ton. */
	public static void subtitle(String text) {
		subtitleText = text;
		subtitleUntil = System.currentTimeMillis() + 2_000;
	}

	/** H6: gemessene Miniboss-Zeit merken. */
	private static void minibossDone(dev.blazeutils.core.state.MinibossTracker.Finished f) {
		if (f == null || records.allTime == null) return;
		records.allTime.recordMinibossTime(f.name(), f.ms());
	}

	/** L3: was die Ziele zum Prüfen brauchen. */
	public static dev.blazeutils.core.goals.Goals.Facts goalFacts() {
		var at = records.allTime == null ? new dev.blazeutils.core.stats.AllTime() : records.allTime;
		java.util.Map<String, Long> pbs = new java.util.HashMap<>();
		for (var e : records.records.entrySet()) {
			long pb = e.getValue().pbTotal();
			if (pb > 0) pbs.put(e.getKey(), pb);
		}
		return new dev.blazeutils.core.goals.Goals.Facts(at.kills, pbs, records.slayerLevel, at.profit,
				at.dropItems == null ? java.util.Map.of() : at.dropItems);
	}

	/** L3: erreichte Ziele feiern und ins Archiv legen. */
	public static void checkGoals() {
		if (records.goals == null) records.goals = new dev.blazeutils.core.goals.Goals();
		if (!config.feature("L3")) return;
		for (var g : records.goals.check(goalFacts(), System.currentTimeMillis())) {
			alert("ZIEL ERREICHT", Theme_GOLD, 2_500);
			Messages.info("Ziel erreicht: " + g.title());
		}
	}

	private static final int Theme_GOLD = 0xFFFBBF24;

	/** F9: Session zurücksetzen, 30 s rückgängig machbar. */
	public static void resetSession() {
		var copy = SESSION.snapshot();
		double profit = sessionProfit;
		var profitKills = SESSION_PROFIT.kills();
		var curveCopy = new java.util.ArrayList<>(PROFIT_CURVE);
		var rareCopy = new java.util.ArrayList<>(PROFIT_RARE);
		int pbs = sessionPbs;
		String bestDrop = sessionBestDrop;
		double bestValue = sessionBestDropValue, mfSum = sessionMfSum;
		int mfCount = sessionMfCount;
		var archived = archiveSession(copy, true);
		SESSION.reset();
		MOB_COINS.resetSession();
		if (records.ownChecklist != null) records.ownChecklist.onSessionStart(); // E14
		offerUndo("Session", () -> {
			SESSION.copyFrom(copy);
			sessionProfit = profit;
			SESSION_PROFIT.restore(profitKills);
			PROFIT_CURVE.clear();
			PROFIT_CURVE.addAll(curveCopy);
			PROFIT_RARE.clear();
			PROFIT_RARE.addAll(rareCopy);
			sessionPbs = pbs;
			sessionBestDrop = bestDrop;
			sessionBestDropValue = bestValue;
			sessionMfSum = mfSum;
			sessionMfCount = mfCount;
			if (archived != null) records.sessions.remove(archived);
			records.save();
		});
	}

	/** C8/C32: aktuelle Session als Zusammenfassung (für Vergleich und Archiv). */
	public static dev.blazeutils.core.stats.SessionSummary summarize(Session s) {
		var sum = new dev.blazeutils.core.stats.SessionSummary();
		long nowMono = now(), nowWall = System.currentTimeMillis();
		sum.endMillis = s.lastActivity() >= 0 ? nowWall - (nowMono - s.lastActivity()) : nowWall;
		sum.startMillis = s.startedAt() >= 0 ? nowWall - (nowMono - s.startedAt()) : nowWall;
		sum.name = dev.blazeutils.core.stats.SessionSummary.autoName(sum.startMillis, sum.endMillis, java.time.ZoneId.systemDefault());
		sum.kills = s.kills();
		sum.fails = s.fails();
		sum.activeMs = s.activeMs();
		sum.avgKillMs = s.averageKillMs();
		java.util.Map<String, Integer> tiers = new java.util.HashMap<>();
		for (Run r : s.runs()) {
			if (r.outcome() != Run.Outcome.KILLED) continue;
			sum.wrongHits += r.wrongHits();
			long t = r.totalMs();
			if (t > 0 && (sum.bestKillMs < 0 || t < sum.bestKillMs)) sum.bestKillMs = t;
			if (r.tier() != null) tiers.merge(r.tier().name(), 1, Integer::sum);
		}
		sum.mainTier = tiers.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).map(java.util.Map.Entry::getKey).orElse("");
		sum.profit = sessionProfit == 0 ? Double.NaN : sessionProfit;
		sum.newPbs = sessionPbs;
		sum.bestDrop = sessionBestDrop;
		sum.bestDropValue = sessionBestDropValue;
		sum.avgMagicFind = sessionMfCount == 0 ? Double.NaN : sessionMfSum / sessionMfCount;
		return sum;
	}

	/** F10: Session ins Archiv, C8: Abschlusskarte im Chat. Setzt die Zusatzwerte zurück. @return Eintrag oder null */
	public static dev.blazeutils.core.stats.SessionSummary archiveSession(Session s, boolean card) {
		dev.blazeutils.core.stats.SessionSummary sum = null;
		if (s.hasRuns()) {
			sum = summarize(s);
			if (records.sessions == null) records.sessions = new java.util.ArrayList<>();
			records.sessions.add(sum);
			while (records.sessions.size() > dev.blazeutils.config.RecordStore.MAX_SESSIONS) records.sessions.remove(0);
			records.save();
			if (card && config.feature("C8")) for (String line : sum.card(config.germanNumbers)) Messages.info(line);
		}
		sessionProfit = 0;
		SESSION_PROFIT.clear();
		PROFIT_CURVE.clear();
		PROFIT_RARE.clear();
		sessionPbs = 0;
		sessionBestDrop = "";
		sessionBestDropValue = 0;
		sessionMfSum = 0;
		sessionMfCount = 0;
		mfWarned = false;
		return sum;
	}

	/** F9: PB eines Tiers löschen, 30 s rückgängig machbar. */
	public static void resetPb(dev.blazeutils.core.model.Tier t) {
		var old = records.records.remove(t.name());
		records.save();
		if (old == null) return;
		offerUndo("PB T" + t.number, () -> {
			records.records.put(t.name(), old);
			records.save();
		});
	}

	private static void offerUndo(String label, Runnable restore) {
		UNDO.offer(label, restore, now());
		Messages.infoWith(label + " zurückgesetzt – 30 s lang rückgängig machbar (/blazeutils undo).",
				Messages.commandButton("Rückgängig", "Reset zurücknehmen", "/blazeutils undo"));
	}

	/** @return Rückmeldung für den Spieler */
	public static String undo() {
		String l = UNDO.undo(now());
		return l == null ? "Nichts zum Rückgängigmachen (nur 30 s nach einem Reset)." : l + " wiederhergestellt.";
	}

	/** R4: Diagnose-Bericht ohne persönliche Daten (für die Zwischenablage). */
	public static String diagnoseText() {
		var loader = net.fabricmc.loader.api.FabricLoader.getInstance();
		java.util.function.Function<String, String> ver = id -> loader.getModContainer(id)
				.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
		java.util.List<String> on = new java.util.ArrayList<>();
		for (var e : config.features.entrySet()) if (Boolean.TRUE.equals(e.getValue())) on.add(e.getKey());
		java.util.List<String> mods = new java.util.ArrayList<>();
		for (var m : otherMods) mods.add(m.name() + " " + ver.apply(m.id()));
		java.util.List<String> errors = new java.util.ArrayList<>();
		for (var e : ERRORS.entries()) errors.add(e.line());
		java.util.List<String> silent = new java.util.ArrayList<>();
		if (records.signalWatch != null) {
			for (var e : records.signalWatch.misses.entrySet()) if (e.getValue() >= 5) silent.add(e.getKey() + " (" + e.getValue() + " Bosse)");
		}
		var b = dev.blazeutils.mc.EntityScanner.BUDGET;
		return dev.blazeutils.core.export.Diagnose.build(new dev.blazeutils.core.export.Diagnose.Info(
				ver.apply("blazeutils"), ver.apply("minecraft"), ver.apply("fabricloader"), ver.apply("fabric-api"),
				System.getProperty("java.version", "?"), System.getProperty("os.name", "?"),
				on, mods, errors, selfTestFailures, silent, config.profile,
				"alle " + b.interval() + " Ticks, letzter Scan " + b.lastMicros() + " µs"));
	}

	public static String shareText() {
		Run last = TRACKER.lastFinished();
		int tier = last != null && last.tier() != null ? last.tier().number : 0;
		long ms = last != null && last.outcome() == Run.Outcome.KILLED ? last.totalMs() : -1;
		boolean pb = ms > 0 && last.tier() != null && records.forTier(last.tier()).pbTotal() == ms;
		double hours = SESSION.activeMs() / 3_600_000.0;
		double profitPerHour = hours > 0.05 && sessionProfit != 0 ? sessionProfit / hours : Double.NaN;
		return dev.blazeutils.core.text.ShareText.build(tier, ms, pb, SESSION.kills() > 0 ? SESSION.killsPerHour() : 0, profitPerHour, config.germanNumbers);
	}

	/** Q1: Import – alle Daten ersetzen und sofort speichern. */
	public static void replaceData(BlazeConfig cfg, RecordStore rec, dev.blazeutils.core.carry.CarryBook carry) {
		config = cfg;
		ConfigManager.saveConfig(config);
		config = ConfigManager.loadConfig();   // ergänzt fehlende Werte wie beim Start
		applyTheme();
		records = rec;
		RNG.restore(records.rngItem, records.rngStored);
		if (records.signalWatch == null) records.signalWatch = new dev.blazeutils.core.perf.SignalWatch();
		CARRY = carry != null ? carry : new dev.blazeutils.core.carry.CarryBook();
		saveAll();
	}

	public static void saveAll() {
		if (config != null) ConfigManager.saveConfig(config);
		if (records != null && SESSION.hasRuns()) {
			archiveSession(SESSION, false); // F10: beim Beenden die Session sichern
			SESSION.reset();
		}
		if (records != null) records.save();
		saveCarry();
	}

	private static long lastLowHpAlert;
	private static long lastInvCheck;
	/** B35: Säule war beim letzten Tick sichtbar. */
	private static boolean pillarVisible;

	/** Jeden Tick nach dem Entity-Scan. */
	static void combatTick() {
		Run run = TRACKER.current();
		long now = now();
		var mc = net.minecraft.client.Minecraft.getInstance();
		// B30: eigene HP niedrig (nur während des eigenen Bosskampfs, max. alle 5 s)
		if (config.feature("B30") && run != null && TRACKER.state() == SlayerTracker.State.BOSS && mc.player != null
				&& mc.player.getMaxHealth() > 0 && mc.player.getHealth() / mc.player.getMaxHealth() * 100 < config.lowHpPercent
				&& now - lastLowHpAlert > 5_000) {
			lastLowHpAlert = now;
			alert("WENIG LEBEN", 0xFFF87171, 1_200);
		}
		// D14: Inventar voll – Drops würden verloren gehen (einmal pro Quest, Prüfung 1×/s)
		if (config.feature("D14") && run != null && mc.player != null && now - lastInvCheck > 1_000) {
			lastInvCheck = now;
			boolean full = true;
			for (int i = 0; i < 36 && full; i++) {
				var st = mc.player.getInventory().getItem(i);
				if (st == null || st.isEmpty()) full = false;
			}
			if (full && once("inventar")) alert("INVENTAR VOLL", 0xFFFBBF24, 2_000);
		}
		// B35: neue Säule auf der Zeitleiste markieren (Säulen-Tag taucht auf)
		boolean pillarNow = SCAN.pillarSeconds >= 0;
		if (pillarNow && !pillarVisible && run != null && TRACKER.state() == SlayerTracker.State.BOSS) {
			run.markEvent(dev.blazeutils.core.state.FightTimeline.Type.PILLAR, now);
		}
		pillarVisible = pillarNow;
		boolean ownBoss = run != null && TRACKER.state() == SlayerTracker.State.BOSS;
		if (ownBoss) PILLARS.observe(now, SCAN.pillarSeconds);
		if (ownBoss && pillarNow) tip("pillar");
		// B25: Säule bei deinem Tempo nicht mehr zu schaffen → einmal pro Säule warnen
		PILLAR_RESCUE.observe(now, ownBoss ? SCAN.pillarSeconds : -1, SCAN.pillarHits);
		if (!pillarNow) SHOWN.remove("pillar-rescue");
		if (ownBoss && config.feature("B25") && PILLAR_RESCUE.impossible(SCAN.pillarSeconds, SCAN.pillarHits) && once("pillar-rescue")) {
			alert("SÄULE NICHT ZU SCHAFFEN", 0xFFF87171, 1_500);
			flash("Wither Cloak / Mithril Coat bereithalten!", 2_500);
		}
		// I11: Countdown-Ticken (Säule und Zeitlimit, letzte 3 s)
		if (config.feature("I11")) {
			float pp = TICK_PILLAR.observe(ownBoss ? SCAN.pillarSeconds : -1);
			if (!Float.isNaN(pp)) dev.blazeutils.mc.Sounds.play("tick", pp);
			float tp = TICK_TIMER.observe(ownBoss ? SCAN.timerSeconds : -1);
			if (!Float.isNaN(tp)) dev.blazeutils.mc.Sounds.play("tick", tp);
		}
		// B21: Dämonen-Fortschritt
		if (ownBoss && SCAN.demonsVisible && run.tier() != null) DEMON_PROGRESS.observe(now, SCAN.quaziiHp, SCAN.typhoeusHp, run.tier().demonHp);
		// B32: Boss-Namensschild verschwunden (ohne Dämonenphase)
		if (BOSS_VIS.observe(now, ownBoss, ownBoss && run.inDemonPhase(), SCAN.bossFound) && config.feature("B32")) {
			flash("Boss nicht mehr sichtbar (Lag/Despawn?)", 3_000);
		}
		// C27/C28: Reaktionszeiten
		if (ownBoss) {
			REACTIONS.observePillar(now, SCAN.pillarSeconds, SCAN.pillarHits);
			REACTIONS.observeAttunement(now, SCAN.attunement, SCAN.hitsLeft);
		}
		// O5: eigener Ton je Attunement beim Wechsel
		if (ownBoss && config.feature("O5") && SCAN.attunement != null && SCAN.attunement != lastToneAtt && SCAN.attunement.isShield()) {
			float pitch = switch (SCAN.attunement) {
				case ASHEN -> 0.7f;
				case SPIRIT -> 1.0f;
				case AURIC -> 1.3f;
				default -> 1.7f;
			};
			dev.blazeutils.mc.Sounds.play("attunement", pitch);
		}
		if (ownBoss) lastToneAtt = SCAN.attunement;
		else lastToneAtt = null;
		// B18: Treffer-Feedback aus dem ♨-Zähler
		if (ownBoss) HIT_FEEDBACK.observe(SCAN.attunement, SCAN.hitsLeft, now);
		if (SCAN.demonsVisible) SEEN_SIGNALS.add("Dämonen");
		boolean fighting = run != null && TRACKER.state() == SlayerTracker.State.BOSS && SCAN.bossFound && SCAN.bossHp >= 0;
		if (!fighting || run.inDemonPhase()) {
			DPS.pause();
			lastHitsLeft = -1;
			if (!fighting) {
				killEtaMs = -1;
				pbPaceDps = -1;
			}
			return;
		}
		DPS.sample(now, SCAN.bossHp);
		if (run.spawnAt() >= 0) DPS_TRACE.add(now - run.spawnAt(), DPS.dps(now)); // C30
		SEEN_SIGNALS.add("Boss-HP");
		if (SCAN.attunement != null) SEEN_SIGNALS.add("Attunement");
		// B33: richtige Treffer = der ♨-Zähler sinkt bei gleichem Attunement
		if (SCAN.hitsLeft >= 0) {
			if (lastHitsLeft > SCAN.hitsLeft && SCAN.attunement == lastAtt) correctHits += lastHitsLeft - SCAN.hitsLeft;
			else if (lastHitsLeft >= 0 && SCAN.attunement != lastAtt) correctHits++;   // letzter Treffer hat gewechselt
			lastHitsLeft = SCAN.hitsLeft;
			lastAtt = SCAN.attunement;
		}
		// B15: Rest-HP ÷ DPS + Ø-Dauer der noch kommenden Dämonenphasen
		int seg = run.currentSegment();
		long pending = 0;
		if (run.tier() != null && seg >= 0) {
			java.util.List<long[]> hist = new java.util.ArrayList<>();
			for (var e : records.history) if (run.tier().name().equals(e.tier)) hist.add(e.segmentEnds);
			int[] demonIdx = run.tier().number <= 2 ? new int[]{2} : new int[]{2, 4};
			for (int d : demonIdx) if (d > seg) pending += dev.blazeutils.core.stats.KillForecast.averageSegmentMs(hist, d, 8_000);
		}
		long fightMs = run.spawnAt() >= 0 ? now - run.spawnAt() : 0;
		killEtaMs = FORECAST.update(now, fightMs, dev.blazeutils.core.stats.KillForecast.raw(SCAN.bossHp, DPS.dps(now), pending));
		// B39: nötige DPS, um die PB noch zu schlagen
		long pbTotal = run.tier() != null ? records.forTier(run.tier()).pbTotal() : -1;
		if (pbTotal > 0) {
			double need = dev.blazeutils.core.stats.TimeLimitGuard.requiredDps(SCAN.bossHp, pbTotal - (now - run.questStart), pending);
			pbPaceDps = need < 0 ? 0 : need;
		} else {
			pbPaceDps = -1;
		}
		// B38: Prognose passt nicht mehr ins Zeitlimit → einmal warnen, mit nötigen DPS
		if (config.feature("B38") && TIME_GUARD.observe(now, killEtaMs, SCAN.timerSeconds >= 0 ? SCAN.timerSeconds * 1000L : -1)) {
			double need = dev.blazeutils.core.stats.TimeLimitGuard.requiredDps(SCAN.bossHp, SCAN.timerSeconds * 1000L, pending);
			alert("ZEITLIMIT IN GEFAHR", 0xFFF87171, 2_000);
			flash(need > 0 ? "Brauchst ~" + dev.blazeutils.core.text.Fmt.shortNumber(need, config.germanNumbers) + "/s (jetzt "
					+ dev.blazeutils.core.text.Fmt.shortNumber(DPS.dps(now), config.germanNumbers) + "/s)" : "Kaum noch zu schaffen", 4_000);
		}
	}

	public static void saveCarry() {
		ConfigManager.save(ConfigManager.dataDir().resolve("carry.json"), CARRY);
	}

	/** Monotone Uhr in ms für alle Zeitmessungen (A20). */
	public static long now() {
		return System.nanoTime() / 1_000_000L;
	}

	/** D4: Bosse bis zur RNG-Garantie (Schnitt gemessen, sonst Slayer-XP des aktuellen/letzten Tiers). */
	public static int rngBossesLeft() {
		var t = TRACKER.current() != null && TRACKER.current().tier() != null ? TRACKER.current().tier() : null;
		double fallback = t != null ? t.slayerXp : 0;
		return RNG.bossesLeft(0, fallback);
	}

	/** S44: Actionbar-Zeile (nie gefiltert, nur gelesen) – H10. */
	public static void onActionBar(String cleaned) {
		if (config == null || !config.feature("H10")) return;
		boolean spawning = TRACKER.current() != null && TRACKER.state() == SlayerTracker.State.SPAWNING;
		if (WRONG_MOBS.onActionBar(cleaned, spawning)) flash("Diese Mobs zählen nicht für deine Blaze-Quest", 4_000);
	}

	/** E16: Namen der aktuellen Ausrüstung + aktives Pet (leer = unbekannt). */
	static java.util.List<String> gearNow() {
		var mc = net.minecraft.client.Minecraft.getInstance();
		if (mc == null || mc.player == null) return null;
		java.util.function.Function<net.minecraft.world.entity.EquipmentSlot, String> n = slot -> {
			var st = mc.player.getItemBySlot(slot);
			return st == null || st.isEmpty() ? "" : dev.blazeutils.core.text.Text.clean(st.getHoverName().getString());
		};
		return dev.blazeutils.core.prep.GearSnapshot.of(n.apply(net.minecraft.world.entity.EquipmentSlot.MAINHAND),
				n.apply(net.minecraft.world.entity.EquipmentSlot.HEAD), n.apply(net.minecraft.world.entity.EquipmentSlot.CHEST),
				n.apply(net.minecraft.world.entity.EquipmentSlot.LEGS), n.apply(net.minecraft.world.entity.EquipmentSlot.FEET),
				PETS.known() ? PETS.active() : "");
	}
}
