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
			PlayerTeam team = board.getPlayersTeam(e.owner());
			Component name = PlayerTeam.formatNameForTeam(team, Component.literal(e.owner()));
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
		String t = dev.blazeutils.core.text.Text.clean(title(mc)).toUpperCase(Locale.ROOT);
		return t.contains("SKYBLOCK");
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
		s.codePoints().forEach(cp -> {
			boolean emoji = cp >= 0x1F000 || (cp >= 0x2600 && cp <= 0x26FF) || (cp >= 0xFE00 && cp <= 0xFE0F);
			if (!emoji) b.appendCodePoint(cp);
		});
		return b.toString();
	}
}
