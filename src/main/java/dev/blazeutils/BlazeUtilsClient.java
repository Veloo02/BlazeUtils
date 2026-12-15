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

		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blazeutils.menu", InputConstants.Type.KEYSYM, 73 /* I */, category));
		hudKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blazeutils.toggle_hud", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
		chatKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blazeutils.toggle_chatfilter", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
		compareKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blazeutils.split_compare", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
		editorKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blazeutils.hud_editor", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));

		focusKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.blazeutils.focus", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("hud"), HudRenderer::render);
		ChatHook.register();
		dev.blazeutils.mc.Tooltips.register();
		dev.blazeutils.mc.PauseMenuButton.register();

		ClientTickEvents.END_CLIENT_TICK.register(BlazeUtilsClient::onTick);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> BlazeCommand.register(dispatcher));
		// DISCONNECT kommt aus dem Netzwerk-Thread – Zustand nur im Spiel-Thread anfassen
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			guard("Verlassen", () -> leave("Server verlassen"));
			guard("Speichern", BlazeUtils::saveAll);
		}));
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> BlazeUtils.saveAll());
		BlazeUtils.LOG.info("BlazeUtils geladen ({})", modVersion());
	}

	/** P10: Scans aus, Zustände zurücksetzen, offenen Run als abgebrochen speichern. */
	private static void leave(String reason) {
		BlazeUtils.TRACKER.onLeave(BlazeUtils.now(), reason);
		SCANNER.reset();
		SIDEBAR.clear();
		BlazeUtils.SPAWN_ETA.reset();
		BlazeUtils.LAG.reset();
		lastServerId = Optional.empty();
		wasOnSkyBlock = false;
		offSkyBlockChecks = 0;
	}

	private static void onTick(Minecraft mc) {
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
			BlazeUtils.flash("Splits: Vergleich mit " + cfg.splitCompare.label, 2_000);
			dev.blazeutils.config.ConfigManager.saveConfig(cfg);
		}
		while (editorKey.consumeClick()) open(new dev.blazeutils.gui.HudEditorScreen(null));
		while (focusKey.consumeClick()) {
			HudRenderer.focus = !HudRenderer.focus;
			BlazeUtils.flash("Fokus-Modus " + (HudRenderer.focus ? "an" : "aus"), 1_500);
		}
		while (chatKey.consumeClick()) {
			var chat = BlazeUtils.config().chat;
			chat.enabled = !chat.enabled;
			Messages.info("Chat-Filter " + (chat.enabled ? "an" : "aus"));
		}
		if (mc.level == null || mc.player == null) return;
		// A15: Erst-Start-Assistent einmal beim ersten Betreten einer Welt
		if (!BlazeUtils.config().setupDone && mc.gui.screen() == null && pendingScreen == null) open(new dev.blazeutils.gui.SetupScreen());

		guard("Zustand", BlazeUtils::tick);
		guard("Verzögerte Aktion", BlazeUtils::runLater);
		guard("Inventar", () -> BlazeUtils.inventoryTick(mc));
		guard("Ziel-Anzeige", () -> dev.blazeutils.mc.TargetReader.tick(mc));
		dev.blazeutils.mc.ActionBarReader.tick(mc);
		guard("Eingabe", () -> trackInput(mc));
		guard("Simulation", Simulation::tick);
		if (Simulation.active()) return; // echte Signale während der Simulation ignorieren

		if (tick % 20 == 0 && mc.level != null) {
			long now = BlazeUtils.now();
			BlazeUtils.LAG.sample(now, mc.level.getGameTime());
			var run = BlazeUtils.TRACKER.current();
			if (run != null && BlazeUtils.config().feature("C16") && BlazeUtils.TRACKER.state() == dev.blazeutils.core.state.SlayerTracker.State.BOSS
					&& BlazeUtils.LAG.lagging()) {
				run.markLag();
			}
		}
		if (++tick % SIDEBAR_INTERVAL_TICKS == 0) {
			try {
				List<String> lines = SidebarReader.rawLines(mc);
				boolean onSkyBlock = SidebarReader.onSkyBlock(mc);
				dev.blazeutils.mc.PriceService.onSkyBlock = onSkyBlock;
				if (onSkyBlock) {
					offSkyBlockChecks = 0;
					wasOnSkyBlock = true;
				} else if (wasOnSkyBlock && !SidebarReader.title(mc).isBlank() && ++offSkyBlockChecks >= LEAVE_AFTER_CHECKS) {
					// P10: Sidebar zeigt sichtbar etwas anderes (Lobby, anderes Spiel). Fehlt sie nur kurz
					// (Insel-/Serverwechsel), läuft die Spawnphase weiter (A8).
					leave("SkyBlock verlassen");
				}
				if (onSkyBlock) {
					BlazeUtils.dailyRecap();
					// Einmal pro Spielstart bestätigen, dass die Mod SkyBlock erkannt hat (hilft bei „HUD zeigt nichts“)
					if (!skyBlockGreeted) {
						skyBlockGreeted = true;
						if (BlazeUtils.config().greetOnSkyBlock) Messages.info("BlazeUtils " + modVersion() + " aktiv: SkyBlock erkannt. Anzeigen erscheinen, sobald eine Blaze-Quest läuft (Menü: Taste I).");
						if (BlazeUtils.simRunsRemoved > 0) {
							Messages.info(BlazeUtils.simRunsRemoved + " alte Test-Runs (Simulation) aus der Statistik entfernt, Bestzeiten neu berechnet. Sicherung: config/blazeutils/backups/runs-vor-sim-bereinigung.json");
							BlazeUtils.simRunsRemoved = 0;
						}
						if (BlazeUtils.config().seenChanges < dev.blazeutils.gui.SettingsScreen.CHANGES_ID) {
							BlazeUtils.config().seenChanges = dev.blazeutils.gui.SettingsScreen.CHANGES_ID;
							Messages.info("BlazeUtils wurde aktualisiert – " + dev.blazeutils.gui.SettingsScreen.CHANGES.size()
									+ " Neuerungen: Taste I › Einstellungen › Regeln & Hilfe › „Was ist neu“.");
						}
					}
					int parsesBefore = SIDEBAR.parses();
					SidebarParser.SidebarInfo info = SIDEBAR.get(lines);
					if (SIDEBAR.parses() != parsesBefore && info.isBlazeQuest()) {
						BlazeUtils.SIGNALS.add(BlazeUtils.now(), "Sidebar", info.state() + info.tier().map(t -> " T" + t.number).orElse(""));
					}
					long now = BlazeUtils.now();
					if (info.serverId().isPresent() && lastServerId.isPresent() && !info.serverId().equals(lastServerId)) {
						BlazeUtils.TRACKER.onLobbyChange(now); // A8
					}
					if (info.serverId().isPresent()) lastServerId = info.serverId();
					BlazeUtils.TRACKER.onSidebar(info, now);
					// E15: Blaze-Gebiet ohne Smoldering
					if (BlazeUtils.config().feature("E15") && info.area().map(SidebarParser::isBlazeArea).orElse(false)
							&& !BlazeUtils.GUMMY.active(now) && BlazeUtils.TRACKER.current() != null && BlazeUtils.once("smoldering")) {
						BlazeUtils.alert("Kein Smoldering!", 0xFFFBBF24, 2_500);
					}
					if (info.purse() >= 0) BlazeUtils.lastPurse = info.purse(); // E13
					// K10: Purse-Zuwachs in der eigenen Spawnphase = Mob-Coins
					BlazeUtils.MOB_COINS.observe(info.purse(), BlazeUtils.TRACKER.current() != null
							&& BlazeUtils.TRACKER.state() == dev.blazeutils.core.state.SlayerTracker.State.SPAWNING, now);
					// E4: Blaze-Quest läuft, aber das Gebiet ist kein Blaze-Gebiet (10 s am Stück)
					boolean wrongArea = BlazeUtils.TRACKER.current() != null && BlazeUtils.TRACKER.state() == dev.blazeutils.core.state.SlayerTracker.State.SPAWNING
							&& info.area().isPresent() && !SidebarParser.isBlazeArea(info.area().get());
					if (BlazeUtils.WRONG_AREA.observe(now, wrongArea) && BlazeUtils.config().feature("E4")) {
						BlazeUtils.flash("Hier spawnen keine Blazes für deine Quest", 4_000);
					}
					if (info.isBlazeQuest() && info.state() == SidebarParser.QuestState.SPAWNING) {
						BlazeUtils.SPAWN_ETA.add(now, info.xpCurrent(), info.xpMax());
						BlazeUtils.MOBS.observe(info.xpCurrent()); // H2
						BlazeUtils.WRONG_MOBS.onProgress(info.xpCurrent()); // H10
						if (BlazeUtils.TRACKER.current() != null && info.area().isPresent() && SidebarParser.isBlazeArea(info.area().get())) BlazeUtils.TRACKER.current().area = info.area().get(); // H3
						BlazeUtils.spawnXpMax = info.xpMax();
						var cur = BlazeUtils.TRACKER.current();
						if (cur != null) BlazeUtils.SPAWN_SPLITS.onProgress(now - cur.questStart, info.progress()); // H12/H4
					}
				}
			} catch (Exception e) {
				BlazeUtils.LOG.warn("Sidebar konnte nicht gelesen werden", e);
				dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Sidebar konnte nicht gelesen werden", e);
			}
		}
		guard("Entity-Scan", () -> SCANNER.tick(mc));
		guard("Kampf", BlazeUtils::combatTick);
	}

	// C20: nur lokale Bewegung/Blickrichtung lesen – hält die Session-Uhr wach
	private static double lastX, lastZ;
	private static float lastYaw, lastPitch;

	private static void trackInput(net.minecraft.client.Minecraft mc) {
		var cfg = BlazeUtils.config();
		long pause = cfg.feature("C20") ? cfg.afkMinutes * 60_000L : dev.blazeutils.core.state.Session.DEFAULT_PAUSE_AFTER_MS;
		if (BlazeUtils.SESSION.pauseAfterMs() != pause) BlazeUtils.SESSION.setPauseAfterMs(pause);
		if (!cfg.feature("C20")) return;
		var p = mc.player;
		double x = p.getX(), z = p.getZ();
		float yaw = p.getYRot(), pitch = p.getXRot();
		if (Math.abs(x - lastX) > 0.05 || Math.abs(z - lastZ) > 0.05 || Math.abs(yaw - lastYaw) > 0.5 || Math.abs(pitch - lastPitch) > 0.5) {
			BlazeUtils.SESSION.input(BlazeUtils.now());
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
			BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Fehler in " + part, e);
		}
	}

	/** Versionsnummer aus fabric.mod.json – im Log und in der Start-Meldung, damit klar ist, welche Jar läuft. */
	public static String modVersion() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(BlazeUtils.MOD_ID)
				.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
	}
}
