package dev.blazeutils.core;

import dev.blazeutils.core.loot.ProfitCalc;
import dev.blazeutils.core.model.Tier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.*;

class ProfitTest {
	private static final Map<String, Double> PRICES = Map.of("Kelvin Inverter", 1_000_000.0, "Derelict Ashe", 1_000.0,
			"Bundle of Magma Arrows", 50_000.0);

	private static OptionalDouble price(String name) {
		Double p = PRICES.get(name);
		return p == null ? OptionalDouble.empty() : OptionalDouble.of(p);
	}

	@Test
	void t4RunProfit() {
		var r = ProfitCalc.run(Tier.IV, List.of(new ProfitCalc.Item("Kelvin Inverter", 1), new ProfitCalc.Item("Bundle of Magma Arrows", 2),
				new ProfitCalc.Item("Unbekanntes Ding", 1)), ProfitTest::price, 0, -1, -1, true);
		assertEquals(1_100_000.0, r.dropValue(), 1e-6);
		assertEquals(80_000.0, r.derelictValue(), 1e-6);
		assertEquals(150_000.0, r.cost(), 1e-6);
		assertEquals(1, r.unpriced());
		assertEquals(1_030_000.0, r.profit(), 1e-6);
	}

	@Test
	void taxMagicFindAndAutoSlayerCost() {
		var r = ProfitCalc.run(Tier.IV, List.of(new ProfitCalc.Item("Kelvin Inverter", 1)), ProfitTest::price, 1.25, 160_000, 150, true);
		assertEquals(987_500.0, r.dropValue(), 1e-6);
		assertEquals(80 * 2.5 * 1_000 * 0.9875, r.derelictValue(), 1e-6);
		assertEquals(160_000.0, r.cost(), 1e-6);
	}
}
