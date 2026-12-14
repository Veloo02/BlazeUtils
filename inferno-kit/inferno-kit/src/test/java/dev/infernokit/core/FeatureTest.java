package dev.infernokit.core;

import dev.infernokit.core.loot.DropStats;
import dev.infernokit.core.model.Attunement;
import dev.infernokit.core.model.DaggerLine;
import dev.infernokit.core.model.DaggerLine.Check;
import dev.infernokit.core.state.Countdown;
import dev.infernokit.core.state.SpawnEta;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FeatureTest {

	@Test
	void spawnEta() {
		SpawnEta eta = new SpawnEta();
		assertEquals(-1, eta.etaMs());
		eta.add(0, 0, 28_000);
		eta.add(10_000, 7_000, 28_000);           // 700 XP/s
		assertEquals(700.0, eta.xpPerSecond(), 1e-9);
		assertEquals(30_000, eta.etaMs());           // (28000-7000)/700 = 30 s
		assertEquals(0.25, eta.progress(), 1e-9);
		eta.add(11_000, 100, 28_000);             // neue Quest → zurückgesetzt
		assertEquals(-1, eta.etaMs());
	}

	@Test
	void daggerCheck() {
		List<String> auric = List.of("Some text", "Attuned: Auric", "LEGENDARY DAGGER");
		assertEquals(Check.CORRECT, DaggerLine.check("Firedust Dagger", auric, Attunement.AURIC));
		assertEquals(Check.SWITCH_ATTUNEMENT, DaggerLine.check("Firedust Dagger", auric, Attunement.ASHEN));
		assertEquals(Check.OTHER_DAGGER, DaggerLine.check("Twilight Dagger", auric, Attunement.AURIC));
		assertEquals(Check.NO_DAGGER, DaggerLine.check("Aspect of the Dragons", auric, Attunement.AURIC));
		assertEquals(Check.BOSS_IMMUNE, DaggerLine.check("Pyrochaos Dagger", auric, Attunement.IMMUNE));
		assertEquals(Check.UNKNOWN, DaggerLine.check("Pyrochaos Dagger", List.of(), Attunement.AURIC));
		assertEquals(Attunement.SPIRIT, DaggerLine.attunedFromLore(List.of("Attuned: Spirit")).orElseThrow());
	}

	@Test
	void countdown() {
		Countdown c = new Countdown();
		assertEquals(-1, c.remaining(0));
		c.add(0, 3_600_000);
		c.add(1_000, 3_600_000);                   // zweiter Gummy verlängert
		assertEquals(7_199_000, c.remaining(1_000));
		assertFalse(c.active(7_200_001));
	}

	@Test
	void dropStats() {
		var stats = DropStats.compute(List.of(
				List.of("Bundle of Magma Arrows"),
				List.of(),
				List.of("◆ Lavatears Rune I", "Bundle of Magma Arrows"),
				List.of()));
		assertEquals(2, stats.get("Bundle of Magma Arrows").count());
		assertEquals(1, stats.get("Bundle of Magma Arrows").bossesSinceLast());
		assertEquals(1, stats.get("Lavatears Rune").count());
		assertEquals(0, stats.get("High Class Archfiend Dice").count());
		assertEquals(4, stats.get("High Class Archfiend Dice").bossesSinceLast());
		assertEquals(4 / 400.0, stats.get("High Class Archfiend Dice").dryRatio(), 1e-9);
	}
}
