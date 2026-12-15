package dev.blazeutils.core;

import dev.blazeutils.core.goals.Milestones;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProfitMilestoneTest {
	@Test
	void crossesSteps() {
		assertEquals(10_000_000, Milestones.profitCrossed(9_500_000, 10_200_000, 10_000_000));
		assertEquals(-1, Milestones.profitCrossed(10_200_000, 12_000_000, 10_000_000));
		assertEquals(30_000_000, Milestones.profitCrossed(19_000_000, 31_000_000, 10_000_000));
		assertEquals(-1, Milestones.profitCrossed(-5_000_000, 5_000_000, 10_000_000));
		assertEquals(-1, Milestones.profitCrossed(0, 50_000_000, 0));
		assertEquals(-1, Milestones.profitCrossed(12_000_000, 9_000_000, 10_000_000));
	}
}
