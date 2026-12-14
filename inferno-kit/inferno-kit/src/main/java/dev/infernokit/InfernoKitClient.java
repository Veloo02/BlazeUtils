package dev.infernokit;

import com.mojang.blaze3d.platform.InputConstants;
import dev.infernokit.command.InfernoCommand;
import dev.infernokit.core.parse.SidebarParser;
import dev.infernokit.gui.SettingsScreen;
import dev.infernokit.hud.HudRenderer;
import dev.infernokit.mc.ChatHook;
import dev.infernokit.mc.EntityScanner;
import dev.infernokit.mc.SidebarReader;
import dev.infernokit.mc.Simulation;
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
public class InfernoKitClient implements ClientModInitializer {
	private static final int SIDEBAR_INTERVAL_TICKS = 10;
	private static final EntityScanner SCANNER = new EntityScanner();
	private static Screen pendingScreen;
	private static KeyMapping menuKey;
	private static KeyMapping hudKey;
	private static KeyMapping chatKey;
	private static KeyMapping compareKey;
	private static KeyMapping editorKey;
	private static int tick;
	private static Optional<String> lastServerId = Optional.empty();

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(InfernoKit.MOD_ID, path);
	}

	/** Bildschirm im nächsten Tick öffnen (sonst schließt der Chat ihn sofort wieder). */
	public static void open(Screen screen) {
		pendingScreen = screen;
	}

	@Override
	public void onInitializeClient() {
		InfernoKit.init();

		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.infernokit.menu", InputConstants.Type.KEYSYM, 73 /* I */, category));
		hudKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.infernokit.toggle_hud", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
		chatKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.infernokit.toggle_chatfilter", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
		compareKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.infernokit.split_compare", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
		editorKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.infernokit.hud_editor", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("hud"), HudRenderer::render);
		ChatHook.register();
		dev.infernokit.mc.Tooltips.register();
		dev.infernokit.mc.PauseMenuButton.register();

		ClientTickEvents.END_CLIENT_TICK.register(InfernoKitClient::onTick);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> InfernoCommand.register(dispatcher));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			InfernoKit.TRACKER.onLobbyChange(InfernoKit.now());
			SCANNER.reset();
			InfernoKit.saveAll();
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> InfernoKit.saveAll());
		InfernoKit.LOG.info("Inferno Kit geladen");
	}

	private static void onTick(Minecraft mc) {
		if (pendingScreen != null) {
			Screen s = pendingScreen;
			pendingScreen = null;
			mc.gui.setScreen(s);
		}
		while (menuKey.consumeClick()) open(new SettingsScreen());
		while (hudKey.consumeClick()) InfernoKit.config().hudEnabled = !InfernoKit.config().hudEnabled;
		while (compareKey.consumeClick()) {
			var cfg = InfernoKit.config();
			cfg.splitCompare = cfg.splitCompare.next();
			InfernoKit.flash("Splits: Vergleich mit " + cfg.splitCompare.label, 2_000);
			dev.infernokit.config.ConfigManager.saveConfig(cfg);
		}
		while (editorKey.consumeClick()) open(new dev.infernokit.gui.HudEditorScreen(null));
		while (chatKey.consumeClick()) {
			var chat = InfernoKit.config().chat;
			chat.enabled = !chat.enabled;
			Messages.info("Chat-Filter " + (chat.enabled ? "an" : "aus"));
		}
		if (mc.level == null || mc.player == null) return;

		InfernoKit.tick();
		Simulation.tick();
		if (Simulation.active()) return; // echte Signale während der Simulation ignorieren

		if (tick % 20 == 0 && mc.level != null) {
			long now = InfernoKit.now();
			InfernoKit.LAG.sample(now, mc.level.getGameTime());
			var run = InfernoKit.TRACKER.current();
			if (run != null && InfernoKit.config().feature("C16") && InfernoKit.TRACKER.state() == dev.infernokit.core.state.SlayerTracker.State.BOSS
					&& InfernoKit.LAG.lagging()) {
				run.markLag();
			}
		}
		if (++tick % SIDEBAR_INTERVAL_TICKS == 0) {
			try {
				List<String> lines = SidebarReader.rawLines(mc);
				if (SidebarReader.onSkyBlock(mc)) {
					InfernoKit.dailyRecap();
					SidebarParser.SidebarInfo info = SidebarParser.parse(lines);
					long now = InfernoKit.now();
					if (info.serverId().isPresent() && lastServerId.isPresent() && !info.serverId().equals(lastServerId)) {
						InfernoKit.TRACKER.onLobbyChange(now); // A8
					}
					if (info.serverId().isPresent()) lastServerId = info.serverId();
					InfernoKit.TRACKER.onSidebar(info, now);
					// E15: Blaze-Gebiet ohne Smoldering
					if (InfernoKit.config().feature("E15") && info.area().map(SidebarParser::isBlazeArea).orElse(false)
							&& !InfernoKit.GUMMY.active(now) && InfernoKit.TRACKER.current() != null && InfernoKit.once("smoldering")) {
						InfernoKit.alert("Kein Smoldering!", 0xFFFBBF24, 2_500);
					}
					if (info.isBlazeQuest() && info.state() == SidebarParser.QuestState.SPAWNING) {
						InfernoKit.SPAWN_ETA.add(now, info.xpCurrent(), info.xpMax());
					}
				}
			} catch (Exception e) {
				InfernoKit.LOG.warn("Sidebar konnte nicht gelesen werden", e);
			}
		}
		SCANNER.tick(mc);
		InfernoKit.combatTick();
	}
}
