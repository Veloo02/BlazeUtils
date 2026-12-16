package dev.blazeutils.core;

import dev.blazeutils.core.state.Session;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Stop/Resume der Session (Knopf im Inventar): angehaltene Zeit zählt nicht. */
class SessionStopTest {
	@Test
	void stoppedTimeDoesNotCount() {
		Session s = new Session(5 * 60_000);
		s.activity(0);
		s.activity(60_000);
		assertEquals(60_000, s.activeMs(60_000));
		s.setStopped(true, 90_000);
		assertTrue(s.stopped());
		s.activity(120_000);                       // Eingaben während Stop zählen nicht
		assertEquals(90_000, s.activeMs(400_000));
		s.setStopped(false, 400_000);
		assertEquals(90_000, s.activeMs(400_000));
		assertEquals(100_000, s.activeMs(410_000)); // läuft ab Resume weiter
		s.reset();
		assertFalse(s.stopped());
	}
}
