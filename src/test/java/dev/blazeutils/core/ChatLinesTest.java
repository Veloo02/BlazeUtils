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
				"Autopet equipped your [Lvl 100] Subzero Wisp! VIEW RULE"}) {
			assertTrue(f.decide(ChatParser.parse(line), s, true, 0).hide(), line);
		}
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
		assertEquals("Eigene Regel", f.decide(ChatParser.parse("[Bazaar] Sold 1x Archfiend Dice"), s, false, 0).reason());
		s.customHide.clear();
		assertFalse(f.decide(ChatParser.parse("[Bazaar] Bought 64x Enchanted Coal!"), s, false, 0).hide());
		assertNull(ChatFilter.compile("([x"));
		assertNull(ChatFilter.compile("  "));
	}
}
