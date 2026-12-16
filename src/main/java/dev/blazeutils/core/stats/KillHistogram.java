package dev.blazeutils.core.stats;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** C33: Verteilung der eigenen Kill-Zeiten als Textbalken, dazu Median, 90-%-Wert und Platzierung des letzten Kills. */
public final class KillHistogram {
	public record Bucket(long fromMs, long toMs, int count, String bar) {
	}

	/** Mögliche Klassenbreiten; gewählt wird die kleinste, die höchstens {@link #MAX_BUCKETS} Balken ergibt. */
	static final long[] WIDTHS = {2_000, 5_000, 10_000, 15_000, 30_000, 60_000, 120_000, 300_000};
	public static final int MAX_BUCKETS = 8;
	public static final int MIN_RUNS = 5;
	public static final int BAR = 16;

	private KillHistogram() {
	}

	/** Balken von der schnellsten bis zur langsamsten Klasse; leer bei weniger als {@link #MIN_RUNS} Zeiten. */
	public static List<Bucket> of(long[] killMs) {
		long[] v = valid(killMs);
		List<Bucket> out = new ArrayList<>();
		if (v.length < MIN_RUNS) return out;
		long min = v[0], max = v[v.length - 1];
		long w = WIDTHS[WIDTHS.length - 1];
		for (long cand : WIDTHS) {
			if ((max / cand) - (min / cand) + 1 <= MAX_BUCKETS) {
				w = cand;
				break;
			}
		}
		long start = (min / w) * w;
		int n = (int) ((max / w) - (min / w) + 1);
		int[] counts = new int[n];
		for (long x : v) counts[(int) ((x - start) / w)]++;
		int peak = Arrays.stream(counts).max().orElse(1);
		for (int i = 0; i < n; i++) {
			int len = counts[i] == 0 ? 0 : Math.max(1, Math.round(counts[i] * (float) BAR / peak));
			out.add(new Bucket(start + i * w, start + (i + 1) * w, counts[i], "█".repeat(len)));
		}
		return out;
	}

	/** C36: Standardabweichung der Kill-Zeiten in ms; −1 bei weniger als {@link #MIN_RUNS} Kills. */
	public static long spreadMs(long[] killMs) {
		long[] v = valid(killMs);
		if (v.length < MIN_RUNS) return -1;
		double mean = 0;
		for (long x : v) mean += x;
		mean /= v.length;
		double sq = 0;
		for (long x : v) sq += (x - mean) * (x - mean);
		return Math.round(Math.sqrt(sq / v.length));
	}

	/** C36: Einordnung der Schwankung relativ zum Median (Variationskoeffizient). */
	public static String consistency(long[] killMs) {
		long sd = spreadMs(killMs), med = percentile(killMs, 0.5);
		if (sd < 0 || med <= 0) return "";
		double cv = sd / (double) med;
		return cv < 0.05 ? "very consistent" : cv < 0.10 ? "konstant" : cv < 0.20 ? "schwankend" : "very inconsistent";
	}

	/** p-Quantil (0–1) nach dem Nearest-Rank-Verfahren; −1 ohne Daten. */
	public static long percentile(long[] killMs, double p) {
		long[] v = valid(killMs);
		if (v.length == 0) return -1;
		int rank = (int) Math.ceil(Math.max(0, Math.min(1, p)) * v.length);
		return v[Math.max(0, rank - 1)];
	}

	/** Anteil (0–100) der anderen Kills, die langsamer waren als {@code ms}; −1 bei zu wenig Daten. */
	public static int fasterThanPercent(long[] killMs, long ms) {
		long[] v = valid(killMs);
		if (v.length < 2 || ms <= 0) return -1;
		int slower = 0, others = 0;
		boolean skipped = false;
		for (long x : v) {
			if (!skipped && x == ms) { // den Kill selbst nicht mitzählen
				skipped = true;
				continue;
			}
			others++;
			if (x > ms) slower++;
		}
		return others == 0 ? -1 : Math.round(slower * 100f / others);
	}

	private static long[] valid(long[] killMs) {
		if (killMs == null) return new long[0];
		return Arrays.stream(killMs).filter(x -> x > 0).sorted().toArray();
	}
}
