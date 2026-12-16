package dev.blazeutils.core;

import dev.blazeutils.core.prep.PetCheck;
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
}
