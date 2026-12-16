package dev.blazeutils.core;

import dev.blazeutils.core.model.DaggerLine;
import dev.blazeutils.core.prep.DaggerTiers;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DaggerTiersTest {
	@Test
	void highestTierPerLine() {
		var m = DaggerTiers.owned(List.of("Twilight Dagger", "✦ Heroic Mawdredge Dagger ✪✪", "", "Firedust Dagger"));
		assertEquals(2, m.get(DaggerLine.TWILIGHT));
		assertEquals(1, m.get(DaggerLine.FIREDUST));
		assertEquals("Twilight line: Mawdredge Dagger (2/3) → next: Deathripper Dagger", DaggerTiers.describe(DaggerLine.TWILIGHT, 2));
		assertEquals("Firedust line: Pyrochaos Dagger (3/3) (highest tier)", DaggerTiers.describe(DaggerLine.FIREDUST, 3));
		assertTrue(DaggerTiers.describe(DaggerLine.FIREDUST, 0).endsWith("none seen"));
	}

	@Test
	void hotbarSlot() {
		var bar = List.of("Aspect of the Dragons", "", "✦ Pyrochaos Dagger", "Deathripper Dagger ✪✪");
		assertEquals(2, DaggerLine.slotFor(bar, dev.blazeutils.core.model.Attunement.AURIC));
		assertEquals(3, DaggerLine.slotFor(bar, dev.blazeutils.core.model.Attunement.CRYSTAL));
		assertEquals(-1, DaggerLine.slotFor(bar, dev.blazeutils.core.model.Attunement.IMMUNE));
		assertEquals(-1, DaggerLine.slotFor(List.of("Stick"), dev.blazeutils.core.model.Attunement.ASHEN));
	}
}
