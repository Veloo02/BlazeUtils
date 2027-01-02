package dev.blazeutils;

import com.mojang.blaze3d.platform.InputConstants;
import dev.blazeutils.command.BlazeCommand;
import dev.blazeutils.core.parse.SidebarCache;
import dev.blazeutils.core.parse.SidebarParser;
import dev.blazeutils.gui.SettingsScreen;
import dev.blazeutils.hud.HudRenderer;
import dev.blazeutils.mc.ChatHook;
import dev.blazeutils.mc.EntityScanner;
import dev.blazeutils.mc.SidebarReader;
import dev.blazeutils.mc.Simulation;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;

/**
 * Einstiegspunkt. Registriert Events, HUD, Tasten und Befehle. Alles läuft im Client-Thread.
 * API-Aufrufe nach dem Vorbild von Kaiser's Slayers und NoFrills (beide MC 26.2).
 */
public class BlazeUtilsClient implements ClientModInitializer {
	private static final int SIDEBAR_INTERVAL_TICKS = 10;
	private static final EntityScanner SCANNER = new EntityScanner();
	private static Screen pendingScreen;
	private static KeyMapping menuKey;
	private static KeyMapping hudKey;
	private static KeyMapping chatKey;
	private static KeyMapping compareKey;
	private static KeyMapping editorKey;
	private static KeyMapping focusKey;
	private static int tick;
	private static Optional<String> lastServerId = Optional.empty();
	/** P2: Sidebar nur bei Änderung neu auswerten. */
	private static final SidebarCache SIDEBAR = new SidebarCache();
	/** P10: Wie viele Sidebar-Prüfungen hintereinander eine Nicht-SkyBlock-Sidebar (10 Ticks je Prüfung, 6 = 3 s). */
	private static int offSkyBlockChecks;
	private static boolean skyBlockGreeted;
	private static boolean wasOnSkyBlock;
	private static final int LEAVE_AFTER_CHECKS = 6;

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(BlazeUtils.MOD_ID, path);
	}

	/** Bildschirm im nächsten Tick öffnen (sonst schließt der Chat ihn sofort wieder). */
	public static void open(Screen screen) {
		pendingScreen = screen;
	}

	@Override
	public void onInitializeClient() {
		BlazeUtils.init();
		dev.blazeutils.mc.Updater.init();

		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blazeutils.menu", dev.blazeutils.mc.KeyCodes.keyboard(), dev.blazeutils.mc.KeyCodes.I, category));
		hudKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blazeutils.toggle_hud", dev.blazeutils.mc.KeyCodes.keyboard(), InputConstants.UNKNOWN.getValue(), category));
		chatKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blazeutils.toggle_chatfilter", dev.blazeutils.mc.KeyCodes.keyboard(), InputConstants.UNKNOWN.getValue(), category));
		compareKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blazeutils.split_compare", dev.blazeutils.mc.KeyCodes.keyboard(), InputConstants.UNKNOWN.getValue(), category));
		editorKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blazeutils.hud_editor", dev.blazeutils.mc.KeyCodes.keyboard(), InputConstants.UNKNOWN.getValue(), category));

		focusKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blazeutils.focus", dev.blazeutils.mc.KeyCodes.keyboard(), InputConstants.UNKNOWN.getValue(), category));

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("hud"), HudRenderer::render);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("chat"), (g, delta) -> ChatHook.beforeDraw());
		ChatHook.register();
		dev.blazeutils.mc.Tooltips.register();
		dev.blazeutils.mc.PauseMenuButton.register();
		dev.blazeutils.mc.SessionInventory.register();
		dev.blazeutils.gui.FusionPanel.register();

		ClientTickEvents.END_CLIENT_TICK.register(BlazeUtilsClient::onTick);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> BlazeCommand.register(dispatcher));
		// Nur merken: Es kommt aus dem Netzwerk-Thread, und eine Aufgabe über client.execute ginge verloren – beim Trennen über
		// das Pausenmenü wirft Minecraft alle wartenden Aufgaben weg (dropAllTasks)
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> disconnected = true);
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
			BlazeUtils.saveAll();
			dev.blazeutils.mc.AttributeRecorder.close();
			dev.blazeutils.mc.AttributeReader.save();
		});
		BlazeUtils.LOG.info("BlazeUtils geladen ({})", modVersion());
	}

	/** Verbindung ist beendet. Aufgeräumt wird, sobald der Spieler weg ist – vorher begänne aus der alten Sidebar gleich ein neuer Run. */
	private static volatile boolean disconnected;

	/** P10: Scans aus, Zustände zurücksetzen, offenen Run als abgebrochen speichern. */
	private static void leave(String reason) {
		BlazeUtils.TRACKER.onLeave(BlazeUtils.now(), reason);
		BlazeUtils.OTHER_SLAYER.clear();
		Slayers.leave(reason);
		SCANNER.reset();
		SIDEBAR.clear();
		BlazeUtils.SPAWN_ETA.reset();
		BlazeUtils.LAG.reset();
		BlazeUtils.FLARE.clear();
		BlazeUtils.setArea("", BlazeUtils.now());
		lastServerId = Optional.empty();
		wasOnSkyBlock = false;
		offSkyBlockChecks = 0;
	}

	private static void onTick(Minecraft mc) {
		if (disconnected && mc.player == null) {
			disconnected = false;
			guard("Left", () -> leave("left server"));
			guard("Chat", dev.blazeutils.mc.ChatDisplay::onLeave);
			guard("Saving", BlazeUtils::save);
		}
		try {
			dev.blazeutils.mc.ChatHook.tick();
		} catch (Exception e) {
			BlazeUtils.LOG.warn("ChatHook.tick", e);
		}
		if (pendingScreen != null) {
			Screen s = pendingScreen;
			pendingScreen = null;
			mc.gui.setScreen(s);
		}
		while (menuKey.consumeClick()) open(new SettingsScreen());
		while (hudKey.consumeClick()) BlazeUtils.config().hudEnabled = !BlazeUtils.config().hudEnabled;
		while (compareKey.consumeClick()) {
			var cfg = BlazeUtils.config();
			cfg.splitCompare = cfg.splitCompare.next();
			BlazeUtils.flash("Splits: comparing with " + cfg.splitCompare.label, 2_000);
			dev.blazeutils.config.ConfigManager.saveConfig(cfg);
		}
		while (editorKey.consumeClick()) open(new dev.blazeutils.gui.HudEditorScreen(null));
		while (focusKey.consumeClick()) {
			HudRenderer.focus = !HudRenderer.focus;
			BlazeUtils.flash("Focus mode " + (HudRenderer.focus ? "on" : "off"), 1_500);
		}
		while (chatKey.consumeClick()) {
			var chat = BlazeUtils.config().chat;
			chat.enabled = !chat.enabled;
			Messages.info("Chat filter " + (chat.enabled ? "on" : "off"));
		}
		if (mc.level == null || mc.player == null) return;
		// A15: Erst-Start-Assistent einmal beim ersten Betreten einer Welt
		if (!BlazeUtils.config().setupDone && mc.gui.screen() == null && pendingScreen == null) open(new dev.blazeutils.gui.SetupScreen());

		guard("State", BlazeUtils::tick);
		guard("Delayed action", BlazeUtils::runLater);
		guard("Inventory", () -> BlazeUtils.inventoryTick(mc));
		guard("Target info", () -> dev.blazeutils.mc.TargetReader.tick(mc));
		guard("Particles", () -> dev.blazeutils.mc.ParticleHider.tick(mc));
		guard("Flare & pet", () -> dev.blazeutils.mc.GearReader.tick(mc));
		guard("Attribute dump", () -> dev.blazeutils.mc.AttributeRecorder.tick(mc));
		guard("Attributes", () -> dev.blazeutils.mc.AttributeReader.tick(mc));
		guard("RNG meter", () -> dev.blazeutils.mc.RngMenuReader.tick(mc));
		guard("Updater", () -> dev.blazeutils.mc.Updater.tick(skyBlockGreeted));
		dev.blazeutils.mc.ActionBarReader.tick(mc);
		guard("Input", () -> trackInput(mc));
		guard("Simulation", Simulation::tick);
		if (Simulation.active()) return; // echte Signale während der Simulation ignorieren

		if (tick % 20 == 0 && mc.level != null) {
			long now = BlazeUtils.now();
			BlazeUtils.LAG.sample(now, mc.level.getGameTime());
			if (BlazeUtils.config().feature("C16") && BlazeUtils.LAG.lagging()) {
				for (var t : List.of(BlazeUtils.TRACKER, Slayers.TRACKER)) {
					if (t.current() != null && t.state() == dev.blazeutils.core.state.SlayerTracker.State.BOSS) t.current().markLag();
				}
			}
		}
		if (++tick % SIDEBAR_INTERVAL_TICKS == 0) {
			try {
				List<String> lines = SidebarReader.rawLines(mc);
				boolean onSkyBlock = SidebarReader.onSkyBlock(mc);
				dev.blazeutils.mc.PriceService.onSkyBlock = onSkyBlock;
				// Preise auch starten, wenn Profit/Tracker erst später eingeschaltet wurde (start() ist idempotent)
				if (onSkyBlock && (BlazeUtils.config().feature("D2") || BlazeUtils.config().chat.needsPrices())) BlazeUtils.PRICES.start();
				if (onSkyBlock) {
					offSkyBlockChecks = 0;
					wasOnSkyBlock = true;
				} else if (wasOnSkyBlock && !SidebarReader.title(mc).isBlank() && ++offSkyBlockChecks >= LEAVE_AFTER_CHECKS) {
					// P10: Sidebar zeigt sichtbar etwas anderes (Lobby, anderes Spiel). Fehlt sie nur kurz
					// (Insel-/Serverwechsel), läuft die Spawnphase weiter (A8).
					leave("left SkyBlock");
				}
				if (onSkyBlock) {
					// Einmal pro Spielstart bestätigen, dass die Mod SkyBlock erkannt hat (hilft bei „HUD zeigt nichts“)
					if (!skyBlockGreeted) {
						skyBlockGreeted = true;
						if (BlazeUtils.config().greetOnSkyBlock) Messages.info("BlazeUtils " + modVersion() + " active: SkyBlock detected. Displays appear once a Slayer quest is running (menu: key I).");
						if (BlazeUtils.simRunsRemoved > 0) {
							Messages.info(BlazeUtils.simRunsRemoved + " old test runs (simulation) removed from stats, PBs recalculated. Backup: config/blazeutils/backups/runs-vor-sim-bereinigung.json");
							BlazeUtils.simRunsRemoved = 0;
						}
						if (BlazeUtils.config().seenChanges < dev.blazeutils.gui.SettingsScreen.CHANGES_ID) {
							BlazeUtils.config().seenChanges = dev.blazeutils.gui.SettingsScreen.CHANGES_ID;
							Messages.info("BlazeUtils was updated. What's new: key I › Settings › Rules & Help.");
						}
					}
					int parsesBefore = SIDEBAR.parses();
					SidebarParser.SidebarInfo info = SIDEBAR.get(lines);
					if (SIDEBAR.parses() != parsesBefore && info.bossName().isPresent()) {
						BlazeUtils.SIGNALS.add(BlazeUtils.now(), "Sidebar", (info.isBlazeQuest() ? "" : info.bossName().get() + " ") + info.state() + (info.tierNumber() > 0 ? " T" + info.tierNumber() : ""));
					}
					long now = BlazeUtils.now();
					if (info.serverId().isPresent() && lastServerId.isPresent() && !info.serverId().equals(lastServerId)) {
						BlazeUtils.TRACKER.onLobbyChange(now); // A8
						Slayers.TRACKER.onLobbyChange(now);
						BlazeUtils.FLARE.clear();
					}
					if (info.serverId().isPresent()) lastServerId = info.serverId();
					BlazeUtils.TRACKER.onSidebar(info, now);
					Slayers.onSidebar(info, now);
					BlazeUtils.OTHER_SLAYER.onSidebar(info, now);
					BlazeUtils.setArea(info.area().orElse(""), now);
					// E15: Gebiet braucht Smoldering, der Gummy ist sicher abgelaufen (nicht nur „nie gesehen“) – höchstens alle 10 min
					if (BlazeUtils.config().feature("E15") && SidebarParser.needsSmoldering(BlazeUtils.area)
							&& BlazeUtils.TRACKER.current() != null && BlazeUtils.smolderingWarningDue(now)) {
						BlazeUtils.alert("No Smoldering!", 0xFFFBBF24, 2_500);
					}
					if (info.purse() >= 0) BlazeUtils.lastPurse = info.purse(); // E13
					BlazeUtils.PURSE.add(info.purse(), now);
					// E4: Blaze-Quest läuft, aber man steht in einem Crimson-Isle-Gebiet ohne Blazes (10 s am Stück)
					boolean wrongArea = BlazeUtils.TRACKER.current() != null && BlazeUtils.TRACKER.state() == dev.blazeutils.core.state.SlayerTracker.State.SPAWNING
							&& SidebarParser.isCrimsonWithoutBlazes(BlazeUtils.area);
					if (BlazeUtils.WRONG_AREA.observe(now, wrongArea) && BlazeUtils.config().feature("E4")) {
						BlazeUtils.flash("No Blazes for your quest spawn here", 4_000);
					}
					if (info.isBlazeQuest() && info.state() == SidebarParser.QuestState.SPAWNING) {
						BlazeUtils.onQuestProgress(info.xpCurrent(), now); // C39
						BlazeUtils.SPAWN_ETA.add(now, info.xpCurrent(), info.xpMax());
						BlazeUtils.spawnXpMax = info.xpMax();
						if (BlazeUtils.TRACKER.current() != null) BlazeUtils.SPAWN_SPLITS.onProgress(info.progress()); // H4
					}
				}
			} catch (Exception e) {
				BlazeUtils.LOG.warn("Couldn't read the sidebar", e);
				dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Couldn't read the sidebar", e);
			}
		}
		guard("Entity-Scan", () -> SCANNER.tick(mc));
		guard("Fight", BlazeUtils::combatTick);
	}

	// C20: nur lokale Bewegung/Blickrichtung lesen – hält die Session-Uhr wach
	private static double lastX, lastZ;
	private static float lastYaw, lastPitch;

	private static void trackInput(net.minecraft.client.Minecraft mc) {
		var cfg = BlazeUtils.config();
		long pause = cfg.feature("C20") ? cfg.afkMinutes * 60_000L : dev.blazeutils.core.state.Session.DEFAULT_PAUSE_AFTER_MS;
		if (BlazeUtils.SESSION.pauseAfterMs() != pause) BlazeUtils.SESSION.setPauseAfterMs(pause);
		if (Slayers.session().pauseAfterMs() != pause) Slayers.session().setPauseAfterMs(pause);
		if (!cfg.feature("C20")) return;
		var p = mc.player;
		double x = p.getX(), z = p.getZ();
		float yaw = p.getYRot(), pitch = p.getXRot();
		if (Math.abs(x - lastX) > 0.05 || Math.abs(z - lastZ) > 0.05 || Math.abs(yaw - lastYaw) > 0.5 || Math.abs(pitch - lastPitch) > 0.5) {
			Slayers.session().input(BlazeUtils.now());
		}
		lastX = x;
		lastZ = z;
		lastYaw = yaw;
		lastPitch = pitch;
	}

	private static final java.util.Set<String> GUARD_LOGGED = new java.util.HashSet<>();

	/** Ein fehlerhafter Teil darf nie das Spiel abstürzen lassen: Fehler einmal je Teil loggen, in die Diagnose schreiben, weiter. */
	private static void guard(String part, Runnable r) {
		try {
			r.run();
		} catch (Exception e) {
			if (GUARD_LOGGED.add(part)) BlazeUtils.LOG.warn("Fehler in {} (weitere werden nicht geloggt)", part, e);
			BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Error in " + part, e);
		}
	}

	/** Versionsnummer aus fabric.mod.json – im Log und in der Start-Meldung, damit klar ist, welche Jar läuft. */
	public static String modVersion() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(BlazeUtils.MOD_ID)
				.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
	}
}
