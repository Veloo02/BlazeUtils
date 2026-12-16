package dev.blazeutils.core;

import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.Layouts;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LayoutsTest {
	@Test
	void layoutKeepsStyleAndFeatures() {
		BlazeConfig c = BlazeConfig.defaults();
		c.pos("splits").color = 0xFF123456;
		c.features.put("B17", true);
		assertTrue(Layouts.apply(c, "Streamer"));
		assertEquals(1.5f, c.pos("splits").scale);
		assertEquals(BlazeConfig.Anchor.TOP_RIGHT, c.pos("splits").anchor);
		assertEquals(0xFF123456, c.pos("splits").color);
		assertTrue(c.feature("B17"));
		assertEquals("Streamer", c.layout);
	}

	@Test
	void standardRestoresDefaults() {
		BlazeConfig c = BlazeConfig.defaults();
		Layouts.apply(c, "Minimal");
		assertNotEquals(1.0f, c.pos("splits").scale);
		Layouts.apply(c, "Standard");
		BlazeConfig d = BlazeConfig.defaults();
		for (var e : d.hud.entrySet()) {
			assertEquals(e.getValue().anchor, c.pos(e.getKey()).anchor, e.getKey());
			assertEquals(e.getValue().dx, c.pos(e.getKey()).dx, e.getKey());
			assertEquals(e.getValue().scale, c.pos(e.getKey()).scale, e.getKey());
		}
		assertFalse(Layouts.apply(c, "Quatsch"));
	}
}
