package dev.blazeutils.core.chat;

import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.PatternTester;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.*;

/** G17: Bei den anderen Slayern bleiben nur Drops stehen, die pro Stück mindestens 25M kosten (Nutzerwunsch 01.01.2027). */
class OtherSlayerDropsTest {
	private static final Map<String, Double> PRICES = Map.of("Judgement Core", 180_000_000.0, "Overflux Capacitor", 25_000_000.0,
			"Twilight Arrow Poison", 9_000.0, "Revenant Catalyst", 500_000.0, "Foul Flesh", 20_000_000.0, "High Class Archfiend Dice", 20_000_000.0,
			"Enchanted Ender Pearl", 500.0, "◆ Enchant Rune I", 90_000_000.0, "Kelvin Inverter", 900_000.0);

	private final ChatFilterSettings s = ChatFilterSettings.defaults();
	private final ChatFilter filter = new ChatFilter(e -> OptionalDouble.empty(), name -> {
		Double p = PRICES.get(name);
		return p == null ? OptionalDouble.empty() : OptionalDouble.of(p);
	});

	/** Während eines anderen Slayers. */
	private boolean hidden(String line) {
		return filter.decide(ChatParser.parse(line), s, false, true, 0).hide();
	}

	/** Keine Quest erkannt. */
	private boolean hiddenWithoutQuest(String line) {
		return filter.decide(ChatParser.parse(line), s, false, false, 0).hide();
	}

	@Test
	void onlyExpensiveItemsStay() {
		assertTrue(hidden("RARE DROP! (64x Twilight Arrow Poison) (+250% ✯ Magic Find)"));
		assertTrue(hidden("VERY RARE DROP!  (Revenant Catalyst) (+250% ✯ Magic Find)"));
		assertFalse(hidden("INSANE DROP!  (Judgement Core) (+250% ✯ Magic Find)"));
		assertFalse(hidden("CRAZY RARE DROP!  (Overflux Capacitor) (+250% ✯ Magic Find)"), "genau 25M");
		assertFalse(hidden("VERY RARE DROP!  (◆ Enchant Rune I) (+250% ✯ Magic Find)"));
	}

	@Test
	void countsThePriceOfOnePiece() {
		assertTrue(hidden("RARE DROP! (4x Foul Flesh) (+250% ✯ Magic Find)"), "4 × 20M sind mehr als 25M, ein Stück nicht");
	}

	@Test
	void withoutPriceOnlyTheTopRaritiesStay() {
		assertTrue(hidden("RARE DROP! (Something New) (+250% ✯ Magic Find)"));
		assertTrue(hidden("VERY RARE DROP!  (Mana Steal I) (+250% ✯ Magic Find)"));
		assertFalse(hidden("CRAZY RARE DROP!  (Pocket Espresso Machine) (+250% ✯ Magic Find)"));
		assertFalse(hidden("INSANE DROP!  (Something New) (+250% ✯ Magic Find)"));
	}

	@Test
	void recognizedByTheBracketsWithoutAQuest() {
		assertTrue(hiddenWithoutQuest("VERY RARE DROP!  (Revenant Catalyst) (+250% ✯ Magic Find)"));
		assertFalse(hiddenWithoutQuest("INSANE DROP!  (Judgement Core) (+250% ✯ Magic Find)"));
		assertFalse(hiddenWithoutQuest("RARE DROP! (Something New) (+250% ✯ Magic Find)"), "kein Preis, kein Slayer erkannt");
		assertFalse(hiddenWithoutQuest("RARE DROP! Enchanted Ender Pearl (+250% ✯ Magic Find)"), "normaler Mob");
		assertFalse(hiddenWithoutQuest("RARE DROP! You dug out a Griffin Feather!"));
	}

	@Test
	void dropsFromOtherPlacesStay() {
		assertFalse(hidden("RARE DROP! You dug out a Griffin Feather!"));
		assertTrue(hidden("RARE DROP! Enchanted Ender Pearl (+250% ✯ Magic Find)"), "von den Mobs während der Quest");
	}

	@Test
	void blazeKeepsItsOwnList() {
		var dice = ChatParser.parse("PRAY TO RNGESUS DROP!  (High Class Archfiend Dice) (+250% ✯ Magic Find)");
		assertFalse(filter.decide(dice, s, true, 0).hide(), "20M, aber in der Blaze-Liste sichtbar");
		assertFalse(filter.decide(dice, s, false, 0).hide(), "auch ohne erkannte Quest");
		s.showDrop.put("Kelvin Inverter", true);
		assertFalse(filter.decide(ChatParser.parse("VERY RARE DROP! (Kelvin Inverter) (+180 Magic Find)"), s, true, 0).hide());
		assertFalse(filter.decide(ChatParser.parse("RARE DROP! (Brand New Item) (+80% ✯ Magic Find)"), s, true, 0).hide());
	}

	@Test
	void switchesAndAmount() {
		String poison = "RARE DROP! (64x Twilight Arrow Poison) (+250% ✯ Magic Find)";
		s.otherSlayerMinCoins = 5_000;
		assertFalse(hidden(poison));
		s.otherSlayerMinCoins = 0;
		assertFalse(hidden(poison), "0 = alles zeigen");
		s.otherSlayerMinCoins = 25_000_000;
		assertTrue(hidden(poison));
		s.hideOtherSlayerDrops = false;
		assertFalse(hidden(poison));
		s.hideOtherSlayerDrops = true;
		s.hide.put(ChatFilterSettings.Keys.DROPS, false);
		assertFalse(hidden(poison), "Drop Filter aus = alle Drops sichtbar");
	}

	@Test
	void pricesAreOnlyLoadedWhenNeeded() {
		assertTrue(s.needsPrices());
		s.hideOtherSlayerDrops = false;
		assertFalse(s.needsPrices());
		s.dropMinCoins = 1;
		assertTrue(s.needsPrices());
		s.enabled = false;
		assertFalse(s.needsPrices());
	}

	@Test
	void previewShowsAnotherSlayer() {
		var shown = new java.util.HashMap<String, Boolean>();
		for (var p : PatternTester.preview(s, filter)) shown.put(ChatParser.parse(p.line()).name(), p.shown());
		assertEquals(Boolean.FALSE, shown.get("Undead Catalyst"));
		assertEquals(Boolean.TRUE, shown.get("Judgement Core"));
	}
}
