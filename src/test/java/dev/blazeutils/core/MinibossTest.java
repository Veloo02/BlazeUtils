package dev.blazeutils.core;

import dev.blazeutils.core.parse.NameplateParser;
import dev.blazeutils.core.state.MinibossTracker;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** H5 Miniboss-Panel. */
class MinibossTest {

	@Test
	void recognisesMinibossNameplates() {
		// ❓ Form des Namensschilds noch per Dump prüfen – angenommen wie andere SkyBlock-Mobs
		assertEquals("Flare Demon", NameplateParser.miniboss("[Lv100] Flare Demon 1.5M❤").orElseThrow());
		assertEquals("Burningsoul Demon", NameplateParser.miniboss("Burningsoul Demon 800k/2M❤").orElseThrow());
		assertTrue(NameplateParser.miniboss("Flare Demon").isEmpty(), "ohne HP kein Treffer");
		assertTrue(NameplateParser.miniboss("☠ Inferno Demonlord 45M❤").isEmpty());
	}

	@Test
	void panelLifecycle() {
		MinibossTracker m = new MinibossTracker();
		assertFalse(m.active(0));
		m.onSpawned("Kindleheart Demon", 1_000);
		assertTrue(m.active(2_000), "Chat da, Namensschild noch nicht");
		m.onSeen("Flare Demon", 500, 2_500);
		assertEquals(-1, m.hp(), "anderer Miniboss wird ignoriert");
		m.onSeen("Kindleheart Demon", 2_000_000, 3_000);
		m.onSeen("Kindleheart Demon", 1_000_000, 4_000);
		assertEquals(1_000_000, m.hp());
		assertEquals(2_000_000, m.maxHp());
		assertEquals(3_000, m.ageMs(4_000));
		assertTrue(m.active(7_000));
		assertFalse(m.active(4_000 + MinibossTracker.GONE_AFTER_MS + 1), "Namensschild weg → erledigt");
	}

	@Test
	void deadOrNeverSeen() {
		MinibossTracker m = new MinibossTracker();
		m.onSpawned("Flare Demon", 0);
		assertFalse(m.active(MinibossTracker.UNSEEN_TIMEOUT_MS + 1));
		m.onSpawned("Flare Demon", 0);
		m.onSeen("Flare Demon", 0, 100);
		assertFalse(m.active(200), "0 HP = tot");
		m.reset();
		assertFalse(m.waiting());
	}
}
