package dev.blazeutils.core.loot;

import dev.blazeutils.core.model.Tier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class SessionProfitTest {
	private static Function<String, OptionalDouble> prices(Map<String, Double> m) {
		return n -> m.containsKey(n) ? OptionalDouble.of(m.get(n)) : OptionalDouble.empty();
	}

	@Test
	void recomputesWithNewPrices() {
		var s = new SessionProfit();
		s.add(new SessionProfit.Kill(Tier.IV, List.of(new ProfitCalc.Item("Kelvin Inverter", 1)), 0, -1, false));
		s.add(new SessionProfit.Kill(Tier.IV, List.of(new ProfitCalc.Item("Kelvin Inverter", 2)), 0, -1, false));
		assertEquals(300_000, s.total(prices(Map.of("Kelvin Inverter", 100_000.0)), 0, false), 1e-6);
		// Preis steigt → ganze Session neu bewertet
		assertEquals(List.of(150_000.0, 450_000.0), s.curve(prices(Map.of("Kelvin Inverter", 150_000.0)), 0, false));
	}

	@Test
	void questCostAndTaxApply() {
		var s = new SessionProfit();
		s.add(new SessionProfit.Kill(Tier.IV, List.of(new ProfitCalc.Item("X", 1)), 50_000, -1, false));
		assertEquals(100_000 * 0.99 - 50_000, s.total(prices(Map.of("X", 100_000.0)), 1, false), 1e-6);
	}

	@Test
	void perHourNeedsAMinute() {
		assertTrue(Double.isNaN(SessionProfit.perHour(1000, 30_000)));
		assertEquals(2_000_000, SessionProfit.perHour(1_000_000, 1_800_000), 1e-6);
	}

	@Test
	void restoreAndClear() {
		var s = new SessionProfit();
		s.add(new SessionProfit.Kill(Tier.II, List.of(), -1, -1, false));
		var copy = s.kills();
		s.clear();
		assertEquals(0, s.total(n -> OptionalDouble.empty(), 0, false));
		s.restore(copy);
		assertEquals(1, s.size());
	}
}
