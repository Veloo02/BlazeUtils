package dev.blazeutils.mc;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Liest die Sidebar in Anzeigereihenfolge (höchster Score oben). Vorbild: Kaiser's Slayers ScoreboardReader (MC 26.2).
 * Gibt Zeilen MIT Formatcodes zurück (für den Dump); der {@code SidebarParser} bereinigt selbst.
 */
public final class SidebarReader {
	private SidebarReader() {
	}

	/** Rohe Zeilen von oben nach unten, leere Liste ohne Sidebar. */
	public static List<String> rawLines(Minecraft mc) {
		Objective obj = sidebar(mc);
		if (obj == null) return List.of();
		Scoreboard board = mc.level.getScoreboard();
		List<PlayerScoreEntry> entries = new ArrayList<>();
		for (PlayerScoreEntry e : board.listPlayerScores(obj)) {
			if (!e.isHidden()) entries.add(e);
		}
		entries.sort(Comparator.comparingInt(PlayerScoreEntry::value).reversed());
		List<String> lines = new ArrayList<>(entries.size());
		for (PlayerScoreEntry e : entries) {
			// Neuere Server setzen den Zeilentext direkt als Anzeige-Namen; ältere über Team-Präfix/-Suffix.
			Component name;
			if (e.display() != null) {
				name = e.display();
			} else {
				PlayerTeam team = board.getPlayersTeam(e.owner());
				name = PlayerTeam.formatNameForTeam(team, Component.literal(e.owner()));
			}
			lines.add(removeJunk(name.getString()));
		}
		return lines;
	}

	/** Titel der Sidebar (z. B. „SKYBLOCK“) oder "". */
	public static String title(Minecraft mc) {
		Objective obj = sidebar(mc);
		return obj == null ? "" : obj.getDisplayName().getString();
	}

	/** A7: nur auf Hypixel SkyBlock aktiv. */
	public static boolean onSkyBlock(Minecraft mc) {
		Objective obj = sidebar(mc);
		if (obj == null) return false;
		// Perf 0.3.30: wird pro Bild mehrfach gefragt (HUD, Inventar, Chat) – Ergebnis 250 ms je Sidebar merken
		long now = System.currentTimeMillis();
		if (obj == cachedObj && now - cachedAt < 250) return cachedResult;
		boolean r = compute(mc, obj, now);
		cachedObj = obj;
		cachedAt = now;
		cachedResult = r;
		return r;
	}

	private static Objective cachedObj;
	private static long cachedAt;
	private static boolean cachedResult;

	private static boolean compute(Minecraft mc, Objective obj, long now) {
		if (isSkyBlockTitle(obj.getDisplayName().getString())) return true;
		// Fallback: SkyBlock-typische Zeilen (Gebiet ⏣, Purse/Piggy), falls der Titel anders aussieht.
		// Höchstens alle 500 ms neu prüfen (wird auch beim Rendern abgefragt).
		if (now - fallbackAt > 500) {
			fallbackAt = now;
			fallback = looksLikeSkyBlock(rawLines(mc));
		}
		return fallback;
	}

	private static long fallbackAt;
	private static boolean fallback;

	/** Titel enthält „SKYBLOCK“ (auch mit Leerzeichen/Formatcodes dazwischen). */
	public static boolean isSkyBlockTitle(String rawTitle) {
		String t = dev.blazeutils.core.text.Text.clean(removeJunk(rawTitle)).toUpperCase(Locale.ROOT).replace(" ", "");
		return t.contains("SKYBLOCK");
	}

	public static boolean looksLikeSkyBlock(List<String> lines) {
		for (String raw : lines) {
			String l = dev.blazeutils.core.text.Text.clean(raw);
			if (l.startsWith("⏣") || l.startsWith("ф") || l.startsWith("Purse:") || l.startsWith("Piggy:")
					|| l.startsWith(dev.blazeutils.core.parse.SidebarParser.QUEST_HEADER)) return true;
		}
		return false;
	}

	private static Objective sidebar(Minecraft mc) {
		if (mc.level == null) return null;
		return mc.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
	}

	/**
	 * Hypixel streut Emoji in Team-Namen, damit Zeilen eindeutig bleiben. Diese entfernen, aber ⏣ (Gebiet) behalten.
	 */
	static String removeJunk(String s) {
		StringBuilder b = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); ) {
			int cp = s.codePointAt(i);
			i += Character.charCount(cp);
			boolean emoji = cp >= 0x1F000 || (cp >= 0x2600 && cp <= 0x26FF) || (cp >= 0xFE00 && cp <= 0xFE0F)
					|| (cp >= 0x200B && cp <= 0x200F) || cp == 0xFEFF || (cp >= 0xE000 && cp <= 0xF8FF);
			if (!emoji) b.appendCodePoint(cp);
		}
		return b.toString();
	}
}
