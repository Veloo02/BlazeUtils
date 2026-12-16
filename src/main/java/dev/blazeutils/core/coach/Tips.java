package dev.blazeutils.core.coach;

import java.util.Map;
import java.util.Set;

/**
 * M5 Erstkontakt-Tipps (einmalig je Mechanik) und B34 Phasen-Tipps (einmal pro Kampf).
 * Gesehene Erstkontakt-Tipps merkt sich der Aufrufer (RecordStore).
 */
public final class Tips {
	public static final Map<String, String> FIRST_CONTACT = Map.of(
			"pillar", "Fire Pillar: 8 hits in 7 seconds – otherwise the explosion hits everyone!",
			"demons", "Demon phase: Quazii first, then Typhoeus – the other one is immune.",
			"miniboss", "Miniboss! It gives extra Combat XP and Derelict Ashe.",
			"wrong", "Wrong attunement: dagger hits with the wrong attunement deal almost no damage.",
			"firepits", "Fire Pits: move aside right after the warning.");

	private Tips() {
	}

	/** M5: Tipp-Text, wenn noch nicht gesehen (und merkt ihn als gesehen), sonst null. */
	public static String firstContact(String key, Set<String> seen) {
		String t = FIRST_CONTACT.get(key);
		if (t == null || !seen.add(key)) return null;
		return t;
	}

	/** B34: kurzer Tipp für Tier und Phase (Phase 0 = Dämonen), null wenn keiner. */
	public static String phaseTip(int tier, int phase) {
		if (phase == 0) return tier >= 2 ? "Demons have shields – set your dagger to the shown attunement." : "Quazii first, then Typhoeus.";
		if (tier >= 3 && phase == 3) return "Last phase: Fire Pits – keep moving.";
		if (tier >= 3 && phase == 2) return "ROFLcopter: walk out of Quazii's beam, otherwise he heals.";
		if (tier >= 2 && phase == 1) return "Hellion Shield: the attunement changes after 8 correct hits.";
		return null;
	}
}
