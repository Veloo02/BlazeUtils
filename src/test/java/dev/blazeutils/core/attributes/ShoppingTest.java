package dev.blazeutils.core.attributes;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** U4: Wer schon einkauft, bleibt bei seinem Rezept. */
class ShoppingTest {
	private static final List<String> SHARDS = List.of("C1 5 SHARD_A Alpha", "C2 5 SHARD_B Beta", "C3 5 SHARD_C Gamma", "C4 5 SHARD_D Delta", "C5 5 SHARD_E Epsilon");
	private static final FusionBook BOOK = book("C1 2 C2 + C3", "C1 2 C4 + C5", "C2 1 C4 + C5", "C5 1 C2 + C3");

	private static FusionBook book(String... recipes) {
		return FusionBook.parseText(java.util.stream.Stream.concat(SHARDS.stream(), java.util.stream.Stream.of(recipes)).toList());
	}

	private static AttributeState state(int missing) {
		var state = new AttributeState();
		state.put(new Attribute("C1", "Alpha", "Alpha", missing == 0 ? 10 : 5, missing, 1));
		return state;
	}

	private static AttributeCalc.Row row(AttributeState state, int... prices) {
		return calc(state, prices).rows().getFirst();
	}

	private static AttributeCalc calc(AttributeState state, int... prices) {
		return AttributeCalc.of(state, BOOK, new FusionCosts(BOOK, (s, n) -> (double) n * prices[s.index()], 0, FusionCosts.Limit.NONE));
	}

	private static String shopping(AttributeCalc.Row r) {
		return String.join(", ", r.shopping(r.fuses()).stream().map(b -> b.amount() + " " + b.shard().id()).toList());
	}

	/** So viele Stück davon für das erste Attribut. */
	private static AttributeCalc.Material some(AttributeState state, String shard, int amount) {
		return new AttributeCalc.Material(new FusionPlan.Buy(BOOK.shard(shard), amount, amount), List.of(new AttributeCalc.Use(state.all().iterator().next(), amount)));
	}

	private static AttributeState reloaded(AttributeState state) {
		return new Gson().fromJson(new Gson().toJson(state), AttributeState.class).repaired();
	}

	@Test
	void recipeStaysWhilePricesChange() {
		var state = state(20);
		var before = row(state, 90, 1, 9, 30, 30);
		assertEquals("50 C3, 50 C2", shopping(before));
		assertNull(before.kept());
		state.shopping().keep("C1", before.fuse().way());
		for (AttributeState s : List.of(state, state.copy(), reloaded(state))) {
			var after = row(s, 90, 30, 30, 1, 1); // jetzt wäre das andere Rezept billiger
			assertEquals(Boolean.TRUE, after.kept());
			assertEquals("50 C2, 50 C3", shopping(after));
			assertEquals(3_000, after.cost());
		}
		var expensive = row(state, 1, 30, 30, 1, 1); // und jetzt sogar Kaufen
		assertFalse(expensive.fuseWins());
		assertTrue(expensive.fuses());
		assertEquals(0, expensive.saved());
		state.shopping().forget("C1");
		assertEquals("20 C1", shopping(row(state, 1, 30, 30, 1, 1)));
	}

	@Test
	void keepsBuyingToo() {
		var state = state(20);
		state.shopping().keep("C1", null);
		var r = row(reloaded(state), 100, 1, 1, 9, 9);
		assertEquals(Boolean.FALSE, r.kept());
		assertTrue(r.fuseWins());
		assertEquals("20 C1", shopping(r));
		assertEquals(2_000, r.cost());
	}

	/** Erst der Wechsel von Kaufen zu Fusionieren (oder zurück) ändert etwas, und dann zählen auch die Haken neu. */
	@Test
	void firstClickDecides() {
		var state = state(20);
		var shop = state.shopping();
		FusionWay cheap = row(state, 90, 1, 9, 30, 30).fuse().way(), other = row(state, 90, 30, 30, 1, 1).fuse().way();
		assertNotEquals(cheap, other);
		shop.keep("C1", cheap);
		shop.open(some(state, "C2", 50));
		shop.keep("C1", other);
		assertEquals(cheap, shop.way("C1", BOOK));
		assertEquals(50, shop.opened(some(state, "C2", 50)));
		shop.keep("C1", null);
		assertTrue(shop.buys("C1"));
		assertNull(shop.way("C1", BOOK));
		assertEquals(0, shop.opened(some(state, "C2", 50)));
	}

