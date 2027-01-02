package dev.blazeutils.core.state;

import com.google.gson.Gson;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.SidebarParser;
import dev.blazeutils.core.stats.AllTime;
import dev.blazeutils.core.stats.PanelRow;
import dev.blazeutils.core.stats.PanelStats;
import dev.blazeutils.core.stats.SlayerBook;
import dev.blazeutils.core.stats.TierStats;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.*;

/** C42: Rekorde je Slayer und Stufe. */
class TierBestTest {
	private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V"};
	private static final String[] WOLF_XP = {"", "750", "2,000", "5,000", "10,000", "20,000"};

	private final SlayerTracker tracker = SlayerTracker.others();
	private final List<Run> runs = new ArrayList<>();
	private final AllTime all = new AllTime();

	@BeforeEach
	void listen() {
		tracker.addListener(new SlayerTracker.Listener() {
			@Override
			public void onRunFinished(Run run) {
				runs.add(run);
			}
		});
	}

	private void chat(String line, long now) {
		tracker.onChat(ChatParser.parse(line), now);
	}

	private void sidebar(int tier, String progress, long now) {
		tracker.onSidebar(SidebarParser.parse(List.of("Slayer Quest", "Sven Packmaster " + ROMAN[tier], progress)), now);
	}

	private void start(int tier, long at) {
		chat("  SLAYER QUEST STARTED!", at);
		chat("   » Slay " + WOLF_XP[tier] + " Combat XP worth of Wolves.", at + 10);
	}

	/** Uhr läuft ab at + 1 s. */
	private Run wolf(int tier, long at, long spawnMs, long killMs) {
		start(tier, at);
		sidebar(tier, "(0/" + WOLF_XP[tier] + ") Combat XP", at + 500);
		sidebar(tier, "(200/" + WOLF_XP[tier] + ") Combat XP", at + 1_000);
		chat("SLAYER BOSS! The Sven Packmaster " + ROMAN[tier] + " spawned!", at + 1_000 + spawnMs);
		return kill(at + 1_000 + spawnMs + killMs);
	}

	private Run kill(long at) {
		chat("  SLAYER QUEST COMPLETE!", at);
		return runs.get(runs.size() - 1);
	}

	private static void best(TierStats t, long spawn, long kill, long total) {
		assertEquals(List.of(spawn, kill, total), List.of(t.bestSpawnMs, t.bestKillMs, t.bestTotalMs));
	}

	@Test
	void everyTierKeepsItsOwnTimes() {
		assertTrue(all.offerBest(wolf(4, 0, 60_000, 30_000), true));
		assertTrue(all.offerBest(wolf(1, 200_000, 20_000, 2_000), true));
		best(all.tierOrEmpty(4), 60_000, 30_000, 90_000);
		best(all.tierOrEmpty(1), 20_000, 2_000, 22_000);

		// schnellerer Spawn, langsamerer Kampf: jede Zeit für sich
		assertFalse(all.offerBest(wolf(4, 400_000, 50_000, 45_000), true), "95 s ist keine neue Bestzeit");
		best(all.tierOrEmpty(4), 50_000, 30_000, 90_000);
		assertEquals(4, all.highestBestTier());
		assertEquals(2, all.tiers.size(), "andere Stufen entstehen nicht");
	}

	@Test
	void oldMixedRecordIsNotGivenToATier() {
		AllTime old = new Gson().fromJson("{\"kills\":{\"1\":3,\"4\":2},\"bestKillMs\":2000,\"killSamples\":5}", AllTime.class);
		assertEquals(2_000, old.bestKillMs, "der alte Wert bleibt gespeichert");
		assertEquals(0, old.highestBestTier());
		best(old.tierOrEmpty(4), -1, -1, -1);
		AllTime compare = new Gson().fromJson("{\"tiers\":{\"4\":{\"kills\":2}}}", AllTime.class);
		best(compare.tierOrEmpty(4), -1, -1, -1);
		compare.offerBest(wolf(4, 0, 60_000, 30_000), true);
		AllTime again = new Gson().fromJson(new Gson().toJson(compare), AllTime.class);
		best(again.tierOrEmpty(4), 60_000, 30_000, 90_000);
		assertEquals(2, again.tierOrEmpty(4).kills);
	}

	@Test
	void bossWithoutSpawnPhaseIsNoRecord() {
		wolf(4, 0, 60_000, 30_000);
		// nach einem Kokon: keine Ziel- und Spawn-Zeile, Boss sofort da, die Sidebar gilt erst nach 8 s
		chat("  SLAYER QUEST STARTED!", 92_000);
		sidebar(4, "Slay the boss!", 93_000);
		sidebar(4, "Slay the boss!", 100_500);
		Run r = kill(103_000);
		assertEquals(2_500, r.killMs(), "gemessen, aber falsch");
		assertFalse(all.offerBest(r, true));
		assertTrue(all.tiers.isEmpty());
	}

