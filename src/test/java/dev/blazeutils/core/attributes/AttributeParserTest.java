package dev.blazeutils.core.attributes;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** U2: Attribute Menu lesen. Zeilen aus dem Dump des Nutzers vom 01.01.2027, „level up“ aus SkyHanni. */
class AttributeParserTest {
	private static Attribute read(String name, String... lore) {
		return AttributeParser.parse(MenuItem.of(10, name, 1, List.of(lore)), 7);
	}

	@Test
	void maxed() {
		var a = read("§aNature Elemental X", "§7Grants §a+20❤ Health§7.", "", "§7Source: §fGrove Shard §8(C1)", "§7Rarity: §f§lCOMMON", "",
				"§7Attribute Level: §a10 §a§l(MAX!)", "", "§7Enabled: §aYes");
		assertEquals(new Attribute("C1", "Grove", "Nature Elemental", 10, 0, 7), a);
		assertTrue(a.maxed());
		assertEquals(ShardRarity.COMMON, a.rarity());
	}

	@Test
	void started() {
		var a = read("Fig Collector IV", "Source: Sparrow Shard (U4)", "Rarity: UNCOMMON", "Attribute Level: 4", "Syphon 54 shards to max!");
		assertEquals(new Attribute("U4", "Sparrow", "Fig Collector", 4, 54, 7), a);
		assertFalse(a.maxed() || a.locked());
	}

	@Test
	void lockedCountsTheUnlockOnlyOnce() {
		var a = read("Nature Elemental", "Source: Grove Shard (C1)", "Rarity: COMMON", "Syphon 1 shard to unlock!", "Syphon 96 more to max!");
		assertEquals(96, a.missing());
		assertTrue(a.locked());
		assertEquals("Nature Elemental", a.name());
	}

	/** Fehlt die Zeile „to max“, hilft das Level. */
	@Test
	void withoutTheTotal() {
		assertEquals(3 + 6 + 7 + 8 + 12 + 16, read("Fig Collector IV", "Source: Sparrow Shard (U4)", "Attribute Level: 4", "Syphon 3 shards to level up!").missing());
		assertEquals(96, read("Nature Elemental", "Source: Grove Shard (C1)", "Syphon 1 shard to unlock!").missing());
		assertEquals(54, read("Fig Collector IV", "Source: Sparrow Shard (U4)", "Attribute Level: 4").missing());
		assertEquals(1234, read("Big", "Source: Grove Shard (C1)", "Syphon 1,234 more to max!").missing());
	}

	@Test
	void namesWithRomanNumbersOfTheirOwn() {
		assertEquals("Mark I", read("Mark I", "Source: Grove Shard (C1)", "Attribute Level: 4", "Syphon 81 shards to max!").name());
		assertEquals("Loch Emperor", read("Sea Wisdom", "Source: Loch Emperor Shard (E20)").shard());
	}

	@Test
	void everythingElseIsSkipped() {
		assertNull(read("Chameleon", "Source: Chameleon Shard (L4)", "Rarity: LEGENDARY", "This Shard cannot be Syphoned!"));
		assertNull(read("Advanced Mode", "Shows more details.", "Click to toggle!"));
		assertNull(read("Odd", "Source: Odd Shard (X1)"));
		assertNull(read("Odd", "Source: Odd Shard (C1)", "Attribute Level: 11"));
		assertNull(read("Odd"));
	}

	@Test
	void totals() {
		var head = MenuItem.of(4, "§aAttribute Menu", 1, List.of("§7Attributes Found: §e299§6/§e325", "", "§7Attributes Maxed: §e280§6/§e325"));
		assertEquals(new AttributeParser.Totals(299, 280, 325), AttributeParser.totals(head));
		assertNull(AttributeParser.parse(head, 7));
		assertNull(AttributeParser.totals(MenuItem.of(10, "Nature Elemental", 1, List.of("Attribute Level: 10 (MAX!)"))));
	}

	@Test
	void shardsPerRarity() {
		int[] all = {96, 64, 48, 32, 24};
		for (ShardRarity r : ShardRarity.values()) {
			assertEquals(all[r.ordinal()], r.toMax(0), r.name());
			assertEquals(0, r.toMax(10), r.name());
			assertEquals(r, ShardRarity.ofId(r.name().charAt(0) + "12"));
		}
		assertEquals(54, ShardRarity.UNCOMMON.toMax(4));
		assertEquals(5, ShardRarity.LEGENDARY.toMax(9));
		assertNull(ShardRarity.ofId(""));
	}
}
