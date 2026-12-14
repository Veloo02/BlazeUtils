package dev.blazeutils.core.stats;

import java.util.List;

/**
 * C5 Dolch-Disziplin: Auswertung der falschen Treffer (S24/S25) über mehrere Runs.
 * Zeigt, in welchem Abschnitt man am häufigsten falsch schlägt und ob man besser wird.
 */
public final class DaggerDiscipline {
	private DaggerDiscipline() {
	}

	/** Verlauf: Ø der letzten {@code window} Runs gegen Ø der {@code window} Runs davor. */
	public record Trend(double recent, double before) {
		/** Negativ = weniger falsche Treffer als vorher (besser). NaN ohne genug Daten. */
		public double change() {
			return recent - before;
		}

		public boolean improving() {
			return !Double.isNaN(change()) && change() < -0.05;
		}
	}

	/**
	 * Ø falsche Treffer je Abschnitt. Einträge ohne Aufteilung (null, alte Daten) zählen nicht mit.
	 *
	 * @return Länge {@code segments}, NaN wo keine Daten vorliegen
	 */
	public static double[] perSegmentMean(List<int[]> bySegment, int segments) {
		double[] sum = new double[segments];
		int n = 0;
		for (int[] row : bySegment) {
			if (row == null) continue;
			n++;
			for (int i = 0; i < segments && i < row.length; i++) sum[i] += row[i];
		}
		for (int i = 0; i < segments; i++) sum[i] = n == 0 ? Double.NaN : sum[i] / n;
		return sum;
	}

	/** Abschnitt mit dem höchsten Ø (nur wenn er über 0 liegt), sonst -1. */
	public static int worstSegment(double[] means) {
		int worst = -1;
		for (int i = 0; i < means.length; i++) {
			if (Double.isNaN(means[i]) || means[i] <= 0) continue;
			if (worst < 0 || means[i] > means[worst]) worst = i;
		}
		return worst;
	}

	/** @param wrongHits chronologisch (ältester zuerst) */
	public static Trend trend(List<Integer> wrongHits, int window) {
		int n = wrongHits.size();
		if (window <= 0 || n < 2 * window) return new Trend(Double.NaN, Double.NaN);
		return new Trend(mean(wrongHits, n - window, n), mean(wrongHits, n - 2 * window, n - window));
	}

	private static double mean(List<Integer> l, int from, int to) {
		double s = 0;
		for (int i = from; i < to; i++) s += l.get(i);
		return s / (to - from);
	}
}
