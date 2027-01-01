package dev.blazeutils.core;

import dev.blazeutils.core.chat.ChatFilter;
import dev.blazeutils.core.chat.ChatFilterSettings;
import dev.blazeutils.core.parse.ChatParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Echte Zeilen vom Nutzer (16.12.): müssen ausgeblendet werden. */
class ChatLinesTest {
	@Test
	void shardDropWithoutPercentIsParsed() {
		var e = ChatParser.parse("VERY RARE DROP! (Inferno Demonlord Shard) (+140 Magic Find)");
		assertEquals(ChatParser.Type.DROP, e.type());
		assertEquals("Inferno Demonlord Shard", e.name());
		assertEquals(140, e.magicFind(), 1e-9);
	}

	@Test
	void userLinesAreHidden() {
		ChatFilter f = new ChatFilter();
		ChatFilterSettings s = ChatFilterSettings.defaults();
		for (String line : new String[]{
				"Your Slayer Kill gave you 160 HP healing for 10 seconds!",
				"VERY RARE DROP! (Inferno Demonlord Shard) (+140 Magic Find)",
				"Autopet equipped your [Lvl 100] Subzero Wisp! VIEW RULE",
				"You haven't claimed your Holidays Rewards yet!",
				"Talk to the Gingerbread Man in the Hub!",
				"Your radio is weak. Find another enjoyer to boost it.",
				"Your radio signal is strong!",
				"This creature is immune to this kind of magic!",
				"This enemy is currently immune to magic damage! ",
				"SLAYER BOSS! The Inferno Demonlord IV spawned!",
				"MINIBOSS! A Kindleheart Demon spawned!",
				"MINIBOSS! A Burningsoul Demon spawned!",
				"You earned 489 Event EXP from playing SkyBlock!",
				"You earned 1,204 Event EXP from playing SkyBlock!",
				"CAUGHT! You cocooned a Smoldering Blaze!",
				"You equipped Loadout 6!",
				"HOPPITY'S HUNT A Chocolate Lunch Egg has appeared!",
				"Hoppity's Hunt has begun! Help Hoppity find his Chocolate Rabbit Eggs across SkyBlock each day during the Spring!",
				"HOPPITY'S HUNT You found a Chocolate Breakfast Egg in the Smoldering Tomb!",
				"Your previous SOS Flare was removed!",
				"RARE DROP! Netherrack-Looking Sunshade (+175 Magic Find)",
				"RARE DROP! Enchanted Book (Fire Aspect 3) (+175 Magic Find)",
				"RNG METER! Reselected the High Class Archfiend Dice for Blaze Slayer! CLICK HERE to select a new drop!",
				"RARE DROP! Millennia-Old Blaze Ashes (+175 Magic Find)",
				"CAUGHT! You cocooned an Mutated Blaze!"}) {
			assertTrue(f.decide(ChatParser.parse(line), s, true, 0).hide(), line);
		}
		// Gemstone mit Symbol-Zeichen aus dem Ressourcenpaket
		var gem = ChatParser.parse("VERY RARE DROP! (2x \uE027 Fine Opal Gemstone) (+179 Magic Find)");
		assertEquals("Fine Opal Gemstone", gem.name());
		assertEquals(2, gem.number());
		assertTrue(f.decide(gem, s, true, 0).hide());
		assertEquals("FINE_OPAL_GEM", dev.blazeutils.core.loot.ItemIds.guessId("Fine Opal Gemstone").orElse(""));
		// Boss-Cocoon bleibt sichtbar
		assertEquals(ChatParser.Type.COCOONED, ChatParser.parse("YOU COCOONED YOUR SLAYER BOSS").type());
		assertFalse(f.decide(ChatParser.parse("YOU COCOONED YOUR SLAYER BOSS"), s, true, 0).hide());
		// Spielerchat mit dem Text in der Mitte bleibt sichtbar
		assertFalse(f.decide(ChatParser.parse("[MVP+] Steve: Autopet equipped your pet lol"), s, true, 0).hide());
	}

	@Test
	void customRules() {
		ChatFilter f = new ChatFilter();
		ChatFilterSettings s = ChatFilterSettings.defaults();
		s.customHide.add("^\\[Bazaar\\] ");
		s.customHide.add("([unclosed"); // ungültig → ignoriert
		assertTrue(f.decide(ChatParser.parse("[Bazaar] Bought 64x Enchanted Coal!"), s, false, 0).hide());
		assertFalse(f.decide(ChatParser.parse("Steve: [Bazaar] lol"), s, false, 0).hide());
		assertEquals("Custom rule", f.decide(ChatParser.parse("[Bazaar] Sold 1x Archfiend Dice"), s, false, 0).reason());
		s.customHide.clear();
		assertFalse(f.decide(ChatParser.parse("[Bazaar] Bought 64x Enchanted Coal!"), s, false, 0).hide());
		assertNull(ChatFilter.compile("([x"));
		assertNull(ChatFilter.compile("  "));
	}
}
