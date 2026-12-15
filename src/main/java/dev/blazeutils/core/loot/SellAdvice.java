package dev.blazeutils.core.loot;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * K3 Beste Verkaufsart (nur Information) und K2 Inventarwert.
 * Bazaar: Sofort-Verkauf = höchstes Kaufgebot, Verkaufsangebot = knapp unter dem niedrigsten Angebot (bringt mehr, dauert).
 */
public final class SellAdvice {
	private SellAdvice() {
	}

	/**
	 * Preise eines Items. Fehlende Werte als NaN.
	 *
	 * @param instantSell  Bazaar sofort verkaufen (pro Stück)
	 * @param sellOffer    Bazaar mit Verkaufsangebot (pro Stück)
	 * @param weeklySold   so viele Stück wurden in 7 Tagen sofort verkauft (Nachfrage)
	 * @param lowestBin    Auktionshaus Lowest BIN
	 * @param npc          NPC-Verkaufspreis
	 */
	public record Quote(double instantSell, double sellOffer, double weeklySold, double lowestBin, double npc) {
		public static Quote bazaar(double instantSell, double sellOffer, double weeklySold, double npc) {
			return new Quote(instantSell, sellOffer, weeklySold, Double.NaN, npc);
		}

		public static Quote auction(double lowestBin, double npc) {
			return new Quote(Double.NaN, Double.NaN, Double.NaN, lowestBin, npc);
		}

		public boolean onBazaar() {
			return !Double.isNaN(instantSell) || !Double.isNaN(sellOffer);
		}

		/** Mehrwert des Verkaufsangebots gegenüber sofort, in Prozent (NaN ohne Daten). */
		public double spreadPercent() {
			if (Double.isNaN(instantSell) || Double.isNaN(sellOffer) || instantSell <= 0) return Double.NaN;
			return (sellOffer - instantSell) / instantSell * 100;
		}
	}

	public enum Method { INSTANT, OFFER, AUCTION, NPC, UNKNOWN }

	public record Advice(Method method, double price, String text) {
	}

	/** Ab so viel Prozent Mehrwert lohnt sich das Angebot. */
	public static final double OFFER_WORTH_PERCENT = 4.0;
	/** Unter so vielen Sofort-Verkäufen pro Woche dauert ein Angebot lange. */
	public static final double SLOW_PER_WEEK = 500;

	public static Advice best(Quote q, double taxPercent) {
		if (q == null) return new Advice(Method.UNKNOWN, Double.NaN, "Preis unbekannt");
		double tax = 1 - Math.max(0, taxPercent) / 100.0;
		double npc = Double.isNaN(q.npc()) ? 0 : q.npc();
		if (q.onBazaar()) {
			double instant = Double.isNaN(q.instantSell()) ? 0 : q.instantSell() * tax;
			double offer = Double.isNaN(q.sellOffer()) ? 0 : q.sellOffer() * tax;
			if (npc > 0 && npc >= Math.max(instant, offer)) return new Advice(Method.NPC, npc, "an NPC verkaufen (bringt mehr als Bazaar)");
			double spread = q.spreadPercent();
			if (offer > instant && !Double.isNaN(spread) && spread >= OFFER_WORTH_PERCENT) {
				boolean slow = !Double.isNaN(q.weeklySold()) && q.weeklySold() < SLOW_PER_WEEK;
				return new Advice(Method.OFFER, offer, String.format(java.util.Locale.GERMANY, "Verkaufsangebot (+%.0f %%%s)", spread,
						slow ? ", kann dauern" : ""));
			}
			return new Advice(Method.INSTANT, instant, "sofort verkaufen (Angebot bringt kaum mehr)");
		}
		if (!Double.isNaN(q.lowestBin()) && q.lowestBin() > 0) {
			double ah = q.lowestBin() * tax;
			if (npc > 0 && npc >= ah) return new Advice(Method.NPC, npc, "an NPC verkaufen");
			return new Advice(Method.AUCTION, ah, "Auktionshaus (Lowest BIN)");
		}
		if (npc > 0) return new Advice(Method.NPC, npc, "an NPC verkaufen");
		return new Advice(Method.UNKNOWN, Double.NaN, "Preis unbekannt");
	}

	/** Eine Inventar-Position (Anzeigename, Anzahl). */
	public record Stack(String name, int count) {
	}

	/** K2-Ergebnis: Gesamtwert, Zeilen je Item (Name → Wert) absteigend. */
	public record Worth(double total, List<Map.Entry<String, Double>> rows, int unknown) {
	}

	/**
	 * Wert aller Blaze-Drops im Inventar.
	 *
	 * @param isBlazeDrop Filter (nur Blaze-Loot zählen)
	 * @param price       Preis pro Stück oder NaN
	 */
	public static Worth worth(List<Stack> stacks, Function<String, Boolean> isBlazeDrop, Function<String, Double> price) {
		Map<String, Double> sum = new java.util.LinkedHashMap<>();
		int unknown = 0;
		double total = 0;
		for (Stack s : stacks) {
			if (s == null || s.name() == null || !isBlazeDrop.apply(s.name())) continue;
			Double p = price.apply(s.name());
			if (p == null || Double.isNaN(p)) {
				unknown++;
				continue;
			}
			double v = p * Math.max(1, s.count());
			sum.merge(s.name(), v, Double::sum);
			total += v;
		}
		var rows = new java.util.ArrayList<>(sum.entrySet());
		rows.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
		return new Worth(total, rows, unknown);
	}

	/** K15: eine Zeile im Verkaufsplan – gleiche Items zusammengefasst. */
	public record PlanRow(String name, int count, Advice advice, double total) {
	}

	/**
	 * K15: Verkaufsplan fürs Inventar – je Blaze-Item die beste Verkaufsart ({@link #best}) und der Gesamtwert,
	 * wertvollstes zuerst. Items ohne Kurs werden ausgelassen. Nur Empfehlung, verkaufen macht der Spieler.
	 */
	public static List<PlanRow> plan(List<Stack> stacks, Function<String, Boolean> isBlazeDrop, Function<String, Quote> quote, double taxPercent) {
		Map<String, Integer> counts = new java.util.LinkedHashMap<>();
		for (Stack s : stacks) {
			if (s == null || s.name() == null || !isBlazeDrop.apply(s.name())) continue;
			counts.merge(s.name(), Math.max(1, s.count()), Integer::sum);
		}
		List<PlanRow> out = new java.util.ArrayList<>();
		for (var e : counts.entrySet()) {
			Quote q = quote.apply(e.getKey());
			if (q == null) continue;
			Advice a = best(q, taxPercent);
			if (a.method() == Method.UNKNOWN || !(a.price() > 0)) continue;
			out.add(new PlanRow(e.getKey(), e.getValue(), a, a.price() * e.getValue()));
		}
		out.sort((a, b) -> Double.compare(b.total(), a.total()));
		return out;
	}
}
