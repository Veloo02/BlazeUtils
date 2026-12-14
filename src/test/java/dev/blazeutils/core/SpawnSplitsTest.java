package dev.blazeutils.core;

import dev.blazeutils.core.state.SpawnSplits;
import dev.blazeutils.core.text.CompactLine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpawnSplitsTest {
	@Test
	void marksAndBest() {
		SpawnSplits s = new SpawnSplits();
		s.onProgress(10_000, 0.20);
		s.onProgress(15_000, 0.30);
		s.onProgress(30_000, 0.55);
		assertArrayEquals(new long[]{15_000, 30_000, -1}, s.times());
		long[] best = {16_000, 28_000, 40_000};
		assertEquals(-1_000, s.delta(0, best));
		assertEquals(2_000, s.delta(1, best));
		assertNull(s.delta(2, best));
		assertArrayEquals(new long[]{15_000, 28_000, 40_000}, s.mergeBest(best));
		assertArrayEquals(new long[]{15_000, 30_000, -1}, s.mergeBest(null));
	}

	@Test
	void minibossPossible() {
		SpawnSplits s = new SpawnSplits();
		s.onProgress(1_000, 0.10);
		assertFalse(s.minibossPossible(4));
		s.onProgress(2_000, 0.19);
		assertTrue(s.minibossPossible(4));
		assertFalse(s.minibossPossible(2));
		s.onMiniboss();
		assertFalse(s.minibossPossible(4));
		s.onProgress(3_000, 0.40);
		assertTrue(s.minibossPossible(3));
	}

	@Test
	void statusLine() {
		assertEquals("T4 · 2:01.9 +1.2 · 17,8/h · 7,7M/h", CompactLine.status(4, 121_900, 1_200L, 17.8, 7_700_000, true));
		assertEquals("T4 · 0:30.0 · 0,0/h", CompactLine.status(4, 30_000, null, 0, Double.NaN, true));
	}
}
