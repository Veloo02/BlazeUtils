package dev.blazeutils.core.state;

import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.SidebarParser;
import dev.blazeutils.core.stats.PanelRow;
import dev.blazeutils.core.stats.SlayerBook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/** C40: alle Slayer außer Blaze (Nutzer 02.01.2027: „der tracker geht bei wolf nicht“). */
class AllSlayersTest {
	private static final Map<String, Double> PRICES = Map.of("Wolf Tooth", 100.0, "Overflux Capacitor", 30_000_000.0, "Hamster Wheel", 20_000.0);
	private static final Function<String, OptionalDouble> PRICE = n -> PRICES.containsKey(n) ? OptionalDouble.of(PRICES.get(n)) : OptionalDouble.empty();

	private final SlayerTracker blaze = new SlayerTracker(), others = SlayerTracker.others();
	private final List<Run> blazeRuns = new ArrayList<>(), runs = new ArrayList<>();
	private final List<Slayer> confirmed = new ArrayList<>();

	@BeforeEach
	void listen() {
		blaze.addListener(new SlayerTracker.Listener() {
			@Override
			public void onRunFinished(Run run) {
				blazeRuns.add(run);
			}

			@Override
			public void onQuestConfirmed(Run run) {
				confirmed.add(run.slayer());
			}
		});
		others.addListener(new SlayerTracker.Listener() {
			@Override
			public void onRunFinished(Run run) {
				runs.add(run);
			}

			@Override
			public void onQuestConfirmed(Run run) {
				confirmed.add(run.slayer());
			}
		});
	}

	/** Wie im Spiel: beide Tracker sehen jede Zeile. */
	private void chat(String line, long now) {
		var e = ChatParser.parse(line);
		blaze.onChat(e, now);
		others.onChat(e, now);
	}

	private void sidebar(String boss, String progress, long now) {
		var i = SidebarParser.parse(List.of("Slayer Quest", boss, progress));
		blaze.onSidebar(i, now);
		others.onSidebar(i, now);
	}

	private void wolf(long at) {
		chat("  SLAYER QUEST STARTED!", at);
		chat("   » Slay 10,000 Combat XP worth of Wolves.", at + 10);
		sidebar("Sven Packmaster IV", "(0/10,000) Combat XP", at + 500);
		sidebar("Sven Packmaster IV", "(200/10,000) Combat XP", at + 1_000);
		sidebar("Sven Packmaster IV", "Slay the boss!", at + 60_000);
		chat("  NICE! SLAYER BOSS SLAIN!", at + 80_000);
		chat("  SLAYER QUEST COMPLETE!", at + 80_050);
		chat("RARE DROP! (4x Hamster Wheel) (+100% ✯ Magic Find)", at + 80_100);
		sidebar("Sven Packmaster IV", "Boss slain!", at + 81_000);
	}

	@Test
	void wolfBossCountsOnceAndNotForBlaze() {
		wolf(0);
		wolf(90_000);
		assertEquals(2, runs.size());
		assertTrue(blazeRuns.isEmpty());
		assertEquals(List.of(Slayer.WOLF, Slayer.WOLF), confirmed);
		Run r = runs.get(0);
		assertEquals(Slayer.WOLF, r.slayer());
		assertEquals(4, r.tierNumber());
		assertEquals(20_000, r.killMs());
		assertEquals(1, r.drops().size());
		assertNull(r.tier(), "Blaze-Stufe bleibt leer, sonst landet der Run in den Blaze-Bestzeiten");
		assertFalse(r.countsForRecords());
		assertNull(others.current());
	}

	@Test
	void everySlayerIsRecognizedFromTheSidebarAlone() {
		Map<String, Slayer> bosses = Map.of("Revenant Horror V", Slayer.ZOMBIE, "Tarantula Broodfather III", Slayer.SPIDER,
				"Sven Packmaster V", Slayer.WOLF, "Voidgloom Seraph IV", Slayer.ENDERMAN, "Riftstalker Bloodfiend II", Slayer.VAMPIRE,
				"Bloodfiend II", Slayer.VAMPIRE);
		long at = 0;
		for (var e : bosses.entrySet()) {
			at += 1_000_000;
			SlayerTracker t = SlayerTracker.others();
			t.onSidebar(SidebarParser.parse(List.of("Slayer Quest", e.getKey(), "(5/100) Kills")), at);
			assertNotNull(t.current(), e.getKey());
			assertEquals(e.getValue(), t.current().slayer());
			assertTrue(t.current().tierNumber() >= 2, e.getKey());
		}
	}

	@Test
	void tierComesFromTheChatWithoutSidebar() {
		chat("  SLAYER QUEST STARTED!", 0);
		chat("   » Slay 5,000 Combat XP worth of Zombies.", 10);
		assertEquals(4, others.current().tierNumber());
		chat("  SLAYER QUEST STARTED!", 1_000);
		chat("   » Slay 123 Combat XP worth of Endermen.", 1_010);
		assertEquals(Slayer.ENDERMAN, others.current().slayer());
		assertEquals(-1, others.current().tierNumber());
		chat("SLAYER BOSS! The Voidgloom Seraph III spawned!", 60_000);
		assertEquals(3, others.current().tierNumber());
		assertEquals(SlayerTracker.State.BOSS, others.state());
		assertNull(blaze.current());
	}

	@Test
	void autoSlayerWithStaleSidebar() {
		wolf(0);
		chat("  SLAYER QUEST STARTED!", 81_100);
		sidebar("Sven Packmaster IV", "Boss slain!", 81_500);
		sidebar("Sven Packmaster IV", "(0/10,000) Combat XP", 83_000);
		assertEquals(1, runs.size(), "die alte Sidebar ist kein zweiter Kill");
		assertEquals(4, others.current().tierNumber(), "gleiche Stufe wie eben, auch ohne Ziel-Zeile");
	}

