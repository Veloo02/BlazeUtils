package dev.blazeutils.core;

import com.google.gson.JsonParser;
import dev.blazeutils.core.loot.SkyHanniImport;
import dev.blazeutils.core.loot.TopDrops;
import org.junit.jupiter.api.Test;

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
}
