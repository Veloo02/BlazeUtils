package dev.blazeutils.core;

import dev.blazeutils.core.model.Attunement;
import dev.blazeutils.core.state.CombatCues;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CombatCuesTest {
	@Test
	void hitFeedback() {
		var h = new CombatCues.HitFeedback();
		h.observe(Attunement.ASHEN, 8, 0);
		h.observe(Attunement.ASHEN, 7, 100);
		assertEquals("−1", h.current(200));
		assertNull(h.current(500));
		h.observe(Attunement.SPIRIT, 8, 600); // Wechsel zählt nicht
		assertNull(h.current(650));
		h.onWrong(700);
		assertEquals("✖", h.current(800));
	}

	@Test
	void demonEta() {
		var d = new CombatCues.DemonProgress();
		d.observe(0, 10_000_000, 10_000_000, 10_000_000);
		d.observe(2_000, 8_000_000, 10_000_000, 10_000_000);
		assertEquals(0.9, d.remaining(), 1e-9);
		assertEquals(18_000, d.etaMs()); // 18M bei 1M/s
		d.reset();
		assertEquals(-1, d.etaMs());
	}

	@Test
	void pillarRescue() {
		var p = new CombatCues.PillarRescue();
		p.observe(0, 7, 8);
		assertFalse(p.impossible(7, 8)); // 8 Treffer bei 2/s = 4 s
		p.observe(2_000, 5, 7);  // nur 0,5 Treffer/s
		assertEquals(0.5, p.hitsPerSecond(), 1e-9);
		assertTrue(p.impossible(5, 7));
		p.observe(3_000, -1, -1);
		assertEquals(2.0, p.hitsPerSecond(), 1e-9);
	}

	@Test
	void bossVisibility() {
		var b = new CombatCues.BossVisibility();
		assertFalse(b.observe(0, true, false, false));
		assertFalse(b.observe(4_000, true, false, false));
		assertTrue(b.observe(5_001, true, false, false));
		assertFalse(b.observe(9_000, true, false, false));
		assertFalse(b.observe(9_500, true, true, false)); // Dämonenphase: normal
	}

	@Test
	void countdownTicks() {
		var c = new CombatCues.CountdownTick();
		assertTrue(Float.isNaN(c.observe(5)));
		assertEquals(1.0f, c.observe(3));
		assertTrue(Float.isNaN(c.observe(3)));
		assertEquals(1.25f, c.observe(2));
		assertEquals(1.5f, c.observe(1));
		assertTrue(Float.isNaN(c.observe(0)));
	}
}
