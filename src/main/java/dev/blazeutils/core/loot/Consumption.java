package dev.blazeutils.core.loot;

/** K9: Verbrauchskosten (Gummys, Tränke, Pfeile, Poison) pro Stunde vom Profit abziehen. */
public final class Consumption {
	private Consumption() {
	}

	/** Profit/h nach Abzug, NaN wenn der Profit unbekannt ist. */
	public static double netPerHour(double profitPerHour, long costPerHour) {
		if (Double.isNaN(profitPerHour)) return Double.NaN;
		return profitPerHour - Math.max(0, costPerHour);
	}

	/** Kosten pro Stunde aus Gummy-Preis (1 Gummy = 60 min) und eigenen festen Kosten. */
	public static long perHour(double gummyPrice, long otherPerHour) {
		long g = Double.isNaN(gummyPrice) || gummyPrice < 0 ? 0 : Math.round(gummyPrice);
		return g + Math.max(0, otherPerHour);
	}
}
