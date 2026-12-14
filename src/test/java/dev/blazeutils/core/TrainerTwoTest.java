package dev.blazeutils.core;

import dev.blazeutils.core.coach.PillarTrainer;
import dev.blazeutils.core.stats.Sparkline;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TrainerTwoTest {
	@Test
	void pillarTrainerCountsHitsAndFails() {
		PillarTrainer t = new PillarTrainer(1, 0);
		assertEquals(PillarTrainer.Click.IGNORED, t.click(100, 0.5, 0.5, 1));
		long now = PillarTrainer.PAUSE_MS;
		t.tick(now);
		assertTrue(t.active());
		for (int i = 0; i < 8; i++) {
			double[] p = t.target(now + 100 * i);
			assertEquals(PillarTrainer.Click.HIT, t.click(now + 100 * i, p[0], p[1], 1));
		}
		assertEquals(1, t.round());
		assertEquals(700, t.averageMs());
		// Fehlklick weit daneben, dann Zeit ablaufen lassen
		now += 700 + PillarTrainer.PAUSE_MS;
		t.tick(now);
		assertEquals(PillarTrainer.Click.MISS, t.click(now, 0.0, 0.0, 1));
		for (int r = 1; r < PillarTrainer.ROUNDS; r++) {
			now += PillarTrainer.TIME_MS + 1;
			t.tick(now);
			now += PillarTrainer.PAUSE_MS;
			t.tick(now);
		}
		assertTrue(t.finished());
		assertEquals(4, t.failed());
		assertEquals(700 + 4 * PillarTrainer.TIME_MS + 100, t.score());
	}

	@Test
	void sparklineAndTrace() {
		assertEquals("▁▅█", Sparkline.of(List.of(0.0, 5.0, 10.0)));
		assertEquals(List.of(1.5, 3.5), Sparkline.shrink(List.of(1.0, 2.0, 3.0, 4.0), 2));
		Sparkline.Trace tr = new Sparkline.Trace(1_000);
		tr.add(100, 10);
		tr.add(900, 20);
		tr.add(3_100, 40); // Lücke bei 1 und 2
		tr.mark(3_000);
		assertEquals(List.of(15.0, 0.0, 0.0, 40.0), tr.values());
		assertEquals("▄▁▁│█", Sparkline.withMarks(tr.values(), tr.marks()));
		assertArrayEquals(new int[]{15, 0, 0, 40}, tr.encode());
	}
}
