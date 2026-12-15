package dev.blazeutils.core.stats;

import java.util.List;

/**
 * C35: Müdigkeits-Hinweis. Sind die letzten {@link #RECENT} Kills im Schnitt deutlich langsamer als die früheren
 * Kills derselben Session, meldet {@link #check} einmal die Verlangsamung. Erneut erst, wenn das Tempo sich erholt hat.
 */
public final class Fatigue {
	public static final int RECENT = 5;
	public static final int MIN_KILLS = 10;
	public static final double TRIGGER = 0.15;
	public static final double RECOVER = 0.05;

	private boolean armed = true;

	/** @param killMs Kampfzeiten der Session (gleiches Tier), älteste zuerst; @return Verlangsamung in % beim Auslösen, sonst −1. */
	public int check(List<Long> killMs) {
		if (killMs == null || killMs.size() < MIN_KILLS) return -1;
		int n = killMs.size();
		double before = mean(killMs.subList(0, n - RECENT)), recent = mean(killMs.subList(n - RECENT, n));
		if (before <= 0) return -1;
		double slow = recent / before - 1;
		if (slow <= RECOVER) armed = true;
		if (armed && slow >= TRIGGER) {
			armed = false;
			return (int) Math.round(slow * 100);
		}
		return -1;
	}

	public void reset() {
		armed = true;
	}

	private static double mean(List<Long> v) {
		double s = 0;
		int c = 0;
		for (long x : v) if (x > 0) {
			s += x;
			c++;
		}
		return c == 0 ? 0 : s / c;
	}
}
