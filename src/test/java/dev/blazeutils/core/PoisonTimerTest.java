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
}
