package dev.blazeutils.core;

import dev.blazeutils.core.coach.TierGuide;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TierGuideTest {
	@Test
	void cards() {
		assertTrue(TierGuide.of(0).isEmpty());
		assertTrue(TierGuide.of(5).isEmpty());
		for (int t = 1; t <= 4; t++) {
			var g = TierGuide.of(t);
			assertEquals(4, g.size());
			for (var s : g) assertFalse(s.lines().isEmpty(), s.title());
		}
		String t1 = String.join(" ", TierGuide.of(1).get(1).lines());
		assertFalse(t1.contains("Hellion Shield:"));
		String t4 = String.join(" ", TierGuide.of(4).get(1).lines());
		assertTrue(t4.contains("Trail of Fire") && t4.contains("Fire Pits"));
	}
}
