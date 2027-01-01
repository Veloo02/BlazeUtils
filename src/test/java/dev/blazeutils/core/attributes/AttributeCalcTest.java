package dev.blazeutils.core.attributes;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** U2: Stand speichern, Bedarf und Summen. */
class AttributeCalcTest {
	private static final FusionBook BOOK = FusionBook.parseText(List.of("C1 5 SHARD_A Alpha", "U1 5 SHARD_B Beta", "R1 5 SHARD_C Gamma", "E1 5 SHARD_D Delta",
			"L1 5 SHARD_E Epsilon", "C1 2 U1 + R1", "E1 2 U1 + R1"));

	private static Attribute attribute(String id, String name, int level, int missing) {
		return new Attribute(id, name, name, level, missing, 1);
	}

	private static AttributeCalc calc(AttributeState state, Map<String, Integer> prices) {
		return AttributeCalc.of(state, BOOK, new FusionCosts(BOOK, (s, n) -> (double) n * prices.getOrDefault(s.id(), 0), 0, FusionCosts.Limit.NONE));
	}

	private static List<String> ids(List<AttributeCalc.Row> rows) {
		return rows.stream().map(r -> r.attribute().id()).toList();
	}

	@Test
	void pagesAddUp() {
		var state = new AttributeState();
		assertEquals(0, state.menuAt());
		state.put(new Attribute("C1", "Alpha", "Alpha", 0, 96, 10));
		state.put(new Attribute("U1", "Beta", "Beta", 10, 0, 10));
		state.put(new Attribute("C1", "Alpha", "Alpha", 1, 95, 20)); // gleiche Seite später noch einmal
		assertEquals(2, state.all().size());
		assertEquals(1, state.maxed());
		assertEquals(List.of(95), state.open().stream().map(Attribute::missing).toList());
		assertEquals(20, state.menuAt());
	}

	@Test
	void statusTellsWhatToDo() {
		var state = new AttributeState();
		assertTrue(state.status(0, false).getFirst().startsWith("Nothing read yet."));
		state.put(new Attribute("C1", "Alpha", "Alpha", 10, 0, 1_000));
		state.put(new Attribute("U1", "Beta", "Beta", 0, 2_064, 1_000));
		assertEquals(List.of("1 maxed  ·  1 open  ·  2,064 shards missing", "Last read just now."), state.status(60_999, false));
		state.totals(new AttributeParser.Totals(3, 1, 3));
		assertEquals("Read 2 of 3 attributes. Flip through the other pages too.", state.status(61_000, false).get(1));
		state.put(new Attribute("R1", "Gamma", "Gamma", 10, 0, 1_000));
		assertEquals(List.of("2 maxed  ·  1 open  ·  2.064 shards missing", "The menu says 1 maxed. Flip through all pages again.", "Last read 5 min ago."),
				state.status(301_000, true));
	}

	/** Jeder Ausschnitt hat seine eigenen Summen. */
	@Test
	void filters() {
		var state = new AttributeState();
		state.put(attribute("C1", "Alpha", 0, 96)); // 96
		state.put(attribute("E1", "Delta", 9, 7));  // 700
		state.put(attribute("U1", "Beta", 0, 64));  // 320
		state.put(attribute("L1", "Epsilon", 9, 5));
		var calc = calc(state, Map.of("C1", 1, "U1", 5, "E1", 100));
		assertEquals(calc, calc.only(AttributeCalc.Show.ALL, null));
		var locked = calc.only(AttributeCalc.Show.LOCKED, null);
		assertEquals(List.of("U1", "C1"), ids(locked.rows()));
		assertEquals(416, locked.total());
		assertEquals(160, locked.shards());
		assertEquals(0, locked.unpriced());
		var started = calc.only(AttributeCalc.Show.STARTED, null);
		assertEquals(List.of("E1", "L1"), ids(started.rows()));
		assertEquals(1, started.unpriced());
		assertEquals(List.of("C1"), ids(calc.only(AttributeCalc.Show.ALL, ShardRarity.COMMON).rows()));
		assertEquals(new AttributeCalc(List.of(), List.of(), 0, 0, 0, 0, calc.costs()), calc.only(AttributeCalc.Show.STARTED, ShardRarity.COMMON));
	}

