package dev.blazeutils.core;

import dev.blazeutils.core.goals.Milestones;
import dev.blazeutils.core.perf.SignalLog;
import dev.blazeutils.core.state.Reminders;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReminderTest {
	@Test
	void questReminderOnce() {
		Reminders r = new Reminders();
		r.onKill(0);
		assertNull(r.check(10_000, true, true));
		assertEquals("Neue Quest?", r.check(20_000, true, true));
		assertNull(r.check(40_000, true, true));
	}

	@Test
	void newQuestCancels() {
		Reminders r = new Reminders();
		r.onKill(0);
		r.onMaddox(1_000);
		r.onQuestStarted();
		assertNull(r.check(999_999, true, true));
	}

	@Test
	void maddoxAfterFiveMinutes() {
		Reminders r = new Reminders();
		r.onKill(0);
		r.onMaddox(0);
		assertEquals("Neue Quest?", r.check(20_000, true, true));
		assertNull(r.check(60_000, true, true));
		assertEquals("Slayer-XP noch nicht bei Maddox abgeholt?", r.check(Reminders.MADDOX_AFTER_MS, true, true));
		r.onMaddox(0);
		assertNull(r.check(Reminders.MADDOX_AFTER_MS, true, false)); // abgeschaltet
	}

	@Test
	void milestones() {
		assertEquals(100, Milestones.crossed(99, 100));
		assertEquals(-1, Milestones.crossed(100, 101));
		assertEquals(1_000, Milestones.crossed(999, 1_000));
	}

	@Test
	void logSize() {
		SignalLog l = new SignalLog(3);
		for (int i = 0; i < 5; i++) l.add(i, "A", "x" + i);
		assertEquals(3, l.entries().size());
		assertEquals("x4", l.entries().get(0).text());
	}
}
