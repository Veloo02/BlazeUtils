package dev.blazeutils.core;

import dev.blazeutils.core.stats.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RunAnalysisTest {
	private static final ZoneId Z = ZoneOffset.UTC;

	private static long at(int y, int mo, int d, int h) {
		return LocalDateTime.of(y, mo, d, h, 0).toInstant(ZoneOffset.UTC).toEpochMilli();
	}

	private static RunFacts kill(long date, String tier, long spawn, long total, String tag, String... drops) {
		return new RunFacts(date, tier, true, spawn, total, List.of(drops), tag);
	}

	@Test
	void itemNameStripsAmount() {
		assertEquals("Archfiend Dice", RunFacts.itemName("1x Archfiend Dice"));
		assertEquals("3x", RunFacts.itemName("3x"));
		assertEquals("Max x Item", RunFacts.itemName("Max x Item"));
	}

	@Test
	void chronicleCountsBossesBetweenRareDrops() {
		var runs = List.of(
				kill(1, "T4", 1, 2, "", "1x Archfiend Dice"),
				kill(2, "T4", 1, 2, "", "5x Enchanted Blaze Powder"),
				kill(3, "T4", 1, 2, ""),
				new RunFacts(4, "T4", false, 1, -1, List.of(), ""),
				kill(5, "T4", 1, 2, "", "1x Enchanted Book (Smoldering VI)"));
		var c = DropChronicle.of(runs);
		assertEquals(2, c.size());
		assertEquals("Enchanted Book (Smoldering VI)", c.get(0).item());
		assertEquals(4, c.get(0).bossNumber());
		assertEquals(3, c.get(0).bossesSincePrevious());
		assertEquals(1, c.get(1).bossesSincePrevious());
	}

	@Test
	void tagStatsCompareAgainstMean() {
		var runs = List.of(
				kill(1, "T4", 1, 100_000, "Phoenix"), kill(2, "T4", 1, 100_000, "Phoenix"), kill(3, "T4", 1, 100_000, "Phoenix"),
				kill(4, "T4", 1, 120_000, ""), kill(5, "T4", 1, 120_000, ""), kill(6, "T4", 1, 120_000, ""),
				kill(7, "T4", 1, 50_000, "Selten"), kill(8, "T3", 1, 10_000, "Phoenix"));
		var rows = TagStats.of(runs, "T4");
		assertEquals(2, rows.size());
		assertEquals("Phoenix", rows.get(0).tag());
		assertTrue(rows.get(0).deltaMs() < 0);
		assertEquals("ohne Tag", rows.get(1).tag());
		assertEquals("", TagStats.clean(" aus "));
		assertEquals("Phoenix", TagStats.clean(" Phoenix "));
	}

	@Test
	void spawnTrendDirection() {
		var runs = List.of(kill(1, "T4", 120_000, 1, ""), kill(2, "T4", 120_000, 1, ""), kill(3, "T3", 10_000, 1, ""),
				kill(4, "T4", 120_000, 1, ""), kill(5, "T4", 60_000, 1, ""));
		var xp = SpawnTrend.xpPerMinute(runs, "T4", 3000);
		assertEquals(4, xp.size());
		assertEquals(1500, xp.get(0), 0.01);
		assertEquals(3000, xp.get(3), 0.01);
		assertEquals(1, SpawnTrend.direction(xp));
		assertEquals(0, SpawnTrend.direction(List.of(1.0, 2.0)));
		assertEquals(-1, SpawnTrend.direction(List.of(10.0, 10.0, 5.0)));
	}

	@Test
	void yearReviewSummarizesOnlyThatYear() {
		var runs = List.of(
				kill(at(2025, 12, 31, 20), "IV", 1, 50_000, ""),
				kill(at(2026, 3, 1, 20), "IV", 1, 90_000, "", "1x Archfiend Dice"),
				kill(at(2026, 3, 1, 21), "IV", 1, 80_000, ""),
				kill(at(2026, 5, 2, 20), "T3", 1, 30_000, "", "1x Enchanted Book (Smoldering VI)"),
				new RunFacts(at(2026, 5, 3, 9), "IV", false, 1, -1, List.of(), ""));
		var y = YearReview.of(runs, 2026, Z);
		assertEquals(3, y.kills);
		assertEquals(1, y.fails);
		assertEquals(3, y.days);
		assertEquals(80_000, y.bestT4Ms);
		assertEquals("01.03.", y.bestT4Date);
		assertEquals(20, y.favouriteHour);
		assertEquals(2, y.busiestDayKills);
		assertEquals("Enchanted Book (Smoldering VI)", y.rarestDrop);
		assertEquals(2, y.rareDrops);
		assertFalse(y.lines().isEmpty());
		assertTrue(YearReview.of(runs, 2020, Z).lines().isEmpty());
	}
}
