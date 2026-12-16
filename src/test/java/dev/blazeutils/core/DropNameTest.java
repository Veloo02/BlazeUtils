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
	void blazeAshesHiddenByDefault() {
		var s = new dev.blazeutils.core.chat.ChatFilterSettings();
		assertFalse(dev.blazeutils.core.chat.ChatFilter.visible("Blaze Ashes", s));
	}
}
