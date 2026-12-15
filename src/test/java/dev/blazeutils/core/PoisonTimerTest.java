package dev.blazeutils.core;

import dev.blazeutils.core.state.PoisonTimer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PoisonTimerTest {
	@Test
	void countsDownFromFirstSighting() {
		PoisonTimer p = new PoisonTimer();
		assertEquals(-1, p.secondsLeft(0));
		p.observe(true, 1000);
		assertEquals(20, p.secondsLeft(1000));
		p.observe(true, 6500);
		assertEquals(15, p.secondsLeft(6500));
		assertEquals(0, p.secondsLeft(30_000));
		assertEquals(1, p.applications());
	}

	@Test
	void disappearingStopsAndReapplyCounts() {
		PoisonTimer p = new PoisonTimer();
		p.observe(true, 0);
		p.observe(false, 21_000);
		assertFalse(p.active());
		p.observe(true, 25_000);
		assertEquals(20, p.secondsLeft(25_000));
		assertEquals(2, p.applications());
		p.reset();
		assertEquals(0, p.applications());
	}

	@Test
	void warnsOncePerApplication() {
		PoisonTimer p = new PoisonTimer();
		assertFalse(p.warnDue(0, 3));
		p.observe(true, 0);
		assertFalse(p.warnDue(16_000, 3)); // noch 4 s
		assertTrue(p.warnDue(17_500, 3));
		assertFalse(p.warnDue(18_500, 3));
		assertFalse(p.warnDue(25_000, 3)); // abgelaufen
		p.observe(false, 26_000);
		p.observe(true, 27_000);
		assertTrue(p.warnDue(44_500, 3));
	}
}