	@Test
	void killWithoutSeenBossIsNoRecord() {
		start(4, 0);
		assertFalse(all.offerBest(kill(3_000), true));
		assertTrue(all.tiers.isEmpty());
	}

	@Test
	void sidebarGapOnlyCountsTheFight() {
		start(4, 0);
		sidebar(4, "(9,000/10,000) Combat XP", 50_000); // vorher verdeckt, die Uhr startet erst hier
		chat("SLAYER BOSS! The Sven Packmaster IV spawned!", 55_000);
		all.offerBest(kill(80_000), true);
		best(all.tierOrEmpty(4), -1, 25_000, -1);
	}

	@Test
	void sidebarGapAfterTheFirstLook() {
		start(4, 0);
		sidebar(4, "(0/10,000) Combat XP", 500);
		sidebar(4, "(9,000/10,000) Combat XP", 50_000);
		chat("SLAYER BOSS! The Sven Packmaster IV spawned!", 55_000);
		all.offerBest(kill(80_000), true);
		best(all.tierOrEmpty(4), -1, 25_000, -1);
	}

	@Test
	void slowStartIsNoGap() {
		start(4, 0);
		for (long t = 500; t <= 40_000; t += 500) sidebar(4, "(0/10,000) Combat XP", t);
		sidebar(4, "(200/10,000) Combat XP", 40_500);
		chat("SLAYER BOSS! The Sven Packmaster IV spawned!", 90_500);
		all.offerBest(kill(100_500), true);
		best(all.tierOrEmpty(4), 50_000, 10_000, 60_000);
	}

	@Test
	void joinedFailedLaggyAndUnknownRunsAreNoRecords() {
		sidebar(4, "Slay the boss!", 0); // mitten im Kampf geladen
		assertFalse(all.offerBest(kill(3_000), true));

		start(4, 100_000);
		chat("SLAYER BOSS! The Sven Packmaster IV spawned!", 150_000);
		chat("  SLAYER QUEST FAILED!", 160_000);
		assertFalse(all.offerBest(runs.get(1), true));

		chat("  SLAYER QUEST STARTED!", 300_000);
		chat("   » Slay 123 Combat XP worth of Wolves.", 300_010);
		chat("SLAYER BOSS! The Sven Packmaster spawned!", 350_000);
		assertFalse(all.offerBest(kill(360_000), true), "Stufe unbekannt");
		assertTrue(all.tiers.isEmpty());

		Run lag = wolf(4, 500_000, 60_000, 30_000);
		lag.markLag();
		assertFalse(all.offerBest(lag, true));
		assertTrue(all.tiers.isEmpty());
		assertTrue(all.offerBest(lag, false), "Schalter aus: Lag zählt mit");
	}

	@Test
	void panelShowsTheTier() {
		SlayerBook b = new SlayerBook(Slayer.WOLF);
		for (Run r : List.of(wolf(4, 0, 60_000, 30_000), wolf(1, 200_000, 20_000, 2_000))) {
			b.session.onRunFinished(r);
			all.offerBest(r, true);
		}
		PanelStats s = b.stats(n -> OptionalDouble.empty(), 0, 300_000);
		var rows = List.of(PanelRow.BEST_KILL, PanelRow.PB);
		s.best(4, b.best(4, true), all.tierOrEmpty(4));
		assertEquals(List.of("Best kill T4 0:30.0", "PB T4 1:30.0"), lines(rows, s));
		s.best(1, b.best(1, true), all.tierOrEmpty(1));
		assertEquals(List.of("Best kill T1 0:02.0", "PB T1 0:22.0"), lines(rows, s));
		s.best(0, new TierStats(), new TierStats());
		assertEquals(List.of("Best kill –", "PB –"), lines(rows, s), "noch keine Stufe bekannt");
		s.slayer = Slayer.BLAZE;
		s.tier = 4;
		assertEquals(List.of("Best kill –", "PB T4 –"), lines(rows, s), "Blaze wie bisher");
	}

	private static List<String> lines(List<PanelRow> rows, PanelStats s) {
		return PanelRow.lines(rows, s, false, false).stream().map(l -> l.label() + " " + l.value()).toList();
	}

	@Test
	void deleteAndUndo() {
		all.offerBest(wolf(4, 0, 60_000, 30_000), true);
		Runnable undo = all.clearBest();
		assertEquals(0, all.highestBestTier());
		all.offerBest(wolf(4, 200_000, 70_000, 20_000), true);
		undo.run();
		best(all.tierOrEmpty(4), 60_000, 20_000, 90_000);
	}
}
