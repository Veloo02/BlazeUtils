package dev.blazeutils.core.state;

import dev.blazeutils.config.RecordStore;
import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.SidebarParser;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** C38 (heute), C37 (Kokon) und C39 (Session läuft von selbst weiter). */
class SessionPanelTest {
	private static final long STOP = 1_000_000, READY = STOP + AutoResume.GRACE_MS;

	private static Run quest(long at) {
		return new Run(at, false);
	}

	private static AutoResume stopped() {
		AutoResume r = new AutoResume();
		r.track(false, STOP - 50);
		r.track(true, STOP);
		return r;
	}

	@Test
	void resumesOnProgressInTheRunningQuest() {
		AutoResume r = stopped();
		Run run = quest(STOP - 60_000);
		assertFalse(r.onProgress(run, 5_000, STOP + 1_000));
		assertFalse(r.onProgress(run, 7_000, STOP + 9_000), "letzte Treffer direkt nach Stop zählen nicht");
		assertFalse(r.onProgress(run, 7_000, READY + 5_000), "nur herumstehen");
		assertTrue(r.onProgress(run, 7_800, READY + 6_000));
	}

	@Test
	void autoSlayerAloneDoesNotResume() {
		AutoResume r = stopped();
		Run next = quest(READY + 1_000);
		assertFalse(r.onProgress(next, 0, READY + 1_100));
		assertFalse(r.onProgress(next, -1, READY + 2_000), "Sidebar nicht lesbar");
		assertTrue(r.onProgress(next, 300, READY + 3_000));
	}

	@Test
	void bossSpawnResumesButNotRightAfterStop() {
		AutoResume r = stopped();
		assertFalse(r.onBossSpawned(STOP + 500));
		assertTrue(r.onBossSpawned(READY));
		assertFalse(r.onBossSpawned(READY + 1), "nur einmal");
	}

	@Test
	void runningSessionIsLeftAlone() {
		AutoResume r = new AutoResume();
		assertFalse(r.onBossSpawned(READY));
		r.track(true, STOP);
		r.track(false, STOP + 20_000); // von Hand fortgesetzt
		assertFalse(r.onBossSpawned(STOP + 60_000));
		r.track(true, STOP + 100_000);
		r.track(true, STOP + 100_050);
		assertTrue(r.onBossSpawned(STOP + 100_000 + AutoResume.GRACE_MS), "Schonzeit ab dem Drücken, nicht ab dem letzten Tick");
	}

	@Test
	void freshSessionStartsCountingWhenResumedInAQuest() {
		Session s = new Session();
		s.setStopped(true, 1_000);
		s.resume(false, 2_000);
		assertEquals(0, s.activeMs(9_000), "ohne Quest beginnt noch nichts");
		s.setStopped(true, 9_000);
		s.resume(true, 10_000);
		assertEquals(5_000, s.activeMs(15_000));
		s.setStopped(true, 15_000);
		s.resume(true, 60_000);
		assertEquals(7_000, s.activeMs(62_000), "die angehaltene Zeit zählt nicht");
	}

	@Test
	void simulatedBossDoesNotCount() {
		SlayerTracker t = new SlayerTracker();
		Session s = new Session();
		t.addListener(s);
		for (boolean sim : new boolean[]{true, false}) {
			long at = sim ? 10_000 : 100_000;
			t.simulating = sim;
			t.onChat(ChatParser.parse("  SLAYER QUEST STARTED!"), at);
			t.onChat(ChatParser.parse("   » Slay 28,000 Combat XP worth of Blazes."), at);
			t.onChat(ChatParser.parse("SLAYER BOSS! The Inferno Demonlord IV spawned!"), at + 20_000);
			t.onChat(ChatParser.parse("  NICE! SLAYER BOSS SLAIN!"), at + 50_000);
			assertEquals(sim ? 0 : 1, s.kills());
			assertEquals(sim ? 0 : 50_000, s.activeMs(at + 50_000));
		}
	}

