package dev.blazeutils.core.stats;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** C24: Ø Kill-Zeit nach Tageszeit und Wochentag → „Du bist abends 8 % schneller“. */
public final class Heatmap {
	public record Entry(long dateMillis, long totalMs) {
	}

	/** 0 Nacht (0–6), 1 Morgen (6–12), 2 Nachmittag (12–18), 3 Abend (18–24). */
	public static final String[] DAYPARTS = {"at night", "in the morning", "in the afternoon", "in the evening"};
	public static final String[] WEEKDAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
	/** Mindestanzahl Runs je Gruppe, damit sie zählt. */
	public static final int MIN_RUNS = 5;

	private final long[][] sum = new long[7][24];
	private final int[][] count = new int[7][24];
	private long total;
	private int n;

	public static Heatmap of(List<Entry> entries, ZoneId zone) {
		Heatmap h = new Heatmap();
		for (Entry e : entries) {
			if (e.totalMs() <= 0) continue;
			LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(e.dateMillis()), zone);
			int d = t.getDayOfWeek().getValue() - 1, hr = t.getHour();
			h.sum[d][hr] += e.totalMs();
			h.count[d][hr]++;
			h.total += e.totalMs();
			h.n++;
		}
		return h;
	}

	public double overallMean() {
		return n == 0 ? Double.NaN : total / (double) n;
	}

	/** Ø je Tageszeit (4 Werte), NaN bei zu wenig Runs. */
	public double[] daypartMeans() {
		double[] out = new double[4];
		for (int p = 0; p < 4; p++) {
			long s = 0;
			int c = 0;
			for (int d = 0; d < 7; d++) for (int hr = p * 6; hr < p * 6 + 6; hr++) {
				s += sum[d][hr];
				c += count[d][hr];
			}
			out[p] = c < MIN_RUNS ? Double.NaN : s / (double) c;
		}
		return out;
	}

	/** Ø je Wochentag (7 Werte), NaN bei zu wenig Runs. */
	public double[] weekdayMeans() {
		double[] out = new double[7];
		for (int d = 0; d < 7; d++) {
			long s = 0;
			int c = 0;
			for (int hr = 0; hr < 24; hr++) {
				s += sum[d][hr];
				c += count[d][hr];
			}
			out[d] = c < MIN_RUNS ? Double.NaN : s / (double) c;
		}
		return out;
	}

	/** Prozent schneller (+) / langsamer (−) als der Gesamtschnitt. */
	public static double percentFaster(double groupMean, double overall) {
		if (Double.isNaN(groupMean) || Double.isNaN(overall) || overall <= 0) return Double.NaN;
		return (overall - groupMean) / overall * 100.0;
	}

	/** Satz zur besten Tageszeit, null bei zu wenig Daten oder unter 2 % Unterschied. */
	public String insight() {
		double overall = overallMean();
		double[] p = daypartMeans();
		int best = -1;
		double bestPct = 0;
		int groups = 0;
		for (int i = 0; i < 4; i++) {
			double pct = percentFaster(p[i], overall);
			if (Double.isNaN(pct)) continue;
			groups++;
			if (best < 0 || pct > bestPct) {
				best = i;
				bestPct = pct;
			}
		}
		if (groups < 2 || best < 0 || bestPct < 2) return null;
		return String.format(Locale.ROOT, "You are %2$.0f %% faster %1$s than on average", DAYPARTS[best], bestPct);
	}

	public int runs() {
		return n;
	}

	/** Zeilen für das Menü: „abends  2:41.3  (+4 %)“. */
	public List<String> lines(java.util.function.LongFunction<String> fmt) {
		List<String> out = new ArrayList<>();
		double overall = overallMean();
		double[] p = daypartMeans();
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < 4; i++) {
			if (Double.isNaN(p[i])) continue;
			if (b.length() > 0) b.append("   ·   ");
			b.append(DAYPARTS[i]).append(' ').append(fmt.apply(Math.round(p[i])))
					.append(String.format(Locale.ROOT, " (%+.0f %%)", percentFaster(p[i], overall)));
		}
		if (b.length() > 0) out.add(b.toString());
		double[] w = weekdayMeans();
		b.setLength(0);
		for (int i = 0; i < 7; i++) {
			if (Double.isNaN(w[i])) continue;
			if (b.length() > 0) b.append("   ·   ");
			b.append(WEEKDAYS[i]).append(' ').append(fmt.apply(Math.round(w[i])));
		}
		if (b.length() > 0) out.add(b.toString());
		return out;
	}
}
