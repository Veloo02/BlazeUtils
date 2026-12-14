package dev.blazeutils.core;

import dev.blazeutils.core.loot.DropStats;
import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.stats.LagMeter;
import dev.blazeutils.core.stats.SplitAnalysis;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AnalysisTest {

	@Test
	void leverIsPhaseTwo() {
		List<long[]> runs = List.of(
				new long[]{40_000, 60_000, 75_000, 100_000},
				new long[]{41_000, 62_000, 77_000, 120_000},
				new long[]{40_500, 61_000, 76_000, 101_000});
		var r = SplitAnalysis.analyze(Tier.II.segmentNames(), runs, List.of(2, 6, 4));
		assertEquals(3, r.runs());
		assertEquals(3, r.lever());                       // Phase 2 schwankt am meisten
		assertEquals(4.0, r.meanWrongHits(), 1e-9);
		assertEquals(100_000, r.bestTotalMs());
		assertEquals(40_000, r.segments().get(0).bestMs());
		assertTrue(r.segments().get(3).potentialMs() > r.segments().get(0).potentialMs());
	}

	@Test
	void lagMeter() {
		LagMeter m = new LagMeter();
		assertEquals(20.0, m.tps(), 1e-9);
		for (int i = 0; i <= 5; i++) m.sample(i * 1_000L, i * 20L);
		assertEquals(20.0, m.tps(), 1e-9);
		assertFalse(m.lagging());
		LagMeter slow = new LagMeter();
		for (int i = 0; i <= 5; i++) slow.sample(i * 1_000L, i * 14L);
		assertEquals(14.0, slow.tps(), 1e-9);
		assertTrue(slow.lagging());
	}

	@Test
	void luckIndex() {
		List<List<String>> bosses = new ArrayList<>();
		for (int i = 0; i < 400; i++) bosses.add(i == 10 ? List.of("High Class Archfiend Dice") : List.of());
		var stats = DropStats.compute(bosses);
		double luck = DropStats.luckIndex(stats, 400, 0.25);
		// erwartet bei ≤0,25 %: 400 × (0,25+0,25+0,25+0,1+0,1+0,1+0,05+0,0004) % ≈ 4,4 → 1 Drop ≈ 0,23×
		assertEquals(1 / (400 * (0.25 * 3 + 0.1 * 3 + 0.05 + 0.0004) / 100), luck, 1e-6);
	}
}
