package dev.blazeutils.core;

import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.SidebarCache;
import dev.blazeutils.core.perf.ScanBudget;
import dev.blazeutils.core.state.Run;
import dev.blazeutils.core.state.SlayerTracker;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** P1 Scan-Budget, P2 Sidebar-Cache, P10 Aufräumen beim Verlassen. */
class StabilityTest {

	@Test
	void scanBudgetStartsAtThreeTicks() {
		ScanBudget b = new ScanBudget();
		int scans = 0;
		for (int i = 0; i < 30; i++) if (b.due()) scans++;
		assertEquals(10, scans);
	}

	@Test
	void slowScansIncreaseIntervalUpToFive() {
		ScanBudget b = new ScanBudget();
		for (int i = 0; i < 10; i++) b.record(2_500);
		assertEquals(ScanBudget.MAX_INTERVAL, b.interval());
	}

	@Test
	void longFastStreakDecreasesIntervalDownToTwo() {
		ScanBudget b = new ScanBudget();
		for (int i = 0; i < 19; i++) b.record(100);
		assertEquals(3, b.interval(), "erst nach 20 schnellen Scans");
		b.record(100);
		assertEquals(2, b.interval());
		for (int i = 0; i < 100; i++) b.record(100);
		assertEquals(ScanBudget.MIN_INTERVAL, b.interval());
	}

	@Test
	void mediumScanBreaksFastStreak() {
		ScanBudget b = new ScanBudget();
		for (int i = 0; i < 19; i++) b.record(100);
		b.record(500);
		for (int i = 0; i < 19; i++) b.record(100);
		assertEquals(3, b.interval());
	}

	@Test
	void sidebarCacheParsesOnlyOnChange() {
		SidebarCache c = new SidebarCache();
		List<String> a = List.of("Slayer Quest", "Inferno Demonlord IV", "(10/28,000) Combat XP");
		var first = c.get(a);
		var second = c.get(new ArrayList<>(a));
		assertSame(first, second);
		assertEquals(1, c.parses());
		c.get(List.of("Slayer Quest", "Inferno Demonlord IV", "Slay the boss!"));
		assertEquals(2, c.parses());
		c.clear();
		c.get(a);
		assertEquals(3, c.parses());
	}

	@Test
	void leavingAbortsSpawnPhaseRun() {
		SlayerTracker t = new SlayerTracker();
		List<Run> done = new ArrayList<>();
		t.addListener(new SlayerTracker.Listener() {
			@Override
			public void onRunFinished(Run run) {
				done.add(run);
			}
		});
		t.onChat(ChatParser.parse("  SLAYER QUEST STARTED!"), 0);
		t.onChat(ChatParser.parse("   » Slay 28,000 Combat XP worth of Blazes."), 10);
		t.onLeave(5_000, "Server verlassen");
		assertNull(t.current());
		assertEquals(SlayerTracker.State.IDLE, t.state());
		assertEquals(1, done.size());
		assertEquals(Run.Outcome.ABORTED, done.get(0).outcome());
		assertEquals("Server verlassen", done.get(0).endReason());
	}

	@Test
	void leavingWithoutRunDoesNothing() {
		SlayerTracker t = new SlayerTracker();
		t.onLeave(1_000, "x");
		assertNull(t.lastFinished());
	}
}
