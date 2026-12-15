package dev.blazeutils.core.model;

import java.util.List;
import java.util.Optional;

/**
 * Die zwei Blaze-Slayer-Dolch-Linien (Quelle: SkyHanni BlazeSlayerDaggerHelper, Wiki).
 * Jede Linie kann zwischen genau zwei Attunements umschalten.
 */
public enum DaggerLine {
	TWILIGHT(Attunement.SPIRIT, Attunement.CRYSTAL, List.of("Twilight Dagger", "Mawdredge Dagger", "Deathripper Dagger")),
	FIREDUST(Attunement.ASHEN, Attunement.AURIC, List.of("Firedust Dagger", "Kindlebane Dagger", "Pyrochaos Dagger"));

	public final Attunement first;
	public final Attunement second;
	/** Itemnamen der Stufen, aufsteigend. */
	public final List<String> itemNames;

	DaggerLine(Attunement first, Attunement second, List<String> itemNames) {
		this.first = first;
		this.second = second;
		this.itemNames = itemNames;
	}

	public boolean supports(Attunement attunement) {
		return attunement == first || attunement == second;
	}

	/** Linie, die das Attunement treffen kann (IMMUNE → leer). */
	public static Optional<DaggerLine> forAttunement(Attunement attunement) {
		for (DaggerLine line : values()) {
			if (line.supports(attunement)) return Optional.of(line);
		}
		return Optional.empty();
	}

	/** Erkennt einen Dolch am (bereinigten) Itemnamen, z. B. „✦ Heroic Pyrochaos Dagger ✪✪“. */
	public static Optional<DaggerLine> fromItemName(String cleanedName) {
		if (cleanedName == null) return Optional.empty();
		for (DaggerLine line : values()) {
			for (String n : line.itemNames) {
				if (cleanedName.contains(n)) return Optional.of(line);
			}
		}
		return Optional.empty();
	}

	/** B40: Hotbar-Slot (0–8) mit einem Dolch der Linie, die das Attunement trifft; -1 = keiner/IMMUNE. */
	public static int slotFor(java.util.List<String> hotbarNames, Attunement boss) {
		if (boss == null) return -1;
		Optional<DaggerLine> want = forAttunement(boss);
		if (want.isEmpty() || hotbarNames == null) return -1;
		for (int i = 0; i < hotbarNames.size() && i < 9; i++) {
			if (fromItemName(hotbarNames.get(i)).filter(l -> l == want.get()).isPresent()) return i;
		}
		return -1;
	}

	/** Ergebnis von {@link #check}. */
	public enum Check { NO_DAGGER, CORRECT, SWITCH_ATTUNEMENT, OTHER_DAGGER, BOSS_IMMUNE, UNKNOWN }

	/**
	 * Dolch-Helfer (B2/B17): passt der gehaltene Dolch zum Attunement des Bosses?
	 *
	 * @param heldItemName bereinigter Name des Items in der Hand
	 * @param loreLines    bereinigte Lore-Zeilen (für „Attuned: …“, S33)
	 * @param boss         Attunement des Bosses (null = unbekannt)
	 */
	public static Check check(String heldItemName, java.util.List<String> loreLines, Attunement boss) {
		Optional<DaggerLine> line = fromItemName(heldItemName);
		if (line.isEmpty()) return Check.NO_DAGGER;
		if (boss == null) return Check.UNKNOWN;
		if (boss == Attunement.IMMUNE) return Check.BOSS_IMMUNE;
		if (!line.get().supports(boss)) return Check.OTHER_DAGGER;
		Optional<Attunement> attuned = attunedFromLore(loreLines);
		if (attuned.isEmpty()) return Check.UNKNOWN;
		return attuned.get() == boss ? Check.CORRECT : Check.SWITCH_ATTUNEMENT;
	}

	/** Liest „Attuned: Auric“ aus der Lore (S33). */
	public static Optional<Attunement> attunedFromLore(java.util.List<String> loreLines) {
		if (loreLines == null) return Optional.empty();
		for (String l : loreLines) {
			int i = l.indexOf("Attuned:");
			if (i < 0) continue;
			String rest = l.substring(i + "Attuned:".length()).strip();
			int space = rest.indexOf(' ');
			Optional<Attunement> a = Attunement.byName(space > 0 ? rest.substring(0, space) : rest);
			if (a.isPresent()) return a;
		}
		return Optional.empty();
	}

	/** Stufe 1–3 innerhalb der Linie, -1 wenn unbekannt. */
	public int stage(String cleanedName) {
		for (int i = 0; i < itemNames.size(); i++) {
			if (cleanedName != null && cleanedName.contains(itemNames.get(i))) return i + 1;
		}
		return -1;
	}
}
