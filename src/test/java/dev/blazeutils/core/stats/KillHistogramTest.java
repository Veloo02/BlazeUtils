package dev.blazeutils.core.stats;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KillHistogramTest {
	@Test
	void bucketsAndQuantiles() {
		long[] k = {41_000, 43_000, 44_500, 47_000, 52_000, 58_000, 0, -1};
		var b = KillHistogram.of(k);
		// 41–58 s mit 2-s-Klassen wären 10 Balken → 5-s-Klassen: 40, 45, 50, 55
		assertEquals(4, b.size());
		assertEquals(40_000, b.get(0).fromMs());
		assertEquals(3, b.get(0).count());
		assertEquals(KillHistogram.BAR, b.get(0).bar().length());
		assertEquals(1, b.get(1).count());
		assertTrue(b.get(1).bar().length() >= 1);
		assertEquals(44_500, KillHistogram.percentile(k, 0.5));
		assertEquals(58_000, KillHistogram.percentile(k, 0.9));
		assertEquals(80, KillHistogram.fasterThanPercent(k, 43_000));
		assertEquals(0, KillHistogram.fasterThanPercent(k, 58_000));
	}

	@Test
	void tooFewOrEmpty() {
		assertTrue(KillHistogram.of(new long[]{40_000, 41_000}).isEmpty());
		assertTrue(KillHistogram.of(null).isEmpty());
		assertEquals(-1, KillHistogram.percentile(new long[0], 0.5));
		assertEquals(-1, KillHistogram.fasterThanPercent(new long[]{40_000}, 40_000));
	}

	@Test
	void wideSpreadUsesWiderBuckets() {
		var b = KillHistogram.of(new long[]{30_000, 60_000, 90_000, 150_000, 200_000});
		assertTrue(b.size() <= KillHistogram.MAX_BUCKETS);
		int total = 0;
		for (var x : b) total += x.count();
		assertEquals(5, total);
	}

	@Test
	void spreadAndConsistency() {
		assertEquals(-1, KillHistogram.spreadMs(new long[]{50_000, 51_000}), "zu wenig Kills");
		long[] same = {50_000, 50_000, 50_000, 50_000, 50_000};
		assertEquals(0, KillHistogram.spreadMs(same));
		assertEquals("very consistent", KillHistogram.consistency(same));
		long[] wild = {30_000, 70_000, 30_000, 70_000, 50_000};
		assertTrue(KillHistogram.spreadMs(wild) > 15_000);
		assertEquals("very inconsistent", KillHistogram.consistency(wild));
	}
}
