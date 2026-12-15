package dev.blazeutils.core.prep;

import dev.blazeutils.core.model.DaggerLine;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** E7: höchste besessene Stufe je Dolch-Linie (aus Inventar-Itemnamen) und die nächste Stufe. */
public final class DaggerTiers {
	private DaggerTiers() {
	}

	/** Linie → höchste Stufe 1..3 (fehlende Linie = nicht enthalten). */
	public static Map<DaggerLine, Integer> owned(List<String> cleanedNames) {
		Map<DaggerLine, Integer> out = new EnumMap<>(DaggerLine.class);
		for (String n : cleanedNames) {
			if (n == null || n.isEmpty()) continue;
			for (DaggerLine line : DaggerLine.values()) {
				for (int i = 0; i < line.itemNames.size(); i++) {
					if (n.contains(line.itemNames.get(i))) out.merge(line, i + 1, Math::max);
				}
			}
		}
		return out;
	}

	/** Anzeigezeile, z. B. „Twilight-Linie: Mawdredge Dagger (2/3) → nächste: Deathripper Dagger“. */
	public static String describe(DaggerLine line, int tier) {
		String name = line == DaggerLine.TWILIGHT ? "Twilight" : "Firedust";
		if (tier <= 0) return name + "-Linie: keiner gesehen";
		String has = line.itemNames.get(tier - 1);
		String next = tier < line.itemNames.size() ? " → nächste: " + line.itemNames.get(tier) : " (höchste Stufe)";
		return name + "-Linie: " + has + " (" + tier + "/" + line.itemNames.size() + ")" + next;
	}
}
