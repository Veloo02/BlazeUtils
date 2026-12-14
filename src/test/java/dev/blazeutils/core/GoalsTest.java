package dev.blazeutils.core;

import dev.blazeutils.core.goals.Goals;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GoalsTest {
	private static Goals.Facts facts(int t4Kills, long pb, int level, double profit, String drop) {
		return new Goals.Facts(Map.of("IV", t4Kills), pb < 0 ? Map.of() : Map.of("IV", pb), level, profit,
				drop == null ? Map.of() : Map.of(drop, 1));
	}

	@Test
	void titles() {
		assertEquals("100 T4-Bosse", new Goals.Goal(Goals.Type.KILLS, "IV", 100, "", 0).title());
		assertEquals("PB T3 unter 2:30", new Goals.Goal(Goals.Type.PB_UNDER, "III", 150_000, "", 0).title());
		assertEquals("1B Profit", new Goals.Goal(Goals.Type.PROFIT, "", 1_000_000_000L, "", 0).title());
		assertEquals("1.5B Profit", new Goals.Goal(Goals.Type.PROFIT, "", 1_500_000_000L, "", 0).title());
	}

	@Test
	void progressPerType() {
		var f = facts(37, 160_000, 7, 250_000_000, null);
		assertEquals("37/100", Goals.progress(new Goals.Goal(Goals.Type.KILLS, "IV", 100, "", 0), f).text());
		assertEquals(0.37, Goals.progress(new Goals.Goal(Goals.Type.KILLS, "IV", 100, "", 0), f).fraction(), 1e-9);
		assertTrue(Goals.progress(new Goals.Goal(Goals.Type.PB_UNDER, "IV", 150_000, "", 0), f).fraction() < 1);
		assertEquals("LVL 7/9", Goals.progress(new Goals.Goal(Goals.Type.LEVEL, "", 9, "", 0), f).text());
		assertEquals("250M/1B", Goals.progress(new Goals.Goal(Goals.Type.PROFIT, "", 1_000_000_000L, "", 0), f).text());
		assertEquals("noch keine PB", Goals.progress(new Goals.Goal(Goals.Type.PB_UNDER, "IV", 150_000, "", 0), facts(0, -1, -1, 0, null)).text());
	}

	@Test
	void reachedGoalsMoveToArchive() {
		Goals g = new Goals();
		assertTrue(g.add(new Goals.Goal(Goals.Type.DROP, "", 1, "Subzero Inverter", 0)));
		assertFalse(g.add(new Goals.Goal(Goals.Type.DROP, "", 1, "Subzero Inverter", 5)));
		g.add(new Goals.Goal(Goals.Type.KILLS, "IV", 10, "", 0));
		assertTrue(g.check(facts(5, -1, -1, 0, null), 1).isEmpty());
		var reached = g.check(facts(10, -1, -1, 0, "Subzero Inverter"), 2);
		assertEquals(2, reached.size());
		assertTrue(g.active.isEmpty());
		assertEquals(2, g.archive.size());
		assertEquals(2, g.archive.get(0).doneAt);
	}
}
