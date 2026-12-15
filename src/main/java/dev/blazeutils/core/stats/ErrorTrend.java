package dev.blazeutils.core.stats;

import java.util.ArrayList;
import java.util.List;

/** C34: falsche Treffer der letzten Kills – Verlauf und ob die jüngere Hälfte besser ist als die ältere. */
public final class ErrorTrend {
	public static final int WINDOW = 20;
	public static final int MIN_RUNS = 6;

	/**
	 * @param recent  Ø der jüngeren Hälfte
	 * @param earlier Ø der älteren Hälfte
	 * @param dir     −1 = weniger Fehler (besser), 0 = gleich (±15 % bzw. ±0,3), 1 = mehr Fehler
	 */
	public record Result(List<Double> values, double recent, double earlier, int dir) {
	}

	private ErrorTrend() {
	}

	/** @param wrongHits falsche Treffer je Kill, älteste zuerst; null bei weniger als {@link #MIN_RUNS} Kills. */
	public static Result of(List<Integer> wrongHits) {
		if (wrongHits == null || wrongHits.size() < MIN_RUNS) return null;
		List<Integer> w = wrongHits.subList(Math.max(0, wrongHits.size() - WINDOW), wrongHits.size());
		List<Double> v = new ArrayList<>();
		for (int x : w) v.add((double) Math.max(0, x));
		int half = v.size() / 2;
		double earlier = mean(v.subList(0, v.size() - half)), recent = mean(v.subList(v.size() - half, v.size()));
		double diff = recent - earlier;
		double tol = Math.max(0.3, earlier * 0.15);
		int dir = Math.abs(diff) <= tol ? 0 : diff < 0 ? -1 : 1;
		return new Result(v, recent, earlier, dir);
	}

	private static double mean(List<Double> v) {
		double s = 0;
		for (double x : v) s += x;
		return v.isEmpty() ? 0 : s / v.size();
	}
}
