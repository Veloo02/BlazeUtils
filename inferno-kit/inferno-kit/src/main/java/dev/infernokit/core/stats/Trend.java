package dev.infernokit.core.stats;

import java.util.List;

/** C19: Bosse/h der letzten 30 min gegen den Session-Schnitt → Pfeil. */
public final class Trend {
	public static final long WINDOW_MS = 30 * 60_000;

	private Trend() {
	}

	/** Kills pro Stunde im Fenster [now - window, now]. */
	public static double recentPerHour(List<Long> killTimes, long now, long windowMs) {
		int n = 0;
		for (long t : killTimes) if (t >= 0 && t > now - windowMs && t <= now) n++;
		return n * 3_600_000.0 / windowMs;
	}

	/** „↑“ / „↓“ ab ±10 %, sonst „“. Erst ab {@code sessionMs} ≥ 40 min sinnvoll. */
	public static String arrow(double overallPerHour, double recentPerHour, long sessionMs) {
		if (sessionMs < 40 * 60_000 || overallPerHour <= 0) return "";
		double r = recentPerHour / overallPerHour;
		return r >= 1.1 ? "↑" : r <= 0.9 ? "↓" : "";
	}
}
