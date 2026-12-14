package dev.blazeutils.core;

import dev.blazeutils.core.loot.MobCoins;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MobCoinsTest {
	@Test
	void countsOnlySmallGainsWhileSpawning() {
		MobCoins m = new MobCoins();
		m.observe(1_000_000, true);   // Basis
		m.observe(1_000_120, true);   // +120 Mob
		m.observe(1_000_300, false);  // nicht in der Spawnphase
		m.observe(1_000_400, true);   // +100
		m.observe(5_000_400, true);   // großer Sprung → ignoriert
		m.observe(4_900_000, true);   // Abzug → nur neue Basis
		m.observe(4_900_050, true);   // +50
		m.observe(-1, true);          // unbekannt
		assertEquals(270, m.session());
		m.resetSession();
		assertEquals(0, m.session());
		assertEquals(270, m.total());
	}
}
