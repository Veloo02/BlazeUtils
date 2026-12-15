package dev.blazeutils.core.loot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SellReminderTest {
	@Test
	void firesOnceAndRearmsBelowHalf() {
		var r = new SellReminder();
		assertFalse(r.observe(5e6, 20e6));
		assertTrue(r.observe(21e6, 20e6));
		assertFalse(r.observe(25e6, 20e6));
		assertFalse(r.observe(12e6, 20e6)); // nur ein bisschen verkauft
		assertFalse(r.observe(22e6, 20e6));
		assertFalse(r.observe(4e6, 20e6));  // verkauft → wieder scharf
		assertTrue(r.observe(20e6, 20e6));
		assertFalse(r.observe(Double.NaN, 20e6));
		assertFalse(new SellReminder().observe(50e6, 0));
	}
}
