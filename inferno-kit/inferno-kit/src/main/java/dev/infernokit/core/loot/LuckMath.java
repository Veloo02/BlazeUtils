package dev.infernokit.core.loot;

/** Wahrscheinlichkeiten für Drops (D5, D7). Chancen als Anteil 0..1. */
public final class LuckMath {
	private LuckMath() {
	}

	/** Wahrscheinlichkeit für mindestens einen Drop in {@code n} Versuchen. */
	public static double atLeastOne(double chance, long n) {
		if (chance <= 0 || n <= 0) return 0;
		if (chance >= 1) return 1;
		return 1 - Math.pow(1 - chance, n);
	}

	/** Erwartete Anzahl Drops. */
	public static double expected(double chance, long n) {
		return Math.max(0, chance) * Math.max(0, n);
	}

	/** Glücks-Index: tatsächliche / erwartete Drops (1 = normal). NaN, wenn nichts zu erwarten war. */
	public static double luckIndex(long actual, double expected) {
		return expected <= 0 ? Double.NaN : actual / expected;
	}

	/** Wie wahrscheinlich ist eine Trockenphase von mindestens {@code dry} Versuchen? */
	public static double dryStreakProbability(double chance, long dry) {
		if (chance <= 0) return 1;
		return Math.pow(1 - chance, Math.max(0, dry));
	}
}
