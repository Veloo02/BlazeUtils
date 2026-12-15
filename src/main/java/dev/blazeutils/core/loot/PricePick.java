package dev.blazeutils.core.loot;

/** D2: welcher Bazaar-Preis zählt. Nutzerwunsch: immer Sell Offer (niedrigstes Verkaufsangebot), sonst Sofortverkauf. */
public final class PricePick {
	private PricePick() {
	}

	/** @return Sell-Offer-Preis, ohne Angebot der Sofortverkaufspreis, sonst NaN */
	public static double bazaar(double instantSell, double sellOffer) {
		if (sellOffer > 0 && !Double.isNaN(sellOffer)) return sellOffer;
		if (instantSell > 0 && !Double.isNaN(instantSell)) return instantSell;
		return Double.NaN;
	}
}
