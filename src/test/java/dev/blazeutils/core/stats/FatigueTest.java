package dev.blazeutils.core.stats;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FatigueTest {
	private static List<Long> runs(long first, int nFirst, long last, int nLast) {
		List<Long> l = new ArrayList<>();
		for (int i = 0; i < nFirst; i++) l.add(first);
		for (int i = 0; i < nLast; i++) l.add(last);
		return l;
	}

	@Test
	void firesOnceThenRearms() {
		var f = new Fatigue();
		assertEquals(-1, f.check(runs(40_000, 4, 60_000, 5))); // zu wenige Kills
		assertEquals(25, f.check(runs(40_000, 6, 50_000, 5)));
		assertEquals(-1, f.check(runs(40_000, 6, 52_000, 5))); // schon gemeldet
		assertEquals(-1, f.check(runs(40_000, 12, 41_000, 5))); // erholt → scharf
		assertEquals(20, f.check(runs(40_000, 12, 48_000, 5)));
	}

	@Test
	void fastIsFine() {
		assertEquals(-1, new Fatigue().check(runs(50_000, 8, 40_000, 5)));
	}
}
