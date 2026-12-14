package dev.blazeutils.core;

import dev.blazeutils.core.stats.DpsMeter;
import dev.blazeutils.core.stats.KillForecast;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DpsTest {
	@Test
	void dpsWindowIgnoresHealing() {
		DpsMeter m = new DpsMeter(3_000);
		long hp = 10_000_000;
		for (int t = 0; t <= 3_000; t += 50) {
			m.sample(t, hp);
			hp -= 50_000;                                  // 1 M/s
		}
		assertEquals(1_000_000, m.dps(3_000), 20_000);
		m.sample(3_050, hp + 2_000_000);                   // Heilung → kein negativer Schaden
		assertEquals(1_000_000, m.dps(3_050), 40_000);
		assertEquals(0, m.dps(10_000), 1e-9);               // Fenster leer
		assertEquals(1_000_000, m.averageDps(), 30_000);
		m.pause();
		m.sample(20_000, 5_000_000);                        // nach Pause kein Riesensprung
		assertEquals(0, m.dps(20_000), 1e-9);
	}

	@Test
	void forecastIsSmoothed() {
		assertEquals(10_000 + 6_000, KillForecast.raw(10_000_000, 1_000_000, 6_000));
		assertEquals(-1, KillForecast.raw(1, 0, 0));
		assertEquals(0, KillForecast.raw(0, 0, 0));
		KillForecast f = new KillForecast();
		assertEquals(-1, f.update(0, 1_000, 30_000));       // < 5 s Kampf
		assertEquals(30_000, f.update(5_000, 5_000, 30_000));
		// 1 s später, Rohwert springt auf 10 s → höchstens 2 s Sprung über die normale Sekunde hinaus
		assertEquals(27_000, f.update(6_000, 6_000, 10_000));
		// Rohwert passt genau zur ablaufenden Uhr → bleibt
		assertEquals(26_000, f.update(7_000, 7_000, 26_000));
	}

	@Test
	void demonAverageAndAccuracy() {
		var hist = java.util.List.of(new long[]{10_000, 30_000, 38_000, 60_000}, new long[]{12_000, 35_000, 47_000, -1},
				new long[]{10_000, -1, -1, -1}, new long[]{10_000, 20_000, 500_000, 510_000});
		assertEquals(10_000, KillForecast.averageSegmentMs(hist, 2, 7_000));   // 8 s und 12 s, Ausreißer raus
		assertEquals(7_000, KillForecast.averageSegmentMs(java.util.List.of(), 2, 7_000));
		assertEquals(0.75, KillForecast.accuracy(3, 1), 1e-9);
		assertTrue(Double.isNaN(KillForecast.accuracy(0, 0)));
	}
}
