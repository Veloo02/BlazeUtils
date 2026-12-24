package dev.blazeutils.core.splits;

import java.util.Arrays;
import java.util.List;

/** C9: Wogegen die Splits verglichen werden. Liefert kumulierte Ziel-Enden (wie {@code Run#segmentEnds()}), -1 = unbekannt. */
public final class SplitCompare {
	public enum Mode {
		PB("PB"), SUM_OF_BEST("SoB"), AVERAGE_10("Avg10");

		public final String label;

		Mode(String label) {
			this.label = label;
		}

		public Mode next() {
			return values()[(ordinal() + 1) % values().length];
		}
	}

	private SplitCompare() {
	}

	public static long[] target(Mode mode, SplitRecords rec, List<long[]> recentKilledEnds, int segments) {
		return switch (mode) {
			case PB -> padded(rec.pbEnds, segments);
			case SUM_OF_BEST -> cumulative(padded(rec.bestSegments, segments));
			case AVERAGE_10 -> average(recentKilledEnds, segments, 10);
		};
	}

	/** Δ am Ende von Abschnitt i gegen ein Ziel, oder null. */
	public static Long delta(long[] runEnds, long[] target, int i) {
		if (i < 0 || i >= runEnds.length || i >= target.length || runEnds[i] < 0 || target[i] < 0) return null;
		return runEnds[i] - target[i];
	}

	/** Live-Δ im laufenden Abschnitt, nur wenn schon hinter dem Ziel. */
	public static Long liveDelta(long[] target, int current, long elapsed) {
		if (current < 0 || current >= target.length || target[current] < 0) return null;
		long d = elapsed - target[current];
		return d > 0 ? d : null;
	}

	public static long total(long[] target) {
		return target.length == 0 ? -1 : target[target.length - 1];
	}

	static long[] cumulative(long[] durations) {
		long[] out = new long[durations.length];
		long sum = 0;
		boolean ok = true;
		for (int i = 0; i < durations.length; i++) {
			ok = ok && durations[i] >= 0;
			sum += Math.max(0, durations[i]);
			out[i] = ok ? sum : -1;
		}
		return out;
	}

	static long[] average(List<long[]> ends, int segments, int last) {
		long[] sum = new long[segments];
		int[] n = new int[segments];
		int from = Math.max(0, ends.size() - last);
		for (long[] e : ends.subList(from, ends.size())) {
			for (int i = 0; i < segments && i < e.length; i++) {
				if (e[i] >= 0) {
					sum[i] += e[i];
					n[i]++;
				}
			}
		}
		long[] out = new long[segments];
		for (int i = 0; i < segments; i++) out[i] = n[i] == 0 ? -1 : sum[i] / n[i];
		return out;
	}

	private static long[] padded(long[] a, int segments) {
		long[] out = Arrays.copyOf(a, segments);
		for (int i = a.length; i < segments; i++) out[i] = -1;
		return out;
	}
}
