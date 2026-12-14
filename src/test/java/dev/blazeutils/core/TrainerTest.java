package dev.blazeutils.core;

import dev.blazeutils.core.coach.AttunementTrainer;
import dev.blazeutils.core.model.Attunement;
import dev.blazeutils.core.model.DaggerLine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrainerTest {
	/** Spielt eine Runde perfekt: passenden Dolch wählen, ggf. umschalten, treffen. */
	private static void solve(AttunementTrainer t, long now) {
		Attunement a = t.target();
		int slot = DaggerLine.TWILIGHT.supports(a) ? 0 : 1;
		t.select(slot);
		if (t.dagger(slot) != a) t.toggle();
		assertEquals(AttunementTrainer.Hit.CORRECT, t.hit(now));
	}

	@Test
	void fullRunMeasuresReaction() {
		AttunementTrainer t = new AttunementTrainer(42, 0);
		assertEquals(AttunementTrainer.Hit.TOO_EARLY, t.hit(10));
		long now = 0;
		Attunement prev = null;
		while (!t.finished()) {
			now += AttunementTrainer.MAX_DELAY_MS;
			t.tick(now);
			assertFalse(t.waiting());
			if (prev != null) assertEquals(prev.next(), t.target(), "echte Reihenfolge");
			prev = t.target();
			solve(t, now + 400);
			now += 400;
		}
		assertEquals(400, t.averageMs());
		assertEquals(0, t.errors());
		assertEquals(AttunementTrainer.Hit.FINISHED, t.hit(now));
	}

	@Test
	void wrongHitCountsError() {
		AttunementTrainer t = new AttunementTrainer(1, 0);
		t.tick(AttunementTrainer.MAX_DELAY_MS);
		Attunement a = t.target();
		int wrongSlot = DaggerLine.TWILIGHT.supports(a) ? 1 : 0;
		t.select(wrongSlot);
		assertEquals(AttunementTrainer.Hit.WRONG, t.hit(AttunementTrainer.MAX_DELAY_MS + 100));
		assertEquals(1, t.errors());
		solve(t, AttunementTrainer.MAX_DELAY_MS + 600);
		assertEquals(600 + 250, t.score());
	}
}
