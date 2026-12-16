package dev.blazeutils.core;

import dev.blazeutils.core.prep.PetCheck;
import dev.blazeutils.core.state.WrongMobs;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PetAndMobsTest {
	@Test
	void petLines() {
		PetCheck p = new PetCheck();
		assertTrue(p.warning("Phoenix").isEmpty()); // unbekannt → nichts sagen
		assertTrue(p.onChat("Autopet equipped your [Lvl 100] Subzero Wisp! VIEW RULE"));
		assertEquals("Subzero Wisp", p.active());
		assertEquals("Subzero Wisp active – Phoenix forgotten?", p.warning("Phoenix").orElseThrow());
		assertTrue(p.onChat("You summoned your Phoenix ✦!"));
		assertEquals("Phoenix", p.active());
		assertTrue(p.warning("phoenix").isEmpty());
		assertTrue(p.onChat("You despawned your Phoenix!"));
		assertTrue(p.warning("Phoenix").orElseThrow().startsWith("No pet active"));
		assertFalse(p.onChat("[MVP+] Steve: You summoned your Phoenix!"));
	}

	@Test
	void wrongMobs() {
		assertEquals(28.5, WrongMobs.combatGain("❤ 1200/1500     +28.5 Combat (45.2%)     ❈ 300 Defense").orElseThrow(), 1e-9);
		WrongMobs w = new WrongMobs();
		w.onProgress(100);
		boolean hit = false;
		for (int i = 0; i < WrongMobs.THRESHOLD; i++) hit = w.onActionBar("+10 Combat (1,0" + i + "0/2,000)", true);
		assertTrue(hit);
		assertFalse(w.onActionBar("+10 Combat (x) again", true)); // nur einmal
	}

	@Test
	void progressResets() {
		WrongMobs w = new WrongMobs();
		w.onProgress(100);
		for (int i = 0; i < 4; i++) w.onActionBar("+10 Combat (" + i + ")", true);
		w.onProgress(150);
		for (int i = 0; i < 4; i++) assertFalse(w.onActionBar("+10 Combat (b" + i + ")", true));
		assertFalse(w.onActionBar("+10 Combat (c)", false));
	}

	@Test
	void hpChangesDoNotCount() {
		WrongMobs w = new WrongMobs();
		w.onProgress(100);
		for (int hp = 1000; hp < 1100; hp += 10) {
			assertFalse(w.onActionBar("❤ " + hp + "/1500     +28.5 Combat (45.2%)     ❈ 300 Defense", true));
		}
	}
}
