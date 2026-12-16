package dev.blazeutils.core;

import dev.blazeutils.core.loot.ProfitTracker;
import dev.blazeutils.core.parse.ChatParser;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.*;

/** K22 Profit-Tracker + Drop-Namen mit Stern-Symbol (Nutzer-Screenshot 0.3.3). */
class ProfitTrackerTest {
	@Test
	void profitIsValueMinusSpawnCost() {
		Map<String, Long> m = new LinkedHashMap<>();
		m.put("Blaze Ashes", 11L);
		m.put("Kelvin Inverter", 1L);
		var v = ProfitTracker.build(m, 3, 300_000, n -> n.equals("Kelvin Inverter") ? OptionalDouble.of(137_000) : OptionalDouble.empty(), 0);
		assertEquals("Kelvin Inverter", v.lines().get(0).item());
		assertEquals(137_000, v.dropValue(), 0.1);
		assertEquals(-163_000, v.profit(), 0.1);
		assertEquals(1, v.unpriced());
		assertEquals(-163_000 * 2, v.perHour(1_800_000), 0.1);
	}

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