	@Test
	void huntingBoxLowersTheNeed() {
		var state = new AttributeState();
		Attribute a = attribute("C1", "Alpha", 0, 96);
		assertEquals(96, state.need(a));
		state.owned("C1", 90, 5);
		assertEquals(6, state.need(a));
		state.owned("C1", 200, 6);
		assertEquals(0, state.need(a));
		assertEquals(6, state.boxAt());
	}

	@Test
	void buyOrFuse() {
		var state = new AttributeState();
		state.put(attribute("C1", "Alpha", 0, 96));  // kaufen 96 × 1 = 96, fusionieren 48 × 50 = 2400
		state.put(attribute("E1", "Delta", 9, 7));   // kaufen 7 × 100 = 700, fusionieren 3 × 50 + 1 × 100 → 4 Fusionen = 200
		state.put(attribute("L1", "Epsilon", 9, 5)); // kein Preis, kein Rezept
		state.put(attribute("R9", "Zeta", 9, 12));   // kennt unser Rezeptbuch nicht
		state.put(attribute("U1", "Beta", 10, 0));
		var calc = calc(state, Map.of("C1", 1, "U1", 5, "R1", 5, "E1", 100));
		assertEquals(List.of("E1", "C1", "L1", "R9"), ids(calc.rows()), "ohne Preis ans Ende");
		var delta = calc.rows().get(0);
		assertTrue(delta.fuseWins());
		assertEquals(200, delta.cost());
		assertEquals(500, delta.saved());
		var alpha = calc.rows().get(1);
		assertFalse(alpha.fuseWins());
		assertEquals(2400, alpha.fuseCost());
		assertEquals(0, alpha.saved());
		assertEquals(296, calc.total());
		assertEquals(500, calc.saved());
		assertEquals(96 + 7 + 5 + 12, calc.shards());
		assertEquals(2, calc.unpriced());
		assertEquals(List.of("Best way to max them: 296 coins  ·  fusing saves 500", "2 of them can't be bought or fused right now."), calc.summary(false));
	}

	/** 3 Fusionen und einer dazugekauft kosten 250, alle sieben kaufen 700. Das spart 150 je Fusion. */
	@Test
	void notWorthTheEffort() {
		var state = new AttributeState();
		state.put(attribute("E1", "Delta", 9, 7));
		var worth = limited(state, 100, new FusionCosts.Limit(149, 0));
		assertTrue(worth.fuseWins());
		assertFalse(worth.tooLittle());
		assertEquals(450, worth.saved());
		var not = limited(state, 100, new FusionCosts.Limit(150, 0));
		assertFalse(not.fuseWins());
		assertFalse(not.fuses());
		assertTrue(not.tooLittle());
		assertEquals(700, not.cost());
		assertEquals(250, not.fuseCost(), "gezeigt wird, was es wirklich kostet");
		assertEquals(0, not.saved());
		var expensive = limited(state, 1, new FusionCosts.Limit(150, 0));
		assertFalse(expensive.fuseWins());
		assertFalse(expensive.tooLittle(), "Kaufen ist sowieso billiger");
		state.shopping().keep("E1", not.fuse().way());
		assertTrue(limited(state, 100, new FusionCosts.Limit(150, 0)).fuses(), "wofür man schon einkauft, das bleibt");
	}

	/** Alle sieben zu kaufen dauert 0,7 Tage. 15 Beta und einen Delta zu kaufen dauert 1,6 und spart 450, also 500 für jeden Tag mehr. */
	@Test
	void notWorthTheWait() {
		var state = new AttributeState();
		state.put(attribute("E1", "Delta", 9, 7));
		assertTrue(limited(state, 100, new FusionCosts.Limit(0, 499)).fuseWins());
		assertTrue(limited(state, 100, new FusionCosts.Limit(0, 501)).tooLittle());
		// Dauert es fertig gekauft noch länger, spricht nichts mehr gegen das Fusionieren. Billiger sein muss es trotzdem.
		var slow = limited(state, 26, new FusionCosts.Limit(0, 1_000));
		assertEquals(List.of(0.0, 182.0, 176.0), List.of(slow.effort(), slow.buy(), slow.fuseCost()));
		assertTrue(slow.fuseWins());
		var cheap = limited(state, 24, new FusionCosts.Limit(0, 1_000));
		assertEquals(List.of(0.0, 168.0, 174.0), List.of(cheap.effort(), cheap.buy(), cheap.fuseCost()));
		assertFalse(cheap.fuseWins() || cheap.tooLittle());
	}

