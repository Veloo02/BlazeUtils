package dev.blazeutils.core;

import dev.blazeutils.core.export.CsvExport;
import dev.blazeutils.core.export.Diagnose;
import dev.blazeutils.core.goals.SlayerLevel;
import dev.blazeutils.core.perf.ErrorLog;
import dev.blazeutils.core.state.PillarTracker;
import dev.blazeutils.core.stats.AllTime;
import dev.blazeutils.core.stats.PillarStats;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProgressTest {
	@Test
	void pillarDestroyedAndExploded() {
		PillarTracker p = new PillarTracker();
		p.observe(1_000, 7);
		p.observe(2_000, 6);
		p.observe(4_100, -1); // mit 6 s Rest verschwunden → zerstört nach 3,1 s
		p.observe(10_000, 2);
		p.observe(11_000, 1);
		p.observe(12_000, -1); // bei 1 s verschwunden → explodiert
		assertEquals(1, p.destroyed());
		assertEquals(1, p.exploded());
		assertArrayEquals(new long[]{3_100}, p.destroyTimes());
		p.observe(13_000, 7);
		p.reset();
		p.observe(14_000, -1);
		assertTrue(p.pillars().isEmpty());
	}

	@Test
	void pillarSummaryLine() {
		var s = PillarStats.summarize(List.of(new PillarStats.Entry(new long[]{3_000, 3_200}, 0), new PillarStats.Entry(null, 1)));
		assertEquals(2, s.destroyed());
		assertEquals(3.1, s.meanSeconds(), 1e-9);
		assertEquals("Ø Säule in 3,1 s zerstört (beste 3,0 s) · 1 Explosion in 2 Runs", s.line(true));
		assertEquals("Noch keine Säulen erfasst", PillarStats.summarize(List.of()).line(true));
	}

	@Test
	void allTimeCounts() {
		AllTime a = new AllTime();
		a.record("IV", true, 180_000, 120_000, 2_000_000, 500, 3, 0, 1, 0, 2, 50);
		a.record("IV", false, 60_000, 30_000, Double.NaN, 500, 0, 1, 0, 1, 0, 99);
		assertEquals(1, a.totalKills());
		assertEquals(1, a.totalFails());
		assertEquals(500, a.slayerXp);
		assertEquals(150_000, a.fightMillis);
		assertEquals(2_000_000, a.profit, 1e-9);
		assertEquals(50, a.sinceMillis);
		assertEquals(0.5, a.killRate(), 1e-9);
		assertTrue(Double.isNaN(new AllTime().killRate()));
	}

	@Test
	void bossesToLevel() {
		// LVL 7, noch 100k bis LVL 8 (400k) → aktuell 300k; bis LVL 9 (1M) fehlen 700k → 1400 T4-Bosse
		assertEquals(200, SlayerLevel.bossesToLevel(7, 100_000, 8, 500, 1.0));
		assertEquals(1400, SlayerLevel.bossesToLevel(7, 100_000, 9, 500, 1.0));
		assertEquals(0, SlayerLevel.bossesToLevel(7, 100_000, 5, 500, 1.0));
		assertEquals(-1, SlayerLevel.bossesToLevel(-1, 0, 5, 500, 1.0));
		assertEquals(1120, SlayerLevel.bossesToLevel(7, 100_000, 9, 500, 1.25));
	}

	@Test
	void dropsCsv() {
		String csv = CsvExport.drops(List.of(new CsvExport.DropRow(0, "IV", "KILLED", "2x Enchanted Blaze Powder"),
				new CsvExport.DropRow(0, "IV", "KILLED", "Fire Aspect III; Buch")), true);
		String[] lines = csv.split("\n");
		assertEquals("Datum;Tier;Ergebnis;Menge;Item", lines[0]);
		assertTrue(lines[1].endsWith(";IV;KILLED;2;Enchanted Blaze Powder"));
		assertTrue(lines[2].endsWith(";1;\"Fire Aspect III; Buch\""));
	}

	@Test
	void errorLogFolds() {
		ErrorLog l = new ErrorLog();
		l.add(1, "Scan", new IllegalStateException("kaputt"));
		l.add(2, "Scan", new IllegalStateException("kaputt"));
		for (int i = 0; i < 12; i++) l.add(3 + i, "X" + i, "e");
		assertEquals(ErrorLog.SIZE, l.size());
		ErrorLog m = new ErrorLog();
		m.add(1, "Scan", new IllegalStateException("kaputt"));
		m.add(2, "Scan", new IllegalStateException("kaputt"));
		assertEquals("Scan: IllegalStateException: kaputt ×2", m.entries().get(0).line());
	}

	@Test
	void longDuration() {
		assertEquals("45 min", dev.blazeutils.core.text.Fmt.duration(45 * 60_000L));
		assertEquals("3 h 05 min", dev.blazeutils.core.text.Fmt.duration(185 * 60_000L));
		assertEquals("2 d 4 h", dev.blazeutils.core.text.Fmt.duration(52 * 3_600_000L));
	}

	@Test
	void diagnoseHasNoGaps() {
		String d = Diagnose.build(new Diagnose.Info("0.1.0", "26.2", "0.20.1", "0.161.2", "25", "Linux",
				List.of("B1", "C1"), List.of(), List.of(), List.of(), List.of(), "Standard", "alle 3 Ticks"));
		assertTrue(d.contains("Features an (2): B1, C1"));
		assertTrue(d.contains("Andere SkyBlock-Mods: –"));
		assertTrue(d.endsWith("Letzte Fehler: keine"));
	}
}
