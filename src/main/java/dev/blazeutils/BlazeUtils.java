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
	/** G17: anderer Slayer als Blaze, nur für den Drop-Filter. */
	public static final dev.blazeutils.core.state.OtherSlayer OTHER_SLAYER = new dev.blazeutils.core.state.OtherSlayer();
	public static final ChatFilter CHAT_FILTER = new ChatFilter(e -> dropValue(e.name(), e.number()), name -> BlazeUtils.PRICES.market(name));
	/** Letztes Ergebnis des Entity-Scanners (Attunement, Dämonen …) für die HUDs. */
	public static final ScanState SCAN = new ScanState();
	/** C4/H1: Spawn-Fortschritt und ETA. */
	public static final SpawnEta SPAWN_ETA = new SpawnEta();
	public static long spawnXpMax = -1;
	/** R8: Messwerte. */
	public static final dev.blazeutils.core.perf.PerfMeter PERF = new dev.blazeutils.core.perf.PerfMeter();
	/** E2: Smoldering durch Re-heated Gummy Polar Bear (1 h pro Gummy). */
	public static final Countdown GUMMY = new Countdown();
	public static final long GUMMY_MS = 60 * 60_000L;
	/** B14/B15: Live-DPS, Kill-Prognose (nur eigener Boss). */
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
	/** B9: Twilight-Arrow-Poison am Boss. */
	/** D4/D12: RNG-Meter. */
	public static final dev.blazeutils.core.loot.RngMeter RNG = new dev.blazeutils.core.loot.RngMeter();
	/** E8: aktives Pet aus dem Chat. */
	public static final dev.blazeutils.core.prep.PetCheck PETS = new dev.blazeutils.core.prep.PetCheck();
	/** B42: Restzeit der Flare, E18: aktives Loadout. */
	public static final dev.blazeutils.core.prep.FlareTimer FLARE = new dev.blazeutils.core.prep.FlareTimer();
	public static final dev.blazeutils.core.prep.Loadout LOADOUT = new dev.blazeutils.core.prep.Loadout();
	/** B38: Zeitlimit-Warnung. */
	public static final dev.blazeutils.core.stats.TimeLimitGuard TIME_GUARD = new dev.blazeutils.core.stats.TimeLimitGuard();
	public static final dev.blazeutils.core.state.PoisonTimer POISON = new dev.blazeutils.core.state.PoisonTimer();
	/** B18/B21/B25/B32/I11: kleine Kampf-Helfer. */
	public static final dev.blazeutils.core.state.CombatCues.HitFeedback HIT_FEEDBACK = new dev.blazeutils.core.state.CombatCues.HitFeedback();
	public static final dev.blazeutils.core.state.CombatCues.DemonProgress DEMON_PROGRESS = new dev.blazeutils.core.state.CombatCues.DemonProgress();
	public static final dev.blazeutils.core.state.CombatCues.BossVisibility BOSS_VIS = new dev.blazeutils.core.state.CombatCues.BossVisibility();
	private static final dev.blazeutils.core.state.CombatCues.CountdownTick TICK_TIMER = new dev.blazeutils.core.state.CombatCues.CountdownTick();
	/** E13: letzte Purse. */
	public static long lastPurse = -1;
	/** A1: Verlauf der Purse für den Dump. */
	public static final dev.blazeutils.core.state.PurseLog PURSE = new dev.blazeutils.core.state.PurseLog();
	/** C39: wann eine angehaltene Session von selbst weiterläuft. */
	private static final dev.blazeutils.core.state.AutoResume AUTO_RESUME = new dev.blazeutils.core.state.AutoResume();
	/** E4: Quest aktiv, falsches Gebiet. */
	public static final dev.blazeutils.core.state.Debounce WRONG_AREA = new dev.blazeutils.core.state.Debounce(10_000);
	/** Gebiet aus der Sidebar („Smoldering Tomb“), leer = unbekannt oder nicht auf SkyBlock. */
	public static String area = "";
	private static long lastSmolderingWarn = -1;
	private static final long SMOLDERING_WARN_EVERY_MS = 10 * 60_000L;

	/** Neues Gebiet merken; Wechsel stehen im Signal-Protokoll. */
	static void setArea(String now, long at) {
		if (now.equals(area)) return;
		area = now;
		if (!now.isEmpty()) SIGNALS.add(at, "Area", now);
	}

	/** E15: Gummy sicher abgelaufen und die letzte Warnung ist lange genug her. */
	static boolean smolderingWarningDue(long now) {
		if (!GUMMY.knownExpired(now) || (lastSmolderingWarn >= 0 && now - lastSmolderingWarn < SMOLDERING_WARN_EVERY_MS)) return false;
		lastSmolderingWarn = now;
		return true;
	}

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
				Messages.info("Price alert: " + a.title() + dev.blazeutils.core.text.Fmt.shortNumber(a.price, config.germanNumbers)
						+ " – now " + dev.blazeutils.core.text.Fmt.shortNumber(PRICES.price(a.item).orElse(0), config.germanNumbers));
				dev.blazeutils.mc.Sounds.play("info");
				changed = true;
			}
		}
		if (changed) records.save();
	}

	private static dev.blazeutils.core.model.Attunement lastToneAtt;

	/** R1: letzte erkannte Signale für den Signal-Monitor. */
	public static final dev.blazeutils.core.perf.SignalLog SIGNALS = new dev.blazeutils.core.perf.SignalLog(150); // Monitor zeigt die neuesten 15, Dump alle
	/** H5: aktueller Miniboss in der Spawnphase. */
	public static final dev.blazeutils.core.state.MinibossTracker MINIBOSS = new dev.blazeutils.core.state.MinibossTracker();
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
	/** H4: „Miniboss möglich“. */
	public static final dev.blazeutils.core.state.SpawnSplits SPAWN_SPLITS = new dev.blazeutils.core.state.SpawnSplits();
	/** E3/E17: Erinnerungen nach dem Kill. */
	public static final dev.blazeutils.core.state.Reminders REMINDERS = new dev.blazeutils.core.state.Reminders();
	/** Einmal-Hinweise pro Run (Fire Pits, Boss gleich da …). */
	private static final Set<String> SHOWN = new HashSet<>();
	private static Run shownFor;
	/** G5: Zusammenfassung erst kurz nach dem Kill, damit die Drops schon drin sind. */
	private static final long SUMMARY_DELAY_MS = 2_500;
	/** Wartende Auswertungen – Warteschlange, damit ein zweites Run-Ende innerhalb von 2,5 s das erste nicht überschreibt. */
	private record Pending(Run run, dev.blazeutils.core.splits.Ghost ghost, int timerLeft, long at) { }
	private static final java.util.ArrayDeque<Pending> PENDING = new java.util.ArrayDeque<>();
	/** C13: Verlauf des laufenden Kampfes und des zuletzt beendeten (für die PB). */
	public static dev.blazeutils.core.splits.Ghost currentGhost = new dev.blazeutils.core.splits.Ghost();
	private static dev.blazeutils.core.splits.Ghost pendingGhost;
	private static long lastGhostSample;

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
		if (records.petName != null) PETS.restore(new dev.blazeutils.core.prep.PetCheck.Pet(records.petName, records.petLevel, records.petRarity == null ? "" : records.petRarity));
		LOADOUT.restore(records.loadout);
		// E2: Gummy läuft nach einem Neustart weiter (Trank-Effekte pausieren, solange man nicht spielt)
		GUMMY.restore(now(), records.gummyLeftMs);
		if (records.signalWatch == null) records.signalWatch = new dev.blazeutils.core.perf.SignalWatch();
		otherMods = dev.blazeutils.core.rules.ModCompat.installed(net.fabricmc.loader.api.FabricLoader.getInstance()::isModLoaded);
		if (config.feature("D2") || config.chat.needsPrices()) PRICES.start();
		if (records.sessions == null) records.sessions = new java.util.ArrayList<>();
		SESSION.setAutoSplit(SESSION_SPLIT_MS, old -> {
			archiveSession(old, true);
			if (records != null && records.ownChecklist != null) records.ownChecklist.onSessionStart(); // E14
		});
		// C38: aktive Zeit und Leerlauf auch im Tageszähler, der einen Reset der Session überlebt
		SESSION.setTimeListener(ms -> {
			if (!dev.blazeutils.mc.Simulation.active()) today().activeMillis += ms;
		}, ms -> {
			if (!dev.blazeutils.mc.Simulation.active()) for (var a : counters()) a.recordIdle(ms);
		});
		Slayers.init();
		TRACKER.addListener(new SlayerTracker.Listener() {
			// C40: Die Session zählt eine Quest erst, wenn feststeht, dass es Blaze ist – sonst liefe ihre Uhr bei jedem Wolf mit
			@Override
			public void onQuestConfirmed(Run run) {
				Slayers.activate(dev.blazeutils.core.model.Slayer.BLAZE);
				SESSION.onQuestStarted(run);
			}

			@Override
			public void onRunFinished(Run run) {
				SESSION.onRunFinished(run);
			}
		});
		TRACKER.addListener(new SlayerTracker.Listener() {
			@Override
			public void onQuestStarted(Run run) {
				SIGNALS.add(now(), "Run", "started" + (run.partial ? " (partial)" : ""));
				// E13: Reicht das Geld für die nächsten Quests? (einmal pro Session bei < 3)
				if (config.feature("E13") && run.tier() != null) {
					long left = dev.blazeutils.core.prep.CoinsCheck.questsLeft(lastPurse, questCost(run.tier()));
					if (left >= 0 && left < 3 && once("coins")) flash("Purse only covers " + left + " T" + run.tier().number + " more quests", 4_000);
				}
				SPAWN_ETA.reset();
				// E8: Wunsch-Pet nicht aktiv?
				if (config.feature("E8")) PETS.warning(config.wishPet).ifPresent(w -> flash(w, 4_000));
				// E10: eigener Merkzettel (nach der Pet-Meldung, damit beide lesbar sind)
				if (config.feature("E10") && !config.questNote.isBlank()) later(4_200, () -> flash(config.questNote.strip(), 4_000));
				spawnXpMax = -1;
				DPS.reset();
				FORECAST.reset();
				killEtaMs = -1;
				TIME_GUARD.reset();
				currentGhost = new dev.blazeutils.core.splits.Ghost();
				SEEN_SIGNALS.clear();
				REMINDERS.onQuestStarted();
				SPAWN_SPLITS.reset();
				minibossDone(MINIBOSS.poll(now(), true));
				MINIBOSS.reset();
				POISON.reset();
			}

			@Override
			public void onBossSpawned(Run run) {
				minibossDone(MINIBOSS.poll(now(), true));
				MINIBOSS.reset();
				if (!run.simulated && AUTO_RESUME.onBossSpawned(now())) resumeSession(); // C39
				// I8: Fenster blinkt in der Taskleiste, wenn du gerade woanders bist
				if (config.feature("I8")) dev.blazeutils.mc.WindowAttention.requestIfUnfocused();
			}


			@Override
			public void onDemonPhase(Run run, int index, boolean started) {
				DEMON_PROGRESS.reset();
				if (!config.feature("B31")) return;
				if (started) alert("DEMONS", 0xFFC084FC, 1_200);
				else if (run.tier() != null) alert("PHASE " + (index + 2), 0xFFF4F4F5, 1_000);
			}

			@Override
			public void onRunUpdated(Run run) {
				// Drop-Zeile kam erst nach der Profit-Auswertung → Kill mit allen Drops neu bewerten
				if (run != lastProfitRun || lastProfitKill == null) return;
				var before = lastProfitKill;
				var after = profitKill(run);
				lastProfitKill = after;
				if (lastProfitIndex >= 0 && lastProfitIndex < SESSION_PROFIT.size()) SESSION_PROFIT.set(lastProfitIndex, after);
				// Heute und gesamt: späte Drops mit dem Preis von jetzt (Drop-Zeitpunkt) dazuzählen, danach nie neu bewerten
				double d = PRICES.known() == 0 ? 0 : profitOf(after) - profitOf(before);
				var late = run.drops().subList(Math.min(before.drops().size(), run.drops().size()), run.drops().size());
				var counters = counters();
				for (var a : counters) {
					if (!Double.isNaN(d)) a.profit += d;
					a.drops += late.size();
					recordDrops(a, late);
				}
				if (!Double.isNaN(d) && !run.partial && run.tier() != null) records.allTime.tier(run.tier().name()).profit += d; // C41
				for (Run.Drop drop : late) noteDrop(drop, counters);
				repriceSession();
			}

			@Override
			public void onRunFinished(Run run) {
				if (run.outcome() == Run.Outcome.KILLED) REMINDERS.onKill(now());
				SIGNALS.add(now(), "Run", run.outcome() + (run.endReason().isEmpty() ? "" : " (" + run.endReason() + ")"));
				checkSignals(run);
				// C25: Zeitlimit erkennen – Timer-Tag stand zuletzt auf ≤ 3 s
				POISON.reset();
				PENDING.add(new Pending(run, currentGhost, SCAN.timerSeconds, now() + SUMMARY_DELAY_MS));
			}

			@Override
			public void onSegmentCompleted(Run run, int segment) {
				if (run.tier() != null && segment < run.tier().segmentNames().size()) {
					SIGNALS.add(now(), "Split", run.tier().segmentNames().get(segment) + " done");
				}
				if (!run.eligibleForRecords()) return;
				var rec = records.forTier(run.tier());
				if (rec.isGold(run.segmentEnds(), segment)) {
					flash("Best segment  " + run.tier().segmentNames().get(segment), 4_000);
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
		if (run.tier().number >= 2) expected.add("Demons");
		for (String s : records.signalWatch.afterRun(expected, SEEN_SIGNALS)) {
			Messages.info("\"" + s + "\" was not detected for " + dev.blazeutils.core.perf.SignalWatch.THRESHOLD
					+ " bosses – Hypixel probably changed something. Please run /blazeutils dump during a fight and send it.");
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
				Messages.info(!config.hudEnabled ? "BlazeUtils HUD is turned off – key I › Settings › HUD (or the \"Toggle HUD\" key)."
						: "Blaze quest detected, but all displays are off. Key I › Settings › HUD › HUD elements, or /blazeutils setup.");
			}
		}
		// B9: Poison-Timer (auch in der Simulation)
		POISON.observe(TRACKER.current() != null && TRACKER.state() == SlayerTracker.State.BOSS && SCAN.poison, now());
		if (config.feature("B9") && config.poisonWarn && POISON.warnDue(now(), 3)) {
			flash("ᛤ Poison running out – reapply", 2_000);
			dev.blazeutils.mc.Sounds.play("info");
		}
		AUTO_RESUME.track(SESSION.stopped(), now()); // C39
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
			Messages.info("Self-test: " + selfTestFailures.size() + " patterns don't match their example line ("
					+ String.join(", ", selfTestFailures) + "). Detection may be incomplete.");
		}
		evaluateRuns(now());
		Slayers.tick();
		Run run = TRACKER.current();
		if (run != null && run.spawnAt() >= 0 && run.lastHp() > 0 && run.maxHp() > 0 && now() - lastGhostSample >= 1_000) {
			lastGhostSample = now();
			currentGhost.add(now() - run.spawnAt(), (double) run.lastHp() / run.maxHp());
		}
		if (run != shownFor) {
			SHOWN.clear();
			shownFor = run;
		}
		if (run != null && TRACKER.state() == dev.blazeutils.core.state.SlayerTracker.State.SPAWNING && config.feature("H13")
				&& SPAWN_ETA.progress() >= 0.9 && SHOWN.add("spawn-soon")) {
			flash("Boss spawning soon", 3_000);
			dev.blazeutils.mc.Sounds.play("info");
		}
		long g = GUMMY.remaining(now());
		records.gummyLeftMs = GUMMY.save(now()); // nur merken, geschrieben wird mit dem nächsten Speichern
		if (g == 0) {
			GUMMY.expire();
			flash("Smoldering expired – eat a new Gummy", 6_000);
		}
	}

	/** L5: Serien nach jedem Run. */
	private static void updateStreaks(Run run) {
		if (run.outcome() == Run.Outcome.KILLED) records.noFailStreak++;
		else if (run.outcome() == Run.Outcome.FAILED) records.noFailStreak = 0;
		for (Run.Drop d : run.drops()) {
			if (dev.blazeutils.core.loot.DropTable.find(d.item()).map(x -> x.chancePercentT4() <= 0.25 && x.chancePercentT4() > 0).orElse(false)) {
				records.rareDropEver = true;
			}
		}
		if (run.outcome() == Run.Outcome.KILLED && run.tier() != null && records.xpToNext > 0) {
			records.xpToNext = dev.blazeutils.core.goals.SlayerLevel.afterKill(records.xpToNext, run.tier().slayerXp, slayerXpMultiplier());
		}
		if (run.outcome() == Run.Outcome.KILLED
				&& dev.blazeutils.core.goals.SessionGoal.justReached(SESSION.kills() - 1, SESSION.kills(), config.sessionGoal)) {
			alert("GOAL REACHED", 0xFF4ADE80, 2_500);
			dev.blazeutils.mc.Sounds.play("rare");
		}
		if (SESSION.kills() >= 5) records.bestKillsPerHour = Math.max(records.bestKillsPerHour, SESSION.killsPerHour());
	}

	/** Zuletzt ausgewerteter Run – späte Drops bewerten ihn neu. Index = Platz in {@link #SESSION_PROFIT}, -1 = zählt nicht zur Session. */
	private static Run lastProfitRun;
	private static dev.blazeutils.core.loot.SessionProfit.Kill lastProfitKill;
	private static int lastProfitIndex = -1;

	private static double profitOf(dev.blazeutils.core.loot.SessionProfit.Kill k) {
		return dev.blazeutils.core.loot.SessionProfit.profit(k, PRICES::price, config.sellTaxPercent, config.includeDerelict);
	}

	/**
	 * Profit für die Anzeige: ausgewertete Kills + Wert der Drops, die schon gefallen, aber noch nicht ausgewertet sind.
	 * Nutzerwunsch: Inferno Fragment sofort sehen, nicht erst nach dem Boss.
	 * Questkosten und Derelict-Schätzung kommen weiter erst mit dem Kill dazu.
	 */
	public static double displayedProfit() {
		return config == null || !config.feature("D2") || SESSION.stopped() ? sessionProfit : sessionProfit + liveProfit();
	}

	/** Wert der schon gefallenen, noch nicht ausgewerteten Drops. */
	private static double liveProfit() {
		double p = 0;
		for (Run r : liveRuns()) p += liveDropValue(r);
		return p;
	}

	/** Laufender Run und Runs in der 2,5-s-Warteschlange – ihre Drops stehen noch in keinem Zähler. */
	private static java.util.List<Run> liveRuns() {
		java.util.List<Run> live = new java.util.ArrayList<>();
		Run cur = TRACKER.current();
		if (cur != null && !cur.simulated) live.add(cur);
		for (Pending pd : PENDING) if (!pd.run().simulated && ended(pd.run())) live.add(pd.run());
		return live;
	}

	/** Echtes Ergebnis (Kill oder Fail), nicht abgebrochen. */
	private static boolean ended(Run run) {
		return run.outcome() == Run.Outcome.KILLED || run.outcome() == Run.Outcome.FAILED;
	}

	/** C38: Top-Items für das, was das Session-Panel gerade zeigt. */
	public static java.util.List<dev.blazeutils.core.loot.TopDrops.Entry> topDrops(dev.blazeutils.core.stats.PanelStats.View view, int n) {
		if (Slayers.other()) return Slayers.topDrops(view, n);
		return switch (view) {
			case SESSION -> sessionTopDrops(n);
			case TODAY -> counterTopDrops(today(), n);
			case TOTAL -> totalTopDrops(n);
		};
	}

	/** 0.3.29: Top-Items der Session (ausgewertete Kills + laufende Drops), Preise von jetzt. */
	public static java.util.List<dev.blazeutils.core.loot.TopDrops.Entry> sessionTopDrops(int n) {
		java.util.Map<String, Long> amounts = new java.util.LinkedHashMap<>();
		for (var k : SESSION_PROFIT.kills()) for (var it : k.drops()) amounts.merge(it.name(), Math.max(1, it.amount()), Long::sum);
		if (config.feature("D2") && !SESSION.stopped()) {
			for (Run r : liveRuns()) for (Run.Drop d : r.drops()) amounts.merge(d.item(), Math.max(1, d.amount()), Long::sum);
		}
		return dev.blazeutils.core.loot.TopDrops.top(amounts, null, PRICES::price, config.sellTaxPercent, n);
	}

	/** 0.3.29: Top-Items seit Installation (+ SkyHanni-Import), Werte zum Drop-Zeitpunkt. */
	public static java.util.List<dev.blazeutils.core.loot.TopDrops.Entry> totalTopDrops(int n) {
		return counterTopDrops(records.allTime == null ? new dev.blazeutils.core.stats.AllTime() : records.allTime, n);
	}

	private static java.util.List<dev.blazeutils.core.loot.TopDrops.Entry> counterTopDrops(dev.blazeutils.core.stats.AllTime at, int n) {
		double factor = 1 - Math.max(0, config.sellTaxPercent) / 100.0;
		java.util.Map<String, Long> amounts = new java.util.LinkedHashMap<>();
		java.util.Map<String, Double> values = new java.util.LinkedHashMap<>();
		if (at.dropAmounts != null) amounts.putAll(at.dropAmounts);
		// alte Drops (vor 0.3.29) haben keinen gespeicherten Wert → TopDrops schätzt mit dem Preis von jetzt
		if (at.dropValues != null) values.putAll(at.dropValues);
		if (config.feature("D2")) {
			// Drops vom laufenden Boss stehen schon im Profit, also auch in der Liste
			for (Run r : liveRuns()) for (Run.Drop d : r.drops()) {
				long amount = Math.max(1, d.amount());
				amounts.merge(d.item(), amount, Long::sum);
				values.computeIfPresent(d.item(), (k, v) -> v + PRICES.price(k).orElse(0) * amount * factor);
			}
		}
		if (at.importedItems != null) {
			for (var e : at.importedItems.entrySet()) {
				String key = amounts.keySet().stream().filter(k -> k.equalsIgnoreCase(e.getKey())).findFirst().orElse(e.getKey());
				double own = values.containsKey(key) ? values.get(key)
						: PRICES.price(key).orElse(0) * amounts.getOrDefault(key, 0L) * factor;
				amounts.merge(key, e.getValue(), Long::sum);
				values.put(key, own + (at.importedItemValues == null ? 0 : at.importedItemValues.getOrDefault(e.getKey(), 0.0)));
			}
		}
		return dev.blazeutils.core.loot.TopDrops.top(amounts, values, PRICES::price, config.sellTaxPercent, n);
	}

	private static dev.blazeutils.core.stats.AllTime todayCache;
	private static long nextDayCheck;

	/** C38: Zähler des heutigen Tages (Ortszeit). */
	public static dev.blazeutils.core.stats.AllTime today() {
		long t = System.currentTimeMillis();
		if (todayCache == null || todayCache != records.today || t >= nextDayCheck || t < nextDayCheck - 1_000) {
			todayCache = records.today(java.time.LocalDate.now());
			nextDayCheck = t + 1_000;
		}
		return todayCache;
	}

	/** L11/C38: Zähler, in die jedes Ergebnis eingeht – seit Installation und heute. */
	private static java.util.List<dev.blazeutils.core.stats.AllTime> counters() {
		if (records.allTime == null) records.allTime = new dev.blazeutils.core.stats.AllTime();
		return java.util.List.of(records.allTime, today());
	}

	/** Stückzahlen und Wert zum Drop-Zeitpunkt festhalten. */
	private static void recordDrops(dev.blazeutils.core.stats.AllTime a, java.util.List<Run.Drop> drops) {
		double factor = 1 - Math.max(0, config.sellTaxPercent) / 100.0;
		for (Run.Drop d : drops) {
			a.recordDrop(d.item(), d.amount());
			var p = PRICES.price(d.item());
			if (p.isPresent()) a.recordDropValue(d.item(), p.getAsDouble() * Math.max(1, d.amount()) * factor);
		}
	}

	/** Magic Find und wertvollster Drop für Session, heute und gesamt; D11: Hinweis bei ungewöhnlich wenig Magic Find. */
	private static void noteDrop(Run.Drop d, java.util.List<dev.blazeutils.core.stats.AllTime> counters) {
		if (d.magicFind() > 0) {
			sessionMfSum += d.magicFind();
			sessionMfCount++;
			for (var a : counters) a.recordMagicFind(d.magicFind());
			double usual = dev.blazeutils.core.stats.SessionSummary.usualMagicFind(records.sessions, 10);
			if (config.feature("D11") && !mfWarned && dev.blazeutils.core.stats.SessionSummary.lowMagicFind(d.magicFind(), usual)) {
				mfWarned = true;
				Messages.info("Magic Find only " + Math.round(d.magicFind()) + " % (usually ~" + Math.round(usual) + " %) – forgot your pet or gear?");
			}
		}
		var price = PRICES.price(d.item());
		double v = price.isPresent() ? price.getAsDouble() * d.amount() : 0;
		String label = (d.amount() > 1 ? d.amount() + "x " : "") + d.item();
		for (var a : counters) a.offerBestDrop(label, v, System.currentTimeMillis());
		if (sessionBestDrop.isEmpty() || v > sessionBestDropValue) {
			sessionBestDrop = label;
			sessionBestDropValue = v;
		}
	}

	/** C39: angehaltene Session weiterlaufen lassen, weil du wieder Bosse machst. */
	private static void resumeSession() {
		if (!SESSION.stopped() || !config.sessionAutoResume) return;
		SESSION.resume(true, now());
		Messages.info("Session continues.");
	}

	/** C39: Quest-Fortschritt aus der Sidebar. */
	static void onQuestProgress(long xp, long now) {
		Run run = TRACKER.current();
		if ((run == null || !run.simulated) && AUTO_RESUME.onProgress(run, xp, now)) resumeSession();
	}

	/** C37/C38: alle Zahlen für das Session-Panel in der gewählten Ansicht. */
	public static dev.blazeutils.core.stats.PanelStats panelStats(dev.blazeutils.core.stats.PanelStats.View view) {
		if (Slayers.other()) return Slayers.stats(view);
		long now = now();
		boolean session = view == dev.blazeutils.core.stats.PanelStats.View.SESSION;
		boolean total = view == dev.blazeutils.core.stats.PanelStats.View.TOTAL;
		boolean profitOn = config.feature("D2") && PRICES.known() > 0;
		double xpFactor = slayerXpMultiplier();
		dev.blazeutils.core.stats.PanelStats s;
		if (session) {
			s = dev.blazeutils.core.stats.PanelStats.of(SESSION, now);
			s.profit = profitOn ? displayedProfit() : Double.NaN;
			s.profitPerHour = dev.blazeutils.core.loot.SessionProfit.perHour(s.profit, SESSION.activeMs());
			for (var k : SESSION_PROFIT.kills()) s.questCosts += Math.max(0, k.questCost());
			s.newPbs = sessionPbs;
			s.bestDrop = sessionBestDrop;
			s.bestDropValue = sessionBestDropValue;
			s.magicFind = sessionMfCount == 0 ? Double.NaN : sessionMfSum / sessionMfCount;
			s.slayerXp = Math.round(s.slayerXp * xpFactor);
			s.goal = config.sessionGoal;
			s.goalKills = SESSION.kills();
			s.goalEtaMs = dev.blazeutils.core.goals.SessionGoal.etaMs(s.goalKills, s.goal, s.killsPerHour);
		} else {
			var a = total ? records.allTime == null ? new dev.blazeutils.core.stats.AllTime() : records.allTime : today();
			s = dev.blazeutils.core.stats.PanelStats.of(a, viewTimeMs(view));
			if (total) {
				s.kills = (int) Math.max(0, s.kills + a.importedKills);
				s.profit += a.importedProfit;
			}
			// Runs, die gerade erst zu Ende sind und noch auf ihre Drops warten
			for (Pending pd : PENDING) {
				Run r = pd.run();
				if (r.simulated || !ended(r)) continue;
				if (r.outcome() == Run.Outcome.KILLED) s.kills++;
				else s.fails++;
				s.add(r, false);
			}
			s.profit = profitOn ? s.profit + liveProfit() : Double.NaN;
			s.profitPerHour = dev.blazeutils.core.loot.SessionProfit.perHour(s.profit, s.timeMs);
			s.killsPerHour = s.timeMs < 60_000 ? 0 : s.kills * 3_600_000.0 / s.timeMs;
		}
		Run cur = TRACKER.current(), last = TRACKER.lastFinished();
		if (cur != null && !cur.simulated && cur.blazeConfirmed() && !(session && SESSION.stopped())) s.addCounts(cur, session);
		var tier = cur != null && cur.tier() != null ? cur.tier() : last != null && last.tier() != null ? last.tier() : dev.blazeutils.core.model.Tier.IV;
		s.tier = tier.number;
		s.pbMs = records.forTier(tier).pbTotal();
		s.lastRunMs = lastRunMs(last);
		s.streak = records.noFailStreak;
		s.gummyMs = config.feature("E2") ? GUMMY.remaining(now) : -1;
		s.level = records.slayerLevel;
		s.bossesToLevel = dev.blazeutils.core.goals.SlayerLevel.bossesToNext(records.xpToNext, tier.slayerXp, xpFactor);
		s.rngItem = RNG.item();
		s.rngProgress = RNG.progress(0);
		s.rngBossesLeft = rngBossesLeft();
		s.rngValuePerHour = RNG.item().isEmpty() ? -1 : RNG.valuePerHour(PRICES.price(RNG.item()).orElse(Double.NaN), s.killsPerHour, 0);
		return s;
	}

	/** Uhr des Session-Panels: Session und heute zählen aktive Zeit, gesamt die Summe aller Quests. */
	public static long viewTimeMs(dev.blazeutils.core.stats.PanelStats.View view) {
		if (Slayers.other()) return Slayers.timeMs(view);
		long now = now();
		return switch (view) {
			case SESSION -> SESSION.activeMs(now);
			case TODAY -> today().activeMillis + SESSION.activeMs(now) - SESSION.activeMs();
			case TOTAL -> records.allTime == null ? 0 : Math.max(0, records.allTime.questMillis + records.allTime.importedMillis);
		};
	}

	/** Gesamtzeit des letzten getöteten Bosses, nach einem Neustart aus der Historie. */
	private static long lastRunMs(Run last) {
		if (last != null && last.outcome() == Run.Outcome.KILLED) return last.totalMs();
		for (int i = records.history.size() - 1; i >= 0; i--) {
			var e = records.history.get(i);
			if ("KILLED".equals(e.outcome) && e.segmentEnds != null && e.segmentEnds.length > 0) return e.segmentEnds[e.segmentEnds.length - 1];
		}
		return -1;
	}

	private static double liveDropValue(Run run) {
		if (run.drops().isEmpty()) return 0;
		double factor = 1 - Math.max(0, config.sellTaxPercent) / 100.0, v = 0;
		for (Run.Drop d : run.drops()) {
			var pr = PRICES.price(d.item());
			if (pr.isPresent()) v += pr.getAsDouble() * Math.max(1, d.amount()) * factor;
		}
		return v;
	}

	/** Ab diesem Wert bekommt ein Drop eine eigene Chatzeile mit Preis (G15: oder erst ab dem Mindestwert für Drops). */
	static final double DROP_VALUE_MIN = 100_000;

	/** Wert eines Drops nach Verkaufsgebühr, leer = kein Preis bekannt. */
	public static java.util.OptionalDouble dropValue(String item, long amount) {
		var price = PRICES.price(item);
		return price.isEmpty() ? price : java.util.OptionalDouble.of(price.getAsDouble() * Math.max(1, amount) * (1 - Math.max(0, config.sellTaxPercent) / 100.0));
	}

	/** Zuletzt gesehenes Magic Find – für Kills ohne Drop-Zeile (Dump 16.12.: Boss ohne Drops → Derelict ohne MF, +3.5k). */
	private static double lastMagicFind = -1;

	/** Ø Magic Find der Drop-Zeilen dieses Runs, sonst das zuletzt gesehene. */
	public static double runMagicFind(Run run) {
		double mf = run.drops().stream().mapToDouble(Run.Drop::magicFind).filter(x -> x > 0).average().orElse(-1);
		if (mf > 0) lastMagicFind = mf;
		return mf > 0 ? mf : lastMagicFind;
	}

	private static dev.blazeutils.core.loot.SessionProfit.Kill profitKill(Run run) {
		var items = run.drops().stream().map(d -> new dev.blazeutils.core.loot.ProfitCalc.Item(d.item(), d.amount())).toList();
		double mf = runMagicFind(run);
		boolean rare = run.drops().stream().anyMatch(d -> dev.blazeutils.core.loot.DropTable.find(d.item())
				.map(x -> x.chancePercentT4() > 0 && x.chancePercentT4() <= 1.0).orElse(false));
		boolean failed = run.outcome() == Run.Outcome.FAILED;
		return new dev.blazeutils.core.loot.SessionProfit.Kill(run.tier(), items, questCost(run), mf, rare && !failed, failed);
	}

	/** Beendete Runs auswerten, deren Wartezeit (späte Drop-Zeilen) bis {@code until} vorbei ist. */
	private static void evaluateRuns(long until) {
		while (!PENDING.isEmpty() && until >= PENDING.peek().at()) {
			Pending p = PENDING.poll();
			Run run = p.run();
			SIGNALS.add(now(), "Run", "evaluated " + run.outcome() + " T" + (run.tier() == null ? "? (no tier → no summary)" : run.tier().number)
					+ " drops=" + run.drops().size());
			pendingGhost = p.ghost();
			pendingTimerLeft = p.timerLeft();
			// R3: Simulierte Runs zählen nirgends (keine PB, Historie, Erfolge, Profit)
			if (run.simulated) {
				Messages.info("Simulation finished (" + dev.blazeutils.core.text.Fmt.time(run.totalMs()) + ") – doesn't count for PBs or stats.");
			} else {
				finishRun(run);
			}
		}
	}

	/** Run auswerten und speichern (verzögert nach dem Kill, damit Drops/Level-Zeile mit drin sind). */
	private static void finishRun(Run run) {
		// Vor records.add holen: ein neuer Tag füllt sich aus der Historie, sonst zählte dieser Run doppelt
		var counters = counters();
		double profit = Double.NaN;
		// Kill immer merken; ohne Preise wird er neu bewertet, sobald Preise da sind (repriceSession)
		// 0.3.24: gescheiterte Quests zählen auch – Questkosten + Drops vor dem Tod, ohne Derelict (kein Boss-Kill)
		if (config.feature("D2") && ended(run)) {
			var kill = profitKill(run);
			profit = profitOf(kill);
			lastProfitRun = run;
			lastProfitKill = kill;
			lastProfitIndex = -1;
			// Angehaltene Session: nur heute und gesamt zählen weiter, dort passen Kills und Profit sonst nicht zusammen
			if (!SESSION.stopped()) {
				SESSION_PROFIT.add(kill);
				lastProfitIndex = SESSION_PROFIT.size() - 1;
				sessionProfit += profit;
				// K13: Profit-Verlauf, seltene Drops markieren
				PROFIT_CURVE.add(sessionProfit);
				if (kill.rare()) PROFIT_RARE.add(PROFIT_CURVE.size() - 1);
			}
		}
		// C5: Ø falsche Treffer der bisherigen Kills (vor dem Einrechnen dieses Runs)
		double avgWrong = run.tier() == null ? Double.NaN : records.meanWrongHits(run.tier().name(), 20);
		boolean pb = records.add(run, config.ignoreLagRunsForPb);
		if (!Double.isNaN(profit) && !records.history.isEmpty()) records.history.get(records.history.size() - 1).profit = profit;
		if (run.outcome() == Run.Outcome.FAILED && run.deaths() == 0 && pendingTimerLeft >= 0 && pendingTimerLeft <= 3 && !records.history.isEmpty()) {
			records.history.get(records.history.size() - 1).reason = "Time limit";
		}
		// L11/C38: Zähler seit Installation und heute (nur echte Ergebnisse)
		if (ended(run)) {
			int xp = run.tier() == null ? 0 : (int) Math.round(run.tier().slayerXp * slayerXpMultiplier());
			for (var a : counters) {
				a.record(run.tier() == null ? "?" : run.tier().name(), run.outcome() == Run.Outcome.KILLED,
						run.totalMs(), run.spawnAt() < 0 ? 0 : run.endAt() - run.spawnAt(), profit, xp, run.drops().size(), run.deaths(),
						0, 0, run.wrongHits(), System.currentTimeMillis());
				a.recordTimes(run.partial ? -1 : run.spawnMs(), run.killMs(), run.reducedHits());
				a.questCosts += Math.max(0, questCost(run));
				if (run.cocooned()) a.cocoons++;
				if (pb) a.newPbs++;
				recordDrops(a, run.drops()); // Wert zum Drop-Zeitpunkt, danach fest
			}
			// C41: je Stufe nur, wenn die Quest von Anfang an zu sehen war
			if (!run.partial && run.tier() != null) {
				records.allTime.tier(run.tier().name()).record(run.outcome() == Run.Outcome.KILLED, run.totalMs(), profit, xp);
			}
		}
		checkGoals();
		updateStreaks(run);
		records.save();
		if (config.killSummary) Messages.runSummary(run, pb, profit, avgWrong);
		// D4: RNG-Fortschritt unter der Zusammenfassung
		if (config.feature("D4") && run.outcome() == Run.Outcome.KILLED && !RNG.item().isEmpty() && RNG.progress(0) >= 0) {
			int left = rngBossesLeft();
			Messages.info("RNG: " + RNG.item().replace("Enchanted Book (", "").replace(")", "") + " " + Math.round(RNG.progress(0) * 100) + " %"
					+ (left >= 0 ? " · ~" + left + " bosses" : ""));
		}
		// C17: getrennte Bestzeiten (Gesamt hat Vorrang in der Anzeige)
		if (!pb && run.countsForRecords() && !(config.ignoreLagRunsForPb && run.lag())) {
			var rec = records.forTier(run.tier());
			if (rec.lastNewKillPb) flash("New kill PB T" + run.tier().number + ": " + dev.blazeutils.core.text.Fmt.time(rec.pbKill), 5_000);
			else if (rec.lastNewSpawnPb) flash("New spawn PB T" + run.tier().number + ": " + dev.blazeutils.core.text.Fmt.time(rec.pbSpawn), 4_000);
		}
		if (pb) sessionPbs++;
		for (Run.Drop d : run.drops()) noteDrop(d, counters);
		if (pb && config.feature("C15")) alert("NEW PB!", 0xFFFACC15, 2_500); // C15: PB-Feier (gold, mit Ton)
		// C14: Zielzeit erreicht → Hinweis + Vorschlag fürs nächste Ziel
		if (config.feature("C14") && run.tier() != null && run.outcome() == Run.Outcome.KILLED) {
			Long target = config.targetTimes.get(run.tier().name());
			if (target != null && dev.blazeutils.core.goals.TargetTime.reached(run.totalMs(), target)) {
				alert("TARGET TIME BEATEN", 0xFF4ADE80, 2_500);
				long next = dev.blazeutils.core.goals.TargetTime.suggest(run.totalMs());
				Messages.info("Target time T" + run.tier().number + " beaten! Suggested next target: " + dev.blazeutils.core.text.Fmt.time(next) + " (Menu → Splits & Session)");
			}
		}
		if (pb) {
			flash("New PB T" + run.tier().number + "!", 5_000);
			if (pendingGhost != null && pendingGhost.length() > 2) {
				records.ghosts.put(run.tier().name(), pendingGhost.compact());
				records.save();
			}
		}
	}

	/** E8/E18/E19/B42: Pet, Loadout und Flare. Kommt auch direkt nach einem Serverwechsel, bevor die Sidebar SkyBlock zeigt. */
	public static void onGearLine(String text, java.util.function.Supplier<String> colored, long now) {
		if (dev.blazeutils.core.prep.PetCheck.isPetLine(text)) {
			PETS.onChat(colored.get(), now);
			var pet = PETS.pet();
			records.petName = pet.name();
			records.petLevel = pet.level();
			records.petRarity = pet.rarity();
		} else if (LOADOUT.onChat(text, now)) {
			records.loadout = LOADOUT.active();
		} else {
			FLARE.onChat(text, now);
		}
	}

	/** Zusätzliche Auswertung einzelner Chat-Ereignisse außerhalb des Trackers. */
	public static void onChatEvent(ChatParser.ChatEvent e, long now) {
		// D2: Wert eines wertvollen Drops sofort zeigen – damit klar ist, warum der Profit springt
		if (e.type() == ChatParser.Type.DROP && config.feature("D2") && config.dropValueLine && !config.hideProfit
				&& !SESSION.stopped() && (TRACKER.current() != null || TRACKER.blazeContext(now))) {
			double v = dropValue(e.name(), e.number()).orElse(0);
			if (v >= Math.max(DROP_VALUE_MIN, config.chat.dropMinCoins)) Messages.info((e.number() > 1 ? e.number() + "x " : "") + e.name() + " +"
					+ dev.blazeutils.core.text.Fmt.shortNumber(v, config.germanNumbers) + " (added to session profit)");
		}
		if (e.type() == ChatParser.Type.GUMMY_EATEN) {
			GUMMY.add(now, GUMMY_MS);
			records.gummyLeftMs = GUMMY.save(now);
			records.save();
		}
		// L1: Slayer-Level aus „Blaze Slayer LVL 7 - Next LVL in … XP!“
		if (e.type() == ChatParser.Type.SLAYER_LEVEL && e.name().startsWith("Blaze:")) {
			try {
				records.slayerLevel = Integer.parseInt(e.name().substring(6));
				records.xpToNext = e.number();
			} catch (NumberFormatException ignored) {
			}
		}
		// D4: RNG-Meter (Zeile kommt nach jedem Slayer-Kill – nur im Blaze-Kontext übernehmen)
		if (e.type() == ChatParser.Type.RNG_METER && TRACKER.blazeContext(now)) {
			RNG.onStored(e.number());
			records.rngStored = RNG.stored();
		}
		if (e.type() == ChatParser.Type.RNG_SET || (e.type() == ChatParser.Type.RNG_RESELECT && e.text().contains(" for Blaze Slayer"))) {
			RNG.onSelected(e.name());
			records.rngItem = RNG.item();
		}
		if (e.type() == ChatParser.Type.MADDOX_TALK && TRACKER.blazeContext(now)) REMINDERS.onMaddox(now);
		if (e.type() == ChatParser.Type.WRONG_ATTUNEMENT && TRACKER.current() != null) {
			HIT_FEEDBACK.onWrong(now); // B18
		}
		if (e.type() == ChatParser.Type.LEVEL_UP && "Blaze".equals(e.name())) records.slayerLevel = (int) e.number();
		// E5: Miniboss-Alarm (Zähler läuft im Tracker, Anzeige im Spawn-Element)
		if (e.type() == ChatParser.Type.MINIBOSS_SPAWNED && TRACKER.current() != null) {
			minibossDone(MINIBOSS.poll(now, true));
			MINIBOSS.onSpawned(e.name(), now);
			SPAWN_SPLITS.onMiniboss();
			if (!TRACKER.current().simulated) for (var a : counters()) a.recordMiniboss(e.name()); // H6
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
				flash("after " + (since + 1) + " bosses", 5_000);
				// D16: Screenshot kurz danach, damit die Feier mit drauf ist
				if (config.feature("D16")) {
					String item = drop.get().name();
					later(600, () -> dev.blazeutils.mc.DropScreenshot.take(item));
				}
			}
		}
	}

	/** Einmaliger Hinweis pro Run, z. B. Smoldering-Warnung beim Betreten des Gebiets. */
	public static boolean once(String key) {
		return SHOWN.add(key);
	}

	/** Farben neu anwenden (Palette, Kontrast, eigene HUD-Farben). */
	public static void applyTheme() {
		dev.blazeutils.hud.Theme.apply(config.palette, config.highContrast, config.hudColors);
	}


	/** K6: Preis der Quest dieses Runs – gesehene Abbuchung, sonst Tier-Preis (bei „SLASHED Pricing“ die Hälfte). */
	public static long questCost(Run run) {
		if (run.tier() == null) return run.questCost();
		boolean auto = config.feature("K6") && config.slashedAuto;
		return dev.blazeutils.core.loot.QuestPrice.of(run.tier(), run.questCost(), auto ? run.purseCharge() : 0, halfPrice());
	}

	public static long questCost(dev.blazeutils.core.model.Tier tier) {
		return halfPrice() ? tier.questCost / 2 : tier.questCost;
	}

	/** F3: Faktor auf Slayer-XP – laut Mayor-API oder von Hand. */
	public static double slayerXpMultiplier() {
		return config.slayerXpAuto && PRICES.mayor().known() ? PRICES.mayor().slayerXp() : Math.max(1.0, config.slayerXpMultiplier);
	}

	/** K6: Kosten Slayer-Quests gerade die Hälfte (Mayor-API oder von Hand)? */
	public static boolean halfPrice() {
		return config.feature("K6") && (config.slashedAuto ? PRICES.mayor().halfPrice() : config.slashedPricing);
	}

	/** K2: Wert des Blaze-Loots im Inventar (1×/s neu berechnet). */
	/** K15: Inventar-Stapel vom letzten Scan (1×/s). */
	public static volatile java.util.List<dev.blazeutils.core.loot.SellAdvice.Stack> INV_STACKS = java.util.List.of();
	public static volatile dev.blazeutils.core.loot.SellAdvice.Worth INV_WORTH = new dev.blazeutils.core.loot.SellAdvice.Worth(0, java.util.List.of(), 0);
	private static long lastWorthAt;

	public static void inventoryTick(net.minecraft.client.Minecraft mc) {
		if (config == null || mc.player == null) return;
		boolean worth = config.feature("K19"), daggers = config.feature("E7"), plan = config.feature("K15");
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
			Messages.info("Blaze loot in inventory: " + dev.blazeutils.core.text.Fmt.shortNumber(INV_WORTH.total(), config.germanNumbers)
					+ " – time to sell? Sell plan: Menu › Stats › Profit");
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
		ALERTS.add(System.currentTimeMillis(), "Warning", text);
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
			alert("GOAL REACHED", Theme_GOLD, 2_500);
			Messages.info("Goal reached: " + g.title());
		}
	}

	private static final int Theme_GOLD = 0xFFFBBF24;

	/** F9: Session zurücksetzen, 30 s rückgängig machbar. */
	public static void resetSession() {
		if (Slayers.other()) {
			offerUndo(Slayers.active().label + " session", Slayers.reset());
			return;
		}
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
		}
		sessionProfit = 0;
		SESSION_PROFIT.clear();
		lastProfitIndex = -1; // späte Drops des letzten Bosses gehören weiter zu heute und gesamt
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
		Messages.infoWith(label + " reset – can be undone for 30 s (/blazeutils undo).",
				Messages.commandButton("Undo", "Undo reset", "/blazeutils undo"));
	}

	/** @return Rückmeldung für den Spieler */
	public static String undo() {
		String l = UNDO.undo(now());
		return l == null ? "Nothing to undo (only within 30 s of a reset)." : l + " restored.";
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
			for (var e : records.signalWatch.misses.entrySet()) if (e.getValue() >= 5) silent.add(e.getKey() + " (" + e.getValue() + " bosses)");
		}
		var b = dev.blazeutils.mc.EntityScanner.BUDGET;
		return dev.blazeutils.core.export.Diagnose.build(new dev.blazeutils.core.export.Diagnose.Info(
				ver.apply("blazeutils"), ver.apply("minecraft"), ver.apply("fabricloader"), ver.apply("fabric-api"),
				System.getProperty("java.version", "?"), System.getProperty("os.name", "?"),
				on, mods, errors, selfTestFailures, silent, config.profile,
				"every " + b.interval() + " ticks, last scan " + b.lastMicros() + " µs"));
	}

	/** Q1: Import – alle Daten ersetzen und sofort speichern. */
	public static void replaceData(BlazeConfig cfg, RecordStore rec) {
		config = cfg;
		ConfigManager.saveConfig(config);
		config = ConfigManager.loadConfig();   // ergänzt fehlende Werte wie beim Start
		applyTheme();
		records = rec;
		RNG.restore(records.rngItem, records.rngStored);
		if (records.signalWatch == null) records.signalWatch = new dev.blazeutils.core.perf.SignalWatch();
		saveAll();
	}

	/** Einstellungen und Daten schreiben. Die Session läuft weiter, auch wenn man den Server verlässt. */
	public static void save() {
		if (config != null) ConfigManager.saveConfig(config);
		if (records != null) records.save();
	}

	/** Spielende oder Import: vorher noch den letzten Kill auswerten und die Session ins Archiv legen (F10). */
	public static void saveAll() {
		try {
			evaluateRuns(Long.MAX_VALUE);
			Slayers.evaluate(Long.MAX_VALUE);
		} catch (RuntimeException e) {
			LOG.warn("Letzter Run nicht ausgewertet", e);
		}
		if (records != null && SESSION.hasRuns()) {
			archiveSession(SESSION, false);
			SESSION.reset();
		}
		save();
	}

	private static long lastLowHpAlert;
	private static long lastInvCheck;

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
			alert("LOW HEALTH", 0xFFF87171, 1_200);
		}
		// D14: Inventar voll – Drops würden verloren gehen (einmal pro Quest, Prüfung 1×/s)
		if (config.feature("D14") && run != null && mc.player != null && now - lastInvCheck > 1_000) {
			lastInvCheck = now;
			boolean full = true;
			for (int i = 0; i < 36 && full; i++) {
				var st = mc.player.getInventory().getItem(i);
				if (st == null || st.isEmpty()) full = false;
			}
			if (full && once("inventar")) alert("INVENTORY FULL", 0xFFFBBF24, 2_000);
		}
		boolean ownBoss = run != null && TRACKER.state() == SlayerTracker.State.BOSS;
		// I11: Countdown-Ticken (Zeitlimit, letzte 3 s)
		if (config.feature("I11")) {
			float tp = TICK_TIMER.observe(ownBoss ? SCAN.timerSeconds : -1);
			if (!Float.isNaN(tp)) dev.blazeutils.mc.Sounds.play("tick", tp);
		}
		// B21: Dämonen-Fortschritt
		if (ownBoss && SCAN.demonsVisible && run.tier() != null) DEMON_PROGRESS.observe(now, SCAN.quaziiHp, SCAN.typhoeusHp, run.tier().demonHp);
		// B32: Boss-Namensschild verschwunden (ohne Dämonenphase)
		if (BOSS_VIS.observe(now, ownBoss, ownBoss && run.inDemonPhase(), SCAN.bossFound) && config.feature("B32")) {
			flash("Boss no longer visible (lag/despawn?)", 3_000);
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
		if (SCAN.demonsVisible) SEEN_SIGNALS.add("Demons");
		boolean fighting = run != null && TRACKER.state() == SlayerTracker.State.BOSS && SCAN.bossFound && SCAN.bossHp >= 0;
		if (!fighting || run.inDemonPhase()) {
			DPS.pause();
			if (!fighting) {
				killEtaMs = -1;
				pbPaceDps = -1;
			}
			return;
		}
		DPS.sample(now, SCAN.bossHp);
		SEEN_SIGNALS.add("Boss-HP");
		if (SCAN.attunement != null) SEEN_SIGNALS.add("Attunement");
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
			double need = dev.blazeutils.core.stats.TimeLimitGuard.requiredDps(SCAN.bossHp, pbTotal - run.elapsed(now), pending);
			pbPaceDps = need < 0 ? 0 : need;
		} else {
			pbPaceDps = -1;
		}
		// B38: Prognose passt nicht mehr ins Zeitlimit → einmal warnen, mit nötigen DPS
		if (config.feature("B38") && TIME_GUARD.observe(now, killEtaMs, SCAN.timerSeconds >= 0 ? SCAN.timerSeconds * 1000L : -1)) {
			double need = dev.blazeutils.core.stats.TimeLimitGuard.requiredDps(SCAN.bossHp, SCAN.timerSeconds * 1000L, pending);
			alert("TIME LIMIT AT RISK", 0xFFF87171, 2_000);
			flash(need > 0 ? "Need ~" + dev.blazeutils.core.text.Fmt.shortNumber(need, config.germanNumbers) + "/s (now "
					+ dev.blazeutils.core.text.Fmt.shortNumber(DPS.dps(now), config.germanNumbers) + "/s)" : "Barely possible now", 4_000);
		}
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
}
