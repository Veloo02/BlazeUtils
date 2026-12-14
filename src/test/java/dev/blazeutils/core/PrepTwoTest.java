package dev.blazeutils.core;

import dev.blazeutils.core.coach.Wiki;
import dev.blazeutils.core.model.Attunement;
import dev.blazeutils.core.model.Aura;
import dev.blazeutils.core.prep.InventoryCheck;
import dev.blazeutils.core.state.Debounce;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PrepTwoTest {
	@Test
	void auraByTierAndHp() {
		assertEquals(385, Aura.dps(4, 1.0));
		assertEquals(575, Aura.dps(4, 0.5));
		assertEquals(955, Aura.dps(4, 0.2));
		assertEquals(45, Aura.dps(1, 0.9));
		assertEquals(-1, Aura.dps(5, 0.5));
	}

	@Test
	void debounceFiresOnce() {
		Debounce d = new Debounce(1_000);
		assertFalse(d.observe(0, true));
		assertTrue(d.observe(1_000, true));
		assertFalse(d.observe(2_000, true));
		assertFalse(d.observe(2_100, false));
		assertFalse(d.observe(2_200, true));
		assertTrue(d.observe(3_200, true));
	}

	@Test
	void inventoryCheck() {
		List<String> names = Arrays.asList("Twilight Arrow Poison", "", null, "Dirt", "Twilight Arrow Poison");
		List<Integer> counts = List.of(64, 0, 0, 1, 10);
		assertEquals(2, InventoryCheck.freeSlots(names));
		assertEquals(74, InventoryCheck.poison(names, counts));
		assertEquals(List.of("Platz: 2/3 frei"), InventoryCheck.missing(names, counts, 3, 32));
		assertEquals(List.of("Platz: 2/3 frei", "Poison: 74/128"), InventoryCheck.missing(names, counts, 3, 128));
		assertTrue(InventoryCheck.missing(names, counts, 0, 0).isEmpty());
	}

	@Test
	void wikiLinksAndHints() {
		assertEquals("https://wiki.hypixel.net/Inferno_Demonlord", Wiki.url("inferno demonlord"));
		assertEquals("https://wiki.hypixel.net/Inferno_Demonlord", Wiki.url(" "));
		assertEquals("https://wiki.hypixel.net/High_Class_Archfiend_Dice", Wiki.url("High Class  Archfiend Dice"));
		assertEquals("SPIRIT = Twilight-Linie", Wiki.attunementHint(Attunement.SPIRIT));
		assertEquals("AURIC = Firedust-Linie", Wiki.attunementHint(Attunement.AURIC));
	}
}
