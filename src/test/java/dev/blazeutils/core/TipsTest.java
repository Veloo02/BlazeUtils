package dev.blazeutils.core;

import dev.blazeutils.core.coach.Lexicon;
import dev.blazeutils.core.coach.Tips;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TipsTest {
	@Test
	void firstContactOnce() {
		Set<String> seen = new HashSet<>();
		assertNotNull(Tips.firstContact("pillar", seen));
		assertNull(Tips.firstContact("pillar", seen));
		assertNull(Tips.firstContact("gibtsnicht", seen));
	}

	@Test
	void phaseTips() {
		assertNotNull(Tips.phaseTip(4, 3));
		assertNull(Tips.phaseTip(1, 1));
		assertNotNull(Tips.phaseTip(1, 0));
		for (String[] g : Lexicon.GLOSSARY) assertEquals(2, g.length);
	}
}
