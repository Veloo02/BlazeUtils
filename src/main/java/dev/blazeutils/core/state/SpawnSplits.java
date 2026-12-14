package dev.blazeutils.core.state;

/**
 * H12: Zwischenzeiten der Spawnphase bei 25/50/75 % Fortschritt (Zeit seit Quest-Start) gegen die besten bisher.
 * H4: „Miniboss möglich“ – ab T3, sobald seit dem letzten Miniboss mindestens 19 % Fortschritt dazukamen (Wiki-Regel).
 */
public final class SpawnSplits {
	public static final double[] MARKS = {0.25, 0.50, 0.75};
	public static final double MINIBOSS_GAP = 0.19;

	private final long[] times = {-1, -1, -1};
	private double progress = -1;
	private double lastMiniboss;

	public void reset() {
		for (int i = 0; i < times.length; i++) times[i] = -1;
		progress = -1;
		lastMiniboss = 0;
	}

	/** Fortschritt 0..1 zur Zeit {@code sinceQuestMs}. */
	public void onProgress(long sinceQuestMs, double p) {
		if (p < 0) return;
		progress = Math.max(progress, p);
		for (int i = 0; i < MARKS.length; i++) if (times[i] < 0 && p >= MARKS[i]) times[i] = sinceQuestMs;
	}

	public void onMiniboss() {
		lastMiniboss = Math.max(0, progress);
	}

	public boolean minibossPossible(int tier) {
		return tier >= 3 && progress >= 0 && progress - lastMiniboss >= MINIBOSS_GAP;
	}

	public long[] times() {
		return times.clone();
	}

	/** Differenz zur besten Zwischenzeit, null wenn eine fehlt. */
	public Long delta(int i, long[] best) {
		if (best == null || i >= best.length || best[i] <= 0 || times[i] < 0) return null;
		return times[i] - best[i];
	}

	/** Beste Zwischenzeiten nach diesem Run (neues Array; -1 = noch keine). */
	public long[] mergeBest(long[] best) {
		long[] out = {-1, -1, -1};
		for (int i = 0; i < out.length; i++) {
			long b = best != null && i < best.length ? best[i] : -1;
			long t = times[i];
			out[i] = b <= 0 ? t : t <= 0 ? b : Math.min(b, t);
		}
		return out;
	}
}
