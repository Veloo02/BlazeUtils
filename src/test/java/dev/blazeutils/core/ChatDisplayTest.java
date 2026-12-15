package dev.blazeutils.core;

import dev.blazeutils.core.chat.ChatStacker;
import dev.blazeutils.core.chat.DropLine;
import dev.blazeutils.core.chat.Highlight;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChatDisplayTest {
	@Test
	void stacksConsecutiveLines() {
		var s = new ChatStacker();
		assertEquals(1, s.observe("+5 Kill Combo +3% ✯ Magic Find", 0));
		assertEquals(2, s.observe("+5 Kill Combo +3% ✯ Magic Find", 1_000));
		assertEquals(0, s.observe("", 1_100)); // Leerzeile unterbricht nicht
		assertEquals(3, s.observe("+5 Kill Combo +3% ✯ Magic Find", 2_000));
		assertEquals(1, s.observe("andere Zeile", 3_000));
		assertEquals(1, s.observe("+5 Kill Combo +3% ✯ Magic Find", 4_000));
		assertEquals(1, s.observe("x", 0));
		assertEquals(1, s.observe("x", 0 + ChatStacker.WINDOW_MS + 1)); // zu lange her
		s.interrupt();
		assertEquals(1, s.observe("x", ChatStacker.WINDOW_MS + 2));
		assertEquals(" (×3)", ChatStacker.suffix(3));
	}

	@Test
	void compactDropLine() {
		assertEquals("VERY RARE · 32x Gabagool Distillate · 32 · +140 MF",
				DropLine.compact("VERY RARE", "Gabagool Distillate", 32, 1, 140, false));
		assertEquals("CRAZY RARE · Kelvin Inverter", DropLine.compact("CRAZY RARE", "Kelvin Inverter", 1, Double.NaN, -1, true));
	}

	@Test
	void highlightWholeWords() {
		var words = List.of("Inferno", "Steve");
		assertEquals("Inferno", Highlight.match("SLAYER BOSS! The Inferno Demonlord IV spawned!", words));
		assertNull(Highlight.match("Steve2 joined", words));
		assertEquals("Steve", Highlight.match("[MVP+] Steve: hi", words));
		assertNull(Highlight.match("nothing", words));
	}
}
