package dev.blazeutils.core;

import dev.blazeutils.core.chat.ChatFilterSettings;
import dev.blazeutils.core.parse.PatternTester;
import dev.blazeutils.core.parse.SelfTest;
import dev.blazeutils.core.perf.SignalWatch;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** R2 Muster-Tester, P8 Selbsttest und Signal-Wächter. */
class ToolsTest {

	@Test
	void selfTestPassesWithBuiltInPatterns() {
		assertEquals(List.of(), SelfTest.run());
		assertTrue(SelfTest.size() >= 10);
	}

	@Test
	void patternTesterShowsChatTypeAndFilter() {
		var out = PatternTester.test("  §r§6§lNICE! SLAYER BOSS SLAIN!", ChatFilterSettings.defaults());
		assertEquals("Bereinigt: „NICE! SLAYER BOSS SLAIN!“", out.get(0));
		assertTrue(out.get(1).startsWith("Chat: BOSS_SLAIN"), out.toString());
		assertTrue(out.get(2).startsWith("Filter: ausgeblendet"), out.toString());
	}

	@Test
	void patternTesterShowsNameplates() {
		var out = PatternTester.test("☠ Inferno Demonlord 45M❤ ASHEN ♨8", ChatFilterSettings.defaults());
		assertTrue(out.stream().anyMatch(l -> l.startsWith("Namensschild: Boss")), out.toString());
		assertTrue(out.stream().anyMatch(l -> l.contains("Attunement ASHEN") && l.contains("noch 8")), out.toString());
	}

	@Test
	void patternTesterSaysWhenNothingMatches() {
		var out = PatternTester.test("[MVP+] Steve: hallo", ChatFilterSettings.defaults());
		assertEquals("Kein Muster erkannt.", out.get(out.size() - 1));
	}

	@Test
	void signalWatchAlertsOnceAtThreshold() {
		SignalWatch w = new SignalWatch();
		List<String> expected = List.of("Boss-HP", "Attunement");
		for (int i = 1; i < SignalWatch.THRESHOLD; i++) assertTrue(w.afterRun(expected, Set.of("Boss-HP")).isEmpty());
		assertEquals(List.of("Attunement"), w.afterRun(expected, Set.of("Boss-HP")));
		assertTrue(w.afterRun(expected, Set.of("Boss-HP")).isEmpty(), "nur einmal melden");
		assertEquals(0, w.misses("Boss-HP"));
		w.afterRun(expected, Set.of("Boss-HP", "Attunement"));
		assertEquals(0, w.misses("Attunement"), "einmal gesehen → Zähler zurück");
	}
}
