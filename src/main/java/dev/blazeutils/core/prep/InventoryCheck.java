package dev.blazeutils.core.prep;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** E11 freie Inventarplätze, E12 Twilight Arrow Poison zählen. Eingabe: Itemnamen der 36 Slots (leer = "" oder null) und Mengen. */
public final class InventoryCheck {
	public static final String POISON = "twilight arrow poison";

	private InventoryCheck() {
	}

	public static int freeSlots(List<String> names) {
		int n = 0;
		for (String s : names) if (s == null || s.isEmpty()) n++;
		return n;
	}

	public static int poison(List<String> names, List<Integer> counts) {
		int n = 0;
		for (int i = 0; i < names.size() && i < counts.size(); i++) {
			String s = names.get(i);
			if (s != null && s.toLowerCase(Locale.ROOT).contains(POISON)) n += counts.get(i);
		}
		return n;
	}

	/** Checklisten-Punkte für das, was fehlt. minPoison ≤ 0 = Poison nicht prüfen. */
	public static List<String> missing(List<String> names, List<Integer> counts, int minFree, int minPoison) {
		List<String> out = new ArrayList<>();
		int free = freeSlots(names);
		if (minFree > 0 && free < minFree) out.add("Platz: " + free + "/" + minFree + " frei");
		if (minPoison > 0) {
			int p = poison(names, counts);
			if (p < minPoison) out.add("Poison: " + p + "/" + minPoison);
		}
		return out;
	}
}
