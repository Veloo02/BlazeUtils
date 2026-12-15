package dev.blazeutils.core.stats;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ErrorTrendTest {
	@Test
	void directions() {
		assertNull(ErrorTrend.of(List.of(1, 2, 3)));
		var better = ErrorTrend.of(List.of(5, 4, 6, 5, 1, 0, 1, 0));
		assertEquals(-1, better.dir());
		assertEquals(5.0, better.earlier(), 1e-9);
		assertEquals(0.5, better.recent(), 1e-9);
		assertEquals(1, ErrorTrend.of(List.of(0, 0, 0, 2, 3, 2)).dir());
		assertEquals(0, ErrorTrend.of(List.of(1, 1, 1, 1, 1, 1, 1)).dir());
	}

	@Test
	void onlyLastWindow() {
		List<Integer> l = new java.util.ArrayList<>();
		for (int i = 0; i < 30; i++) l.add(i < 10 ? 99 : 1);
		var r = ErrorTrend.of(l);
		assertEquals(ErrorTrend.WINDOW, r.values().size());
		assertEquals(0, r.dir());
	}
}
