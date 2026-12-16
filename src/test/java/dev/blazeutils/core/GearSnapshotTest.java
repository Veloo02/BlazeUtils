package dev.blazeutils.core;

import dev.blazeutils.core.prep.GearSnapshot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GearSnapshotTest {
	@Test
	void signatureAndDescribe() {
		var g = GearSnapshot.of("✦ Heroic Pyrochaos Dagger ✪✪✪✪✪➌", "", "Ancient Crimson Chestplate ✪✪", "", null, "Phoenix");
		assertEquals("Heroic Pyrochaos Dagger", g.get(GearSnapshot.HAND));
		assertEquals("Ancient Crimson Chestplate · Phoenix", GearSnapshot.signature(g));
		assertEquals("Hand: Heroic Pyrochaos Dagger · Chest: Ancient Crimson Chestplate · Pet: Phoenix", GearSnapshot.describe(g));
		assertEquals("", GearSnapshot.signature(GearSnapshot.of("", "", "", "", "", "")));
	}
}
