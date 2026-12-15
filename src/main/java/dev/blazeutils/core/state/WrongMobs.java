package dev.blazeutils.core.state;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * H10: Combat-XP kommt (Actionbar „+28.5 Combat (…)“, S44b ❓), aber der Quest-Fortschritt in der Sidebar
 * bewegt sich nicht → „Diese Mobs zählen nicht für deine Blaze-Quest“. Einmal pro Quest.
 */
public final class WrongMobs {
	/** So viele Combat-XP-Gewinne ohne Sidebar-Fortschritt lösen den Hinweis aus. */
	public static final int THRESHOLD = 5;
	private static final Pattern COMBAT = Pattern.compile("\\+([0-9][0-9,]*(?:\\.[0-9]+)?) Combat \\(");

	private long lastProgress = -1;
	private int gainsWithoutProgress;
	private boolean warned;
	private String lastBar = "";

	/** Combat-XP-Gewinn aus der Actionbar (ohne §-Codes); gleiche Zeile mehrfach zählt nur einmal. */
	public static Optional<Double> combatGain(String actionBar) {
		if (actionBar == null) return Optional.empty();
		Matcher m = COMBAT.matcher(actionBar);
		if (!m.find()) return Optional.empty();
		try {
			return Optional.of(Double.parseDouble(m.group(1).replace(",", "")));
		} catch (NumberFormatException e) {
			return Optional.empty();
		}
	}

	/** Sidebar-Fortschritt (XP der Quest) in der Spawnphase. */
	public void onProgress(long xp) {
		if (xp < 0) return;
		if (xp != lastProgress) gainsWithoutProgress = 0;
		lastProgress = xp;
	}

	/** Actionbar-Zeile; true = jetzt Hinweis zeigen. */
	public boolean onActionBar(String cleaned, boolean spawnPhase) {
		if (!spawnPhase || warned || cleaned == null || cleaned.equals(lastBar)) {
			lastBar = cleaned == null ? "" : cleaned;
			return false;
		}
		lastBar = cleaned;
		if (combatGain(cleaned).isEmpty()) return false;
		if (lastProgress < 0) return false;
		if (++gainsWithoutProgress >= THRESHOLD) {
			warned = true;
			return true;
		}
		return false;
	}

	public void reset() {
		lastProgress = -1;
		gainsWithoutProgress = 0;
		warned = false;
		lastBar = "";
	}
}
