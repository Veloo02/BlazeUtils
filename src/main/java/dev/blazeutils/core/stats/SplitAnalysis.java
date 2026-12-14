package dev.blazeutils.core.stats;

import dev.blazeutils.core.splits.SplitRecords;

import java.util.ArrayList;
import java.util.List;

/**
 * Zeitverlust-Analyse (C2): pro Abschnitt Ø, Bestwert, Streuung und der „größte Hebel“
 * (Abschnitt mit dem meisten Verbesserungspotenzial = Ø − Bestwert).
 */
public final class SplitAnalysis {
	public record Segment(String name, double meanMs, long bestMs, double stdDevMs, int samples) {
		/** Mögliche Ersparnis, wenn man den Bestwert immer erreichen würde. */
		public double potentialMs() {
			return bestMs < 0 || Double.isNaN(meanMs) ? 0 : meanMs - bestMs;
		}
	}

	public record Result(List<Segment> segments, int lever, double meanTotalMs, long bestTotalMs, int runs, double meanWrongHits) {
	}

	private SplitAnalysis() {
	}

	/**
	 * @param runEnds   kumulierte Abschnitts-Enden je Run (nur erfolgreiche Runs desselben Tiers)
	 * @param wrongHits falsche Treffer je Run (gleiche Reihenfolge, darf leer sein)
	 */
	public static Result analyze(List<String> names, List<long[]> runEnds, List<Integer> wrongHits) {
		List<long[]> durations = new ArrayList<>();
		for (long[] e : runEnds) durations.add(SplitRecords.durations(e));
		List<Segment> segs = new ArrayList<>();
		for (int i = 0; i < names.size(); i++) {
			long[] col = Stats.column(durations, i);
			int n = (int) java.util.Arrays.stream(col).filter(x -> x >= 0).count();
			segs.add(new Segment(names.get(i), Stats.mean(col), Stats.min(col), Stats.stdDev(col), n));
		}
		long[] totals = new long[runEnds.size()];
		for (int i = 0; i < runEnds.size(); i++) {
			long[] e = runEnds.get(i);
			totals[i] = e.length == 0 ? -1 : e[e.length - 1];
		}
		double wrong = wrongHits.isEmpty() ? Double.NaN : wrongHits.stream().mapToInt(Integer::intValue).average().orElse(Double.NaN);
		return new Result(segs, Stats.biggestLever(durations), Stats.mean(totals), Stats.min(totals), runEnds.size(), wrong);
	}
}
