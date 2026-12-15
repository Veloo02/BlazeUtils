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

	@Test
	void pausesAfterSellLines() {
		MobCoins m = new MobCoins();
		m.observe(1_000, true, 0);
		m.onChat("[Bazaar] Sold 64x Enchanted Blaze Powder for 9,000 coins!", 100);
		m.observe(10_000, true, 500);     // Verkauf → nicht gezählt
		m.observe(10_200, true, 6_000);   // nach der Pause wieder Mobs
		assertEquals(200, m.session());
		assertFalse(MobCoins.nonMobIncome("Steve: You sold me out"));
		assertTrue(MobCoins.nonMobIncome("You sold Blaze Rod x1 for 9 Coins!"));
	}

	@Test
	void bigStepIgnored() {
		MobCoins m = new MobCoins();
		m.observe(0, true, 0);
		m.observe(20_000, true, 1);
		assertEquals(0, m.session());
	}
}
