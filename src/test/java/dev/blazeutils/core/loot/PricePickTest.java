package dev.blazeutils.core.loot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PricePickTest {
	@Test
	void sellOfferWins() {
		assertEquals(110, PricePick.bazaar(100, 110));
	}

	@Test
	void fallsBackToInstantSell() {
		assertEquals(100, PricePick.bazaar(100, 0));
		assertEquals(100, PricePick.bazaar(100, Double.NaN));
		assertTrue(Double.isNaN(PricePick.bazaar(0, 0)));
	}
}
