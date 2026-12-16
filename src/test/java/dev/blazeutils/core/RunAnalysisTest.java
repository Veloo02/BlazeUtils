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
}