	/** Ein Klick in der gemeinsamen Liste hält alle Wege fest. Ein neues Limit soll trotzdem sofort wirken, nur nicht bei dem, was schon bestellt ist. */
	@Test
	void newLimitAppliesAtOnce() {
		var state = state(20);
		state.shopping().keep("C1", row(state, 90, 1, 9, 30, 30).fuse().way());
		state.put(new Attribute("C2", "Beta", "Beta", 5, 30, 1));
		state.put(new Attribute("C4", "Delta", "Delta", 5, 30, 1));
		state.shopping().keep("C2", null);
		state.shopping().keep("C4", null);
		state.shopping().open(some(state, "C3", 50)); // nur C1
		var before041 = new Gson().toJson(state);
		assertFalse(before041.contains("limit"), before041);
		var s = new Gson().fromJson(before041, AttributeState.class).repaired();
		var limit = new FusionCosts.Limit(3_000, 1_000_000);
		assertTrue(s.shopping().limit(limit));
		assertNotNull(s.shopping().way("C1", BOOK), "dafür war er schon im Bazaar");
		assertEquals(50, s.shopping().opened(some(s, "C3", 50)));
		assertFalse(s.shopping().buys("C2") || s.shopping().buys("C4"));
		s.shopping().keep("C2", null);
		assertFalse(s.shopping().limit(limit));
		assertFalse(reloaded(s).shopping().limit(new FusionCosts.Limit(3_000, 1_000_000)), "gespeichert");
		assertTrue(s.shopping().buys("C2"), "dasselbe Limit ändert nichts");
		assertTrue(s.shopping().limit(FusionCosts.Limit.NONE));
		assertFalse(s.shopping().buys("C2"));
	}

	/** Preise schwanken. Auffallen soll nur, wenn es inzwischen mehr als 10 % besser ginge. */
	@Test
	void muchBetterWay() {
		var state = state(20);
		assertFalse(row(state, 900, 50, 50, 1, 1).old(), "noch nichts gekauft");
		state.shopping().keep("C1", row(state, 900, 50, 50, 90, 90).fuse().way());
		assertFalse(row(state, 900, 50, 50, 50, 41).old());
		assertTrue(row(state, 900, 50, 50, 50, 40).old(), "4.500 statt 5.000");
		assertFalse(row(state, 228, 50, 50, 90, 90).old());
		assertTrue(row(state, 227, 50, 50, 90, 90).old(), "kaufen für 4.540");
		// 10 Fusionen, kaufen kostet 18.000
		for (int perFusion : new int[]{1_000, 2_000}) {
			var costs = new FusionCosts(BOOK, (s, n) -> n * Map.of("C1", 900.0, "C2", 50.0, "C3", 50.0).getOrDefault(s.id(), 90.0), 0, new FusionCosts.Limit(perFusion, 0));
			assertEquals(perFusion == 2_000, AttributeCalc.of(state, BOOK, costs).rows().getFirst().old());
		}
		state.shopping().keep("C1", null);
		assertFalse(row(state, 900, 1, 1, 1, 1).old(), "die fertigen Shards sind schon bestellt");
	}

	@Test
	void maxedEndsTheShopping() {
		var state = state(20);
		state.shopping().keep("C1", null);
		var all = some(state, "C1", 20);
		state.shopping().open(all);
		state.put(new Attribute("C1", "Alpha", "Alpha", 9, 3, 2));
		assertTrue(state.shopping().buys("C1"), "noch nicht fertig");
		state.put(new Attribute("C1", "Alpha", "Alpha", 10, 0, 3));
		assertFalse(state.shopping().buys("C1"));
		assertEquals(0, state.shopping().opened(all));
	}

	/** Liegt schon alles in der Hunting Box, gibt es nichts mehr zu tun. Der gemerkte Weg gilt erst wieder, wenn etwas fehlt. */
	@Test
	void enoughInTheBox() {
		var state = state(20);
		state.shopping().keep("C1", row(state, 90, 1, 9, 30, 30).fuse().way());
		state.owned("C1", 20, 1);
		var calc = calc(state, 90, 1, 9, 30, 30);
		assertEquals(0, calc.total());
		assertEquals(List.of(), calc.materials());
		assertNull(calc.rows().getFirst().kept());
		assertFalse(calc.rows().getFirst().fuses());
		state.owned("C1", 10, 2);
		assertEquals("25 C2, 25 C3", shopping(row(state, 90, 30, 30, 1, 1)));
	}

	/** Hypixel hat ein Rezept geändert: dann lieber neu rechnen als etwas anzeigen, das es nicht mehr gibt. */
	@Test
	void recipeIsGone() {
		var state = state(20);
		state.shopping().keep("C1", row(state, 90, 1, 9, 30, 30).fuse().way());
		assertNotNull(state.shopping().way("C1", book("C1 2 C3 + C2")), "Reihenfolge egal");
		assertNull(state.shopping().way("C1", book("C1 2 C4 + C5")));
		assertNull(state.shopping().way("C1", FusionBook.parseText(List.of("C1 5 SHARD_A Alpha"))));
		assertNull(state.shopping().way("C2", BOOK), "nie angeklickt");
	}

