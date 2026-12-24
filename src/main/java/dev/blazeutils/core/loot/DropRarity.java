package dev.blazeutils.core.loot;

/**
 * D13: Farben nach Seltenheit des Drops (T4-Chance aus der {@link DropTable}), aufgehellt für dunklen
 * Hintergrund laut DESIGN.md: Common #FFFFFF · Uncommon #55FF55 · Rare #8080FF · Epic #C94DC9 ·
 * Legendary #FFAA00 · Mythic #FF55FF.
 */
public final class DropRarity {
	public static final int COMMON = 0xFFFFFFFF;
	public static final int UNCOMMON = 0xFF55FF55;
	public static final int RARE = 0xFF8080FF;
	public static final int EPIC = 0xFFC94DC9;
	public static final int LEGENDARY = 0xFFFFAA00;
	public static final int MYTHIC = 0xFFFF55FF;

	private DropRarity() {
	}

	/** Farbe zu einem Farbcode aus dem Spiel („6“ = Legendary), aufgehellt wie oben; unbekannt → Common. */
	public static int forCode(String code) {
		return switch (code) {
			case "a" -> UNCOMMON;
			case "9" -> RARE;
			case "5" -> EPIC;
			case "6" -> LEGENDARY;
			case "d" -> MYTHIC;
			default -> COMMON;
		};
	}

	/** Farbe zur Drop-Chance in Prozent (≤ 0 = unbekannt/garantiert → Common). */
	public static int forChance(double percent) {
		if (percent <= 0 || percent >= 5) return COMMON;
		if (percent >= 2) return UNCOMMON;
		if (percent >= 1) return RARE;
		if (percent >= 0.25) return EPIC;
		if (percent >= 0.1) return LEGENDARY;
		return MYTHIC;
	}

	/** Farbe für einen Item-Namen aus Chat/Historie (unbekannte Items → Common). */
	public static int forItem(String itemName) {
		return DropTable.find(itemName).map(d -> forChance(d.chancePercentT4())).orElse(COMMON);
	}
}
