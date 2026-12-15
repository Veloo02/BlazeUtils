package dev.blazeutils.core.stats;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PhaseEtaTest {
	@Test
	void eta() {
		assertEquals(5, PhaseEta.seconds(120_000_000, 100_000_000, 4_000_000));
		assertEquals(6, PhaseEta.seconds(120_000_000, 100_000_000, 3_900_000));
		assertEquals(1, PhaseEta.seconds(100_000_001, 100_000_000, 4_000_000));
		assertEquals(-1, PhaseEta.seconds(120_000_000, 0, 4_000_000));
		assertEquals(-1, PhaseEta.seconds(120_000_000, 100_000_000, 0));
		assertEquals(-1, PhaseEta.seconds(90_000_000, 100_000_000, 4_000_000));
		assertEquals(-1, PhaseEta.seconds(1_000_000_000, 100_000_000, 1_000_000));
	}
}
