package dev.blazeutils.core.loot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PriceLineTest {
	@Test
	void search() {
		assertEquals("High Class Archfiend Dice", PriceLine.search("high class").orElseThrow().name());
		assertEquals("Archfiend Dice", PriceLine.search("Archfiend Dice").orElseThrow().name());
		assertTrue(PriceLine.search("xyz").isEmpty());
		assertTrue(PriceLine.search(" ").isEmpty());
	}

	@Test
	void format() {
		var q = SellAdvice.Quote.bazaar(1_200_000, 1_300_000, 100, Double.NaN);
		String s = PriceLine.format("Archfiend Dice", q, Double.NaN, "▲ 3 %", false);
		assertTrue(s.startsWith("Archfiend Dice: Sofort "), s);
		assertTrue(s.contains(" · Angebot ") && s.endsWith(" · 24 h ▲ 3 %"), s);
		assertFalse(s.contains("NPC"));
		assertTrue(PriceLine.format("X", null, 5_000, "", false).startsWith("X: "));
		assertTrue(PriceLine.format("X", null, Double.NaN, "", false).contains("kein Preis"));
	}
}
