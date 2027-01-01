package dev.blazeutils.core.attributes;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * U1: Titel eines Menüs. Hypixel schreibt die Seite davor: „(2/13) Attribute Menu“, bei nur einer Seite „Hunting Box“.
 *
 * @param page  Seite laut Titel, 0 = steht nicht da
 * @param pages Zahl der Seiten laut Titel, 0 = steht nicht da
 */
public record MenuTitle(String name, int page, int pages) {
	private static final Pattern PAGE = Pattern.compile("^\\((\\d{1,4})/(\\d{1,4})\\) (.+)$");

	public static MenuTitle parse(String title) {
		Matcher m = PAGE.matcher(title);
		return m.matches() ? new MenuTitle(m.group(3), Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))) : new MenuTitle(title, 0, 0);
	}

	/** Gehört das Menü in den Attribut-Dump? */
	public static boolean wanted(String title) {
		String t = title.toLowerCase(Locale.ROOT);
		return t.contains("attribute") || t.contains("hunting box") || fusion(title);
	}

	/** Ist das die Fusion-Maschine? Sie hat drei Menüs: „Fusion Box“, „Shard Fusion“ und „Confirm Fusion“. */
	public static boolean fusion(String title) {
		return title.toLowerCase(Locale.ROOT).contains("fusion");
	}
}
