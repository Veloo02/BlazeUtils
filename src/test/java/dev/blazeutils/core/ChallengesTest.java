package dev.blazeutils.core;

import dev.blazeutils.core.goals.Challenges;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ChallengesTest {
	@Test
	void weeklyGeneration() {
		Challenges c = new Challenges();
		assertTrue(c.ensureWeek(LocalDate.of(2026, 12, 14), 160_000, 3.4, 60));
		assertFalse(c.ensureWeek(LocalDate.of(2026, 12, 20), 1, 1, 1)); // gleiche Woche
		assertEquals(3, c.list.size());
		assertEquals(70, c.list.get(0).target); // 60 × 1,1 → auf 5 aufgerundet
		assertEquals(2, c.list.get(2).threshold);
		assertTrue(c.ensureWeek(LocalDate.of(2026, 12, 21), -1, Double.NaN, 0));
		assertEquals(1, c.list.size());
		assertEquals(25, c.list.get(0).target);
	}

	@Test
	void progressAndDone() {
		Challenges c = new Challenges();
		c.ensureWeek(LocalDate.of(2026, 12, 14), 160_000, 3.4, 0);
		var fast = c.list.get(1);
		for (int i = 0; i < 4; i++) assertTrue(c.onRun(new Challenges.Run("IV", true, 150_000, 0)).isEmpty());
		assertTrue(c.onRun(new Challenges.Run("IV", false, 100_000, 0)).isEmpty()); // Fail zählt nicht
		assertTrue(c.onRun(new Challenges.Run("III", true, 100_000, 0)).isEmpty() || !fast.done);
		var done = c.onRun(new Challenges.Run("IV", true, 150_000, 5));
		assertTrue(done.contains(fast));
		assertEquals(4, c.list.get(2).progress); // nur Runs mit ≤ 2 falschen Treffern
		assertEquals("5 T4 runs under 160s (your avg)", fast.title(ms -> ms / 1000 + "s"));
	}
}
