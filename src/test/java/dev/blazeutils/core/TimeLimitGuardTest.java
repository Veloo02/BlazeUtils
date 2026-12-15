package dev.blazeutils.core;

import dev.blazeutils.core.stats.TimeLimitGuard;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TimeLimitGuardTest {
	@Test
	void warnsAfterHoldOnce() {
		TimeLimitGuard g = new TimeLimitGuard();
		assertFalse(g.observe(0, 50_000, 40_000));
		assertFalse(g.observe(2_000, 50_000, 38_000));
		assertTrue(g.observe(3_000, 50_000, 37_000));
		assertFalse(g.observe(4_000, 50_000, 36_000));
		// passt wieder → später erneut möglich
		assertFalse(g.observe(5_000, 30_000, 35_000));
		assertFalse(g.observe(6_000, 40_000, 34_000));
		assertTrue(g.observe(9_000, 40_000, 31_000));
	}

	@Test
	void unknownResetsAndRequiredDps() {
		TimeLimitGuard g = new TimeLimitGuard();
		g.observe(0, 50_000, 40_000);
		assertFalse(g.observe(1_000, -1, 40_000));
		assertFalse(g.observe(3_500, 50_000, 40_000));
		assertEquals(1_000_000, TimeLimitGuard.requiredDps(30_000_000, 40_000, 10_000), 1e-6);
		assertEquals(-1, TimeLimitGuard.requiredDps(30_000_000, 10_000, 10_000));
	}
}
