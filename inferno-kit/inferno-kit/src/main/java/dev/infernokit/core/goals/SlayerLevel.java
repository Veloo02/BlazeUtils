package dev.infernokit.core.goals;

/**
 * L1: Blaze-Slayer-Level aus S26 („Blaze Slayer LVL 7 - Next LVL in 123,456 XP!“).
 * Schwellen (kumuliert) wie bei Wolf/Enderman – ❓ im Spiel gegen /slayer prüfen.
 */
public final class SlayerLevel {
	public static final long[] CUMULATIVE_XP = {10, 30, 250, 1_500, 5_000, 20_000, 100_000, 400_000, 1_000_000};
	public static final int MAX_LEVEL = CUMULATIVE_XP.length;

	private SlayerLevel() {
	}

	/** Fortschritt im aktuellen Level 0..1 (1 bei max). */
	public static double progress(int level, long xpToNext) {
		if (level >= MAX_LEVEL || xpToNext <= 0) return 1.0;
		long prev = level <= 0 ? 0 : CUMULATIVE_XP[level - 1];
		long span = CUMULATIVE_XP[level] - prev;
		return Math.max(0, Math.min(1, (span - xpToNext) / (double) span));
	}

	/** Bosse bis zum Level-Up mit einem Tier (aufgerundet), -1 bei max oder unbekannt. */
	public static int bossesToNext(long xpToNext, int xpPerBoss, double multiplier) {
		if (xpToNext <= 0 || xpPerBoss <= 0) return -1;
		double per = xpPerBoss * Math.max(1.0, multiplier);
		return (int) Math.ceil(xpToNext / per);
	}

	/** XP-Stand nach einem weiteren Kill grob nachführen, bis die nächste Chatzeile korrigiert. */
	public static long afterKill(long xpToNext, int xpPerBoss, double multiplier) {
		if (xpToNext <= 0) return xpToNext;
		return Math.max(0, xpToNext - Math.round(xpPerBoss * Math.max(1.0, multiplier)));
	}
}
