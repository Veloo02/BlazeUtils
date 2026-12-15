package dev.blazeutils.core.loot;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.*;

class DropShareTest {
	private static final Map<String, Double> P = Map.of("Archfiend Dice", 1_000_000.0, "Derelict Ashe", 1_000.0, "Lavatears Runebook", 0.0);

	private static OptionalDouble price(String n) {
		Double v = P.get(n);
		return v == null ? OptionalDouble.empty() : OptionalDouble.of(v);
	}

	@Test
	void sumsAmountsSortsByValueAndComputesShares() {
		var rows = DropShare.of(List.of("1x Archfiend Dice", "500x Derelict Ashe", "500x Derelict Ashe", "2x Unbekannt", "1x Lavatears Runebook"),
				DropShareTest::price, 10);
		assertEquals(2, rows.size(), "ohne Preis bzw. Preis 0 fällt weg");
		assertEquals("Archfiend Dice", rows.get(0).item());
		assertEquals(1000, rows.get(1).amount());
		assertEquals(50.0, rows.get(0).percent(), 1e-9);
		assertEquals(50.0, rows.get(1).percent(), 1e-9);
	}

	@Test
	void limitAndBar() {
		assertEquals(1, DropShare.of(List.of("Archfiend Dice", "3x Derelict Ashe"), DropShareTest::price, 1).size());
		assertTrue(DropShare.of(List.of(), DropShareTest::price, 5).isEmpty());
		assertEquals("█████", DropShare.bar(50));
		assertEquals("▏", DropShare.bar(2));
		assertEquals("", DropShare.bar(0));
	}
}
