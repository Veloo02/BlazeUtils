package dev.blazeutils.core.chat;

import dev.blazeutils.core.text.Fmt;

/** G7: kompakte Drop-Zeile, z. B. „◆ VERY RARE · Kelvin Inverter · 1,2M · +140 MF“. */
public final class DropLine {
	private DropLine() {
	}

	/**
	 * @param price Preis pro Stück oder NaN
	 * @param magicFind Magic Find oder &lt; 0
	 */
	public static String compact(String rarity, String item, long amount, double price, double magicFind, boolean german) {
		StringBuilder sb = new StringBuilder();
		sb.append(rarity == null || rarity.isBlank() ? "DROP" : rarity).append(" · ");
		if (amount > 1) sb.append(amount).append("x ");
		sb.append(item);
		if (!Double.isNaN(price) && price > 0) sb.append(" · ").append(Fmt.shortNumber(price * Math.max(1, amount), german));
		if (magicFind > 0) sb.append(" · +").append(Math.round(magicFind)).append(" MF");
		return sb.toString();
	}
}
