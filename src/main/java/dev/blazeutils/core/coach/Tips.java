package dev.blazeutils.core.coach;

import java.util.Map;
import java.util.Set;

/**
 * M5 Erstkontakt-Tipps (einmalig je Mechanik) und B34 Phasen-Tipps (einmal pro Kampf).
 * Gesehene Erstkontakt-Tipps merkt sich der Aufrufer (RecordStore).
 */
public final class Tips {
	public static final Map<String, String> FIRST_CONTACT = Map.of(
			"pillar", "Fire Pillar: 8 Treffer in 7 Sekunden – sonst trifft die Explosion alle!",
			"demons", "Dämonenphase: erst Quazii, dann Typhoeus – der andere ist immun.",
			"miniboss", "Miniboss! Er gibt extra Combat XP und Derelict Ashe.",
			"wrong", "Falsches Attunement: Dolch-Treffer im falschen Attunement machen fast keinen Schaden.",
			"firepits", "Fire Pits: nach der Warnung sofort zur Seite gehen.");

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
		if (phase == 0) return tier >= 2 ? "Dämonen haben Schilde – Dolch aufs angezeigte Attunement stellen." : "Erst Quazii, dann Typhoeus.";
		if (tier >= 3 && phase == 3) return "Letzte Phase: Fire Pits – in Bewegung bleiben.";
		if (tier >= 3 && phase == 2) return "ROFLcopter: aus Quaziis Strahl laufen, er heilt sich sonst.";
		if (tier >= 2 && phase == 1) return "Hellion Shield: nach 8 richtigen Treffern wechselt das Attunement.";
		return null;
	}
}