	@Test
	void switchingToAnotherSlayer() {
		wolf(0);
		chat("  SLAYER QUEST STARTED!", 100_000);
		chat("   » Slay 2,500 Combat XP worth of Zombies.", 100_010);
		sidebar("Sven Packmaster IV", "Boss slain!", 100_500); // hinkt nach
		assertEquals(Slayer.ZOMBIE, others.current().slayer());
		sidebar("Revenant Horror III", "(0/2,500) Combat XP", 102_000);
		chat("Your Slayer Quest has been cancelled!", 110_000);
		chat("  SLAYER QUEST STARTED!", 112_000);
		chat("   » Slay 28,000 Combat XP worth of Blazes.", 112_010);
		assertNull(others.current());
		assertTrue(blaze.current().blazeConfirmed());
		sidebar("Inferno Demonlord IV", "(0/28,000) Combat XP", 115_000);
		assertNull(others.current());
		assertEquals(Slayer.BLAZE, blaze.current().slayer());
	}

	@Test
	void profitWithQuestCostAndGuaranteedDrop() {
		wolf(0);
		SlayerBook b = new SlayerBook(Slayer.WOLF);
		b.session.onRunFinished(runs.get(0));
		var r = b.finish(runs.get(0), PRICE, 0, false, true);
		// 4 × 20k + 24 Zähne × 2 (100 % Magic Find) × 100 − 50k
		assertEquals(80_000 + 4_800 - 50_000, r.profit(), 0.01);
		assertEquals(50_000, r.cost());
		var s = b.stats(PRICE, 0, 90_000);
		assertEquals(1, s.kills);
		assertEquals(500, s.slayerXp);
		assertEquals(34_800, s.profit, 0.01);
		assertEquals("4x Hamster Wheel", s.bestDrop);
		assertEquals(80_000 + 4_800 - 25_000, b.finish(runs.get(0), PRICE, 0, true, true).profit(), 0.01, "halber Preis bei Aatrox");

		b.reset();
		assertEquals(80_000 - 50_000, b.finish(runs.get(0), PRICE, 0, false, false).profit(), 0.01, "ohne Schätzung");
	}

	@Test
	void lateDropIsAddedOnce() {
		wolf(0);
		SlayerBook b = new SlayerBook(Slayer.WOLF);
		Run run = runs.get(0);
		b.finish(run, PRICE, 0, false, true);
		chat("INSANE DROP! (Overflux Capacitor) (+100% ✯ Magic Find)", 85_000);
		var late = b.late(run, PRICE, 0, false, true);
		assertEquals(30_000_000, late.profit(), 0.01);
		assertEquals(1, late.drops().size());
		assertEquals(30_034_800, b.stats(PRICE, 0, 90_000).profit, 0.01);
		assertEquals(0, b.late(run, PRICE, 0, false, true).profit(), 0.01);
		assertNull(b.late(new Run(0, false), PRICE, 0, false, true));
	}

	@Test
	void failedQuestCostsMoneyWithoutTheGuaranteedDrop() {
		chat("  SLAYER QUEST STARTED!", 0);
		chat("   » Slay 10,000 Combat XP worth of Wolves.", 10);
		sidebar("Sven Packmaster IV", "Slay the boss!", 60_000);
		chat("  SLAYER QUEST FAILED!", 70_000);
		assertEquals(-50_000, new SlayerBook(Slayer.WOLF).finish(runs.get(0), PRICE, 0, false, true).profit(), 0.01);
	}

	@Test
	void vampireCostsNoCoins() {
		assertEquals(0, Slayer.VAMPIRE.questCost(5));
		sidebar("Riftstalker Bloodfiend V", "Slay the boss!", 0);
		chat("  SLAYER QUEST FAILED!", 9_000);
		assertEquals(0, new SlayerBook(Slayer.VAMPIRE).finish(runs.get(0), PRICE, 0, false, true).profit(), 0.01);
	}

	@Test
	void resetAndUndo() {
		wolf(0);
		SlayerBook b = new SlayerBook(Slayer.WOLF);
		b.session.onRunFinished(runs.get(0));
		b.finish(runs.get(0), PRICE, 0, false, true);
		Runnable undo = b.backup();
		b.reset();
		assertEquals(0, b.stats(PRICE, 0, 90_000).kills);
		assertEquals(0, b.stats(PRICE, 0, 90_000).profit, 0.01);
		undo.run();
		assertEquals(1, b.stats(PRICE, 0, 90_000).kills);
		assertEquals(34_800, b.stats(PRICE, 0, 90_000).profit, 0.01);
	}

	@Test
	void blazeRowsAreMissingForOtherSlayers() {
		var s = new SlayerBook(Slayer.WOLF).stats(PRICE, 0, 0);
		var lines = PanelRow.lines(List.of(PanelRow.BOSSES, PanelRow.STREAK, PanelRow.WRONG_HITS, PanelRow.PROFIT), s, false, false);
		assertEquals(List.of(PanelRow.BOSSES, PanelRow.PROFIT), lines.stream().map(PanelRow.Line::row).toList());
	}

	@Test
	void timeAtAnotherSlayerDoesNotCount() {
		Session s = new Session(300_000);
		s.activity(0);
		s.activity(10_000);
		s.skip(200_000);
		s.activity(201_000);
		assertEquals(11_000, s.activeMs());
		s.skip(900_000);
		s.activity(901_000);
		assertEquals(11_000, s.activeMs(), "lange Pausen zählen wie immer nicht");
	}
}
