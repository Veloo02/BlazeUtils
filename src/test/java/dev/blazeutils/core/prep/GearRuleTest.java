package dev.blazeutils.core.prep;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GearRuleTest {
	@Test
	void parse() {
		assertTrue(GearRule.parse("Wither Cloak").isEmpty());
		assertTrue(GearRule.parse(" | x").isEmpty());
		assertEquals(new GearRule("Pyrochaos", "Smoldering V"), GearRule.parse(" Pyrochaos |Smoldering V ").orElseThrow());
	}

	@Test
	void problem() {
		var r = new GearRule("pyrochaos", "smoldering");
		var good = new GearRule.Item("Heroic Pyrochaos Dagger", List.of("Damage: +300", "Smoldering V"));
		var bad = new GearRule.Item("Pyrochaos Dagger", List.of("Damage: +300"));
		var other = new GearRule.Item("Aspect of the Void", List.of("Smoldering V"));
		assertNull(r.problem(List.of(bad, good)));
		assertEquals("pyrochaos without \"smoldering\"", r.problem(List.of(bad, other)));
		assertEquals("pyrochaos missing", r.problem(List.of(other)));
		assertEquals("pyrochaos missing", r.problem(List.of()));
	}
}
