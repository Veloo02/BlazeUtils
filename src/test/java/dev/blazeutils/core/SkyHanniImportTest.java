package dev.blazeutils.core;

import com.google.gson.JsonParser;
import dev.blazeutils.core.loot.SkyHanniImport;
import dev.blazeutils.core.loot.TopDrops;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.stats.AllTime;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.*;

class SkyHanniImportTest {
	private static final String STORAGE = """
			{"players":{"uuid-1":{"profiles":{"apple":{"slayerProfitData":{
			  "Inferno Demonlord IV":{"items":{
			     "HIGH_CLASS_ARCHFIEND_DICE":{"timesGained":1,"totalAmount":1,"hidden":false},
			     "SKYBLOCK_COIN":{"timesGained":50,"totalAmount":120000,"hidden":false},
			     "SECRET":{"timesGained":2,"totalAmount":2,"hidden":true}},
			   "slayerSpawnCost":-500000,"slayerCompletedCount":10,
			   "sessionUptime":[[{"type":"normal","session":"NORMAL"},"3600000"]]},
			  "Inferno Demonlord III":{"items":{"DERELICT_ASHE":{"timesGained":3,"totalAmount":30}},
			   "slayerSpawnCost":-100000,"slayerCompletedCount":5},
			  "Revenant Horror V":{"items":{"X":{"totalAmount":99}},"slayerCompletedCount":99}
			}}}}}}
			""";

	@Test
	void parsesBlazeTrackersOnly() {
		var r = SkyHanniImport.parse(JsonParser.parseString(STORAGE).getAsJsonObject());
		assertEquals(2, r.trackers);
		assertEquals(15, r.kills);
		assertEquals(-600_000, r.spawnCost);
		assertEquals(3_600_000, r.uptimeMs);
		assertFalse(r.items.containsKey("SECRET"));
		assertEquals(30, r.items.get("DERELICT_ASHE"));
	}

	@Test
	void profitWithPricesOfNow() {
		var r = SkyHanniImport.parse(JsonParser.parseString(STORAGE).getAsJsonObject());
		Map<String, Double> prices = Map.of("HIGH_CLASS_ARCHFIEND_DICE", 30_000_000.0);
		int[] unpriced = {0};
		double p = SkyHanniImport.profit(r, id -> prices.containsKey(id) ? OptionalDouble.of(prices.get(id)) : OptionalDouble.empty(), 0, unpriced);
		assertEquals(30_000_000 + 120_000 - 600_000, p, 0.1);
		assertEquals(1, unpriced[0]);
	}

	@Test
	void topDropsUseFixedValuesFirst() {
		var top = TopDrops.top(Map.of("Dice", 1L, "Fragment", 3L, "Ashes", 100L), Map.of("Dice", 30_000_000.0),
				n -> n.equals("Fragment") ? OptionalDouble.of(1_000_000) : OptionalDouble.empty(), 0, 2);
		assertEquals(2, top.size());
		assertEquals("Dice", top.get(0).name());
		assertEquals(3_000_000, top.get(1).value(), 0.1);
	}

	private static final String ALL = """
			{"players":{"u":{"profiles":{
			 "apple":{"slayerProfitData":{
			  "Inferno Demonlord IV":{"items":{},"slayerCompletedCount":10},
			  "Sven Packmaster IV":{"items":{"WOLF_TOOTH":{"timesGained":20,"totalAmount":900},"SMITE;7":{"timesGained":3,"totalAmount":3},
			     "SKYBLOCK_COIN":{"timesGained":9,"totalAmount":5000}},
			   "slayerSpawnCost":-1000000,"slayerCompletedCount":20,"sessionUptime":[[{"type":"normal"},"7200000"]]},
			  "Packmaster Soul V":{"items":{"WOLF_TOOTH":{"timesGained":1,"totalAmount":100}},"slayerSpawnCost":-100000,"slayerCompletedCount":1},
			  "Atoned Horror V":{"items":{},"slayerCompletedCount":2},
			  "Conjoined Brood V":{"items":{},"slayerCompletedCount":3},
			  "Voidgloom Seraph IV":{"items":{},"slayerCompletedCount":4},
			  "Bloodfiend V":{"items":{},"slayerCompletedCount":5},
			  "Something New I":{"items":{},"slayerCompletedCount":99}}},
			 "pear":{"slayerProfitData":{"Sven Packmaster III":{"items":{},"slayerCompletedCount":9},
			  "Revenant Horror III":{"items":{},"slayerCompletedCount":1}}}}}}}
			""";

