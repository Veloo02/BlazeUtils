package dev.blazeutils.core;

import dev.blazeutils.core.perf.SignalLog;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** R1 Signal-Monitor. */
class SignalLogTest {

	@Test
	void newestFirstAndCapped() {
		SignalLog log = new SignalLog();
		for (int i = 0; i < 20; i++) log.add(i, "Chat", "Zeile " + i);
		var e = log.entries();
		assertEquals(SignalLog.SIZE, e.size());
		assertEquals("Zeile 19", e.get(0).text());
		assertEquals("Zeile 5", e.get(e.size() - 1).text());
	}

	@Test
	void repeatsAreFolded() {
		SignalLog log = new SignalLog();
		log.add(1, "Sidebar", "SPAWNING T4");
		log.add(2, "Sidebar", "SPAWNING T4");
		log.add(3, "Sidebar", "SPAWNING T4");
		log.add(4, "Tag", "Dämonen sichtbar");
		var e = log.entries();
		assertEquals(2, e.size());
		assertEquals(3, e.get(1).repeats());
		assertEquals(3, e.get(1).at(), "Zeit der letzten Wiederholung");
	}

	@Test
	void changeDetector() {
		var c = new SignalLog.Change();
		assertTrue(c.changed("ASHEN"));
		assertFalse(c.changed("ASHEN"));
		assertTrue(c.changed("AURIC"));
		assertTrue(c.changed(null));
		assertFalse(c.changed(null));
	}
}
