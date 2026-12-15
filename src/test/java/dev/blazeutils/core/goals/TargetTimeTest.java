package dev.blazeutils.core.goals;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TargetTimeTest {
	@Test
	void hitRateUsesOnlyRecentKills() {
		assertEquals(-1, TargetTime.hitRate(List.of(50_000L, 51_000L), 52_000), "zu wenig Kills");
		assertEquals(-1, TargetTime.hitRate(List.of(1L, 2L, 3L, 4L, 5L), 0), "kein Ziel");
		assertEquals(40, TargetTime.hitRate(List.of(49_000L, 50_000L, 51_000L, 52_000L, 53_000L), 50_000));
		List<Long> many = new ArrayList<>();
		for (int i = 0; i < 30; i++) many.add(60_000L); // alte, langsame Kills
		for (int i = 0; i < 20; i++) many.add(45_000L);
		assertEquals(100, TargetTime.hitRate(many, 50_000), "nur die letzten 20 zählen");
	}
}