	private static SkyHanniImport.Result wolf() {
		return SkyHanniImport.parseAll(JsonParser.parseString(ALL).getAsJsonObject()).get(Slayer.WOLF);
	}

	private static OptionalDouble price(String id) {
		return switch (id) {
			case "WOLF_TOOTH" -> OptionalDouble.of(100);
			case "SMITE;7" -> OptionalDouble.of(1_000_000);
			default -> OptionalDouble.empty();
		};
	}

	private static SkyHanniImport.Done into(AllTime at) {
		return SkyHanniImport.into(at, wolf(), SkyHanniImportTest::price, id -> id.equals("SMITE;7") ? "Smite 7" : "Wolf Tooth", 1, 77);
	}

	/** Eigene Wolf-Zähler wie aus dem Tracker. */
	private static AllTime own(int kills) {
		AllTime at = new AllTime();
		for (int i = 0; i < kills; i++) at.record("4", true, 60_000, 0, 10_000, 500, 1, 0, 0, 0, 0, 1);
		at.recordDrop("Wolf Tooth", 200);
		at.recordDropValue("Wolf Tooth", 20_000);
		at.recordDrop("Smite VII", 1);
		at.recordDropValue("Smite VII", 900_000);
		return at;
	}

	@Test
	void everySlayerGetsItsOwnNumbers() {
		var all = SkyHanniImport.parseAll(JsonParser.parseString(ALL).getAsJsonObject());
		Map<Slayer, Long> kills = new LinkedHashMap<>();
		all.forEach((s, r) -> kills.put(s, r.kills));
		assertEquals(Map.of(Slayer.BLAZE, 10L, Slayer.ZOMBIE, 3L, Slayer.SPIDER, 3L, Slayer.WOLF, 30L, Slayer.ENDERMAN, 4L, Slayer.VAMPIRE, 5L), kills);
		assertEquals(1_000, wolf().items.get("WOLF_TOOTH"));
		assertEquals(-1_100_000, wolf().spawnCost);
	}

	@Test
	void overlapIsNotCountedTwice() {
		AllTime at = own(5);
		var done = into(at);
		double expected = (1_000 * 100 + 3 * 1_000_000) * 0.99 + 5_000 - 1_100_000;
		assertTrue(done.overlap());
		assertEquals(expected, done.profit(), 0.1);
		assertEquals(30, at.totalKills() + at.importedKills);
		assertEquals(expected, at.profit + at.importedProfit, 0.1);
		assertEquals(7_200_000, at.questMillis + at.importedMillis);
		// „SMITE;7“ ist das schon gezählte „Smite VII“, kein zweites Item
		assertEquals(Map.of("Wolf Tooth", 800L, "Smite VII", 2L), at.importedItems);

		Map<String, Long> amounts = new LinkedHashMap<>(at.dropAmounts);
		Map<String, Double> values = new LinkedHashMap<>(at.dropValues);
		TopDrops.addImport(at, amounts, values, n -> OptionalDouble.empty(), 1);
		var top = TopDrops.top(amounts, values, n -> OptionalDouble.empty(), 1, 5);
		assertEquals(2, top.size());
		assertEquals(new TopDrops.Entry("Smite VII", 3, 900_000 + 2 * 990_000), top.get(0));
		assertEquals(1_000, top.get(1).amount());
	}

	@Test
	void fewerBossesInSkyHanniAreAddedOnTop() {
		AllTime at = own(31);
		assertFalse(into(at).overlap());
		assertEquals(61, at.totalKills() + at.importedKills);
		assertEquals(Map.of("Wolf Tooth", 1_000L, "Smite VII", 3L), at.importedItems);
	}

	@Test
	void removeKeepsOwnNumbers() {
		AllTime at = own(5);
		into(at);
		at.record("4", true, 60_000, 0, 10_000, 500, 1, 0, 0, 0, 0, 1);
		assertEquals(31, at.totalKills() + at.importedKills);
		assertTrue(SkyHanniImport.clear(at));
		assertEquals(0, at.importedKills);
		assertEquals(0, at.importedProfit);
		assertEquals(0, at.importedMillis);
		assertTrue(at.importedItems.isEmpty());
		assertEquals(6, at.totalKills());
		assertEquals(60_000, at.profit, 0.1);
		assertEquals(200, at.dropAmounts.get("Wolf Tooth"));
		assertFalse(SkyHanniImport.clear(at));
		assertFalse(SkyHanniImport.clear(null));
	}
}
