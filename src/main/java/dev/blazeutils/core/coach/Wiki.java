package dev.blazeutils.core.coach;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** M9: Link ins offizielle Hypixel-Wiki (öffnet sich erst nach Klick und Minecraft-Rückfrage). */
public final class Wiki {
	public static final String BASE = "https://wiki.hypixel.net/";

	private Wiki() {
	}

	/** „inferno demonlord“ → https://wiki.hypixel.net/Inferno_Demonlord */
	public static String url(String term) {
		String t = term == null ? "" : term.strip().replaceAll("\\s+", " ");
		if (t.isEmpty()) return BASE + "Inferno_Demonlord";
		StringBuilder b = new StringBuilder();
		for (String w : t.split(" ")) {
			if (b.length() > 0) b.append('_');
			b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
		}
		return BASE + URLEncoder.encode(b.toString(), StandardCharsets.UTF_8).replace("%27", "'");
	}

	/** M10: Neuling-Erklärung zum Attunement (welche Dolch-Linie). */
	public static String attunementHint(dev.blazeutils.core.model.Attunement a) {
		if (a == dev.blazeutils.core.model.Attunement.IMMUNE) return "IMMUNE = no damage possible right now";
		return dev.blazeutils.core.model.DaggerLine.forAttunement(a)
				.map(l -> a.name() + " = " + (l == dev.blazeutils.core.model.DaggerLine.TWILIGHT ? "Twilight" : "Firedust") + " line")
				.orElse(a.name());
	}
}
