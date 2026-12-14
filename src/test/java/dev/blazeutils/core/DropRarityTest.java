package dev.blazeutils.core;

import dev.blazeutils.core.loot.DropRarity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DropRarityTest {
	@Test
	void chanceBands() {
		assertEquals(DropRarity.COMMON, DropRarity.forChance(0));
		assertEquals(DropRarity.COMMON, DropRarity.forChance(5));
		assertEquals(DropRarity.UNCOMMON, DropRarity.forChance(2.5));
		assertEquals(DropRarity.RARE, DropRarity.forChance(1));
		assertEquals(DropRarity.EPIC, DropRarity.forChance(0.25));
		assertEquals(DropRarity.LEGENDARY, DropRarity.forChance(0.1));
		assertEquals(DropRarity.MYTHIC, DropRarity.forChance(0.05));
	}

	@Test
	void items() {
		assertEquals(DropRarity.LEGENDARY, DropRarity.forItem("Subzero Inverter"));
		assertEquals(DropRarity.EPIC, DropRarity.forItem("High Class Archfiend Dice"));
		assertEquals(DropRarity.COMMON, DropRarity.forItem("Dirt"));
	}
}
