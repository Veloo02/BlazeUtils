package dev.blazeutils.core;

import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.SidebarParser;
import dev.blazeutils.core.state.FightTimeline;
import dev.blazeutils.core.state.FightTimeline.Type;
import dev.blazeutils.core.state.SlayerTracker;
import dev.blazeutils.core.text.Fmt;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** B35 Kampf-Zeitleiste. */
class TimelineTest {

	@Test
	void trackerRecordsFightEvents() {
		SlayerTracker t = new SlayerTracker();
		t.onChat(ChatParser.parse("  SLAYER QUEST STARTED!"), 0);
		t.onSidebar(SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord IV", "Slay the boss!")), 10_000);
		t.onBossHp(150_000_000L, 10_100);
		t.onChat(ChatParser.parse("Strike using the ASHEN attunement on your dagger!"), 15_000);
		t.onBossHp(99_000_000L, 30_000);                 // Dämonen 1
		t.onDemonsVisible(true, 31_000);
		t.onDemonsVisible(false, 40_000);                // Phase 2
		t.onBossHp(49_000_000L, 60_000);                 // Dämonen 2 (T4: zweite Schwelle 1/3)
		t.onDemonsVisible(true, 61_000);
		t.onDemonsVisible(false, 70_000);
		t.onBossHp(40_000_000L, 75_000);
		var ev = t.current().timeline().events();
		assertEquals(Type.WRONG_HIT, ev.get(0).type());
		assertEquals(5_000, ev.get(0).atMs(), "Zeit relativ zum Spawn");
		assertEquals(Type.DEMONS_START, ev.get(1).type());
		assertEquals(20_000, ev.get(1).atMs());
		assertEquals(Type.DEMONS_END, ev.get(2).type());
		assertEquals(30_000, ev.get(2).atMs());
		assertEquals(1, t.current().timeline().count(Type.FIRE_PITS), "Fire Pits nur einmal");
		assertEquals(2, t.current().timeline().count(Type.DEMONS_START));
	}

	@Test
	void nothingBeforeSpawn() {
		SlayerTracker t = new SlayerTracker();
		t.onChat(ChatParser.parse("  SLAYER QUEST STARTED!"), 0);
		t.current().markEvent(Type.PILLAR, 1_000);
		assertTrue(t.current().timeline().events().isEmpty());
	}

	@Test
	void encodeDecodeRoundTrip() {
		FightTimeline a = new FightTimeline();
		for (Type type : Type.values()) a.add(type, 1_000L * (type.ordinal() + 1));
		List<String> codes = a.encode();
		assertEquals("S1000", codes.get(0));
		FightTimeline b = FightTimeline.decode(codes);
		assertEquals(a.events(), b.events());
	}

	@Test
	void decodeSkipsBrokenEntries() {
		FightTimeline t = FightTimeline.decode(List.of("S100", "Q5", "Dabc", "", "E200"));
		assertEquals(2, t.events().size());
		assertTrue(FightTimeline.decode(null).events().isEmpty());
	}

	@Test
	void summaryIsReadable() {
		FightTimeline t = new FightTimeline();
		t.add(Type.PILLAR, 12_000);
		t.add(Type.WRONG_HIT, 13_000);
		t.add(Type.WRONG_HIT, 14_000);
		t.add(Type.DEMONS_START, 31_000);
		assertEquals("Säule " + Fmt.timeShort(12_000) + "  ·  Dämonen " + Fmt.timeShort(31_000) + "  ·  ✗ 2", t.summary(Fmt::timeShort));
	}

	@Test
	void eventCountIsCapped() {
		FightTimeline t = new FightTimeline();
		for (int i = 0; i < 500; i++) t.add(Type.WRONG_HIT, i);
		assertEquals(FightTimeline.MAX_EVENTS, t.events().size());
	}
}
