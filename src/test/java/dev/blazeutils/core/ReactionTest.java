package dev.blazeutils.core;

import dev.blazeutils.core.goals.TargetTime;
import dev.blazeutils.core.model.Attunement;
import dev.blazeutils.core.prep.CoinsCheck;
import dev.blazeutils.core.state.ComboTracker;
import dev.blazeutils.core.state.Reactions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReactionTest {
	@Test
	void targetTime() {
		assertEquals(13_400, TargetTime.gap(178_400, 165_000));
		assertEquals(Long.MIN_VALUE, TargetTime.gap(-1, 165_000));
		assertTrue(TargetTime.reached(164_000, 165_000));
		assertFalse(TargetTime.reached(-1, 165_000));
		assertEquals(160_000, TargetTime.suggest(165_000)); // 160,05 s → 160 s
	}

	@Test
	void pillarReaction() {
		Reactions r = new Reactions();
		r.observePillar(1_000, 7, 8);
		r.observePillar(1_400, 7, 8);
		r.observePillar(1_800, 6, 7);
		r.observePillar(2_000, 6, 6);
		assertEquals(800, r.pillarMean());
		r.observePillar(3_000, -1, -1);
		r.observePillar(10_000, 7, 8);
		r.observePillar(10_400, 7, 7);
		assertEquals(600, r.pillarMean());
		assertEquals(2, r.pillarCount());
	}

	@Test
	void attunementReactionStartsAtSwitch() {
		Reactions r = new Reactions();
		r.observeAttunement(0, Attunement.ASHEN, 8);   // erster Blick: keine Messung
		r.observeAttunement(100, Attunement.ASHEN, 7);
		assertEquals(-1, r.attunementMean());
		r.observeAttunement(1_000, Attunement.SPIRIT, 8);
		r.observeAttunement(1_300, Attunement.SPIRIT, 8);
		r.observeAttunement(1_700, Attunement.SPIRIT, 7);
		r.observeAttunement(1_900, Attunement.SPIRIT, 6);
		assertEquals(700, r.attunementMean());
		r.observeAttunement(2_000, Attunement.IMMUNE, -1);
		r.observeAttunement(3_000, Attunement.AURIC, 8);   // nach IMMUN: kein Wechsel durch Treffer
		r.observeAttunement(3_100, Attunement.AURIC, 7);
		assertEquals(1, r.attunementCount());
	}

	@Test
	void comboAndCoins() {
		ComboTracker c = new ComboTracker();
		c.onCombo(20, 1_000);
		assertEquals(20, c.current(5_000));
		assertEquals(0, c.current(40_000));
		c.onCombo(25, 41_000);
		c.onExpired(27);
		assertEquals(0, c.current(41_500));
		assertEquals(27, c.best());
		assertEquals(7, CoinsCheck.questsLeft(7_500_000, 1_000_000));
		assertEquals(-1, CoinsCheck.questsLeft(-1, 1_000_000));
	}
}
