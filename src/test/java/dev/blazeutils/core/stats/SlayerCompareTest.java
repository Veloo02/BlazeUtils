package dev.blazeutils.core.stats;

import com.google.gson.Gson;
import dev.blazeutils.config.RecordStore;
import dev.blazeutils.core.model.Slayer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SlayerCompareTest {
	private static final long MIN = 60_000;

	/** Ein Boss wie im Spiel: erst „gesamt“, dann seine Stufe. */
	private static void boss(AllTime a, String tier, boolean killed, long ms, double profit, int xp) {
		a.record(tier, killed, ms, 0, profit, xp, 0, 0, 0, 0, 0, 1);
		a.tier(tier).record(killed, ms, profit, xp);
	}

	private static List<SlayerCompare.Group> compare(Map<Slayer, AllTime> m, SlayerCompare.Sort sort) {
		return SlayerCompare.of(m::get, sort);
	}

	@Test
	void ratesPerTierAndSlayer() {
		AllTime wolf = new AllTime();
		for (int i = 0; i < 3; i++) boss(wolf, "4", true, 2 * MIN, 100_000, 500);
		boss(wolf, "3", true, MIN, 10_000, 100);
		boss(wolf, "4", false, 4 * MIN, -50_000, 500);
		var g = compare(Map.of(Slayer.WOLF, wolf), SlayerCompare.Sort.PROFIT).get(0);
		assertEquals(List.of(3, 4), g.tiers().stream().map(SlayerCompare.Row::tier).toList());
		var t4 = g.tiers().get(1);
		assertEquals(3, t4.kills());
		assertEquals(1, t4.fails());
		assertEquals(250_000 * 6.0, t4.profitPerHour(), 0.01, "10 Minuten, 250k");
		assertEquals(1_500 * 6.0, t4.xpPerHour(), 0.01, "gescheiterte Quest bringt keine XP");
		assertEquals(10 * MIN / 3, t4.bossMs());
		assertEquals(0, g.unsplit());
		assertEquals(260_000 * 60 / 11.0, g.all().profitPerHour(), 0.01);
	}

	@Test
	void olderBossesAreNotSplit() {
		AllTime wolf = new AllTime();
		for (int i = 0; i < 5; i++) wolf.record("4", true, MIN, 0, 1_000, 500, 0, 0, 0, 0, 0, 1);
		var old = compare(Map.of(Slayer.WOLF, wolf), SlayerCompare.Sort.PROFIT).get(0);
		assertTrue(old.tiers().isEmpty());
		assertEquals(5, old.unsplit());
		boss(wolf, "4", true, MIN, 1_000, 500);
		var g = compare(Map.of(Slayer.WOLF, wolf), SlayerCompare.Sort.PROFIT).get(0);
		assertEquals(1, g.tiers().get(0).kills());
		assertEquals(5, g.unsplit());
		assertEquals(6, g.all().kills());
	}

	@Test
	void unknownProfitIsNotZero() {
		AllTime wolf = new AllTime();
		boss(wolf, "4", true, 2 * MIN, Double.NaN, 500);
		var t = compare(Map.of(Slayer.WOLF, wolf), SlayerCompare.Sort.PROFIT).get(0).tiers().get(0);
		assertTrue(Double.isNaN(t.profitPerHour()));
		boss(wolf, "4", true, 2 * MIN, 100_000, 500);
		t = compare(Map.of(Slayer.WOLF, wolf), SlayerCompare.Sort.PROFIT).get(0).tiers().get(0);
		assertEquals(3_000_000, t.profitPerHour(), 0.01, "nur die Zeit mit bekanntem Profit");
	}

	@Test
	void sortAndBest() {
		AllTime wolf = new AllTime(), zombie = new AllTime(), spider = new AllTime();
		for (int i = 0; i < 3; i++) {
			boss(wolf, "4", true, 2 * MIN, 50_000, 500);
			boss(zombie, "5", true, 3 * MIN, 200_000, 1_500);
		}
		boss(spider, "4", true, MIN, 9_000_000, 500); // ein Glückstreffer ist kein Bestwert
		var m = Map.of(Slayer.WOLF, wolf, Slayer.ZOMBIE, zombie, Slayer.SPIDER, spider);
		var byProfit = compare(m, SlayerCompare.Sort.PROFIT);
		assertEquals(List.of(Slayer.SPIDER, Slayer.ZOMBIE, Slayer.WOLF), byProfit.stream().map(g -> g.all().slayer()).toList());
		assertEquals(List.of(Slayer.SPIDER, Slayer.WOLF, Slayer.ZOMBIE),
				compare(m, SlayerCompare.Sort.TIME).stream().map(g -> g.all().slayer()).toList());
		assertEquals(Slayer.ZOMBIE, SlayerCompare.best(byProfit, SlayerCompare.Sort.PROFIT).slayer());
		assertEquals(Slayer.WOLF, SlayerCompare.best(byProfit, SlayerCompare.Sort.TIME).slayer());
	}

	@Test
	void oldFileKeepsItsNumbersAndFillsBlazeFromHistory() {
		// runs.json aus 0.3.42: kein „tiers“
		RecordStore s = new Gson().fromJson("""
				{"allTime":{"kills":{"IV":7},"fails":{},"questMillis":700000,"profit":5.0,"slayerXp":3500,"extrasSeeded":true},
				"otherAllTime":{"WOLF":{"kills":{"4":2},"fails":{},"questMillis":200000,"profit":9.0,"slayerXp":1000}},
				"history":[{"tier":"IV","outcome":"KILLED","segmentEnds":[30000,120000],"profit":60000.0,"drops":[]},
				{"tier":"IV","outcome":"KILLED","segmentEnds":[30000,120000],"partial":true,"drops":[]},
				{"tier":"III","outcome":"CANCELLED","segmentEnds":[30000],"drops":[]}]}""", RecordStore.class);
		s.seedAllTime();
		s.seedAllTime(); // nur einmal
		assertEquals(7, s.allTime.totalKills());
		assertEquals(5.0, s.allTime.profit);
		assertEquals(1, s.allTime.tiers.size());
		assertEquals(1, s.allTime.tiers.get("IV").kills);
		var groups = SlayerCompare.of(x -> x == Slayer.BLAZE ? s.allTime : s.otherAllTime.get(x.name()), SlayerCompare.Sort.XP);
		var blaze = groups.stream().filter(g -> g.all().slayer() == Slayer.BLAZE).findFirst().orElseThrow();
		assertEquals(4, blaze.tiers().get(0).tier());
		assertEquals(1_800_000, blaze.tiers().get(0).profitPerHour(), 0.01);
		assertEquals(6, blaze.unsplit());
		var wolf = groups.stream().filter(g -> g.all().slayer() == Slayer.WOLF).findFirst().orElseThrow();
		assertEquals(2, wolf.unsplit());
	}
}
