package dev.blazeutils.core.stats;

import java.util.ArrayList;
import java.util.List;

/**
 * C30/K13: Verläufe als Textzeile aus Blockzeichen. Für den DPS-Verlauf eines Kampfes werden Werte in
 * festen Zeitfenstern gesammelt (Mittelwert je Fenster); Phasengrenzen erscheinen als „│“.
 */
public final class Sparkline {
	private static final char[] BARS = {'▁', '▂', '▃', '▄', '▅', '▆', '▇', '█'};

	private Sparkline() {
	}

	/** Werte → Balken (0 = niedrigster Balken, Max = höchster). Negative Werte zählen als 0. */
	public static String of(List<Double> values) {
		double max = 0;
		for (double v : values) max = Math.max(max, v);
		StringBuilder b = new StringBuilder();
		for (double v : values) {
			int i = max <= 0 ? 0 : (int) Math.round(Math.max(0, v) / max * (BARS.length - 1));
			b.append(BARS[i]);
		}
		return b.toString();
	}

	/** Auf höchstens {@code width} Werte verdichten (Mittelwert je Gruppe). */
	public static List<Double> shrink(List<Double> values, int width) {
		if (values.size() <= width || width <= 0) return values;
		List<Double> out = new ArrayList<>();
		for (int i = 0; i < width; i++) {
			int a = (int) ((long) i * values.size() / width), z = (int) ((long) (i + 1) * values.size() / width);
			double s = 0;
			for (int k = a; k < z; k++) s += values.get(k);
			out.add(s / Math.max(1, z - a));
		}
		return out;
	}

	/**
	 * Sammelt Werte in Fenstern von {@code bucketMs} ab Kampfbeginn (Zeit relativ).
	 */
	public static final class Trace {
		private final long bucketMs;
		private final List<Double> buckets = new ArrayList<>();
		private final List<Integer> marks = new ArrayList<>();
		private double sum;
		private int n;
		private int current = -1;

		public Trace(long bucketMs) {
			this.bucketMs = bucketMs;
		}

		public void add(long tMs, double value) {
			if (tMs < 0) return;
			int idx = (int) (tMs / bucketMs);
			if (idx != current) {
				flush();
				while (buckets.size() < idx) buckets.add(0.0); // Lücken (z. B. Dämonenphase) = 0
				current = idx;
			}
			sum += value;
			n++;
		}

		private void flush() {
			if (current >= 0 && n > 0 && buckets.size() == current) buckets.add(sum / n);
			sum = 0;
			n = 0;
		}

		/** Phasengrenze bei Zeit t. */
		public void mark(long tMs) {
			if (tMs >= 0) marks.add((int) (tMs / bucketMs));
		}

		public List<Double> values() {
			flush();
			return new ArrayList<>(buckets);
		}

		public List<Integer> marks() {
			return new ArrayList<>(marks);
		}

		/** Kompakt für runs.json: Werte gerundet. */
		public int[] encode() {
			List<Double> v = values();
			int[] out = new int[v.size()];
			for (int i = 0; i < out.length; i++) out[i] = (int) Math.round(v.get(i));
			return out;
		}

		public void reset() {
			buckets.clear();
			marks.clear();
			sum = 0;
			n = 0;
			current = -1;
		}
	}

	/** Balkenzeile mit „│“ an den markierten Fenstern. */
	public static String withMarks(List<Double> values, List<Integer> marks) {
		String bars = of(values);
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < bars.length(); i++) {
			if (marks.contains(i)) b.append('│');
			b.append(bars.charAt(i));
		}
		return b.toString();
	}
}
