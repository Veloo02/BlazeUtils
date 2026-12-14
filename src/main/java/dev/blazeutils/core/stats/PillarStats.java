package dev.blazeutils.core.stats;

import java.util.List;
import java.util.Locale;

/** B24: Säulen-Statistik über mehrere Runs: „Ø Säule in 3,1 s zerstört · 1 Explosion in 20 Runs“. */
public final class PillarStats {
	/** Ein Run: Zerstörungszeiten (ms) und Anzahl Explosionen. */
	public record Entry(long[] destroyMs, int exploded) {
	}

	public record Summary(int runs, int destroyed, int exploded, double meanSeconds, double bestSeconds) {
		public String line(boolean german) {
			if (destroyed == 0 && exploded == 0) return "Noch keine Säulen erfasst";
			StringBuilder b = new StringBuilder();
			if (destroyed > 0) b.append("Ø Säule in ").append(num(meanSeconds, german)).append(" s zerstört (beste ").append(num(bestSeconds, german)).append(" s)");
			if (b.length() > 0) b.append(" · ");
			b.append(exploded == 1 ? "1 Explosion" : exploded + " Explosionen").append(" in ").append(runs).append(runs == 1 ? " Run" : " Runs");
			return b.toString();
		}

		private static String num(double v, boolean german) {
			String s = String.format(Locale.ROOT, "%.1f", v);
			return german ? s.replace('.', ',') : s;
		}
	}

	private PillarStats() {
	}

	public static Summary summarize(List<Entry> entries) {
		int runs = 0, destroyed = 0, exploded = 0;
		long sum = 0, best = Long.MAX_VALUE;
		for (Entry e : entries) {
			if (e == null) continue;
			runs++;
			exploded += e.exploded();
			if (e.destroyMs() == null) continue;
			for (long ms : e.destroyMs()) {
				destroyed++;
				sum += ms;
				best = Math.min(best, ms);
			}
		}
		double mean = destroyed == 0 ? Double.NaN : sum / 1000.0 / destroyed;
		return new Summary(runs, destroyed, exploded, mean, destroyed == 0 ? Double.NaN : best / 1000.0);
	}
}
