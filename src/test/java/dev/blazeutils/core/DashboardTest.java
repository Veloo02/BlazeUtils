package dev.blazeutils.core;

import dev.blazeutils.core.stats.Dashboard;
import dev.blazeutils.core.stats.RunAnalytics.Entry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** C31 Statistik-Dashboard. */
class DashboardTest {

	private static Entry kill(String tier, long total, Double profit) {
		return new Entry(tier, "KILLED", "", new long[]{10_000, total}, profit);
	}

	@Test
	void summaryOverHistory() {
		List<Entry> h = List.of(
				kill("IV", 120_000, 1_000_000.0),
				kill("IV", 100_000, 2_000_000.0),
				new Entry("IV", "FAILED", "Zeitlimit", new long[]{10_000, -1}, null),
				kill("IV", 110_000, null),
				kill("IV", 130_000, -500_000.0),
				kill("III", 60_000, null),
				new Entry("IV", "ABORTED", "Server verlassen", new long[]{-1, -1}, null),
				new Entry("IV", "FAILED", "Zeitlimit", new long[]{10_000, -1}, null));
		var d = Dashboard.compute(h);
		assertEquals(5, d.totalKills());
		assertEquals(8, d.totalRuns());
		assertTrue(d.hasProfit());
		assertEquals(2_500_000, d.totalProfit(), 1e-6);
		assertEquals(3, d.longestNoFailStreak(), "Abbruch bricht die Serie nicht");
		assertEquals("Zeitlimit", d.mostCommonFail());
		assertEquals(2, d.mostCommonFailCount());
		var t4 = d.tiers().stream().filter(c -> c.tier().equals("IV")).findFirst().orElseThrow();
		assertEquals(4, t4.kills());
		assertEquals(115_000, t4.meanRecentMs());
		assertEquals(100_000, t4.bestMs());
		assertTrue(t4.consistency() > 85 && t4.consistency() < 100);
		var t3 = d.tiers().stream().filter(c -> c.tier().equals("III")).findFirst().orElseThrow();
		assertTrue(Double.isNaN(t3.consistency()), "unter 3 Runs keine Konsistenz");
	}

	@Test
	void identicalTimesAreFullyConsistent() {
		assertEquals(100, Dashboard.consistency(List.of(90_000L, 90_000L, 90_000L)), 1e-9);
	}

	@Test
	void emptyHistory() {
		var d = Dashboard.compute(List.of());
		assertEquals(0, d.totalRuns());
		assertNull(d.mostCommonFail());
		assertTrue(d.tiers().isEmpty());
	}
}
