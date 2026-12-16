package dev.blazeutils.core;

import dev.blazeutils.core.loot.SessionLoot;
import dev.blazeutils.core.stats.AllTime;
import org.junit.jupiter.api.Test;

import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.*;

/** K22: Loot-Tracker (Session + gesamt). */
class LootTrackerTest {
	@Test
	void totalLootSumsAmountsAndSortsByValue() {
		AllTime a = new AllTime();
		a.recordDrop("Bundle of Magma Arrows", 2);
		a.recordDrop("Bundle of Magma Arrows", 1);
		a.recordDrop("Kelvin Inverter", 1);
		var rows = SessionLoot.fromAmounts(a.dropAmounts, n -> n.startsWith("Kelvin") ? OptionalDouble.of(137_000) : OptionalDouble.of(100_000));
		assertEquals("Bundle of Magma Arrows", rows.get(0).item());
		assertEquals(3, rows.get(0).amount());
		assertEquals(437_000, SessionLoot.total(rows), 0.1);
		assertEquals(2, a.dropItems.get("Bundle of Magma Arrows"));
	}
}
