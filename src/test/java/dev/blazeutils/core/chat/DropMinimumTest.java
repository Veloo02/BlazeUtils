package dev.blazeutils.core.chat;

import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.text.Numbers;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.*;

/** G15: Drops im Chat erst ab X Coins. */
class DropMinimumTest {
	private static final Map<String, Double> PRICES = Map.of("Kelvin Inverter", 900_000.0, "High Class Archfiend Dice", 30_000_000.0,
			"Enchanted Blaze Powder", 1_500.0);

	private static boolean hidden(ChatFilterSettings s, String drop) {
		var filter = new ChatFilter(e -> {
			Double p = PRICES.get(e.name());
			return p == null ? OptionalDouble.empty() : OptionalDouble.of(p * Math.max(1, e.number()));
		});
		return filter.decide(ChatParser.parse("RARE DROP! (" + drop + ") (+250% ✯ Magic Find)"), s, true, 0).hide();
	}

	@Test
	void onlyValuableDropsStay() {
		ChatFilterSettings s = ChatFilterSettings.defaults();
		s.showDrop.put("Enchanted Blaze Powder", true);
		s.showDrop.put("Kelvin Inverter", true);
		assertFalse(hidden(s, "Kelvin Inverter"), "aus = wie bisher");
		s.dropMinCoins = 1_000_000;
		assertTrue(hidden(s, "Kelvin Inverter"));
		assertFalse(hidden(s, "High Class Archfiend Dice"));
		assertTrue(hidden(s, "32x Enchanted Blaze Powder"));
		s.dropMinCoins = 40_000;
		assertFalse(hidden(s, "32x Enchanted Blaze Powder"), "zählt Preis mal Menge");
	}

	@Test
	void unknownPriceStaysVisibleAndHiddenItemsStayHidden() {
		ChatFilterSettings s = ChatFilterSettings.defaults();
		s.dropMinCoins = 1_000_000;
		s.showDrop.put("Scorched Books", true);
		assertFalse(hidden(s, "Scorched Books"));
		s.showDrop.put("High Class Archfiend Dice", false);
		assertTrue(hidden(s, "High Class Archfiend Dice"), "in der Liste ausgeschaltet bleibt aus");
	}

	@Test
	void priceBeatsTheDefaultListButNotYourOwnSwitch() {
		ChatFilterSettings s = ChatFilterSettings.defaults();
		assertTrue(hidden(s, "Kelvin Inverter"), "ohne Mindestwert: häufiger Drop ist standardmäßig aus");
		s.dropMinCoins = 500_000;
		assertFalse(hidden(s, "Kelvin Inverter"), "900k ist mehr als 500k");
		s.showDrop.put("Kelvin Inverter", false);
		assertTrue(hidden(s, "Kelvin Inverter"), "selbst ausgeschaltet bleibt aus");
		s.showDrop.put("Enchanted Blaze Powder", true);
		assertTrue(hidden(s, "Enchanted Blaze Powder"), "„Show all drops“ hebt den Mindestwert nicht auf");
		assertTrue(hidden(s, "Mana Disintegrator"), "ohne Preis entscheidet die Liste");
		s.showUnknownDrops = false;
		assertTrue(hidden(s, "Something New"));
	}

	private static double typed(String text) {
		return Numbers.parseInput(text).orElse(-1);
	}

	@Test
	void amountsAsPeopleTypeThem() {
		assertEquals(250_000, typed("250k"));
		assertEquals(1_500_000, typed("1.5M"));
		assertEquals(1_500_000, typed("1,5m"));
		assertEquals(250_000, typed("250.000"));
		assertEquals(250_000, typed("250,000"));
		assertEquals(1_250_000, typed("1.250.000"));
		assertEquals(2_000_000_000, typed("2 B"));
		assertEquals(0, typed("0"));
		assertEquals(-1, typed("viel"));
		assertEquals(-1, typed("5kk"));
	}

	@Test
	void shownAmountIsNeverRounded() {
		assertEquals("250k", Numbers.exact(250_000));
		assertEquals("1.5M", Numbers.exact(1_500_000));
		assertEquals("1.25M", Numbers.exact(1_250_000));
		assertEquals("1234567", Numbers.exact(1_234_567));
		for (long v : new long[]{0, 1, 999, 1_000, 1_001, 12_345, 100_000, 999_999, 1_000_500, 1_005_000, 2_000_000_000L, 1_234_000_000L, 1_234_500_000L}) {
			assertEquals(v, Math.round(typed(Numbers.exact(v))), Numbers.exact(v));
		}
	}
}
