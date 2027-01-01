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
 */
public record ShardOffers(double topOrder, List<Offer> offers) {
	public record Offer(double amount, double price) {
	}

	/** So viel bietet man mehr, um ganz oben zu stehen („Top Order +0.1“). */
	private static final double OUTBID = 0.1;

	/** @param product ein Eintrag aus {@code products}. Achtung: In {@code sell_summary} stehen die Kaufaufträge, in {@code buy_summary} die Angebote. */
	public static ShardOffers parse(JsonObject product) {
		return new ShardOffers(read(product, "sell_summary").stream().mapToDouble(Offer::price).max().orElse(0),
				read(product, "buy_summary").stream().sorted(Comparator.comparingDouble(Offer::price)).toList());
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
}
