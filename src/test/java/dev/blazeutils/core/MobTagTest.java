package dev.blazeutils.core;

import dev.blazeutils.core.parse.MobTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MobTagTest {
	@Test
	void levelNameAndMax() {
		MobTag t = MobTag.parse("[Lv250] Flare Demon 4.5M/6M❤").orElseThrow();
		assertEquals(250, t.level());
		assertEquals("Flare Demon", t.name());
		assertEquals(4_500_000, t.hp());
		assertEquals(6_000_000, t.maxHp());
		assertEquals(0.75, t.fraction(), 1e-9);
	}

	@Test
	void bossWithoutMax() {
		MobTag t = MobTag.parse("☠ Inferno Demonlord 45M❤").orElseThrow();
		assertEquals("Inferno Demonlord", t.name());
		assertEquals(45_000_000, t.hp());
		assertEquals(-1, t.fraction());
	}

	@Test
	void commasAndNoTag() {
		assertEquals(1_250, MobTag.parse("[Lv12] Blaze 1,250/2,000❤").orElseThrow().hp());
		assertTrue(MobTag.parse("Steve's SLAYER BOSS").isEmpty());
		assertTrue(MobTag.parse("12❤").isEmpty());
	}
}
