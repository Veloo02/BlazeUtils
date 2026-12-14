package dev.blazeutils.core;

import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.SidebarParser;
import dev.blazeutils.core.splits.SplitRecords;
import dev.blazeutils.core.state.SlayerTracker;
import dev.blazeutils.core.stats.DaggerDiscipline;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** C5 Dolch-Disziplin und C17 getrennte Bestzeiten. */
class DisciplineTest {

	@Test
	void wrongHitsAreCountedPerSegment() {
		SlayerTracker t = new SlayerTracker();
		t.onChat(ChatParser.parse("  SLAYER QUEST STARTED!"), 0);
		t.onSidebar(SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord IV", "Slay the boss!")), 1_000);
		t.onBossHp(150_000_000L, 1_100);
		// Phase 1 (Abschnitt 1): zwei falsche Treffer
		var wrong = ChatParser.parse("Strike using the ASHEN attunement on your dagger!");
		assertEquals(ChatParser.Type.WRONG_ATTUNEMENT, wrong.type(), "Beispielzeile muss erkannt werden");
		t.onChat(wrong, 2_000);
		t.onChat(wrong, 3_000);
		// unter 2/3 → Dämonen (Abschnitt 2): ein falscher Treffer
		t.onBossHp(99_000_000L, 10_000);
		t.onChat(wrong, 11_000);
		int[] by = t.current().wrongHitsBySegment();
		assertEquals(6, by.length);
		assertEquals(0, by[0]);
		assertEquals(2, by[1]);
		assertEquals(1, by[2]);
		assertEquals(3, t.current().wrongHits());
	}

	@Test
	void perSegmentMeanIgnoresOldEntries() {
		List<int[]> rows = new ArrayList<>();
		rows.add(new int[]{0, 2, 0, 4});
		rows.add(null);
		rows.add(new int[]{0, 0, 2, 2});
		double[] m = DaggerDiscipline.perSegmentMean(rows, 4);
		assertArrayEquals(new double[]{0, 1, 1, 3}, m, 1e-9);
		assertEquals(3, DaggerDiscipline.worstSegment(m));
		assertTrue(Double.isNaN(DaggerDiscipline.perSegmentMean(List.of(), 2)[0]));
		assertEquals(-1, DaggerDiscipline.worstSegment(new double[]{0, 0}));
	}

	@Test
	void trendComparesLastWindowWithWindowBefore() {
		List<Integer> hits = new ArrayList<>(Arrays.asList(6, 6, 6, 6, 2, 2, 2, 2));
		var tr = DaggerDiscipline.trend(hits, 4);
		assertEquals(2, tr.recent(), 1e-9);
		assertEquals(6, tr.before(), 1e-9);
		assertTrue(tr.improving());
		assertTrue(Double.isNaN(DaggerDiscipline.trend(hits, 5).change()), "zu wenig Runs");
	}

	@Test
	void separatePbsForKillAndSpawn() {
		SplitRecords r = new SplitRecords(4);
		r.add(new long[]{40_000, 60_000, 70_000, 120_000});   // Spawn 40 s, Kill 80 s
		assertEquals(40_000, r.pbSpawn);
		assertEquals(80_000, r.pbKill);
		assertFalse(r.lastNewKillPb, "erster Run ist keine „neue“ PB");
		// langsamer gesamt, aber schnellerer Kill
		assertFalse(r.add(new long[]{60_000, 80_000, 90_000, 130_000}));   // Spawn 60 s, Kill 70 s
		assertEquals(70_000, r.pbKill);
		assertTrue(r.lastNewKillPb);
		assertFalse(r.lastNewSpawnPb);
		assertEquals(40_000, r.pbSpawn);
		// unbekannter Spawn → nichts ändern
		r.add(new long[]{-1, 10_000, 20_000, 50_000});
		assertEquals(70_000, r.pbKill);
		assertFalse(r.lastNewKillPb);
	}
}
