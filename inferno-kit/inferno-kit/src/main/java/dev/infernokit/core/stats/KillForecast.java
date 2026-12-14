package dev.infernokit.core.stats;

/**
 * B15: „Kill in ~0:44“ = Rest-HP ÷ DPS + erwartete Dauer der noch kommenden Dämonenphasen.
 * Geglättet: der angezeigte Wert ändert sich höchstens um {@link #MAX_SLEW} Sekunden pro Sekunde.
 */
public final class KillForecast {
	public static final double MAX_SLEW = 2.0;
	public static final long MIN_FIGHT_MS = 5_000;

	private double shownMs = -1;
	private long lastAt = -1;

	/** Rohwert in ms, -1 wenn keine Prognose möglich. */
	public static long raw(long hpLeft, double dps, long pendingDemonMs) {
		if (hpLeft <= 0) return 0;
		if (dps <= 0) return -1;
		return Math.round(hpLeft / dps * 1000.0) + Math.max(0, pendingDemonMs);
	}

	/**
	 * Geglätteter Wert. {@code fightMs} = Kampfdauer bisher; vorher -1.
	 * Läuft zwischen den Aufrufen auch von selbst runter (die Zeit vergeht ja).
	 */
	public long update(long now, long fightMs, long rawMs) {
		if (fightMs < MIN_FIGHT_MS || rawMs < 0) {
			if (rawMs < 0) {
				shownMs = -1;
				lastAt = -1;
			}
			return -1;
		}
		if (shownMs < 0 || lastAt < 0) {
			shownMs = rawMs;
		} else {
			double dt = Math.max(0, now - lastAt);
			double expected = shownMs - dt;           // ohne neue Info: Uhr läuft weiter
			double maxStep = MAX_SLEW * dt;
			double diff = rawMs - expected;
			shownMs = expected + Math.max(-maxStep, Math.min(maxStep, diff));
		}
		lastAt = now;
		shownMs = Math.max(0, shownMs);
		return Math.round(shownMs);
	}

	/**
	 * Ø-Dauer eines Abschnitts aus der Historie (kumulierte Enden wie {@code Run#segmentEnds()}).
	 * Nur vollständige Paare zählen; ohne Daten {@code fallbackMs}.
	 */
	public static long averageSegmentMs(java.util.List<long[]> history, int idx, long fallbackMs) {
		long sum = 0;
		int n = 0;
		for (long[] e : history) {
			if (e == null || idx <= 0 || idx >= e.length || e[idx] < 0 || e[idx - 1] < 0) continue;
			long d = e[idx] - e[idx - 1];
			if (d <= 0 || d > 120_000) continue;   // Ausreißer (AFK, Lag) ignorieren
			sum += d;
			n++;
		}
		return n == 0 ? fallbackMs : sum / n;
	}

	/** B33: Trefferquote 0..1, NaN ohne Daten. */
	public static double accuracy(int correct, int wrong) {
		int all = correct + wrong;
		return all == 0 ? Double.NaN : correct / (double) all;
	}

	public void reset() {
		shownMs = -1;
		lastAt = -1;
	}
}
