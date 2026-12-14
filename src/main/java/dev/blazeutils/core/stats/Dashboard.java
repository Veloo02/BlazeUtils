package dev.blazeutils.core.stats;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * C31 Statistik-Dashboard: Kennzahlen über die ganze Run-Historie für die Menü-Startseite (N14).
 * Arbeitet auf {@link RunAnalytics.Entry} (chronologisch, ältester zuerst).
 */
public final class Dashboard {
	/** Runs je Tier für „Ø der letzten 20“ und die Konsistenz. */
	public static final int RECENT = 20;

	/** Kennzahlen eines Tiers. */
	public record TierCard(String tier, int kills, long meanRecentMs, long bestMs, double consistency) {
	}

	public record Summary(int totalKills, int totalRuns, double totalProfit, boolean hasProfit, int longestNoFailStreak,
						  String mostCommonFail, int mostCommonFailCount, List<TierCard> tiers) {
	}

	private Dashboard() {
	}

	public static Summary compute(List<RunAnalytics.Entry> entries) {
		int kills = 0, streak = 0, best = 0;
		double profit = 0;
		boolean hasProfit = false;
		Map<String, List<Long>> times = new LinkedHashMap<>();
		for (RunAnalytics.Entry e : entries) {
			if ("KILLED".equals(e.outcome())) {
				kills++;
				streak++;
				best = Math.max(best, streak);
				long total = total(e.segmentEnds());
				if (total > 0) times.computeIfAbsent(e.tier(), k -> new ArrayList<>()).add(total);
			} else if ("FAILED".equals(e.outcome())) {
				streak = 0;   // wie L5: nur echte Fails brechen die Serie, Abbrüche nicht
			}
			if (e.profit() != null) {
				profit += e.profit();
				hasProfit = true;
			}
		}
		String worst = null;
		int worstCount = 0;
		for (var r : RunAnalytics.failReasons(entries, null).entrySet()) {
			if (r.getValue() > worstCount) {
				worst = r.getKey();
				worstCount = r.getValue();
			}
		}
		List<TierCard> cards = new ArrayList<>();
		for (var t : times.entrySet()) {
			List<Long> all = t.getValue();
			List<Long> recent = all.subList(Math.max(0, all.size() - RECENT), all.size());
			cards.add(new TierCard(t.getKey(), all.size(), Math.round(mean(recent)),
					all.stream().mapToLong(Long::longValue).min().orElse(-1), consistency(recent)));
		}
		return new Summary(kills, entries.size(), profit, hasProfit, best, worst, worstCount, cards);
	}

	/**
	 * Konsistenz (C23) in Prozent: 100 − Variationskoeffizient (Standardabweichung ÷ Mittelwert × 100),
	 * mindestens 0. NaN unter 3 Runs. 100 = jeder Run gleich schnell.
	 */
	public static double consistency(List<Long> times) {
		if (times.size() < 3) return Double.NaN;
		double m = mean(times);
		if (m <= 0) return Double.NaN;
		double var = 0;
		for (long t : times) var += (t - m) * (t - m);
		double sd = Math.sqrt(var / times.size());
		return Math.max(0, 100 - sd / m * 100);
	}

	private static double mean(List<Long> l) {
		if (l.isEmpty()) return -1;
		double s = 0;
		for (long v : l) s += v;
		return s / l.size();
	}

	private static long total(long[] ends) {
		return ends == null || ends.length == 0 ? -1 : ends[ends.length - 1];
	}
}