	/** Von Hand geänderte oder kaputte Datei: kein Absturz und keine Endlosschleife. */
	@Test
	void brokenFile() {
		for (String json : List.of("null", "{}", "{\"ways\": null, \"opened\": null}", "{\"ways\": {\"C1\": null}, \"opened\": {\"C1\": null}}",
				"{\"ways\": {\"C1\": [null]}, \"opened\": {\"C1\": {\"C2\": null}}}", "{\"ways\": {\"C1\": [{}]}}",
				"{\"ways\": {\"C1\": [{\"result\": \"C1\", \"first\": \"C2\"}]}}", "{\"ways\": {\"C1\": [{\"result\": \"C2\", \"first\": \"C4\", \"second\": \"C5\"}]}}",
				// C2 braucht C5, C5 braucht C2
				"{\"ways\": {\"C1\": [{\"result\": \"C1\", \"first\": \"C2\", \"second\": \"C3\"}, {\"result\": \"C2\", \"first\": \"C4\", \"second\": \"C5\"},"
						+ "{\"result\": \"C5\", \"first\": \"C2\", \"second\": \"C3\"}]}}")) {
			var state = new Gson().fromJson("{\"shopping\": " + json + "}", AttributeState.class).repaired();
			assertNull(state.shopping().way("C1", BOOK), json);
			state.put(new Attribute("C1", "Alpha", "Alpha", 5, 20, 1));
			assertEquals(0, state.shopping().opened(some(state, "C2", 50)), json);
			assertEquals("50 C3, 50 C2", shopping(row(state.copy(), 90, 1, 9, 30, 30)), json);
		}
	}

	/** Brauchen mehrere Attribute denselben Shard, steht er in der gemeinsamen Liste nur einmal. */
	@Test
	void materialsForEverything() {
		var state = state(20);                                            // 50 C2 + 50 C3
		state.put(new Attribute("C2", "Beta", "Beta", 5, 30, 1));         // kaufen
		state.put(new Attribute("C4", "Delta", "Delta", 10, 0, 1));
		var calc = calc(state, 90, 1, 9, 30, 30);
		assertEquals(List.of("50 C3 450: 50 Alpha", "80 C2 80: 50 Alpha, 30 Beta"), calc.materials().stream().map(m -> m.buy().amount() + " " + m.buy().shard().id()
				+ " " + Math.round(m.buy().cost()) + ": " + String.join(", ", m.uses().stream().map(u -> u.amount() + " " + u.attribute().name()).toList())).toList());
		assertEquals(530, calc.total());
		assertEquals(List.of("C2", "C3"), ids(AttributeCalc.Order.AMOUNT.apply(calc.materials())));
		assertEquals(List.of("C2", "C3"), ids(AttributeCalc.Order.NAME.apply(calc.materials())));
	}

	private static List<String> ids(List<AttributeCalc.Material> list) {
		return list.stream().map(m -> m.buy().shard().id()).toList();
	}

	/** Was man für ein einzelnes Attribut gekauft hat, ist auch in der gemeinsamen Liste erledigt und umgekehrt. Sonst bestellt man es doppelt. */
	@Test
	void marksCountInBothLists() {
		var state = state(20);
		state.put(new Attribute("C2", "Beta", "Beta", 5, 30, 1));
		var calc = calc(state, 90, 1, 9, 30, 30);
		var together = calc.materials().stream().filter(m -> m.buy().shard().id().equals("C2")).findFirst().orElseThrow();
		var alone = some(state, "C2", 50);
		assertEquals(List.of("Alpha", "Beta"), together.uses().stream().map(u -> u.attribute().name()).toList());
		var shop = state.shopping();
		assertEquals(0, shop.opened(together));
		assertEquals(80, shop.next(together));
		shop.open(alone);
		assertEquals(50, shop.opened(alone));
		assertEquals(50, shop.opened(together), "50 von 80");
		assertEquals(30, shop.next(together), "nur noch der Rest");
		shop.forget("C1");
		shop.open(together);
		assertEquals(50, shop.opened(alone));
		assertEquals(80, reloaded(state).shopping().opened(together));
		assertEquals(80, shop.next(together), "noch einmal: wieder alle");
		assertEquals(10, shop.opened(some(state, "C2", 10)), "braucht jetzt weniger");
		assertEquals(50, shop.opened(some(state, "C2", 70)), "braucht jetzt mehr");
		assertEquals(20, shop.next(some(state, "C2", 70)));
	}

	/** Zusammen gekauft sind die billigsten Angebote schneller weg. Die Summe zählt deshalb die Liste, nicht jedes Attribut für sich. */
	@Test
	void togetherItCostsMore() {
		var state = state(20);
		state.put(new Attribute("C2", "Beta", "Beta", 5, 30, 1));
		var offers = new ShardOffers(0, List.of(new ShardOffers.Offer(50, 1), new ShardOffers.Offer(1_000, 3)), -1);
		var costs = new FusionCosts(BOOK, (s, n) -> s.id().equals("C2") ? offers.cost(n, false) : n * Map.of("C1", 90.0, "C3", 9.0, "C4", 30.0, "C5", 30.0).get(s.id()),
				0, FusionCosts.Limit.NONE);
		var calc = AttributeCalc.of(state, BOOK, costs);
		assertEquals(500, calc.rows().getFirst().cost(), "allein: 50 × 1 + 50 × 9");
		assertEquals(30, calc.rows().getLast().cost());
		assertEquals(50 + 30 * 3 + 450, calc.total());
		assertEquals(20 * 90 - 500 - 60, calc.saved());
	}
}
