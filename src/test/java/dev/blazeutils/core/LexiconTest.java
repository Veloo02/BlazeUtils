package dev.blazeutils.core;

import dev.blazeutils.core.coach.Lexicon;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LexiconTest {
	@Test
	void tiersFilter() {
		assertEquals(Lexicon.ALL.size(), Lexicon.forTier(4).size());
		assertTrue(Lexicon.forTier(1).stream().noneMatch(e -> e.name().equals("Hellion Shield")));
		assertTrue(Lexicon.forTier(2).stream().anyMatch(e -> e.name().equals("Hellion Shield")));
		for (var e : Lexicon.ALL) {
			assertFalse(e.text().isBlank());
			assertFalse(e.tip().isBlank());
			assertTrue(e.minTier() >= 1 && e.minTier() <= 4);
		}
	}

	@Test
	void wrapsAtWords() {
		assertEquals(java.util.List.of("eins zwei", "drei"), Lexicon.wrap("eins zwei drei", 9));
		assertEquals(java.util.List.of("Superlangeswort", "x"), Lexicon.wrap("Superlangeswort x", 5));
		for (var e : Lexicon.ALL) for (String l : Lexicon.wrap(e.text(), 80)) assertTrue(l.length() <= 80);
	}
}
