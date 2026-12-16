package dev.blazeutils.core;

import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.state.Session;
import dev.blazeutils.core.state.SlayerTracker;
import dev.blazeutils.core.stats.SessionSummary;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SessionArchiveTest {
	@Test
	void autoName() {
		long a = LocalDateTime.of(2026, 12, 14, 14, 5).toInstant(ZoneOffset.UTC).toEpochMilli();
		long b = LocalDateTime.of(2026, 12, 14, 16, 40).toInstant(ZoneOffset.UTC).toEpochMilli();
		assertEquals("Mon 14.12. 14:05–16:40", SessionSummary.autoName(a, b, ZoneId.of("UTC")));
		long c = LocalDateTime.of(2026, 12, 15, 1, 0).toInstant(ZoneOffset.UTC).toEpochMilli();
		assertEquals("Mon 14.12. 14:05–Tue 15.12. 01:00", SessionSummary.autoName(a, c, ZoneId.of("UTC")));
	}

	@Test
	void magicFindWarning() {
		SessionSummary a = new SessionSummary();
		a.avgMagicFind = 200;
		SessionSummary b = new SessionSummary(); // ohne MF
		double usual = SessionSummary.usualMagicFind(List.of(a, b), 10);
		assertEquals(200, usual, 1e-9);
		assertTrue(SessionSummary.lowMagicFind(150, usual));
		assertFalse(SessionSummary.lowMagicFind(170, usual));
		assertFalse(SessionSummary.lowMagicFind(50, Double.NaN));
	}

	@Test
	void bestNeedsHalfAnHour() {
		SessionSummary short1 = new SessionSummary();
		short1.kills = 10;
		short1.activeMs = 10 * 60_000L;
		SessionSummary long1 = new SessionSummary();
		long1.kills = 20;
		long1.activeMs = 60 * 60_000L;
		SessionSummary long2 = new SessionSummary();
		long2.kills = 30;
		long2.activeMs = 60 * 60_000L;
		assertSame(long2, SessionSummary.best(List.of(short1, long1, long2)));
		assertNull(SessionSummary.best(List.of(short1)));
	}

	@Test
	void cardLines() {
		SessionSummary s = new SessionSummary();
		s.name = "Mon 14.12. 14:05–16:40";
		s.kills = 20;
		s.activeMs = 3_600_000;
		s.bestKillMs = 150_000;
		s.wrongHits = 10;
		s.newPbs = 1;
		var card = s.card(true);
		assertTrue(card.get(0).startsWith("Session Mon 14.12."));
		assertTrue(card.get(1).contains("20 bosses · 20,0/h · best 2:30.0"));
		assertTrue(card.get(2).contains("1 new PB"));
		assertTrue(card.get(2).contains("wrong hits avg 0,5"));
	}

	private static void run(SlayerTracker t, long start) {
		t.onChat(dev.blazeutils.core.parse.ChatParser.parse("SLAYER QUEST STARTED!"), start);
		t.onSidebar(dev.blazeutils.core.parse.SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord IV", "(0/28,000) Combat XP")), start + 1);
		t.onSidebar(dev.blazeutils.core.parse.SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord IV", "Slay the boss!")), start + 30_000);
		t.onChat(dev.blazeutils.core.parse.ChatParser.parse("NICE! SLAYER BOSS SLAIN!"), start + 90_000);
	}

	@Test
	void longGapStartsNewSession() {
		Session s = new Session(120_000);
		List<Session> ended = new ArrayList<>();
		s.setAutoSplit(30 * 60_000L, ended::add);
		SlayerTracker t = new SlayerTracker();
		t.addListener(s);
		run(t, 0);
		run(t, 100_000);
		assertTrue(ended.isEmpty());
		run(t, 190_000 + 31 * 60_000L);
		assertEquals(1, ended.size());
		assertEquals(2, ended.get(0).kills());
		assertEquals(1, s.kills());
	}
}
