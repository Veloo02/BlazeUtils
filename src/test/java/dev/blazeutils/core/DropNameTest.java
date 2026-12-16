package dev.blazeutils.core;

import dev.blazeutils.core.parse.ChatParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Drop-Namen mit Stern-Symbol (Nutzer-Screenshot 0.3.3). */
class DropNameTest {
	@Test
	void dropLineWithStarMagicFind() {
		var e = ChatParser.parse("RARE DROP! (5x Blaze Ashes) (+191★ Magic Find)");
		assertEquals("Blaze Ashes", e.name());
		assertEquals(5, e.number());
		assertEquals(191, e.magicFind(), 0.01);
		var r = ChatParser.parse("RARE DROP! (◆ Lavatears Rune I) (+180✯ Magic Find)");
		assertEquals("◆ Lavatears Rune I", r.name());
	}

	@Test
	void oldStoredNamesAreRepaired() {
		assertEquals("Blaze Ashes", ChatParser.cleanItem("Blaze Ashes (+146★ Magic Find)"));
		assertEquals("◆ Lavatears Rune I", ChatParser.cleanItem("◆ Lavatears Rune I) (+180★ Magic Find"));
		assertEquals("Kelvin Inverter", ChatParser.cleanItem("Kelvin Inverter"));
	}

	@Test
	void infernoFragmentWithChanceSuffix() {
		var e = ChatParser.parse("RARE DROP! Inferno Fragment (3.5% Chance)");
		assertEquals(ChatParser.Type.DROP, e.type());
		assertEquals("Inferno Fragment", e.name());
		assertEquals(1, e.number());
		assertTrue(dev.blazeutils.core.loot.DropTable.find("Inferno Fragment").isPresent());
		var s = new dev.blazeutils.core.chat.ChatFilterSettings();
		assertTrue(dev.blazeutils.core.chat.ChatFilter.visible("Inferno Fragment", s), "Chatzeile standardmäßig sichtbar");
	}

	@Test
	void millenniaOldBlazeAshesAnyMagicFind() {
		var s = new dev.blazeutils.core.chat.ChatFilterSettings();
		for (String mf : new String[]{"+175", "+190", "+1,234.5", "+88★"}) {
			var e = ChatParser.parse("RARE DROP! Millennia-Old Blaze Ashes (" + mf + " Magic Find)");
			assertEquals(ChatParser.Type.DROP, e.type());
			assertEquals("Millennia-Old Blaze Ashes", e.name(), mf);
			assertEquals("Millennia-Old Blaze Ashes", dev.blazeutils.core.loot.DropTable.find(e.name()).orElseThrow().name());
			assertFalse(dev.blazeutils.core.chat.ChatFilter.visible(e.name(), s)); // 0.3.19: ausgeblendet (Nutzerwunsch)
		}
		assertFalse(dev.blazeutils.core.chat.ChatFilter.visible("Blaze Ashes", s), "normale Blaze Ashes bleiben aus");
	}

	@Test
	void blazeAshesHiddenByDefault() {
		var s = new dev.blazeutils.core.chat.ChatFilterSettings();
		assertFalse(dev.blazeutils.core.chat.ChatFilter.visible("Blaze Ashes", s));
	}
}
