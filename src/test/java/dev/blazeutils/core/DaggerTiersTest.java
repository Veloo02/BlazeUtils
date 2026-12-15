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
		assertEquals("Twilight-Linie: Mawdredge Dagger (2/3) → nächste: Deathripper Dagger", DaggerTiers.describe(DaggerLine.TWILIGHT, 2));
		assertEquals("Firedust-Linie: Pyrochaos Dagger (3/3) (höchste Stufe)", DaggerTiers.describe(DaggerLine.FIREDUST, 3));
		assertTrue(DaggerTiers.describe(DaggerLine.FIREDUST, 0).endsWith("keiner gesehen"));
	}
}
