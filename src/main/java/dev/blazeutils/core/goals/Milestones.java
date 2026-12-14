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
}
