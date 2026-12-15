package dev.blazeutils.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.blazeutils.BlazeUtils;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Lädt/speichert JSON-Dateien unter config/ (A11, P4). Schreiben immer über Temp-Datei + atomares Umbenennen.
 * Kaputte Dateien werden als *.broken gesichert und durch Standardwerte ersetzt – das Spiel crasht nie.
 */
public final class ConfigManager {
	// NaN/Infinity erlauben (z. B. „kein Profit“ in der Session-Zusammenfassung) – sonst scheitert das ganze Speichern
	public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
			.serializeSpecialFloatingPointValues().setStrictness(com.google.gson.Strictness.LENIENT).create();

	private ConfigManager() {
	}

	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	/** Eigener Ordner config/blazeutils/ (Runs, Drops, Dumps, Exporte). */
	public static Path dataDir() {
		Path p = configDir().resolve("blazeutils");
		try {
			Files.createDirectories(p);
		} catch (IOException e) {
			BlazeUtils.LOG.warn("Konnte {} nicht anlegen", p, e);
		}
		return p;
	}

	public static BlazeConfig loadConfig() {
		Path file = configDir().resolve("blazeutils.json");
		BlazeConfig cfg = read(file, BlazeConfig.class);
		if (cfg == null) {
			cfg = BlazeConfig.defaults();
			save(file, cfg);
		}
		migrate(cfg);
		if (cfg.chat == null) cfg.chat = dev.blazeutils.core.chat.ChatFilterSettings.defaults();
		if (cfg.chat.customHide == null) cfg.chat.customHide = new java.util.ArrayList<>();
		// Neue Chat-Gruppen aus Updates ergänzen, ohne Nutzer-Einstellungen zu überschreiben
		dev.blazeutils.core.chat.ChatFilterSettings.defaults().hide.forEach(cfg.chat.hide::putIfAbsent);
		if (cfg.splitCompare == null) cfg.splitCompare = dev.blazeutils.core.splits.SplitCompare.Mode.PB;
		cfg.splitsLayout = Math.floorMod(cfg.splitsLayout, 3);
		if (cfg.hudColors == null) cfg.hudColors = new java.util.LinkedHashMap<>();
		if (cfg.hudColorPreset == null) cfg.hudColorPreset = "Standard";
		if (cfg.soundIds == null) cfg.soundIds = new java.util.LinkedHashMap<>();
		if (cfg.soundPitch == null) cfg.soundPitch = new java.util.LinkedHashMap<>();
		if (cfg.soundVolumes == null) cfg.soundVolumes = new java.util.LinkedHashMap<>();
		if (cfg.soundPreset == null) cfg.soundPreset = "Standard";
		if (cfg.wishPet == null) cfg.wishPet = "";
		if (cfg.discordWebhook == null) cfg.discordWebhook = "";
		if (cfg.questNote == null) cfg.questNote = "";
		if (cfg.watchItems == null) cfg.watchItems = BlazeConfig.defaults().watchItems;
		if (cfg.checklistItems == null) cfg.checklistItems = new java.util.ArrayList<>();
		return cfg;
	}

	public static void saveConfig(BlazeConfig cfg) {
		save(configDir().resolve("blazeutils.json"), cfg);
	}

	/** Migrationsschritte je Schema-Version (A11). */
	static void migrate(BlazeConfig cfg) {
		if (cfg.schemaVersion < 2) {
			// 2: HUD-Panels standardmäßig aus (Nutzerwunsch) – einmalig auch für bestehende Configs
			if (cfg.features == null) cfg.features = new java.util.LinkedHashMap<>();
			BlazeConfig.panelsOff(cfg);
			cfg.setupDone = false; // Assistent einmal zeigen, damit man die Anzeigen auswählt
		}
		if (cfg.schemaVersion < 3 && cfg.hud != null) {
			// 3: alte Standardpositionen, die mit der gewachsenen Session-Anzeige überlappten – nur wenn nie verschoben
			moveIfDefault(cfg, "invworth", BlazeConfig.Anchor.CENTER_RIGHT, -6, 40);
			moveIfDefault(cfg, "perf", BlazeConfig.Anchor.TOP_LEFT, 6, 60);
		}
		cfg.schemaVersion = BlazeConfig.CURRENT_SCHEMA;
	}

	/** Element auf die aktuelle Standardposition setzen, wenn es noch auf der alten steht. */
	static void moveIfDefault(BlazeConfig cfg, String name, BlazeConfig.Anchor anchor, int dx, int dy) {
		BlazeConfig.HudPos p = cfg.hud.get(name);
		BlazeConfig.HudPos def = BlazeConfig.defaults().hud.get(name);
		if (p == null || def == null || p.anchor != anchor || p.dx != dx || p.dy != dy) return;
		p.anchor = def.anchor;
		p.dx = def.dx;
		p.dy = def.dy;
	}

	public static <T> T read(Path file, Class<T> type) {
		if (!Files.exists(file)) return null;
		try {
			return GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), type);
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Datei {} ist beschädigt – wird gesichert und neu angelegt", file, e);
			try {
				Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException ignored) {
			}
			return null;
		}
	}

	public static void save(Path file, Object data) {
		try {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(data), StandardCharsets.UTF_8);
			try {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			BlazeUtils.LOG.warn("Konnte {} nicht speichern", file, e);
		}
	}
}
