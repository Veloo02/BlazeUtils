package dev.infernokit.core.stats;

import java.util.Arrays;
import java.util.List;

/** Kleine Statistik-Helfer für Session, Analyse und Prognosen (C2, C3, C6, C23, L8). */
public final class Stats {
	private Stats() {
	}

	public static double mean(long[] v) {
		long[] k = known(v);
		if (k.length == 0) return Double.NaN;
		double s = 0;
		for (long x : k) s += x;
		return s / k.length;
	}

	public static double median(long[] v) {
		long[] k = known(v);
		if (k.length == 0) return Double.NaN;
		Arrays.sort(k);
		int n = k.length;
		return n % 2 == 1 ? k[n / 2] : (k[n / 2 - 1] + k[n / 2]) / 2.0;
	}

	/** Stichproben-Standardabweichung. */
	public static double stdDev(long[] v) {
		long[] k = known(v);
		if (k.length < 2) return 0;
		double m = mean(k);
		double s = 0;
		for (long x : k) s += (x - m) * (x - m);
		return Math.sqrt(s / (k.length - 1));
	}

	public static long min(long[] v) {
		long[] k = known(v);
		return k.length == 0 ? -1 : Arrays.stream(k).min().getAsLong();
	}

	/** Konsistenz 0–100: 100 = alle gleich schnell, 0 = Streuung ≥ 20 % des Mittelwerts. */
	public static int consistency(long[] v) {
		double m = mean(v);
		if (Double.isNaN(m) || m <= 0) return 0;
		double cv = stdDev(v) / m;
		return (int) Math.round(100 * Math.max(0, 1 - cv * 5));
	}

	/** Bosse pro Stunde bei aktiver Spielzeit (Pausen schon abgezogen). */
	public static double perHour(long count, long activeMs) {
		return activeMs <= 0 ? 0 : count * 3_600_000.0 / activeMs;
	}

	/** Anzahl Bosse bis zum nächsten Level (aufgerundet). */
	public static long bossesUntil(long xpToNext, int xpPerBoss, double xpMultiplier) {
		double per = xpPerBoss * Math.max(1e-9, xpMultiplier);
		return xpToNext <= 0 ? 0 : (long) Math.ceil(xpToNext / per);
	}

	/** Stunden bis zum nächsten Level bei gegebener Rate. */
	public static double hoursUntil(long bosses, double bossesPerHour) {
		return bossesPerHour <= 0 ? Double.POSITIVE_INFINITY : bosses / bossesPerHour;
	}

	/**
	 * „Größter Hebel“ (C2): Abschnitt mit der größten Differenz zwischen Mittelwert und Bestwert.
	 *
	 * @param durationsPerRun Liste von Runs, je Run die Dauern der Abschnitte (-1 = unbekannt)
	 * @return Index des Abschnitts oder -1
	 */
	public static int biggestLever(List<long[]> durationsPerRun) {
		if (durationsPerRun.isEmpty()) return -1;
		int segments = durationsPerRun.get(0).length;
		int best = -1;
		double bestGap = 0;
		for (int s = 0; s < segments; s++) {
			long[] col = column(durationsPerRun, s);
			double m = mean(col);
			long b = min(col);
			if (Double.isNaN(m) || b < 0) continue;
			double gap = m - b;
			if (gap > bestGap) {
				bestGap = gap;
				best = s;
			}
		}
		return best;
	}

	public static long[] column(List<long[]> rows, int index) {
		long[] c = new long[rows.size()];
		for (int i = 0; i < rows.size(); i++) {
			long[] r = rows.get(i);
			c[i] = index < r.length ? r[index] : -1;
		}
		return c;
	}

	private static long[] known(long[] v) {
		return Arrays.stream(v).filter(x -> x >= 0).toArray();
	}
}
