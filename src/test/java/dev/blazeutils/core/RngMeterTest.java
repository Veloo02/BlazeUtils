package dev.blazeutils.core;

import dev.blazeutils.core.attributes.MenuItem;
import dev.blazeutils.core.loot.RngItem;
import dev.blazeutils.core.loot.RngMenu;
import dev.blazeutils.core.loot.RngMeter;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.parse.ChatParser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RngMeterTest {
	@Test
	void progressAndBossesLeft() {
		RngMeter r = new RngMeter();
		r.onSelected("High Class Archfiend Dice");
		r.onStored(100_000);
		r.onStored(100_500);
		r.onStored(101_000);
		assertEquals(500, r.xpPerKill(), 1e-9);
		assertEquals(0.505, r.progress(0), 1e-9);
		assertEquals(199, r.bossesLeft(0, 0));
	}

	@Test
	void fallbackAndOverride() {
		RngMeter r = new RngMeter();
		r.onSelected("duplex i");
		assertEquals("Enchanted Book (Duplex I)", r.item());
		r.onStored(5_000);
		assertEquals(-1, r.bossesLeft(0, 0));
		assertEquals(41, r.bossesLeft(0, 500));
		assertEquals(0.5, r.progress(10_000), 1e-9);
	}

	@Test
	void resetAfterDropKeepsAverage() {
		RngMeter r = new RngMeter();
		r.onStored(1000);
		r.onStored(1500);
		r.onStored(0); // Item garantiert gedroppt
		assertEquals(500, r.xpPerKill(), 1e-9);
	}

	@Test
	void planSortsByValuePerBoss() {
		var plan = RngMeter.plan(Slayer.BLAZE, prices(Map.of("Kelvin Inverter", 400_000.0, "Subzero Inverter", 30_000_000.0)), 500, 4, -1);
		assertEquals(2, plan.size());
		assertEquals("Subzero Inverter", plan.get(0).item());
		assertEquals(30_000.0, plan.get(0).coinsPerBoss(), 1e-6);
		assertEquals(10_000.0, plan.get(1).coinsPerBoss(), 1e-6);
	}

	private static java.util.function.ToDoubleFunction<RngItem> prices(Map<String, Double> m) {
		return i -> m.getOrDefault(i.name(), Double.NaN);
	}

	@Test
	void planOnlyShowsWhatYourBossCanDrop() {
		var price = prices(Map.of("Golden Tooth", 150_000.0, "Hamster Wheel", 20_000.0, "Overflux Capacitor", 2_000_000.0,
				"Celeste Dye", 1_000_000_000.0)); // Dye: 50.000 Bosse, nie ein Vorschlag
		// T4: Golden Tooth gibt es erst ab T5, ein Hamster Wheel-Drop sind drei Stück
		var t4 = RngMeter.plan(Slayer.WOLF, price, 500, 4, -1);
		assertEquals(java.util.List.of("Hamster Wheel", "Overflux Capacitor"), t4.stream().map(RngMeter.Plan::item).toList());
		assertEquals(3_000, t4.get(0).coinsPerBoss(), 1e-6); // 3 × 20k ÷ (10k ÷ 500)
		assertEquals("Golden Tooth", RngMeter.plan(Slayer.WOLF, price, 1_500, 5, 7).get(0).item());
		assertEquals(1, RngMeter.plan(Slayer.WOLF, price, 500, 4, 6).size(), "Overflux Capacitor braucht Level 7");
	}

	@Test
	void everySlayerHasTargets() {
		for (Slayer s : Slayer.values()) {
			assertTrue(RngItem.of(s).size() >= 9, s.label);
			for (RngItem i : RngItem.of(s)) {
				assertEquals(i, RngItem.find(s, i.name()).orElseThrow());
				assertTrue(i.minTier() <= s.topTier() && i.level() <= 9, i.name());
			}
		}
		// Stichproben aus NEU constants/rngscore.json
		assertEquals(2_500_000, RngItem.find(Slayer.ZOMBIE, "Warden Heart").orElseThrow().xp());
		assertEquals(333_333, RngItem.find(Slayer.ZOMBIE, "◆ Snake Rune I").orElseThrow().xp());
		assertEquals(200_000, RngItem.find(Slayer.SPIDER, "Bane of Arthropods VI").orElseThrow().xp());
		assertEquals(1_666_666, RngItem.find(Slayer.WOLF, "soul of the omega").orElseThrow().xp());
		assertEquals(25_000, RngItem.find(Slayer.ENDERMAN, "Enchanted Book (Smarty Pants 1)").orElseThrow().xp());
		assertEquals(22_500, RngItem.find(Slayer.VAMPIRE, "Unfanged Vampire Part").orElseThrow().xp());
		assertEquals(250_000, RngItem.find(Slayer.WOLF, "Paragon Shard").orElseThrow().xp());
		assertEquals(500_000, RngItem.find(Slayer.BLAZE, "Paragon Shard").orElseThrow().xp());
		assertEquals(64, RngItem.find(Slayer.ENDERMAN, "Twilight Arrow Poison").orElseThrow().amount(4), 1e-9);
	}

	@Test
	void fullMeterDropsOnTheNextBoss() {
		RngMeter r = new RngMeter(Slayer.WOLF);
		r.onSelected("Hamster Wheel");
		r.onStored(9_500, 4);
		assertEquals(2, r.bossesLeft(0, r.planXp()));
		r.onStored(10_000, 4);
		assertEquals(1, r.bossesLeft(0, r.planXp()));
	}

	@Test
	void otherTierStartsTheAverageAgainAndItSurvivesARestart() {
		RngMeter r = new RngMeter(Slayer.ZOMBIE);
		r.onSelected("Scythe Blade");
		r.onStored(0, 4);
		r.onStored(500, 4);
		r.onStored(2_000, 5);
		assertEquals(1_500, r.xpPerKill(), 1e-9);
		RngMeter later = new RngMeter(Slayer.ZOMBIE);
		later.restore(r.save());
		assertEquals(r.bossesLeft(0, 0), later.bossesLeft(0, 0));
		assertEquals(5, later.planTier());
		later.onStored(2_100, 3);
		assertEquals(100, later.xpPerKill(), 1e-9);
		later.onStored(2_100, 1);
		assertEquals(5, later.planTier(), "T1 füllt das Meter nicht");
	}

	@Test
	void chatLinesOfOtherSlayers() {
		for (String boss : new String[]{"Sven Packmaster", "Wolf Slayer"}) {
			var e = ChatParser.parse("§aYou set your §r§5" + boss + " RNG Meter §r§ato drop §r§6Overflux Capacitor§a!");
			assertEquals(ChatParser.Type.RNG_SET, e.type());
			assertEquals("Overflux Capacitor", e.name());
			assertEquals(Slayer.WOLF, ChatParser.rngSlayer(e.text()).orElseThrow());
		}
		var reset = ChatParser.parse("You reset your selected drop for your Zombie Slayer RNG Meter!");
		assertEquals(ChatParser.Type.RNG_SET, reset.type());
		assertEquals("", reset.name());
		assertEquals(Slayer.ZOMBIE, ChatParser.rngSlayer(reset.text()).orElseThrow());
		assertEquals(Slayer.ENDERMAN, ChatParser.rngSlayer("RNG METER! Reselected the Judgement Core for Enderman Slayer! CLICK HERE to select a new drop!").orElseThrow());
		assertEquals(Slayer.SPIDER, ChatParser.rngSlayer("» Talk to Maddox to claim your Spider Slayer XP!").orElseThrow());
		assertEquals(ChatParser.Type.OTHER, ChatParser.parse("You set your Catacombs (M7) RNG Meter to drop Necron's Handle!").type());
	}

	@Test
	void menus() {
		assertTrue(RngMenu.wanted("Slayer RNG Meters"));
		assertTrue(RngMenu.wanted("(1/2) Revenant Horror RNG Meter"));
		assertFalse(RngMenu.wanted("Catacombs (M7) RNG Meter"));
		// Alle Drops eines Bosses: Das gewählte hat einen Balken statt der XP-Zeile
		var book = new MenuItem(12, "Enchanted Book", 1, List.of("Smite VI", "", "Progress: 13.2%", "          26,500/200k", "", "SELECTED"));
		assertEquals(new RngMenu.Reading(Slayer.ZOMBIE, "Enchanted Book (Smite VI)", 26_500, 200_000),
				RngMenu.read("Revenant Horror RNG Meter", book).orElseThrow());
		assertTrue(RngMenu.read("Revenant Horror RNG Meter", new MenuItem(13, "Scythe Blade", 1, List.of("Slayer XP: 26,500/250,000", "Click to select!"))).isEmpty());
		// Übersicht und Maddox
		var none = new MenuItem(19, "RNG Meter", 1, List.of("Sven Packmaster", "", "You don't have an RNG drop", "selected. Choose one to start", "", "Stored Slayer XP: 4,000"));
		assertEquals(new RngMenu.Reading(Slayer.WOLF, "", 4_000, -1), RngMenu.read("Slayer RNG Meters", none).orElseThrow());
		var set = new MenuItem(35, "RNG Meter", 1, List.of("Voidgloom Seraph", "", "Selected Drop", "Judgement Core", "", "Slayer XP: 1,000/666,666"));
		assertEquals(new RngMenu.Reading(Slayer.ENDERMAN, "Judgement Core", 1_000, 666_666), RngMenu.read("Slayer", set).orElseThrow());
		assertTrue(RngMenu.read("Slayer", new MenuItem(10, "Revenant Horror", 1, List.of())).isEmpty());
	}

	@Test
	void unknownItemUsesTheTargetFromTheMenu() {
		RngMeter r = new RngMeter(Slayer.ENDERMAN);
		r.onSelected("Brand New Drop", 50_000);
		r.onMenu(25_000);
		assertEquals(0.5, r.progress(0), 1e-9);
		r.onSelected("Other New Drop");
		assertEquals(-1, r.target(0));
	}

	@Test
	void chatLines() {
		var e = dev.blazeutils.core.parse.ChatParser.parse("§aYou set your §r§cInferno Demonlord RNG Meter §r§ato drop §r§6Kelvin Inverter§a!");
		assertEquals(dev.blazeutils.core.parse.ChatParser.Type.RNG_SET, e.type());
		assertEquals("Kelvin Inverter", e.name());
		var x = dev.blazeutils.core.parse.ChatParser.parse("   §dRNG Meter §f- §d12,345 Stored XP");
		assertEquals(dev.blazeutils.core.parse.ChatParser.Type.RNG_METER, x.type());
		assertEquals(12_345, x.number());
	}

	@Test
	void valuePerHour() {
		RngMeter r = new RngMeter();
		r.onSelected("Subzero Inverter"); // 500k XP
		assertEquals(-1, r.valuePerHour(30_000_000, 20, 0)); // noch kein Schnitt
		r.onStored(1_000);
		r.onStored(1_500);
		// 30M / 500k × 500 XP × 20 Kills/h = 600k/h
		assertEquals(600_000, r.valuePerHour(30_000_000, 20, 0), 1e-6);
	}
}
