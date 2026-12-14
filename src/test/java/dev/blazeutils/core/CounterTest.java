package dev.blazeutils.core;

import dev.blazeutils.core.loot.Shards;
import dev.blazeutils.core.perf.PerfMeter;
import dev.blazeutils.core.state.MobCounter;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CounterTest {
	@Test
	void mobCounterCountsIncreases() {
		MobCounter m = new MobCounter();
		assertEquals(-1, m.killsLeft(2400));
		m.observe(100);
		m.observe(100);
		m.observe(150);
		m.observe(200);
		assertEquals(2, m.kills());
		assertEquals(50, m.xpPerKill(), 1e-9);
		assertEquals(44, m.killsLeft(2400));
		m.reset();
		assertEquals(0, m.kills());
	}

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
