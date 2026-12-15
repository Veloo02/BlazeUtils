package dev.blazeutils.core.goals;

/** L6: Meilensteine bei der Gesamtzahl Blaze-Bosse. */
public final class Milestones {
	public static final int[] STEPS = {100, 250, 500, 1_000, 2_500, 5_000, 10_000};

	private Milestones() {
	}

	/** Meilenstein, der mit diesem Kill erreicht wurde (vorher &lt; Schritt ≤ nachher), sonst -1. */
	public static int crossed(int before, int after) {
		for (int s : STEPS) if (before < s && after >= s) return s;
		return -1;
	}

	/** K17: Profit-Schritt (z. B. 10M), der mit diesem Kill überschritten wurde; -1 sonst. step ≤ 0 = aus. */
	public static long profitCrossed(double before, double after, long step) {
		if (step <= 0 || after <= before || after < step) return -1;
		long a = (long) Math.floor(after / step), b = (long) Math.floor(Math.max(0, before) / step);
		return a > b ? a * step : -1;
	}
}
