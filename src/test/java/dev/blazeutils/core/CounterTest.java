package dev.blazeutils.core;

import dev.blazeutils.core.loot.Shards;
import dev.blazeutils.core.perf.PerfMeter;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CounterTest {
	@Test
	void shardsSumAmounts() {
		var c = Shards.count(List.of("2x Inferno Demonlord Shard", "1x Paragon Shard", "Inferno Demonlord Shard", "5x Enchanted Blaze Powder"));
		assertEquals(3, c.get("Inferno Demonlord Shard"));
		assertEquals(1, c.get("Paragon Shard"));
		assertEquals(0, Shards.count(List.of()).get("Paragon Shard"));
	}

	@Test
	void perfMeterRanksByMean() {
		PerfMeter p = new PerfMeter();
		p.record("a", 100);
		p.record("b", 500);
		p.record("total", 900);
		assertEquals(List.of("b", "a"), p.top(2, "total"));
		p.record("a", 200);
		assertTrue(p.mean("a") > 100 && p.mean("a") < 200);
		assertEquals(200, p.peak("a"), 1e-9);
		assertTrue(Double.isNaN(p.mean("x")));
	}
}
