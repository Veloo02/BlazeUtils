package dev.blazeutils.core;

import dev.blazeutils.core.loot.DropTable;
import dev.blazeutils.core.loot.ItemIds;
import dev.blazeutils.core.parse.ChatParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Bücher mit arabischer Stufe (Nutzer 16.12.: Fire Aspect 3, Duplex nicht im Profit). */
class ItemIdsTest {
	@Test
	void bookLineWithArabicLevel() {
		var e = ChatParser.parse("RARE DROP! Enchanted Book (Fire Aspect 3) (+175 Magic Find)");
		assertEquals(ChatParser.Type.DROP, e.type());
		assertEquals("Enchanted Book (Fire Aspect III)", e.name());
		assertTrue(DropTable.find(e.name()).isPresent());
		assertFalse(dev.blazeutils.core.chat.ChatFilter.visible(e.name(), new dev.blazeutils.core.chat.ChatFilterSettings())); // 0.3.22: ausgeblendet
		var d = ChatParser.parse("VERY RARE DROP! (Enchanted Book (Duplex 1)) (+179 Magic Find)");
		assertEquals("Enchanted Book (Duplex I)", d.name());
		assertEquals("Enchanted Book (Duplex I)", DropTable.find(d.name()).orElseThrow().name());
		// Dump 16.12.: Duplex kommt ohne „Enchanted Book“
		var bare = ChatParser.parse("VERY RARE DROP! (Duplex I) (+179 Magic Find)");
		assertEquals("Enchanted Book (Duplex I)", bare.name());
		assertEquals("ENCHANTMENT_ULTIMATE_REITERATE_1", ItemIds.guessId("Duplex I").orElseThrow());
		assertEquals("Wisp's Ice-Flavored Water I Splash Potion",
				ChatParser.parse("VERY RARE DROP! (Wisp's Ice-Flavored Water I Splash Potion) (+179 Magic Find)").name());
	}

	@Test
	void ids() {
		assertEquals("ENCHANTMENT_FIRE_ASPECT_3", ItemIds.guessId("Enchanted Book (Fire Aspect III)").orElseThrow());
		assertEquals("ENCHANTMENT_FIRE_ASPECT_3", ItemIds.guessId("Enchanted Book (Fire Aspect 3)").orElseThrow());
		assertEquals("ENCHANTMENT_ULTIMATE_REITERATE_1", ItemIds.guessId("Enchanted Book (Duplex 1)").orElseThrow());
		assertEquals("ENCHANTMENT_SMOLDERING_6", ItemIds.guessId("Enchanted Book (Smoldering VI)").orElseThrow());
		assertEquals("LAVATEARS_RUNE;1", ItemIds.guessId("◆ Lavatears Rune I").orElseThrow());
		assertEquals("FIERY_BURST_RUNE;1", ItemIds.guessId("Fiery Burst Rune I").orElseThrow());
		assertTrue(ItemIds.guessId("Kelvin Inverter").isEmpty());
		assertEquals("Kelvin Inverter", ItemIds.canonical("Kelvin Inverter"));
	}
}
