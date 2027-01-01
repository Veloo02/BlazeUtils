package dev.blazeutils.core.loot;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Anzeigenamen aus Drop-Zeilen vereinheitlichen und SkyBlock-IDs für Bücher/Runen ableiten.
 * Nutzer-Meldung 16.12.: „RARE DROP! Enchanted Book (Fire Aspect 3)“ – Hypixel schreibt die Stufe arabisch,
 * die Drop-Liste/Preise kannten nur „Duplex I“ → Duplex wurde nicht in den Profit gerechnet.
 */
public final class ItemIds {
	private static final Pattern BOOK = Pattern.compile("^Enchanted Book \\((.+?)\\s+([0-9]+|[IVXLC]+)\\)$");
	private static final Pattern GEM = Pattern.compile("^(Rough|Flawed|Fine|Flawless|Perfect) ([A-Za-z]+) Gemstone$");
	private static final Pattern RUNE = Pattern.compile("^(?:◆\\s*)?(.+? Rune)\\s+([0-9]+|[IVX]+)$");
	private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
	/** Ultimate-Verzauberungen: ID-Name weicht teils vom Anzeigenamen ab. */
	private static final Map<String, String> ULTIMATE = Map.ofEntries(
			Map.entry("duplex", "ULTIMATE_REITERATE"), Map.entry("chimera", "ULTIMATE_CHIMERA"), Map.entry("legion", "ULTIMATE_LEGION"),
			Map.entry("soul eater", "ULTIMATE_SOUL_EATER"), Map.entry("swarm", "ULTIMATE_SWARM"), Map.entry("one for all", "ULTIMATE_ONE_FOR_ALL"),
			Map.entry("last stand", "ULTIMATE_LAST_STAND"), Map.entry("wisdom", "ULTIMATE_WISDOM"), Map.entry("combo", "ULTIMATE_COMBO"),
			Map.entry("bank", "ULTIMATE_BANK"), Map.entry("fatal tempo", "ULTIMATE_FATAL_TEMPO"), Map.entry("inferno", "ULTIMATE_INFERNO"),
			Map.entry("rend", "ULTIMATE_REND"), Map.entry("flash", "ULTIMATE_FLASH"), Map.entry("refrigerate", "ULTIMATE_REFRIGERATE"),
			Map.entry("habanero tactics", "ULTIMATE_HABANERO_TACTICS"), Map.entry("bobbin' time", "ULTIMATE_BOBBIN_TIME"),
			Map.entry("the one", "ULTIMATE_THE_ONE"), Map.entry("ultimate wise", "ULTIMATE_WISE"), Map.entry("ultimate jerry", "ULTIMATE_JERRY"));

	private ItemIds() {
	}

	private static final Pattern BARE = Pattern.compile("^([A-Za-z' ]+?)\\s+([0-9]+|[IVX]+)$");
	/** Verzauberungen, die Hypixel als Drop ohne „Enchanted Book“ schreibt (Dump 16.12.: „VERY RARE DROP! (Duplex I)“). */
	private static final java.util.Set<String> BOOK_DROPS = java.util.Set.of("smoldering", "sharpness", "fire aspect");

	/**
	 * „Enchanted Book (Fire Aspect 3)“ → „Enchanted Book (Fire Aspect III)“, „Duplex I“ → „Enchanted Book (Duplex I)“;
	 * alles andere unverändert.
	 */
	public static String canonical(String name) {
		if (name == null) return "";
		Matcher bare = BARE.matcher(name.strip());
		if (bare.matches()) {
			String ench = bare.group(1).strip().toLowerCase(Locale.ROOT);
			int lvl = level(bare.group(2));
			if (lvl >= 1 && lvl < ROMAN.length && (ULTIMATE.containsKey(ench) || BOOK_DROPS.contains(ench)))
				return "Enchanted Book (" + bare.group(1).strip() + " " + ROMAN[lvl] + ")";
		}
		Matcher m = BOOK.matcher(name.strip());
		if (!m.matches()) return name;
		int lvl = level(m.group(2));
		if (lvl < 1 || lvl >= ROMAN.length) return name;
		return "Enchanted Book (" + m.group(1).strip() + " " + ROMAN[lvl] + ")";
	}

	/** SkyBlock-ID für Bücher („ENCHANTMENT_FIRE_ASPECT_3“) und Runen („LAVATEARS_RUNE;1“), sonst leer. */
	public static Optional<String> guessId(String name) {
		if (name == null) return Optional.empty();
		String n = canonical(name.strip());
		Matcher b = BOOK.matcher(n);
		if (b.matches()) {
			int lvl = level(b.group(2));
			if (lvl < 1) return Optional.empty();
			String ench = b.group(1).strip().toLowerCase(Locale.ROOT);
			String id = ULTIMATE.getOrDefault(ench, ench.replace("'", "").replace("-", "_").replace(' ', '_').toUpperCase(Locale.ROOT));
			return Optional.of("ENCHANTMENT_" + id + "_" + lvl);
		}
		Matcher g = GEM.matcher(n);
		if (g.matches()) return Optional.of(g.group(1).toUpperCase(Locale.ROOT) + "_" + g.group(2).toUpperCase(Locale.ROOT) + "_GEM");
		Matcher r = RUNE.matcher(n);
		if (r.matches()) {
			int lvl = level(r.group(2));
			if (lvl < 1) return Optional.empty();
			return Optional.of(r.group(1).strip().replace("'", "").replace(' ', '_').toUpperCase(Locale.ROOT) + ";" + lvl);
		}
		return Optional.empty();
	}

	/**
	 * G17: mögliche Preis-IDs für einen Slayer-Drop. Bosse schreiben Bücher ohne „Enchanted Book“ („Smite VII“), und Runen heißen je
	 * nach Preisquelle „ENCHANT_RUNE;1“ (moulberry) oder „ENCHANT_RUNE_1“ (hysky.de, so fragt es auch Skyblocker ab).
	 */
	public static List<String> priceIds(String name) {
		if (name == null) return List.of();
		Optional<String> id = guessId(name);
		if (id.isEmpty() && BARE.matcher(name.strip()).matches()) id = guessId("Enchanted Book (" + name.strip() + ")");
		return id.map(i -> i.contains("_RUNE;") ? List.of(i, i.replace(';', '_')) : List.of(i)).orElse(List.of());
	}

	static int level(String s) {
		if (s.chars().allMatch(Character::isDigit)) {
			try {
				return Integer.parseInt(s);
			} catch (NumberFormatException e) {
				return -1;
			}
		}
		for (int i = 1; i < ROMAN.length; i++) if (ROMAN[i].equals(s)) return i;
		return -1;
	}
}
