package dev.blazeutils.core.prep;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * E8: aktives Pet aus dem Chat (S47 ❓): „You summoned your Phoenix!“, „You despawned your Phoenix!“,
 * „Autopet equipped your [Lvl 100] Subzero Wisp! VIEW RULE“. Hinweis, wenn beim Quest-Start ein anderes
 * als das Wunsch-Pet aktiv ist. Nur Anzeige.
 */
public final class PetCheck {
	private static final Pattern SUMMON = Pattern.compile("^You summoned your (.+?)!$");
	private static final Pattern DESPAWN = Pattern.compile("^You despawned your (.+?)!$");
	private static final Pattern AUTOPET = Pattern.compile("^Autopet equipped your (?:\\[Lvl \\d+\\] )?(.+?)!(?: VIEW RULE)?$");
	private static final Pattern SKIN = Pattern.compile("\\s*✦$");

	private String active = "";
	private boolean known;

	/** Chatzeile (ohne §-Codes) auswerten; true, wenn sie ein Pet-Wechsel war. */
	public boolean onChat(String cleaned) {
		if (cleaned == null) return false;
		Matcher m;
		if ((m = SUMMON.matcher(cleaned)).find() || (m = AUTOPET.matcher(cleaned)).find()) {
			active = SKIN.matcher(m.group(1)).replaceAll("").strip();
			known = true;
			return true;
		}
		if (DESPAWN.matcher(cleaned).find()) {
			active = "";
			known = true;
			return true;
		}
		return false;
	}

	public boolean known() {
		return known;
	}

	/** Aktives Pet („“ = keins), nur gültig wenn {@link #known()}. */
	public String active() {
		return active;
	}

	/** Hinweistext, wenn das Wunsch-Pet (Teil des Namens, Groß/Klein egal) nicht aktiv ist; sonst leer. */
	public Optional<String> warning(String wish) {
		if (!known || wish == null || wish.isBlank()) return Optional.empty();
		String w = wish.strip().toLowerCase(Locale.ROOT);
		if (active.toLowerCase(Locale.ROOT).contains(w)) return Optional.empty();
		return Optional.of(active.isEmpty() ? "Kein Pet aktiv – " + wish.strip() + " beschwören?" : active + " aktiv – " + wish.strip() + " vergessen?");
	}
}
