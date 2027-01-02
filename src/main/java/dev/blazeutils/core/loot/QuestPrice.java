package dev.blazeutils.core.loot;

import dev.blazeutils.core.model.Tier;

/**
 * K6: Was eine Slayer-Quest gekostet hat – normaler Tier-Preis oder die Hälfte („SLASHED Pricing“).
 * Eine gesehene Abbuchung zählt mehr als der Mayor: Sie stimmt auch bei Jerry (Perkpocalypse steht nicht in der API)
 * und direkt nach einem Mayor-Wechsel.
 */
public final class QuestPrice {
	/** Die Purse bewegt sich beim Start auch durch getötete Mobs, die Bank-Zeile ist gerundet („1.9k“). */
	private static final double TOLERANCE = 0.03;

	private QuestPrice() {
	}

	/**
	 * @param bank      Betrag aus „Took … coins from your bank for auto-slayer...“ oder -1. Kann nur der Rest sein, der in der Purse fehlte.
	 * @param purse     was beim Quest-Start von der Purse abging, 0 = nichts gesehen
	 * @param halfPrice gilt laut Mayor bzw. Einstellung der halbe Preis?
	 */
	public static long of(Tier tier, long bank, long purse, boolean halfPrice) {
		return of(tier.questCost, bank, purse, halfPrice);
	}

	/** Dasselbe für jeden Slayer. {@code full} = normaler Preis, 0 = kostet keine Coins (Vampire: Motes). */
	public static long of(long full, long bank, long purse, boolean halfPrice) {
		if (full <= 0) return Math.max(0, bank);
		long half = full / 2;
		long fromBank = Math.max(0, bank), paid = fromBank + Math.max(0, purse);
		if (fromBank > full * (1 + TOLERANCE)) return fromBank; // teurer als bekannt: Hypixel hat den Preis geändert
		if (near(paid, full) || fromBank > half * (1 + TOLERANCE)) return full;
		if (near(paid, half)) return half;
		return halfPrice ? half : full;
	}

	private static boolean near(long paid, long price) {
		return Math.abs(paid - price) <= price * TOLERANCE;
	}
}
