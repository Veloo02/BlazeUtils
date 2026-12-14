package dev.infernokit.core;

import dev.infernokit.core.loot.DropTable;
import dev.infernokit.core.model.Tier;
import dev.infernokit.core.stats.RunAnalytics;
import dev.infernokit.core.stats.RunAnalytics.Entry;
import java.util.List;
import java.util.OptionalDouble;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsTest {
	private static final List<Entry> H = List.of(
			new Entry("IV", "KILLED", "", new long[]{30_000, 50_000, 60_000, 80_000, 90_000, 120_000}, 2_000_000.0),
			new Entry("IV", "KILLED", "", new long[]{30_000, 52_000, 66_000, 85_000, 95_000, 120_000}, null),
			new Entry("IV", "FAILED", "Zeitlimit", new long[]{30_000, -1, -1, -1, -1, -1}, null),
			new Entry("IV", "ABORTED", "Lobbywechsel", new long[0], null),
			new Entry("III", "CANCELLED", "Quest abgebrochen", new long[0], null),
			new Entry("III", "KILLED", "", new long[]{20_000, 40_000, 48_000, 60_000, 66_000, 80_000}, 500_000.0));

	@Test
	void failAnalysis() {
		var all = RunAnalytics.failReasons(H, null);
		assertEquals(List.of("Zeitlimit", "Abgebrochen", "Lobbywechsel"), List.copyOf(all.keySet()));
		assertEquals(Integer.valueOf(1), RunAnalytics.failReasons(H, "IV").get("Zeitlimit"));
		assertNull(RunAnalytics.failReasons(H, "IV").get("Abgebrochen"));
		assertEquals(0.5, RunAnalytics.failRate(H, "IV"), 1e-9);
	}

	@Test
	void demonPhaseStats() {
		var s = RunAnalytics.segmentStats(H, "IV", 2);
		assertEquals(2, s.n());
		assertEquals(12_000, s.avgMs());
		assertEquals(10_000, s.bestMs());
		assertEquals(2_000, s.stdDevMs());
		assertEquals(0, RunAnalytics.segmentStats(H, "I", 2).n());
	}

	@Test
	void tierRatesAndExpectedValue() {
		var r = RunAnalytics.tierRates(H, 30_000);
		assertEquals(2, r.size());
		var t4 = r.stream().filter(x -> x.tier() == Tier.IV).findFirst().orElseThrow();
		assertEquals(2, t4.kills());
		assertEquals(150_000, t4.avgCycleMs());
		assertEquals(Tier.IV.slayerXp * 24.0, t4.xpPerHour(), 1e-6);
		assertEquals(2_000_000.0 * 24, t4.profitPerHour(), 1e-3);    // nur Runs mit Profit zählen
		var rare = DropTable.DROPS.stream().filter(d -> d.chancePercentT4() > 0).findFirst().orElseThrow();
		double ev = RunAnalytics.expectedRareValueT4(n -> n.equals(rare.name()) ? OptionalDouble.of(1_000_000) : OptionalDouble.empty());
		assertEquals(rare.chancePercentT4() / 100.0 * 1_000_000, ev, 1e-6);
	}

	@Test
	void splitCompareModes() {
		var rec = new dev.infernokit.core.splits.SplitRecords(4);
		rec.add(new long[]{10_000, 30_000, 40_000, 70_000});
		rec.add(new long[]{12_000, 28_000, 36_000, 72_000});    // schnellere Segmente 2 und 3, aber keine PB
		var SC = dev.infernokit.core.splits.SplitCompare.class;
		long[] pb = dev.infernokit.core.splits.SplitCompare.target(dev.infernokit.core.splits.SplitCompare.Mode.PB, rec, List.of(), 4);
		assertArrayEquals(new long[]{10_000, 30_000, 40_000, 70_000}, pb);
		long[] sob = dev.infernokit.core.splits.SplitCompare.target(dev.infernokit.core.splits.SplitCompare.Mode.SUM_OF_BEST, rec, List.of(), 4);
		assertArrayEquals(new long[]{10_000, 26_000, 34_000, 64_000}, sob);
		long[] avg = dev.infernokit.core.splits.SplitCompare.target(dev.infernokit.core.splits.SplitCompare.Mode.AVERAGE_10, rec,
				List.of(new long[]{10_000, 30_000, 40_000, 70_000}, new long[]{12_000, 28_000, -1, 72_000}), 4);
		assertArrayEquals(new long[]{11_000, 29_000, 40_000, 71_000}, avg);
		assertEquals(Long.valueOf(-2_000), dev.infernokit.core.splits.SplitCompare.delta(new long[]{8_000}, pb, 0));
		assertNull(dev.infernokit.core.splits.SplitCompare.liveDelta(pb, 1, 25_000));
		assertEquals(Long.valueOf(5_000), dev.infernokit.core.splits.SplitCompare.liveDelta(pb, 1, 35_000));
		assertEquals(dev.infernokit.core.splits.SplitCompare.Mode.PB, dev.infernokit.core.splits.SplitCompare.Mode.AVERAGE_10.next());
		assertNotNull(SC);
	}

	@Test
	void slayerLevel() {
		var L = dev.infernokit.core.goals.SlayerLevel.class;
		assertEquals(0.5, dev.infernokit.core.goals.SlayerLevel.progress(8, 300_000), 1e-9);   // 400k → 1M, noch 300k
		assertEquals(1.0, dev.infernokit.core.goals.SlayerLevel.progress(9, 0), 1e-9);
		assertEquals(2, dev.infernokit.core.goals.SlayerLevel.bossesToNext(2_500, 1_500, 1.0));
		assertEquals(1, dev.infernokit.core.goals.SlayerLevel.bossesToNext(1_800, 1_500, 1.25));
		assertEquals(-1, dev.infernokit.core.goals.SlayerLevel.bossesToNext(0, 1_500, 1.0));
		assertEquals(500, dev.infernokit.core.goals.SlayerLevel.afterKill(2_000, 1_500, 1.0));
		assertEquals(0, dev.infernokit.core.goals.SlayerLevel.afterKill(1_000, 1_500, 1.0));
		assertNotNull(L);
	}

	@Test
	void backupRotation() throws Exception {
		var dir = java.nio.file.Files.createTempDirectory("ik");
		var src = dir.resolve("records.json");
		java.nio.file.Files.writeString(src, "{}");
		var bk = dir.resolve("backups");
		var start = java.time.LocalDate.of(2026, 12, 1);
		for (int i = 0; i < 10; i++) assertNotNull(dev.infernokit.core.export.BackupRotation.backupIfNeeded(src, bk, start.plusDays(i), 7));
		assertNull(dev.infernokit.core.export.BackupRotation.backupIfNeeded(src, bk, start.plusDays(9), 7));   // gleicher Tag
		try (var s = java.nio.file.Files.list(bk)) {
			var names = s.map(p -> p.getFileName().toString()).sorted().toList();
			assertEquals(7, names.size());
			assertEquals("records-2026-12-04.json", names.get(0));
		}
	}

	@Test
	void trend() {
		long m = 60_000;
		var kills = List.of(5 * m, 20 * m, 35 * m, 40 * m, 45 * m, 50 * m, 55 * m, 58 * m);
		assertEquals(12.0, dev.infernokit.core.stats.Trend.recentPerHour(kills, 60 * m, 30 * m), 1e-9);   // 6 Kills in 30 min
		assertEquals("↑", dev.infernokit.core.stats.Trend.arrow(8.0, 12.0, 60 * m));
		assertEquals("↓", dev.infernokit.core.stats.Trend.arrow(12.0, 8.0, 60 * m));
		assertEquals("", dev.infernokit.core.stats.Trend.arrow(10.0, 10.5, 60 * m));
		assertEquals("", dev.infernokit.core.stats.Trend.arrow(8.0, 12.0, 30 * m));
	}
}
