package dev.blazeutils.config;

import dev.blazeutils.core.chat.ChatFilterSettings;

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
		if (cfg.chat.hideLines == null) cfg.chat.hideLines = new java.util.ArrayList<>();
		cfg.chat.hideLines.removeIf(r -> r == null || r.text == null || r.text.isBlank());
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
		if (cfg.sessionRows == null) cfg.sessionRows = new java.util.LinkedHashMap<>();
		// 0.2.7: Fire-Pillar-Features entfernt (Nutzerwunsch)
		if (cfg.hud != null) {
			cfg.hud.remove("pillar");
			cfg.hud.remove("carry");
		}
		if (cfg.features != null) for (String id : new String[]{"B6", "B7", "B22", "B24", "B25", "C27", "M2",
				"B29", "B33", "C28", "B35", "C30", "B34", "M5", "M6", "M10", "C34", "C35", "L4", "L6", "L9", "L12", "K17", "C33", "C19",
				"H7", "H3", "C22", "E16", "C8", "C21", "H2", "H10", "H11", "H12", "J1", "J3", "J6", "J7", "J12", "J13", "Q6", "K10"}) cfg.features.remove(id);
		// 0.2.7: Menü auf Englisch – alte deutsche Vorlagen-Namen umbenennen
		cfg.hudColorPreset = renamed(cfg.hudColorPreset);
		cfg.soundPreset = renamed(cfg.soundPreset);
		cfg.profile = renamed(cfg.profile);
		cfg.layout = renamed(cfg.layout);
		if (cfg.wishPet == null) cfg.wishPet = "";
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
						moveIfDefault(cfg, "perf", BlazeConfig.Anchor.TOP_LEFT, 6, 60);
		}
		if (cfg.schemaVersion < 4 && cfg.soundVolume <= 1.0f) {
			// 4: Töne waren zu leise (Nutzerwunsch 0.3.0) – einmalig auf 200 %
			cfg.soundVolume = 2.0f;
		}
		if (cfg.schemaVersion < 5 && cfg.chat != null && cfg.chat.hide != null) {
			// 5: Nutzerwunsch 0.3.17 – Boss-/Miniboss-Spawn und Event-Spam ausblenden
			for (String k : new String[] {ChatFilterSettings.Keys.BOSS_SPAWNED, ChatFilterSettings.Keys.MINIBOSS_SPAWN,
					ChatFilterSettings.Keys.HOLIDAY_REMINDER, ChatFilterSettings.Keys.RADIO,
					ChatFilterSettings.Keys.IMMUNE_MAGIC, ChatFilterSettings.Keys.EVENT_EXP, ChatFilterSettings.Keys.MOB_COCOON}) {
				cfg.chat.hide.put(k, true);
			}
		}
		if (cfg.schemaVersion < 6 && cfg.chat != null) {
			// 6: Nutzerwunsch 0.3.19 – Loadout-Zeile und Millennia-Old Blaze Ashes ausblenden
			if (cfg.chat.hide != null) cfg.chat.hide.put(ChatFilterSettings.Keys.LOADOUT, true);
			if (cfg.chat.showDrop != null) cfg.chat.showDrop.put("Millennia-Old Blaze Ashes", false);
		}
		if (cfg.schemaVersion < 7 && cfg.chat != null && cfg.chat.hide != null) {
			cfg.chat.hide.put(ChatFilterSettings.Keys.RNG_RESELECT, true); // 7: Nutzerwunsch 0.3.21
		}
		if (cfg.schemaVersion < 8 && cfg.chat != null && cfg.chat.showDrop != null) {
			cfg.chat.showDrop.put("Enchanted Book (Fire Aspect III)", false); // 8: Nutzerwunsch 0.3.22
		}
		if (cfg.schemaVersion < 9 && cfg.chat != null) {
			// 9: Nutzerwunsch 0.3.23 – Flare-Zeile und Sunshade-Drop ausblenden
			if (cfg.chat.hide != null) cfg.chat.hide.put(ChatFilterSettings.Keys.FLARE, true);
			if (cfg.chat.showDrop != null) cfg.chat.showDrop.put("Netherrack-Looking Sunshade", false);
		}
		if (cfg.schemaVersion < 10 && cfg.chat != null && cfg.chat.hide != null) {
			cfg.chat.hide.put(ChatFilterSettings.Keys.HOPPITY, true); // 10: Nutzerwunsch 0.3.25
		}
		if (cfg.schemaVersion < 11 && cfg.features != null) {
			cfg.features.put("G8", true); // 11: Nutzerwunsch 0.3.33 – jede wiederholte Chatzeile stapeln
		}
		if (cfg.schemaVersion < 12 && cfg.chat != null && cfg.chat.hide != null) {
			cfg.chat.hide.put(ChatFilterSettings.Keys.RNG_METER, true); // 12: Nutzerwunsch 0.3.36 – bei allen Slayern
		}
		// 0.3.5: Inventarwert (K2) und Profit-Tracker (K22) entfernt – Session-Panel zeigt Profit, auch im Inventar
		if (cfg.hud != null) {
			cfg.hud.remove("invworth");
			cfg.hud.remove("loot");
		}
		if (cfg.features != null) {
			cfg.features.remove("K2");
			cfg.features.remove("K22");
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
		write(file, GSON.toJson(data));
	}

	public static void write(Path file, String text) {
		try {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(tmp, text, StandardCharsets.UTF_8);
			try {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			BlazeUtils.LOG.warn("Konnte {} nicht speichern", file, e);
		}
	}

	private static final java.util.Map<String, String> OLD_NAMES = java.util.Map.ofEntries(
			java.util.Map.entry("Eigene", "Custom"), java.util.Map.entry("Eigenes", "Custom"), java.util.Map.entry("Alles", "Everything"),
			java.util.Map.entry("Zentriert", "Centered"), java.util.Map.entry("Dezent", "Subtle"), java.util.Map.entry("Lustig", "Funny"),
			java.util.Map.entry("Bauernhof", "Farm"), java.util.Map.entry("Episch", "Epic"), java.util.Map.entry("SkyHanni-Stil", "SkyHanni style"),
			java.util.Map.entry("Eis", "Ice"), java.util.Map.entry("Lila", "Purple"), java.util.Map.entry("Smaragd", "Emerald"),
			java.util.Map.entry("Klassisch (Minecraft)", "Classic (Minecraft)"));

	static String renamed(String name) {
		return name == null ? null : OLD_NAMES.getOrDefault(name, name);
	}
}
