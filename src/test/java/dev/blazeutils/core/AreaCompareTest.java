package dev.blazeutils.core;

import dev.blazeutils.core.stats.AreaCompare;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AreaCompareTest {
	@Test
	void comparesAreasWithEnoughRuns() {
		var rows = AreaCompare.rows(List.of(
				Map.entry("Smoldering Tomb", 50_000L), Map.entry("Smoldering Tomb", 50_000L), Map.entry("Smoldering Tomb", 50_000L),
				Map.entry("Stronghold", 44_000L), Map.entry("Stronghold", 44_000L), Map.entry("Stronghold", 44_000L),
				Map.entry("Wasteland", 30_000L), Map.entry("", 1L), Map.entry("Stronghold", -1L)));
		assertEquals(2, rows.size());
		assertEquals("Stronghold", rows.get(0).area());
		assertEquals("In the Stronghold 12 % faster than in Smoldering Tomb", AreaCompare.summary(rows));
		assertEquals("", AreaCompare.summary(rows.subList(0, 1)));
	}
}
