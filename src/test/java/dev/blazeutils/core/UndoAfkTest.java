package dev.blazeutils.core;

import dev.blazeutils.core.state.Session;
import dev.blazeutils.core.state.Undo;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class UndoAfkTest {
	@Test
	void undoWithinWindow() {
		Undo u = new Undo();
		AtomicInteger restored = new AtomicInteger();
		u.offer("Session", restored::incrementAndGet, 1_000);
		assertEquals("Session", u.pending(10_000));
		assertEquals(21, u.secondsLeft(10_000));
		assertEquals("Session", u.undo(10_000));
		assertEquals(1, restored.get());
		assertNull(u.undo(10_001)); // nur einmal
	}

	@Test
	void undoExpires() {
		Undo u = new Undo();
		AtomicInteger restored = new AtomicInteger();
		u.offer("PB T4", restored::incrementAndGet, 0);
		assertNull(u.pending(Undo.WINDOW_MS + 1));
		assertNull(u.undo(Undo.WINDOW_MS + 1));
		assertEquals(0, restored.get());
	}

	@Test
	void afkPausesClock() {
		Session s = new Session(120_000);
		s.input(0); // ohne laufende Session passiert nichts
		assertFalse(s.paused(500_000));
		s.activity(0);
		s.input(60_000);
		assertEquals(90_000, s.activeMs(90_000));
		assertFalse(s.paused(170_000));
		assertTrue(s.paused(200_000));
		assertEquals(60_000, s.activeMs(200_000)); // Uhr steht während der Pause
		s.input(400_000); // zurück – Lücke zählt nicht
		assertEquals(60_000, s.activeMs());
		assertFalse(s.paused(400_000));
	}

	@Test
	void sessionSnapshotRestores() {
		Session s = new Session(120_000);
		s.activity(0);
		s.activity(50_000);
		Session copy = s.snapshot();
		s.reset();
		assertEquals(0, s.activeMs());
		s.copyFrom(copy);
		assertEquals(50_000, s.activeMs());
	}
}
