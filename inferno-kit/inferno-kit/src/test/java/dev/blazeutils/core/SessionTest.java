package dev.blazeutils.core;

import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.SidebarParser;
import dev.blazeutils.core.state.Session;
import dev.blazeutils.core.state.SlayerTracker;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SessionTest {

	private static void run(SlayerTracker t, long start, long spawnAfter, long killAfter) {
		t.onChat(ChatParser.parse("SLAYER QUEST STARTED!"), start);
		t.onSidebar(SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord IV", "(0/28,000) Combat XP")), start + 1);
		t.onSidebar(SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord IV", "Slay the boss!")), start + spawnAfter);
		t.onChat(ChatParser.parse("NICE! SLAYER BOSS SLAIN!"), start + spawnAfter + killAfter);
	}

	@Test
	void countsKillsXpAndIdle() {
		SlayerTracker t = new SlayerTracker();
		Session s = new Session();
		t.addListener(s);
		run(t, 0, 50_000, 100_000);          // Kill bei 150 s
		run(t, 160_000, 40_000, 80_000);     // 10 s Leerlauf, Kill bei 280 s
		assertEquals(2, s.kills());
		assertEquals(1_000, s.slayerXp());
		assertEquals(10_000, s.averageIdleMs());
		assertEquals(90_000, s.averageKillMs());
		assertEquals(45_000, s.averageSpawnMs());
		assertEquals(280_000, s.activeMs());
		assertEquals(2 * 3_600_000.0 / 280_000, s.killsPerHour(), 1e-9);
	}

	@Test
	void longBreaksAreNotActiveTime() {
		SlayerTracker t = new SlayerTracker();
		Session s = new Session(60_000);
		t.addListener(s);
		run(t, 0, 10_000, 20_000);                 // aktiv bis 30 s
		run(t, 30_000 + 600_000, 10_000, 20_000);  // 10 min Pause dazwischen
		assertEquals(30_000 + 30_000, s.activeMs());
		assertEquals(-1, s.averageIdleMs());
	}
}
