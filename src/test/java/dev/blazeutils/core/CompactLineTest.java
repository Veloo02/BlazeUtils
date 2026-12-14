package dev.blazeutils.core;

import dev.blazeutils.core.text.CompactLine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CompactLineTest {
	@Test
	void fullLine() {
		assertEquals("T4 · P2/3 · 61.2M · AURIC 5 · ⌛2:41", CompactLine.boss(4, 2, 3, 61_200_000, false, "AURIC", 5, 161));
	}

	@Test
	void missingValuesDropOut() {
		assertEquals("T3 · Dämonen · ⌛0:09", CompactLine.boss(3, 0, 3, -1, false, null, -1, 9));
		assertEquals("P1/2 · SPIRIT", CompactLine.boss(0, 1, 2, -1, false, "SPIRIT", -1, -1));
	}
}
