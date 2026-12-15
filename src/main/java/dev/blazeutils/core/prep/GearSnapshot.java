package dev.blazeutils.core.prep;

import java.util.ArrayList;
import java.util.List;

/**
 * E16: Ausrüstung beim Kill (Hand, Helm, Brust, Hose, Schuhe, Pet) – nur Namen, nichts wird verändert.
 * Die Signatur „Brustpanzer · Pet“ dient als automatischer Setup-Tag für den Vergleich (C22).
 */
public final class GearSnapshot {
	public static final int HAND = 0, HEAD = 1, CHEST = 2, LEGS = 3, FEET = 4, PET = 5;
	private static final String[] LABELS = {"Hand", "Helm", "Brust", "Hose", "Schuhe", "Pet"};

	private GearSnapshot() {
	}

	/** Sterne, Rahmen-Symbole und doppelte Leerzeichen entfernen. */
	public static String tidy(String name) {
		if (name == null) return "";
		return name.replaceAll("[✪✦⚚➊➋➌➍➎◆]", "").replaceAll("\\s+", " ").strip();
	}

	/** Liste in fester Reihenfolge (fehlend = „“). */
	public static List<String> of(String hand, String head, String chest, String legs, String feet, String pet) {
		List<String> out = new ArrayList<>(6);
		for (String s : new String[]{hand, head, chest, legs, feet, pet}) out.add(tidy(s));
		return out;
	}

	/** Automatischer Setup-Name, leer wenn nichts bekannt. */
	public static String signature(List<String> gear) {
		if (gear == null || gear.size() < 6) return "";
		String chest = gear.get(CHEST), pet = gear.get(PET);
		if (chest.isEmpty() && pet.isEmpty()) return "";
		if (chest.isEmpty()) return pet;
		if (pet.isEmpty()) return chest;
		return chest + " · " + pet;
	}

	/** Anzeigezeile „Hand: … · Brust: … · Pet: …“ (leere Teile weg). */
	public static String describe(List<String> gear) {
		if (gear == null) return "";
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < gear.size() && i < LABELS.length; i++) {
			if (gear.get(i) == null || gear.get(i).isEmpty()) continue;
			if (b.length() > 0) b.append(" · ");
			b.append(LABELS[i]).append(": ").append(gear.get(i));
		}
		return b.toString();
	}
}
