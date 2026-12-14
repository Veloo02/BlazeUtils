package dev.blazeutils.core;

import dev.blazeutils.core.loot.Consumption;
import dev.blazeutils.core.loot.PriceAlerts;
import dev.blazeutils.core.loot.PriceHistory;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PriceTest {
	private static final long H = 3_600_000L;

	@Test
	void historyThrottlesTrimsAndTrends() {
		PriceHistory h = new PriceHistory();
		assertTrue(h.record("Dice", 100, 0));
		assertFalse(h.record("Dice", 110, 10 * 60_000));
		assertTrue(h.record("Dice", 120, 12 * H));
		assertEquals(10.0, h.changePercent("Dice", 110, 24 * H), 1e-9); // gegen den Wert von vor 24 h (100)
		assertTrue(Double.isNaN(h.changePercent("Dice", 110, 2 * H)));
		assertTrue(h.record("Dice", 130, 15 * 24 * H));
		assertEquals(1, h.values("Dice").size()); // ältere als 14 Tage entfernt
		assertEquals("▲ 10 %", PriceHistory.arrow(10.2));
		assertEquals("▼ 5 %", PriceHistory.arrow(-5));
		assertEquals("= 0 %", PriceHistory.arrow(0.2));
		assertEquals("", PriceHistory.arrow(Double.NaN));
	}

	@Test
	void alertsFireOnceOnCrossing() {
		PriceAlerts a = new PriceAlerts();
		a.alerts.add(new PriceAlerts.Alert("Dice", true, 1_000));
		a.alerts.add(new PriceAlerts.Alert("Rune", false, 50));
		Map<String, Double> p = new java.util.HashMap<>(Map.of("Dice", 900.0, "Rune", 60.0));
		assertTrue(a.check(n -> p.getOrDefault(n, Double.NaN)).isEmpty());
		p.put("Dice", 1_100.0);
		assertEquals(1, a.check(n -> p.getOrDefault(n, Double.NaN)).size());
		assertTrue(a.check(n -> p.getOrDefault(n, Double.NaN)).isEmpty());
		p.put("Dice", 900.0);
		p.put("Rune", 40.0);
		var f = a.check(n -> p.getOrDefault(n, Double.NaN));
		assertEquals("Rune", f.get(0).item);
	}

	@Test
	void consumption() {
		assertEquals(900_000, Consumption.netPerHour(1_000_000, 100_000), 1e-9);
		assertTrue(Double.isNaN(Consumption.netPerHour(Double.NaN, 1)));
		assertEquals(150_000, Consumption.perHour(100_000, 50_000));
		assertEquals(50_000, Consumption.perHour(Double.NaN, 50_000));
	}
}
