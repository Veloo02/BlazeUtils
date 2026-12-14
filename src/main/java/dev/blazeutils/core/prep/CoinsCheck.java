package dev.blazeutils.core.prep;

/** E13: Wie viele Quests reichen die Coins in der Purse noch? */
public final class CoinsCheck {
	private CoinsCheck() {
	}

	/** Anzahl Quests, −1 wenn unbekannt. */
	public static long questsLeft(long purse, long questCost) {
		if (purse < 0 || questCost <= 0) return -1;
		return purse / questCost;
	}
}
