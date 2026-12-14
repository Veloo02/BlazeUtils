package dev.blazeutils.core.stats;

import java.util.ArrayList;
import java.util.List;

/** H7: Combat-XP pro Minute der letzten Spawnphasen eines Tiers → schneller oder langsamer? */
public final class SpawnTrend {
	public static final int COUNT = 5;

	private SpawnTrend() {
	}

	/** XP/min der letzten {@link #COUNT} Spawnphasen (älteste zuerst). */
	public static List<Double> xpPerMinute(List<RunFacts> runs, String tier, int spawnXp) {
		List<Double> out = new ArrayList<>();
		for (int i = runs.size() - 1; i >= 0 && out.size() < COUNT; i--) {
			RunFacts r = runs.get(i);
			if (!tier.equals(r.tier()) || r.spawnMs() <= 0) continue;
			out.add(0, spawnXp / (r.spawnMs() / 60_000.0));
		}
		return out;
	}

	private static final char[] BARS = {'▁', '▂', '▃', '▄', '▅', '▆', '▇'};

	/** Mini-Balken je Wert (relativ zu min/max). */
	public static String sparkline(List<Double> values) {
		double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
		for (double v : values) {
			min = Math.min(min, v);
			max = Math.max(max, v);
		}
		StringBuilder b = new StringBuilder();
		for (double v : values) {
			int i = max - min < 1e-9 ? BARS.length / 2 : (int) Math.round((v - min) / (max - min) * (BARS.length - 1));
			b.append(BARS[i]);
		}
		return b.toString();
	}

	/** +1 schneller, −1 langsamer, 0 gleich/zu wenig Daten (letzter Wert gegen Ø der vorigen, Schwelle 5 %). */
	public static int direction(List<Double> values) {
		if (values.size() < 3) return 0;
		double prev = 0;
		for (int i = 0; i < values.size() - 1; i++) prev += values.get(i);
		prev /= values.size() - 1;
		double last = values.get(values.size() - 1);
		if (last > prev * 1.05) return 1;
		if (last < prev * 0.95) return -1;
		return 0;
	}
}
