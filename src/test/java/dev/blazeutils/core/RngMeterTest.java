package dev.blazeutils.core;

import dev.blazeutils.core.loot.RngMeter;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RngMeterTest {
	@Test
	void progressAndBossesLeft() {
		RngMeter r = new RngMeter();
		r.onSelected("High Class Archfiend Dice");
		r.onStored(100_000);
		r.onStored(100_500);
		r.onStored(101_000);
		assertEquals(500, r.xpPerKill(), 1e-9);
		assertEquals(0.505, r.progress(0), 1e-9);
		assertEquals(198, r.bossesLeft(0, 0));
	}

	@Test
	void fallbackAndOverride() {
		RngMeter r = new RngMeter();
		r.onSelected("duplex i");
		assertEquals("Enchanted Book (Duplex I)", r.item());
		r.onStored(5_000);
		assertEquals(-1, r.bossesLeft(0, 0));
		assertEquals(40, r.bossesLeft(0, 500));
		assertEquals(0.5, r.progress(10_000), 1e-9);
	}

	@Test
	void resetAfterDropKeepsAverage() {
		RngMeter r = new RngMeter();
		r.onStored(1000);
		r.onStored(1500);
		r.onStored(0); // Item garantiert gedroppt
		assertEquals(500, r.xpPerKill(), 1e-9);
	}

	@Test
	void planSortsByValuePerBoss() {
		var plan = RngMeter.plan(n -> Map.of("Kelvin Inverter", 400_000.0, "Subzero Inverter", 30_000_000.0).getOrDefault(n, Double.NaN), 500);
		assertEquals("Subzero Inverter", plan.get(0).item());
		assertEquals(30_000.0, plan.get(0).coinsPerBoss(), 1e-6);
		assertEquals(10_000.0, plan.get(1).coinsPerBoss(), 1e-6);
	}

	@Test
	void chatLines() {
		var e = dev.blazeutils.core.parse.ChatParser.parse("§aYou set your §r§cInferno Demonlord RNG Meter §r§ato drop §r§6Kelvin Inverter§a!");
		assertEquals(dev.blazeutils.core.parse.ChatParser.Type.RNG_SET, e.type());
		assertEquals("Kelvin Inverter", e.name());
		var x = dev.blazeutils.core.parse.ChatParser.parse("   §dRNG Meter §f- §d12,345 Stored XP");
		assertEquals(dev.blazeutils.core.parse.ChatParser.Type.RNG_METER, x.type());
		assertEquals(12_345, x.number());
	}

	@Test
	void valuePerHour() {
		RngMeter r = new RngMeter();
		r.onSelected("Subzero Inverter"); // 500k XP
		assertEquals(-1, r.valuePerHour(30_000_000, 20, 0)); // noch kein Schnitt
		r.onStored(1_000);
		r.onStored(1_500);
		// 30M / 500k × 500 XP × 20 Kills/h = 600k/h
		assertEquals(600_000, r.valuePerHour(30_000_000, 20, 0), 1e-6);
	}
}
