package dev.blazeutils.core;

import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.core.rules.FeatureRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** N15: Jeder Schalter hat eine Begründung; 🟡-Features sind standardmäßig aus. */
class RulesTest {

	@Test
	void everyDefaultFeatureHasARule() {
		for (String id : BlazeConfig.defaults().features.keySet()) {
			assertTrue(FeatureRules.of(id).isPresent(), "Begründung fehlt für " + id);
			assertFalse(FeatureRules.tooltip(id).isBlank());
		}
	}

	@Test
	void everyHudElementHasARule() {
		for (String[] e : BlazeConfig.HUD_ELEMENTS.values()) {
			assertTrue(FeatureRules.of(e[0]).isPresent(), "Begründung fehlt für HUD-Element " + e[0]);
		}
	}

	@Test
	void yellowFeaturesAreOffByDefault() {
		BlazeConfig d = BlazeConfig.defaults();
		for (var r : FeatureRules.all().values()) {
			if (r.light() == FeatureRules.Light.YELLOW) assertFalse(d.feature(r.id()), r.id() + " muss standardmäßig aus sein");
		}
		assertTrue(FeatureRules.tooltip("B11").startsWith("Auf eigenes Risiko"));
	}

	@Test
	void unknownFeatureHasNoTooltip() {
		assertEquals("", FeatureRules.tooltip("ZZ9"));
	}
}
