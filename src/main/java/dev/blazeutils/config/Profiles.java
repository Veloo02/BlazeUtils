package dev.blazeutils.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A16 Einstellungs-Profile: Vorlagen für die Feature-Schalter (und bei „Streamer“ die Größe der Splits).
 * Der Fire-Pillar-Countdown (B6) und die Fadenkreuz-Markierung (B17) bleiben, wie der Nutzer sie eingestellt hat.
 * Zusätzlich ein eigenes Profil, das man speichern und wieder laden kann.
 */
public final class Profiles {
	public static final List<String> BUILT_IN = List.of("Standard", "Minimal", "Everything", "Carry", "Streamer");
	public static final String CUSTOM = "Custom";
	/** Werden von Profilen nie verändert (Wunsch des Nutzers bzw. Geschmackssache). */
	static final List<String> KEEP = List.of("B6", "B17");
	/** Minimal: nur Attunement, Phase (Boss-Panel) und große Warnungen. */
	/** Empfohlene Panels für „Standard“: Attunement, Boss, Dämonen, Splits, Spawn, Session. */
	public static final List<String> RECOMMENDED = List.of("B1", "B3", "B4", "C1", "H1", "C3");
	/** „Alles“ lässt diese aus: Kompakt-Doppel von Boss-/Spawn-Panel (würden sich überlappen) und Discord (Q6, sendet nach außen). */
	static final List<String> ALL_EXCEPT = List.of("B13", "H14", "Q6");
	static final List<String> MINIMAL_ON = List.of("B1", "B2", "B3", "I1", "G0", "B7", "B31", "E15", "E2");

	private Profiles() {
	}

	/** @return true, wenn es das Profil gibt (bzw. ein eigenes gespeichert ist) */
	public static boolean apply(BlazeConfig cfg, String name) {
		BlazeConfig def = BlazeConfig.defaults();
		Map<String, Boolean> next = new LinkedHashMap<>(def.features);
		switch (name) {
			case "Standard" -> RECOMMENDED.forEach(id -> next.put(id, true));
			case "Minimal" -> next.replaceAll((id, v) -> MINIMAL_ON.contains(id));
			case "Everything" -> next.replaceAll((id, v) -> !ALL_EXCEPT.contains(id));
			case "Carry" -> {
				RECOMMENDED.forEach(id -> next.put(id, true));
				next.put("J1", true);
				next.put("J3", true);
			}
			case "Streamer" -> RECOMMENDED.forEach(id -> next.put(id, true)); // wie Standard, nur größer (siehe unten)
			case CUSTOM -> {
				if (cfg.customProfile == null || cfg.customProfile.isEmpty()) return false;
				next.putAll(cfg.customProfile);
			}
			default -> {
				return false;
			}
		}
		for (String k : KEEP) next.remove(k);
		for (String k : KEEP) if (cfg.features.containsKey(k)) next.put(k, cfg.features.get(k));
		cfg.features.clear();
		cfg.features.putAll(next);
		// Streamer: große Splits und Session; beim Wechsel weg von Streamer wieder Standardgröße
		if ("Streamer".equals(name)) {
			cfg.pos("splits").scale = 1.5f;
			cfg.pos("session").scale = 1.25f;
		} else if ("Streamer".equals(cfg.profile)) {
			cfg.pos("splits").scale = 1.0f;
			cfg.pos("session").scale = 1.0f;
		}
		cfg.profile = name;
		return true;
	}

	/** Aktuelle Schalter als eigenes Profil merken. */
	public static void saveCustom(BlazeConfig cfg) {
		cfg.customProfile = new LinkedHashMap<>(cfg.features);
		cfg.profile = CUSTOM;
	}
}
