package dev.blazeutils.core;

import dev.blazeutils.core.goals.LevelForecast;
import dev.blazeutils.core.loot.LuckMath;
import dev.blazeutils.core.stats.TopRuns;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ForecastTest {
	@Test
	void topRunsSorted() {
		var t = TopRuns.top(List.of(new TopRuns.Entry(160_000, 1, false), new TopRuns.Entry(-1, 2, false),
				new TopRuns.Entry(150_000, 3, true), new TopRuns.Entry(170_000, 4, false)), 2);
		assertEquals(2, t.size());
		assertEquals(150_000, t.get(0).totalMs());
		assertEquals(160_000, t.get(1).totalMs());
	}

	@Test
	void levelDate() {
		double h = LevelForecast.hours(163, 17.3);
		assertEquals(9.42, h, 0.01);
		assertEquals(LocalDate.of(2026, 12, 22), LevelForecast.date(h, 8.4, LocalDate.of(2026, 12, 14)));
		assertNull(LevelForecast.date(Double.NaN, 8, LocalDate.of(2026, 12, 14)));
		assertTrue(Double.isNaN(LevelForecast.hours(10, 0)));
		long now = 100L * 24 * 3_600_000;
		assertEquals(2.0, LevelForecast.hoursPerWeek(new long[]{8 * 3_600_000L, 5 * 3_600_000L}, new long[]{now - 1_000, now - 40L * 24 * 3_600_000}, now), 1e-9);
	}

	@Test
	void percentFormat() {
		assertEquals("0.25", dev.blazeutils.core.text.Fmt.percent(0.25));
		assertEquals("2", dev.blazeutils.core.text.Fmt.percent(2.0));
		assertEquals("0.0004", dev.blazeutils.core.text.Fmt.percent(0.0004));
	}

	@Test
	void dropChance() {
		// 0,25 % in 100 Bossen ≈ 22 %
		assertEquals(0.221, LuckMath.atLeastOne(0.0025, 100), 0.001);
	}
}
