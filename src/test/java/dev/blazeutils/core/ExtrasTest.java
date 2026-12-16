package dev.blazeutils.core;

import dev.blazeutils.core.export.CsvExport;
import dev.blazeutils.core.model.Tier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExtrasTest {

	@Test
	void csvGermanExcel() {
		var row = new CsvExport.Row(0, "IV", "KILLED", new long[]{40_000, 60_000, 75_000, 90_000, 100_000, 120_500}, 3, false,
				List.of("Kelvin Inverter", "Bundle; of Arrows"));
		String csv = CsvExport.runs(List.of(row), Tier.IV.segmentNames(), true);
		String[] lines = csv.split("\n");
		assertEquals(2, lines.length);
		assertTrue(lines[0].startsWith("Date;Tier;Result;Total (s);Spawn (s)"));
		assertTrue(lines[1].contains(";IV;KILLED;120,5;40,0;"));
		assertTrue(lines[1].endsWith(";3;no;\"Kelvin Inverter, Bundle; of Arrows\""));
		String en = CsvExport.runs(List.of(row), Tier.IV.segmentNames(), false);
		assertTrue(en.split("\n")[1].contains(",IV,KILLED,120.5,40.0,"));
	}
}
