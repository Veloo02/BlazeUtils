package dev.blazeutils.core;

import dev.blazeutils.core.loot.SellAdvice;
import dev.blazeutils.core.loot.SellAdvice.Method;
import dev.blazeutils.core.loot.SellAdvice.Quote;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SellAdviceTest {

	@Test
	void offerWhenSpreadIsBig() {
		var a = SellAdvice.best(Quote.bazaar(100_000, 120_000, 50_000, Double.NaN), 0);
		assertEquals(Method.OFFER, a.method());
		assertEquals(120_000, a.price(), 1);
		assertTrue(a.text().contains("+20"));
		assertFalse(a.text().contains("take a while"));
	}

	@Test
	void slowItemsGetAHint() {
		var a = SellAdvice.best(Quote.bazaar(100_000, 120_000, 40, Double.NaN), 0);
		assertTrue(a.text().contains("take a while"));
	}

	@Test
	void instantWhenSpreadSmall() {
		assertEquals(Method.INSTANT, SellAdvice.best(Quote.bazaar(100_000, 102_000, 50_000, Double.NaN), 1.25).method());
	}

	@Test
	void npcBeatsBazaar() {
		assertEquals(Method.NPC, SellAdvice.best(Quote.bazaar(5, 6, 1000, 10), 0).method());
	}

	@Test
	void auctionAndUnknown() {
		var a = SellAdvice.best(Quote.auction(1_000_000, Double.NaN), 1);
		assertEquals(Method.AUCTION, a.method());
		assertEquals(990_000, a.price(), 1);
		assertEquals(Method.UNKNOWN, SellAdvice.best(null, 0).method());
		assertTrue(Double.isNaN(Quote.bazaar(0, 5, 1, 0).spreadPercent()));
	}

	@Test
	void inventoryWorth() {
		var stacks = List.of(new SellAdvice.Stack("Kelvin Inverter", 2), new SellAdvice.Stack("Dirt", 64),
				new SellAdvice.Stack("Blaze Rod Distillate", 10), new SellAdvice.Stack("Mystery", 1), new SellAdvice.Stack("Kelvin Inverter", 1));
		var w = SellAdvice.worth(stacks, n -> !n.equals("Dirt"),
				n -> switch (n) {
					case "Kelvin Inverter" -> 100.0;
					case "Blaze Rod Distillate" -> 5.0;
					default -> Double.NaN;
				});
		assertEquals(350, w.total(), 0.01);
		assertEquals("Kelvin Inverter", w.rows().get(0).getKey());
		assertEquals(300, w.rows().get(0).getValue(), 0.01);
		assertEquals(1, w.unknown());
	}

	@Test
	void planGroupsAndSorts() {
		var stacks = List.of(new SellAdvice.Stack("Kelvin Inverter", 1), new SellAdvice.Stack("Dirt", 64),
				new SellAdvice.Stack("Kelvin Inverter", 2), new SellAdvice.Stack("Archfiend Dice", 1), new SellAdvice.Stack("Mana Disintegrator", 1));
		var plan = SellAdvice.plan(stacks, n -> !n.equals("Dirt"), n -> switch (n) {
			case "Kelvin Inverter" -> Quote.bazaar(100_000, 101_000, 9_000, Double.NaN);
			case "Archfiend Dice" -> Quote.auction(900_000, Double.NaN);
			default -> null;
		}, 0);
		assertEquals(2, plan.size());
		assertEquals("Archfiend Dice", plan.get(0).name());
		assertEquals(3, plan.get(1).count());
		assertEquals(300_000, plan.get(1).total(), 1);
		assertEquals(Method.INSTANT, plan.get(1).advice().method());
	}
}
