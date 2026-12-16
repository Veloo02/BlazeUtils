package dev.blazeutils.core;

import dev.blazeutils.core.prep.OwnChecklist;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CarryPrepTest {
	@Test
	void ownChecklistResetsDaily() {
		OwnChecklist c = new OwnChecklist();
		assertTrue(c.add("Gummys"));
		assertFalse(c.add("Gummys"));
		assertTrue(c.add("Cookie"));
		c.ensureDay("2026-12-14");
		c.toggle("Gummys");
		assertEquals(1, c.open());
		assertFalse(c.ensureDay("2026-12-14"));
		assertTrue(c.isChecked("Gummys"));
		assertTrue(c.ensureDay("2026-12-15"));
		assertEquals(2, c.open());
		c.daily = false;
		c.toggle("Cookie");
		c.onSessionStart();
		assertEquals(2, c.open());
		c.remove("Cookie");
		assertEquals(1, c.items.size());
	}
}
