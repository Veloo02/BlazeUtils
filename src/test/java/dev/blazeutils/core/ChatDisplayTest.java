package dev.blazeutils.core;

import dev.blazeutils.core.chat.ChatStacker;
import dev.blazeutils.core.chat.DropLine;
import dev.blazeutils.core.chat.Highlight;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChatDisplayTest {
	@Test
	void stacksForeverEvenWithOtherLinesBetween() {
		var s = new ChatStacker();
		String hallo = ChatStacker.key("§b[MVP§c+§b] Steve§f: hallo");
		for (int i = 1; i <= 300; i++) {
			assertEquals(i, s.count(hallo));
			assertEquals(1, s.count(ChatStacker.key("andere Zeile " + i)));
		}
		assertEquals(301, s.count(hallo));
		assertEquals(1, s.count(ChatStacker.key("[MVP+] Alex: hallo")), "anderer Spieler, eigener Stapel");
		assertEquals(" (×300)", ChatStacker.suffix(300));
	}

	@Test
	void separatorsAreNeverStacked() {
		var s = new ChatStacker();
		assertEquals("", ChatStacker.key("§9§m--------------------"));
		assertEquals("", ChatStacker.key("§r"));
		assertEquals(0, s.count(ChatStacker.key("▬▬▬▬▬▬▬▬")));
	}

	@Test
	void timestampOfOtherModsDoesNotSplitTheStack() {
		assertEquals("Steve: hallo", ChatStacker.key("[12:34] Steve: hallo"));
		assertEquals("Steve: hallo", ChatStacker.key("§8[01:02:03 PM] §7Steve: hallo"));
		assertEquals("[312] Steve: hallo", ChatStacker.key("[312] Steve: hallo"));
	}

	@Test
	void forgetsOnlyTheLongestUnseenLine() {
		var s = new ChatStacker();
		s.count("alt");
		s.count("oft");
		for (int i = 0; i < ChatStacker.MAX_LINES - 1; i++) {
			s.count("x" + i);
			if (i % 1_000 == 0) s.count("oft");
		}
		assertTrue(s.count("oft") > 20);
		assertEquals(1, s.count("alt"));
	}

	/** Chat von neu nach alt; Index = Stelle der entfernten Zeile. */
	private static String frame(int at, String... newestFirst) {
		int[] r = ChatStacker.emptyFrame(i -> newestFirst[i], newestFirst.length, at);
		return r == null ? "-" : r[0] + ".." + r[1];
	}

	@Test
	void emptyFramesDisappear() {
		String sep = "§9§m-----------";
		assertEquals("1..2", frame(2, "neu", sep, sep, "alt"));
		assertEquals("0..3", frame(2, sep, "", "§r", sep, "alt"), "Leerzeilen im Rahmen gehen mit");
		assertEquals("-", frame(1, sep, "noch Text", sep), "Rahmen hat noch Inhalt");
		assertEquals("-", frame(1, sep, "▬▬▬▬▬▬", "alt"), "zwei verschiedene Linien gehören nicht zusammen");
		assertEquals("2..2", frame(2, "neu", "", "", "alt"), "zwei Leerzeilen werden eine");
		assertEquals("-", frame(1, "neu", "alt"));
		assertEquals("-", frame(0, sep, "alt"));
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
