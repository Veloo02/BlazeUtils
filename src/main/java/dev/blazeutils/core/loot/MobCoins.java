package dev.blazeutils.core.loot;

/**
 * K10 Mob-Coins: Purse-Zuwachs in der Spawnphase stammt von normalen Mobs (Blazes geben Coins).
 * Große Sprünge (Verkäufe, Bank) werden ignoriert, Abzüge (Questkosten, Käufe) setzen nur die Basis neu.
 */
public final class MobCoins {
	/** Mehr Zuwachs auf einmal kommt nicht von einem Mob. */
	public static final long MAX_STEP = 50_000;

	private long last = -1;
	private long total;
	private long session;

	/** @param purse aktuelle Purse (−1 unbekannt), @param spawning Spawnphase der eigenen Blaze-Quest läuft */
	public void observe(long purse, boolean spawning) {
		if (purse < 0) return;
		if (last >= 0 && spawning) {
			long d = purse - last;
			if (d > 0 && d <= MAX_STEP) {
				total += d;
				session += d;
			}
		}
		last = purse;
	}

	public long session() {
		return session;
	}

	public long total() {
		return total;
	}

	public void resetSession() {
		session = 0;
	}
}
