package dev.blazeutils.core.state;

import dev.blazeutils.core.state.PurseLog.Change;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PurseLogTest {
	@Test
	void remembersChangesWithTime() {
		PurseLog p = new PurseLog();
		p.add(-1, 0); // Sidebar ohne Purse
		p.add(1_000_000, 100);
		p.add(1_000_000, 600);
		p.add(925_000, 1_100);
		p.add(925_400, 1_600);
		assertEquals(List.of(new Change(1_100, 925_000, -75_000), new Change(1_600, 925_400, 400)), p.between(0, 9_999));
		assertEquals(List.of(new Change(1_600, 925_400, 400)), p.between(1_200, 1_600));
		assertTrue(p.between(2_000, 3_000).isEmpty());
	}

	@Test
	void forgetsTheOldest() {
		PurseLog p = new PurseLog();
		for (int i = 0; i <= PurseLog.SIZE + 5; i++) p.add(i, i);
		var all = p.between(0, Long.MAX_VALUE);
		assertEquals(PurseLog.SIZE, all.size());
		assertEquals(PurseLog.SIZE + 5, all.getLast().purse());
	}
}
