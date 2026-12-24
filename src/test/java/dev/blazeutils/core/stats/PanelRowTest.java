package dev.blazeutils.core.stats;

import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.core.state.Session;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** C37: wählbare Zeilen im Session-Panel. */
class PanelRowTest {
	private static final List<PanelRow> ALL = List.of(PanelRow.values());

	private static Map<String, String> values(List<PanelRow> rows, PanelStats s, boolean hideProfit) {
		Map<String, String> out = new LinkedHashMap<>();
		for (var l : PanelRow.lines(rows, s, hideProfit, false)) out.put(l.row().id, l.label() + " = " + l.value());
		return out;
	}

	@Test
	void defaultIsThePanelAsItWas() {
		var expected = List.of(PanelRow.BOSSES, PanelRow.PER_HOUR, PanelRow.PROFIT, PanelRow.PROFIT_HOUR, PanelRow.GUMMY, PanelRow.GOAL);
		assertEquals(expected, PanelRow.visible(new LinkedHashMap<>()));
		assertEquals(expected, PanelRow.visible(null));
	}

	@Test
	void savedOrderWinsAndNewRowsAreAppended() {
		Map<String, Boolean> saved = new LinkedHashMap<>();
		saved.put("cocoons", true);
		saved.put("gibt es nicht mehr", true);
		saved.put("bosses", true);
		saved.put("profit", false);
		var layout = new ArrayList<>(PanelRow.layout(saved).keySet());
		assertEquals(PanelRow.values().length, layout.size());
		assertEquals(List.of(PanelRow.COCOONS, PanelRow.BOSSES, PanelRow.PROFIT), layout.subList(0, 3));
		assertEquals(List.of(PanelRow.COCOONS, PanelRow.BOSSES, PanelRow.PER_HOUR, PanelRow.PROFIT_HOUR, PanelRow.GUMMY, PanelRow.GOAL),
				PanelRow.visible(saved));
	}

	@Test
	void moveAndToggle() {
		var up = PanelRow.move(Map.of(), PanelRow.COCOONS, 0);
		assertFalse(PanelRow.visible(up).contains(PanelRow.COCOONS), "verschieben schaltet nicht ein");
		var on = PanelRow.set(up, PanelRow.COCOONS, true);
		assertEquals(PanelRow.COCOONS, PanelRow.visible(on).get(0));
		var down = PanelRow.move(on, PanelRow.COCOONS, 999);
		var order = new ArrayList<>(PanelRow.layout(down).keySet());
		assertEquals(PanelRow.COCOONS, order.get(order.size() - 1));
		assertEquals(PanelRow.values().length, order.size());
	}

	@Test
	void idsAreUnique() {
		for (PanelRow r : ALL) {
			assertSame(r, PanelRow.byId(r.id));
			assertTrue(r.description.endsWith("."), r.id);
		}
	}

	@Test
	void sampleFillsEveryRow() {
		var v = values(ALL, PanelStats.sample(), false);
		assertEquals(ALL.size(), v.size(), "Vorschau zeigt jede Zeile");
		assertFalse(String.join("|", v.values()).contains("–"), v.toString());
		assertEquals("Bosses = 23", v.get("bosses"));
		assertEquals("per hour = 24.2", v.get("per_hour"));
		assertEquals("Goal 23/50 = 1:07:00", v.get("goal"));
		assertEquals("Success = 96 %", v.get("success"));
		assertEquals("Duplex I", v.get("rng").replaceFirst("^RNG (.+) = .*", "$1"));
	}

	@Test
	void rowsWithNothingToSayDisappear() {
		PanelStats s = new PanelStats();
		var v = values(ALL, s, false);
		for (String id : List.of("gummy", "goal", "profit", "profit_hour", "profit_boss")) assertFalse(v.containsKey(id), id);
		assertEquals("Avg kill = –", v.get("avg_kill"));
		assertEquals("Success = –", v.get("success"));
	}

	@Test
	void hiddenProfitHidesEveryCoinRowOfTheProfit() {
		var v = values(ALL, PanelStats.sample(), true);
		for (String id : List.of("profit", "profit_hour", "profit_boss", "best_drop")) assertTrue(v.get(id).endsWith("Hidden"), id);
	}

	@Test
	void goalReached() {
		PanelStats s = new PanelStats();
		s.goal = 10;
		s.goalKills = 12;
		var l = PanelRow.lines(List.of(PanelRow.GOAL), s, false, false).get(0);
		assertEquals("Goal 10/10", l.label());
		assertEquals("✔", l.value());
		assertEquals(PanelRow.Tone.GOOD, l.tone());
		assertEquals(1.0, l.bar(), 1e-9);
	}

	@Test
	void viewsCycleAndAreStored() {
		BlazeConfig c = new BlazeConfig();
		assertEquals(PanelStats.View.SESSION, c.sessionView());
		c.sessionView(c.sessionView().next());
		assertEquals(PanelStats.View.TODAY, c.sessionView());
		assertFalse(c.sessionTotal);
		c.sessionView(c.sessionView().next());
		assertEquals(PanelStats.View.TOTAL, c.sessionView());
		assertTrue(c.sessionTotal, "altes Feld bleibt gültig");
		c.sessionView(c.sessionView().next());
		assertEquals(PanelStats.View.SESSION, c.sessionView());
	}

	@Test
	void emptySession() {
		PanelStats s = PanelStats.of(new Session(), 0);
		assertEquals(0, s.runs());
		assertEquals("Bosses = 0", values(ALL, s, false).get("bosses"));
	}

	@Test
	void counterValues() {
		AllTime a = new AllTime();
		a.record("IV", true, 100_000, 30_000, 1_000_000, 500, 2, 1, 0, 0, 3, 1);
		a.record("IV", false, 60_000, 0, -250_000, 500, 0, 1, 0, 0, 5, 2);
		a.recordTimes(70_000, 30_000, 4);
		a.recordTimes(60_000, -1, 2);
		a.recordIdle(3_000);
		a.recordMagicFind(200);
		a.recordMagicFind(100);
		a.recordMagicFind(-1);
		a.cocoons = 1;
		PanelStats s = PanelStats.of(a, 3_600_000);
		assertEquals(1, s.kills);
		assertEquals(1, s.fails);
		assertEquals(2, s.deaths);
		assertEquals(30_000, s.avgKillMs);
		assertEquals(30_000, s.bestKillMs);
		assertEquals(65_000, s.avgSpawnMs);
		assertEquals(3_000, s.avgIdleMs);
		assertEquals(150, s.magicFind, 1e-9);
		assertEquals(500, s.slayerXp, "nur für getötete Bosse");
		assertEquals("4.0/boss", values(ALL, s, false).get("wrong_hits").replaceFirst(".* = ", ""));
	}
}
