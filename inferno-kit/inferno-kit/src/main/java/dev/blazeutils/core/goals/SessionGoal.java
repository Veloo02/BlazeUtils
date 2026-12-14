package dev.blazeutils.core.goals;

/** L3: Session-Ziel (z. B. 50 Bosse) mit Fortschritt und Restzeit-Schätzung. */
public final class SessionGoal {
	private SessionGoal() {
	}

	/** Fortschritt 0..1. */
	public static double progress(int kills, int goal) {
		if (goal <= 0) return 0;
		return Math.min(1.0, kills / (double) goal);
	}

	/** Geschätzte Restzeit in ms, -1 wenn unbekannt (zu wenig Daten) oder Ziel aus. */
	public static long etaMs(int kills, int goal, double killsPerHour) {
		if (goal <= 0) return -1;
		if (kills >= goal) return 0;
		if (killsPerHour <= 0.01 || kills < 2) return -1;
		return Math.round((goal - kills) / killsPerHour * 3_600_000.0);
	}

	/** Genau beim Überschreiten der Grenze true (einmal pro Session). */
	public static boolean justReached(int killsBefore, int killsNow, int goal) {
		return goal > 0 && killsBefore < goal && killsNow >= goal;
	}
}
