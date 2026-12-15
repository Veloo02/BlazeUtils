package dev.blazeutils.core.loot;

import dev.blazeutils.core.text.Fmt;

import java.util.Locale;
import java.util.Optional;

/** K20: Preis-Schnellcheck für {@code /blazeutils price <Item>}. */
public final class PriceLine {
	private PriceLine() {
	}

	/** Erst genauer Name ({@link DropTable#find}), sonst erster Blaze-Drop, dessen Name den Suchtext enthält. */
	public static Optional<DropTable.BlazeDrop> search(String query) {
		if (query == null || query.isBlank()) return Optional.empty();
		var exact = DropTable.find(query);
		if (exact.isPresent()) return exact;
		String q = query.strip().toLowerCase(Locale.ROOT);
		for (var d : DropTable.DROPS) if (d.name().toLowerCase(Locale.ROOT).contains(q)) return Optional.of(d);
		return Optional.empty();
	}

	/**
	 * „Archfiend Dice: Sofort 1,2M · Angebot 1,3M · 24 h ▲ 3 %“. Fehlende Werte werden weggelassen.
	 *
	 * @param quote    Preise je Verkaufsart oder null
	 * @param price    allgemeiner Preis (Fallback ohne Quote), NaN = unbekannt
	 * @param trendTxt fertiger Trendtext (z. B. „▲ 3 %“) oder leer
	 */
	public static String format(String name, SellAdvice.Quote quote, double price, String trendTxt, boolean german) {
		StringBuilder b = new StringBuilder(name).append(": ");
		int parts = 0;
		if (quote != null) {
			if (ok(quote.instantSell())) parts = add(b, parts, "Sofort " + Fmt.shortNumber(quote.instantSell(), german));
			if (ok(quote.sellOffer())) parts = add(b, parts, "Angebot " + Fmt.shortNumber(quote.sellOffer(), german));
			if (ok(quote.lowestBin())) parts = add(b, parts, "Lowest BIN " + Fmt.shortNumber(quote.lowestBin(), german));
			if (ok(quote.npc())) parts = add(b, parts, "NPC " + Fmt.shortNumber(quote.npc(), german));
		}
		if (parts == 0 && ok(price)) parts = add(b, parts, Fmt.shortNumber(price, german));
		if (parts == 0) return name + ": kein Preis bekannt (Preise noch nicht geladen?)";
		if (trendTxt != null && !trendTxt.isEmpty()) add(b, parts, "24 h " + trendTxt);
		return b.toString();
	}

	private static boolean ok(double v) {
		return !Double.isNaN(v) && v > 0;
	}

	private static int add(StringBuilder b, int parts, String s) {
		if (parts > 0) b.append(" · ");
		b.append(s);
		return parts + 1;
	}
}
