package dev.blazeutils.core.attributes;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** U4: ein Klick = ein Befehl. */
class BazaarClickTest {
	private final BazaarClick click = new BazaarClick();

	@Test
	void doubleClickSendsOnlyOnce() {
		assertTrue(click.click(60, 1_000));
		assertFalse(click.click(60, 1_150));
		assertFalse(click.click(24, 1_000 + BazaarClick.WAIT - 1));
		assertEquals(60, click.amount(), "ein ignorierter Klick ändert auch die Anzahl nicht");
		assertTrue(click.click(24, 1_000 + BazaarClick.WAIT));
		assertEquals(24, click.amount());
	}

	@Test
	void ignoredClicksDoNotProlongTheWait() {
		click.click(60, 0);
		for (long now = 100; now < BazaarClick.WAIT; now += 100) assertFalse(click.click(60, now));
		assertTrue(click.click(60, BazaarClick.WAIT));
	}

	@Test
	void waitsFirstThenPointsToTheChat() {
		assertFalse(click.waiting(5));
		assertFalse(click.failed(5), "ohne Klick kein Hinweis");
		click.click(60, 5);
		assertTrue(click.waiting(5));
		assertFalse(click.failed(5));
		long late = 5 + BazaarClick.WAIT;
		assertFalse(click.waiting(late));
		assertTrue(click.failed(late));
		assertFalse(click.failed(late + BazaarClick.NOTE));
	}

	/** {@link System#nanoTime} darf irgendwo anfangen, auch unter 0. */
	@Test
	void clockMayStartAnywhere() {
		assertTrue(click.click(60, -9_000_000));
		assertFalse(click.click(60, -8_999_900));
		assertTrue(click.failed(-9_000_000 + BazaarClick.WAIT));
	}
}
