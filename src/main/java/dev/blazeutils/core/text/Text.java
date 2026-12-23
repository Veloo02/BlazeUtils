package dev.blazeutils.core.text;

import java.util.regex.Pattern;

/**
 * Text-Helfer ohne Minecraft-Abhängigkeit.
 * Alle Hypixel-Texte werden vor dem Vergleichen mit {@link #clean(String)} bereinigt.
 */
public final class Text {
	/**
	 * Alle §-Codes, auch erfundene: Hypixel setzt in jede Sidebar-Zeile einen eindeutigen Code wie {@code §j} mitten in den Text
	 * („Purse: 58,481,§j224“, „Inferno Demonl§jord IV“). Bis 0.3.31 blieben die stehen → Slayer-Block nie erkannt, Purse zu klein.
	 */
	private static final Pattern FORMAT_CODES = Pattern.compile("§[0-9A-Za-z]");
	private static final Pattern INVISIBLE = Pattern.compile("[\\u200B-\\u200F\\uFEFF\\u2060]");
	private static final Pattern MULTI_SPACE = Pattern.compile("[ \\t\\u00A0\\u2007\\u202F]+");

	private Text() {
	}

	/** Entfernt Minecraft-Formatcodes wie {@code §6§l}. Null wird zu "". */
	public static String stripFormatting(String raw) {
		if (raw == null) return "";
		return FORMAT_CODES.matcher(raw).replaceAll("");
	}

	/**
	 * Formatcodes entfernen, geschützte/ungewöhnliche Leerzeichen vereinheitlichen,
	 * mehrfache Leerzeichen zusammenfassen und trimmen.
	 */
	public static String clean(String raw) {
		String s = stripFormatting(raw);
		s = INVISIBLE.matcher(s).replaceAll("");
		s = MULTI_SPACE.matcher(s).replaceAll(" ");
		return s.strip();
	}

	/** True für leere Zeilen und reine Trennlinien (z. B. ▬▬▬ oder -----). */
	public static boolean isSeparator(String cleaned) {
		if (cleaned == null || cleaned.isBlank()) return true;
		for (int i = 0; i < cleaned.length(); i++) {
			char c = cleaned.charAt(i);
			if (c != '▬' && c != '-' && c != '=' && c != '━' && c != '─' && c != ' ') return false;
		}
		return true;
	}
}