	/** Eine Fusion kostet 50 und gibt zwei Delta. Von Beta bekommt man zehn am Tag, von Delta auch, und wenn er billig ist, nur zwei. */
	private static AttributeCalc.Row limited(AttributeState state, int delta, FusionCosts.Limit limit) {
		return AttributeCalc.of(state, BOOK, new FusionCosts(BOOK, new FusionCosts.Market() {
			@Override
			public double cost(FusionBook.Shard s, int amount) {
				return (double) amount * Map.of("U1", 5, "R1", 5, "E1", delta).getOrDefault(s.id(), 0);
			}

			@Override
			public double days(FusionBook.Shard s, int amount) {
				return s.id().equals("U1") ? amount / 10.0 : s.id().equals("E1") ? amount / (delta < 50 ? 2.0 : 10) : 0;
			}
		}, 0, limit)).rows().getFirst();
	}

	@Test
	void summaryWithoutPrices() {
		var state = new AttributeState();
		assertEquals(List.of(), calc(state, Map.of()).summary(false));
		state.put(attribute("L1", "Epsilon", 9, 5));
		assertEquals(List.of("1 of them can't be bought or fused right now."), calc(state, Map.of()).summary(false));
		assertEquals(List.of("Best way to max them: 7,5 Mio. coins"), calc(state, Map.of("L1", 1_500_000)).summary(true));
	}

	/** Gerechnet wird im Hintergrund mit einer Kopie, neue Seiten dürfen sie nicht mehr ändern. */
	@Test
	void copyIsIndependent() {
		var state = new AttributeState();
		state.put(attribute("C1", "Alpha", 3, 87));
		state.owned("C1", 7, 9);
		var copy = state.copy();
		state.put(attribute("C1", "Alpha", 10, 0));
		state.owned("C1", 0, 10);
		assertEquals(80, copy.need(copy.open().getFirst()));
		assertEquals(9, copy.boxAt());
		assertEquals(1, copy.menuAt());
	}

	/** Liegt schon alles in der Hunting Box, kostet es nichts mehr – auch ohne Bazaar-Preis. */
	@Test
	void nothingLeftToBuy() {
		var state = new AttributeState();
		state.put(attribute("L1", "Epsilon", 9, 5));
		state.owned("L1", 5, 1);
		var calc = calc(state, Map.of());
		assertEquals(0, calc.rows().getFirst().cost());
		assertEquals(0, calc.unpriced() + calc.shards());
	}

	@Test
	void sorting() {
		var state = new AttributeState();
		state.put(attribute("E1", "Delta", 9, 7));
		state.put(attribute("C1", "Alpha", 0, 96));
		state.put(attribute("L1", "Epsilon", 9, 5));
		var rows = calc(state, Map.of("C1", 10, "U1", 5, "R1", 5, "E1", 100)).rows();
		assertEquals(List.of("C1", "E1", "L1"), ids(AttributeCalc.Sort.COST.apply(rows)));
		assertEquals(List.of("E1", "C1", "L1"), ids(AttributeCalc.Sort.SAVED.apply(rows)));
		assertEquals(List.of("C1", "E1", "L1"), ids(AttributeCalc.Sort.NAME.apply(rows)));
	}

	@Test
	void savedFile() {
		var state = new AttributeState();
		state.put(attribute("C1", "Alpha", 3, 87));
		state.totals(new AttributeParser.Totals(299, 280, 325));
		state.owned("C1", 7, 9);
		var read = new Gson().fromJson(new Gson().toJson(state), AttributeState.class).repaired();
		assertEquals(List.copyOf(state.all()), List.copyOf(read.all()));
		assertEquals(80, read.need(read.open().getFirst()));
		assertEquals(state.totals(), read.totals());
		assertEquals(9, read.boxAt());
		assertEquals(0, new Gson().fromJson("{\"attributes\": null, \"owned\": null}", AttributeState.class).repaired().all().size());
		assertEquals(0, new Gson().fromJson("{\"attributes\": {\"X\": null, \"Y\": {\"id\": \"Z9\"}}, \"owned\": {\"C1\": null}}", AttributeState.class).repaired().all().size());
	}
}
