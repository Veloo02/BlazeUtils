package dev.infernokit.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.infernokit.InfernoKit;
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
	public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private ConfigManager() {
	}

	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	/** Eigener Ordner config/infernokit/ (Runs, Drops, Dumps, Exporte). */
	public static Path dataDir() {
		Path p = configDir().resolve("infernokit");
		try {
			Files.createDirectories(p);
		} catch (IOException e) {
			InfernoKit.LOG.warn("Konnte {} nicht anlegen", p, e);
		}
		return p;
	}

	public static InfernoConfig loadConfig() {
		Path file = configDir().resolve("infernokit.json");
		InfernoConfig cfg = read(file, InfernoConfig.class);
		if (cfg == null) {
			cfg = InfernoConfig.defaults();
			save(file, cfg);
		}
		migrate(cfg);
		if (cfg.chat == null) cfg.chat = dev.infernokit.core.chat.ChatFilterSettings.defaults();
		// Neue Chat-Gruppen aus Updates ergänzen, ohne Nutzer-Einstellungen zu überschreiben
		dev.infernokit.core.chat.ChatFilterSettings.defaults().hide.forEach(cfg.chat.hide::putIfAbsent);
		if (cfg.splitCompare == null) cfg.splitCompare = dev.infernokit.core.splits.SplitCompare.Mode.PB;
		cfg.splitsLayout = Math.floorMod(cfg.splitsLayout, 3);
		if (cfg.checklistItems == null) cfg.checklistItems = new java.util.ArrayList<>();
		return cfg;
	}

	public static void saveConfig(InfernoConfig cfg) {
		save(configDir().resolve("infernokit.json"), cfg);
	}

	/** Migrationsschritte je Schema-Version (A11). */
	static void migrate(InfernoConfig cfg) {
		// Version 1 ist die erste – künftige Schritte hier: if (cfg.schemaVersion < 2) { … cfg.schemaVersion = 2; }
		cfg.schemaVersion = InfernoConfig.CURRENT_SCHEMA;
	}

	public static <T> T read(Path file, Class<T> type) {
		if (!Files.exists(file)) return null;
		try {
			return GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), type);
		} catch (Exception e) {
			InfernoKit.LOG.warn("Datei {} ist beschädigt – wird gesichert und neu angelegt", file, e);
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
			InfernoKit.LOG.warn("Konnte {} nicht speichern", file, e);
		}
	}
}
