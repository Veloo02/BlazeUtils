package dev.infernokit.core;

import dev.infernokit.core.coach.Coach;
import dev.infernokit.core.export.CsvExport;
import dev.infernokit.core.goals.Achievements;
import dev.infernokit.core.model.Tier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ExtrasTest {

	@Test
	void csvGermanExcel() {
		var row = new CsvExport.Row(0, "IV", "KILLED", new long[]{40_000, 60_000, 75_000, 90_000, 100_000, 120_500}, 3, false,
				List.of("Kelvin Inverter", "Bundle; of Arrows"));
		String csv = CsvExport.runs(List.of(row), Tier.IV.segmentNames(), true);
		String[] lines = csv.split("\n");
		assertEquals(2, lines.length);
		assertTrue(lines[0].startsWith("Datum;Tier;Ergebnis;Gesamt (s);Spawn (s)"));
		assertTrue(lines[1].contains(";IV;KILLED;120,5;40,0;"));
		assertTrue(lines[1].endsWith(";3;nein;\"Kelvin Inverter, Bundle; of Arrows\""));
		String en = CsvExport.runs(List.of(row), Tier.IV.segmentNames(), false);
		assertTrue(en.split("\n")[1].contains(",IV,KILLED,120.5,40.0,"));
	}

	@Test
	void coachTips() {
		var facts = new Coach.RunFacts(Tier.IV, new long[]{40_000, 60_000, 75_000, 120_000, 130_000, 150_000}, 7, 2, false, 3.0,
				new long[]{38_000, 19_000, 14_000, 25_000, 9_000, 18_000}, 5_000);
		var tips = Coach.tips(facts);
		assertEquals(2, tips.size());
		assertTrue(tips.get(0).startsWith("7 falsche Treffer"));
		assertTrue(tips.get(1).startsWith("Phase 2 war 20 s langsamer"));
		var clean = new Coach.RunFacts(Tier.IV, new long[]{40_000, 60_000, 75_000, 100_000, 110_000, 130_000}, 0, 0, false, 3.0,
				new long[]{38_000, 19_000, 14_000, 25_000, 9_000, 18_000}, 0);
		assertTrue(Coach.tips(clean).isEmpty());
	}

	@Test
	void achievements() {
		var f = new Achievements.Facts(100, 5, 0, true, 170_000, 4, 12, false, 14);
		var fresh = Achievements.check(f, Set.of("first_kill"));
		var ids = fresh.stream().map(Achievements.Achievement::id).toList();
		assertTrue(ids.contains("first_t4"));
		assertTrue(ids.contains("kills_100"));
		assertTrue(ids.contains("clean_run"));
		assertTrue(ids.contains("t4_under_3"));
		assertTrue(ids.contains("streak_10"));
		assertFalse(ids.contains("first_kill"));
		assertFalse(ids.contains("t4_under_2"));
		assertFalse(ids.contains("pace_20"));
	}
}
