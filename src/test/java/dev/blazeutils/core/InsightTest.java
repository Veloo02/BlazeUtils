package dev.blazeutils.core;

import dev.blazeutils.core.export.LiveSplitExport;
import dev.blazeutils.core.state.MinibossTracker;
import dev.blazeutils.core.stats.AllTime;
import dev.blazeutils.core.stats.Heatmap;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InsightTest {
	private static long at(int day, int hour) {
		return LocalDateTime.of(2026, 12, 14 + day, hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli();
	}

	@Test
	void eveningsFaster() {
		List<Heatmap.Entry> l = new ArrayList<>();
		for (int i = 0; i < 5; i++) l.add(new Heatmap.Entry(at(0, 20), 150_000));
		for (int i = 0; i < 5; i++) l.add(new Heatmap.Entry(at(1, 14), 170_000));
		l.add(new Heatmap.Entry(at(2, 3), -1)); // zählt nicht
		Heatmap h = Heatmap.of(l, ZoneId.of("UTC"));
		assertEquals(10, h.runs());
		assertEquals(160_000, h.overallMean(), 1e-9);
		assertEquals("You are 6 % faster in the evening than on average", h.insight());
		assertTrue(Double.isNaN(h.weekdayMeans()[2]));
		assertEquals(2, h.lines(ms -> ms / 1000 + "s").size());
	}

	@Test
	void tooFewRunsNoInsight() {
		Heatmap h = Heatmap.of(List.of(new Heatmap.Entry(at(0, 20), 150_000)), ZoneId.of("UTC"));
		assertNull(h.insight());
	}

	@Test
	void liveSplitFile() {
		String s = LiveSplitExport.lss("Inferno Demonlord T4", List.of("Spawn", "Phase 1"), new long[]{60_000, 161_300}, new long[]{55_000, 98_000});
		assertTrue(s.contains("<CategoryName>Inferno Demonlord T4</CategoryName>"));
		assertTrue(s.contains("<RealTime>00:02:41.3000000</RealTime>"));
		assertTrue(s.contains("<BestSegmentTime><RealTime>00:00:55.0000000</RealTime>"));
		assertEquals(2, s.split("<Segment>", -1).length - 1);
	}

	@Test
	void minibossTimes() {
		MinibossTracker t = new MinibossTracker();
		t.onSpawned("Flare Demon", 0);
		assertNull(t.poll(1_000, false)); // noch nicht gesehen
		t.onSeen("Flare Demon", 8_000_000, 2_000);
		t.onSeen("Flare Demon", 1_000_000, 9_000);
		assertNull(t.poll(10_000, false)); // noch aktiv
		var f = t.poll(9_000 + MinibossTracker.GONE_AFTER_MS + 1, false);
		assertEquals(9_000, f.ms());
		assertNull(t.poll(99_999, true)); // nur einmal
		AllTime a = new AllTime();
		a.recordMiniboss("Flare Demon");
		a.recordMinibossTime("Flare Demon", 9_000);
		a.recordMinibossTime("Flare Demon", 11_000);
		assertEquals(10_000, a.minibossMean("Flare Demon"));
		assertEquals(-1, a.minibossMean("Burningsoul Demon"));
	}
}
