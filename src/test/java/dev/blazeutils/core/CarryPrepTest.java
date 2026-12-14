package dev.blazeutils.core;

import dev.blazeutils.core.carry.CarryBook;
import dev.blazeutils.core.prep.OwnChecklist;
import org.junit.jupiter.api.Test;

import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class CarryPrepTest {
	@Test
	void quoteAppliesDiscountFromThreshold() {
		CarryBook b = new CarryBook();
		b.tierPrices = new long[]{1, 2, 3, 1_000_000};
		b.discountFrom = 10;
		b.discountPercent = 10;
		assertEquals(9_000_000, b.quote(4, 9));
		assertEquals(9_000_000, b.quote(4, 10));
		assertEquals(0, b.quote(5, 3));
		assertEquals(0, b.quote(4, 0));
	}

	@Test
	void earningsAndKillsTracked() {
		CarryBook b = new CarryBook();
		b.add("Steve", 4, 5, 1_000_000);
		b.markKill("steve", 1_000);
		b.markKill("Steve", 5_000);
		b.pay("Steve", 2_000_000, 6_000);
		b.pay("Steve", 500_000, 100);
		assertEquals(2_000_000, b.earnedSince(1_000));
		assertEquals(1, b.killsSince(2_000));
		assertEquals(1_250_000, b.averagePerBoss());
		b.undoKill("Steve");
		assertEquals(1, b.totalKills);
		assertTrue(CarryBook.killLog(b.find("Steve").orElseThrow(), ZoneOffset.UTC).contains("1. 01.01.1970 00:00:01"));
	}

	@Test
	void ownChecklistResetsDaily() {
		OwnChecklist c = new OwnChecklist();
		assertTrue(c.add("Gummys"));
		assertFalse(c.add("Gummys"));
		assertTrue(c.add("Cookie"));
		c.ensureDay("2026-12-14");
		c.toggle("Gummys");
		assertEquals(1, c.open());
		assertFalse(c.ensureDay("2026-12-14"));
		assertTrue(c.isChecked("Gummys"));
		assertTrue(c.ensureDay("2026-12-15"));
		assertEquals(2, c.open());
		c.daily = false;
		c.toggle("Cookie");
		c.onSessionStart();
		assertEquals(2, c.open());
		c.remove("Cookie");
		assertEquals(1, c.items.size());
	}
}
