package dev.blazeutils.core.state;

/**
 * H4: „Miniboss möglich“ – ab T3, sobald seit dem letzten Miniboss mindestens 19 % Spawn-Fortschritt dazukamen (Wiki-Regel).
 * (Die H12-Zwischenzeiten wurden in 0.3.0 auf Nutzerwunsch entfernt.)
 */
public final class SpawnSplits {
	public static final double MINIBOSS_GAP = 0.19;

	private double progress = -1;
	private double lastMiniboss;

	public void reset() {
		progress = -1;
		lastMiniboss = 0;
	}

	/** Fortschritt 0..1. */
	public void onProgress(double p) {
		if (p < 0) return;
		progress = Math.max(progress, p);
	}

	public void onMiniboss() {
		lastMiniboss = Math.max(0, progress);
	}

	public boolean minibossPossible(int tier) {
		return tier >= 3 && progress >= 0 && progress - lastMiniboss >= MINIBOSS_GAP;
	}
}
