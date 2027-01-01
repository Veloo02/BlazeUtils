package dev.blazeutils.core.attributes;

import dev.blazeutils.core.text.Text;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** U2: liest die Items im „Attribute Menu“. Die Zeilen stammen aus dem Dump des Nutzers vom 01.01.2027. */
public final class AttributeParser {
	private static final Pattern SOURCE = Pattern.compile("^Source: (.+) Shard \\(([A-Z]\\d{1,4})\\)$");
	private static final Pattern LEVEL = Pattern.compile("^Attribute Level: (\\d{1,2})( \\(MAX!\\))?$");
	/** „Syphon 54 shards to max!“, gesperrt „Syphon 96 more to max!“. Auch da ist es die ganze Zahl, das Freischalten zählt schon mit. */
	private static final Pattern TO_MAX = Pattern.compile("^Syphon ([\\d,]{1,7}) (?:shards?|more) to max!$");
	private static final Pattern NEXT_LEVEL = Pattern.compile("^Syphon ([\\d,]{1,7}) shards? to (?:unlock|level up)!$");
	private static final String NOT_SYPHONABLE = "This Shard cannot be Syphoned!";
	private static final Pattern TOTALS = Pattern.compile("^Attributes (Found|Maxed): ([\\d,]{1,7})/([\\d,]{1,7})$");
	private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

	/** Gegenprobe aus dem Kopf des Menüs: „Attributes Found: 299/325“, „Attributes Maxed: 280/325“. */
	public record Totals(int found, int maxed, int total) {
	}

	private AttributeParser() {
	}

	/** @return null, wenn das Item kein Attribut ist, das man leveln kann */
	public static Attribute parse(MenuItem item, long now) {
		String shard = null, id = null;
		int level = 0, toMax = -1, next = -1;
		boolean max = false;
		for (String raw : item.lore()) {
			String line = Text.clean(raw);
			if (line.equals(NOT_SYPHONABLE)) return null;
			Matcher m;
			if ((m = SOURCE.matcher(line)).matches()) {
				shard = m.group(1);
				id = m.group(2);
			} else if ((m = LEVEL.matcher(line)).matches()) {
				level = Integer.parseInt(m.group(1));
				max = m.group(2) != null;
			} else if ((m = TO_MAX.matcher(line)).matches()) {
				toMax = number(m.group(1));
			} else if ((m = NEXT_LEVEL.matcher(line)).matches()) {
				next = number(m.group(1));
			}
		}
		ShardRarity rarity = id == null ? null : ShardRarity.ofId(id);
		if (rarity == null || level > ShardRarity.MAX_LEVEL) return null;
		int missing;
		if (max || level == ShardRarity.MAX_LEVEL) missing = 0;
		else if (toMax >= 0) missing = toMax;
		else if (next >= 0) missing = next + rarity.toMax(level + 1);
		else missing = rarity.toMax(level);
		return new Attribute(id, shard, attributeName(Text.clean(item.name()), level), level, missing, now);
	}

	/** „Nature Elemental IV“ auf Level 4 → „Nature Elemental“ */
	private static String attributeName(String title, int level) {
		String roman = " " + ROMAN[level];
		return level > 0 && title.endsWith(roman) ? title.substring(0, title.length() - roman.length()) : title;
	}

	/** @return null, wenn die Zahlen nicht in diesem Item stehen */
	public static Totals totals(MenuItem item) {
		int found = -1, maxed = -1, total = -1;
		for (String raw : item.lore()) {
			Matcher m = TOTALS.matcher(Text.clean(raw));
			if (!m.matches()) continue;
			if (m.group(1).equals("Found")) found = number(m.group(2));
			else maxed = number(m.group(2));
			total = number(m.group(3));
		}
		return found < 0 || maxed < 0 ? null : new Totals(found, maxed, total);
	}

	private static int number(String digits) {
		return Integer.parseInt(digits.replace(",", ""));
	}
}
