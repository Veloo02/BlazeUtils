package dev.blazeutils.core;

import dev.blazeutils.config.RecordStore;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HistoryTest {
	private static RecordStore.RunEntry entry(String outcome) {
		RecordStore.RunEntry e = new RecordStore.RunEntry();
		e.tier = "IV";
		e.outcome = outcome;
		e.segmentEnds = new long[]{30_000, 150_000};
		e.timeline = List.of("S1000");
		e.wrongBySegment = new int[]{1, 0};
		e.pillarMs = new long[]{3_000};
		e.drops.add("2x Enchanted Blaze Powder");
		e.dateMillis = 100;
		return e;
	}

	@Test
	void oldRunsLoseOnlyDetails() {
		List<RecordStore.RunEntry> h = new ArrayList<>();
		for (int i = 0; i < 5; i++) h.add(entry("KILLED"));
		assertEquals(3, RecordStore.trimDetails(h, 2));
		assertNull(h.get(0).timeline);
		assertNull(h.get(2).pillarMs);
		assertNotNull(h.get(3).timeline);
		assertArrayEquals(new long[]{30_000, 150_000}, h.get(0).segmentEnds);
		assertEquals(0, RecordStore.trimDetails(h, 2));
	}

	@Test
	void allTimeSeededFromHistory() {
		RecordStore s = new RecordStore();
		s.history.add(entry("KILLED"));
		s.history.add(entry("FAILED"));
		s.history.add(entry("CANCELLED"));
		s.seedAllTime();
		assertEquals(1, s.allTime.totalKills());
		assertEquals(1, s.allTime.totalFails());
		assertEquals(500, s.allTime.slayerXp);
		assertEquals(2, s.allTime.dropItems.get("Enchanted Blaze Powder"));
		s.seedAllTime(); // nur einmal
		assertEquals(1, s.allTime.totalKills());
	}

	@Test
	void noteOnLastRun() {
		RecordStore s = new RecordStore();
		assertFalse(s.noteLast("x"));
	}
}
