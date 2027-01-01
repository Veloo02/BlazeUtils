package dev.blazeutils.core.attributes;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * U3: was gerade wirklich zu einem Shard im Bazaar steht. Hypixels Kurzfassung ({@code quick_status}) reicht dafür nicht, das sind
 * Durchschnitte: Für 240 Bunbun kamen damit 1,3M heraus, die Buy Order kostete aber 5.119.008 (21.329,2 das Stück).
 *
 * @param topOrder höchster Kaufauftrag, 0 = keiner
 * @param offers   Verkaufsangebote, das billigste zuerst
 * @param sold     so viele haben Spieler in den letzten sieben Tagen sofort verkauft, also an Kaufaufträge. Unter 0 = unbekannt.
 */
public record ShardOffers(double topOrder, List<Offer> offers, double sold) {
	public record Offer(double amount, double price) {
	}

	/** So viel bietet man mehr, um ganz oben zu stehen („Top Order +0.1“). */
	private static final double OUTBID = 0.1;

	/** @param product ein Eintrag aus {@code products}. Achtung: In {@code sell_summary} stehen die Kaufaufträge, in {@code buy_summary} die Angebote. */
	public static ShardOffers parse(JsonObject product) {
		return new ShardOffers(read(product, "sell_summary").stream().mapToDouble(Offer::price).max().orElse(0),
				read(product, "buy_summary").stream().sorted(Comparator.comparingDouble(Offer::price)).toList(),
				product.get("quick_status") instanceof JsonObject o && o.has("sellMovingWeek") ? o.get("sellMovingWeek").getAsDouble() : -1);
	}

	private static List<Offer> read(JsonObject product, String list) {
		List<Offer> out = new ArrayList<>();
		if (!(product.get(list) instanceof JsonArray all)) return out;
		for (JsonElement e : all) {
			JsonObject o = e.getAsJsonObject();
			Offer offer = new Offer(o.get("amount").getAsDouble(), o.get("pricePerUnit").getAsDouble());
			if (offer.amount > 0 && offer.price > 0) out.add(offer);
		}
		return out;
	}

	/**
	 * Was so viele Stück kosten, unendlich = niemand verkauft ihn.
	 *
	 * @param order als Buy Order statt sofort. Gibt es noch keinen einzigen Kaufauftrag, zählt auch dafür der Sofortpreis.
	 */
	public double cost(int amount, boolean order) {
		if (order && topOrder > 0) return amount * (topOrder + OUTBID);
		double left = amount, sum = 0, last = Double.POSITIVE_INFINITY;
		for (Offer o : offers) {
			double take = Math.min(left, o.amount);
			sum += take * o.price;
			left -= take;
			last = o.price;
		}
		return left > 0 ? sum + left * last : sum; // Hypixel nennt nur die billigsten Angebote, der Rest kostet mindestens so viel wie das letzte
	}

	/**
	 * So viele Tage dauert es mindestens, bis eine Buy Order voll ist: wenn sie die ganze Zeit ganz oben steht und so viel verkauft wird wie
	 * zuletzt. Sofort gekauft = 0, unbekannt auch.
	 */
	public double days(int amount, boolean order) {
		return order && topOrder > 0 && sold >= 0 ? amount * 7 / Math.max(1, sold) : 0;
	}
}
