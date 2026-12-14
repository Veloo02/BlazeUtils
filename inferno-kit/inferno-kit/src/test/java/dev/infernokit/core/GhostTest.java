package dev.infernokit.core;

import dev.infernokit.core.splits.Ghost;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GhostTest {
	@Test
	void interpolationAndLead() {
		Ghost g = new Ghost();
		assertTrue(Double.isNaN(g.hpAt(1000)));
		g.add(0, 1.0);
		g.add(10_000, 0.5);
		g.add(20_000, 0.0);
		g.add(15_000, 0.2);                       // rückwärts → ignoriert
		assertEquals(3, g.length());
		assertEquals(0.75, g.hpAt(5_000), 1e-6);
		assertEquals(0.0, g.hpAt(30_000), 1e-6);
		assertEquals(5.0, g.leadPercent(5_000, 0.70), 1e-4);   // 5 Prozentpunkte voraus
		Ghost c = g.compact();
		assertEquals(3, c.at.length);
		assertEquals(0.25, c.hpAt(15_000), 1e-6);
	}
}
