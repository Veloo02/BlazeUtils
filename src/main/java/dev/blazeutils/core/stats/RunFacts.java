package dev.blazeutils.core.stats;

import java.util.List;

/**
 * Schlanke Sicht auf einen gespeicherten Run für Auswertungen in core/ (ohne Abhängigkeit von RecordStore).
 *
 * @param spawnMs Quest-Start → Spawn, −1 unbekannt
 * @param totalMs Quest-Start → Kill, −1 unbekannt
 * @param drops   „2x Item“-Texte
 * @param tag     C22: Setup-Tag, leer = keiner
 */
public record RunFacts(long dateMillis, String tier, boolean killed, long spawnMs, long totalMs, List<String> drops, String tag) {
	public RunFacts {
		drops = drops == null ? List.of() : drops;
		tag = tag == null ? "" : tag;
	}

	/** Itemname ohne Mengen-Präfix „2x “. */
	public static String itemName(String drop) {
		int i = drop.indexOf("x ");
		if (i > 0 && drop.substring(0, i).chars().allMatch(Character::isDigit)) return drop.substring(i + 2);
		return drop;
	}
}