	@Test
	void cocoonBelongsToTheRunningQuest() {
		SlayerTracker t = new SlayerTracker();
		t.onChat(ChatParser.parse("  SLAYER QUEST STARTED!"), 0);
		t.onChat(ChatParser.parse("   » Slay 28,000 Combat XP worth of Blazes."), 10);
		t.onSidebar(SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord IV", "Slay the boss!")), 40_000);
		assertFalse(t.current().cocooned());
		t.onChat(ChatParser.parse("YOU COCOONED YOUR SLAYER BOSS"), 60_000);
		Run run = t.current();
		assertTrue(run.cocooned());
		t.onChat(ChatParser.parse("  SLAYER QUEST COMPLETE!"), 67_000);
		assertEquals(Run.Outcome.KILLED, run.outcome());
		assertTrue(run.cocooned());
		RecordStore store = new RecordStore();
		store.add(run, false);
		assertTrue(store.history.get(0).cocoon);
	}

	private static RecordStore.RunEntry entry(LocalDate day, String outcome, double profit) {
		var e = new RecordStore.RunEntry();
		e.tier = "IV";
		e.outcome = outcome;
		e.segmentEnds = new long[]{70_000, 100_000};
		e.dateMillis = day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
		e.profit = profit;
		e.drops = new ArrayList<>(List.of("2x Enchanted Blaze Powder"));
		return e;
	}

	@Test
	void todayStartsWithTheRunsOfToday() {
		LocalDate day = LocalDate.of(2026, 12, 24);
		RecordStore s = new RecordStore();
		s.history.add(entry(day.minusDays(1), "KILLED", 5));
		s.history.add(entry(day, "KILLED", 1_000));
		s.history.add(entry(day, "FAILED", -300));
		s.history.add(entry(day, "CANCELLED", 0));
		var today = s.today(day);
		assertEquals(1, today.totalKills());
		assertEquals(1, today.totalFails());
		assertEquals(700, today.profit, 1e-9);
		assertEquals(30_000, today.bestKillMs);
		assertEquals(2L * Tier.IV.questCost, today.questCosts);
		assertEquals(200_000, today.activeMillis);
		assertSame(today, s.today(day), "derselbe Tag, derselbe Zähler");
		var next = s.today(day.plusDays(1));
		assertNotSame(today, next);
		assertEquals(0, next.totalKills(), "neuer Tag fängt bei 0 an");
	}

	@Test
	void extrasAreSeededOnceForAnOldCounter() {
		RecordStore s = new RecordStore();
		s.history.add(entry(LocalDate.of(2026, 12, 1), "KILLED", 1));
		s.allTime.record("IV", true, 1, 1, 1, 500, 0, 0, 0, 0, 0, 1);
		s.allTime.record("IV", true, 1, 1, 1, 500, 0, 0, 0, 0, 0, 1);
		s.seedAllTime();
		assertEquals(2, s.allTime.totalKills(), "Kills bleiben, wie sie sind");
		assertEquals(2L * Tier.IV.questCost, s.allTime.questCosts);
		assertEquals(30_000, s.allTime.bestKillMs);
		assertEquals(1, s.allTime.killSamples);
		s.seedAllTime();
		assertEquals(1, s.allTime.killSamples);
	}

	@Test
	void sessionReportsActiveTimeAndIdle() {
		Session s = new Session(60_000);
		long[] sum = new long[2];
		s.setTimeListener(ms -> sum[0] += ms, ms -> sum[1] += ms);
		s.activity(0);
		s.activity(10_000);
		s.activity(200_000); // Pause zählt nicht
		s.activity(205_000);
		assertEquals(15_000, sum[0]);
		assertEquals(s.activeMs(), sum[0]);
		Run done = quest(100_000);
		done.outcome = Run.Outcome.KILLED;
		done.endAt = 210_000;
		s.onRunFinished(done);
		s.onQuestStarted(quest(213_000));
		assertEquals(3_000, sum[1]);
		s.reset();
		assertEquals(23_000, sum[0], "Zähler außerhalb überlebt den Reset");
	}
}
