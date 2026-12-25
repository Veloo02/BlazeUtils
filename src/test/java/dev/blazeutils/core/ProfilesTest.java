package dev.blazeutils.core;

import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.Profiles;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** A16 Einstellungs-Profile. */
class ProfilesTest {

	@Test
	void minimalKeepsOnlyCoreDisplays() {
		BlazeConfig c = BlazeConfig.defaults();
		assertTrue(Profiles.apply(c, "Minimal"));
		assertTrue(c.feature("B1"));
		assertTrue(c.feature("B3"));
		assertFalse(c.feature("C1"), "Splits aus");
		assertFalse(c.feature("C3"), "Session aus");
		assertEquals("Minimal", c.profile);
	}

	@Test
	void crosshairStaysAsTheUserSetIt() {
		BlazeConfig c = BlazeConfig.defaults();
		assertTrue(Profiles.apply(c, "Everything"));
		assertFalse(c.feature("B17"));
		assertTrue(c.feature("C1"));
		assertFalse(c.feature("B13"), "Kompaktzeile doppelt zum Boss-Panel");
		assertFalse(c.feature("Q6"), "Discord nie per Profil");
		c.features.put("B17", true);
		Profiles.apply(c, "Minimal");
		assertTrue(c.feature("B17"), "selbst eingeschaltet bleibt eingeschaltet");
	}

	@Test
	void ownChatChoicesStay() {
		BlazeConfig c = BlazeConfig.defaults();
		Profiles.apply(c, "Everything");
		assertFalse(c.feature("G14"), "ruhiger Chat nur, wenn man ihn selbst einschaltet");
		Profiles.apply(c, "Minimal");
		assertTrue(c.feature("G16"), "ausgeblendete Zeilen kommen nicht von selbst zurück");
	}

	@Test
	void streamerScalesAndResetsAfterwards() {
		BlazeConfig c = BlazeConfig.defaults();
		Profiles.apply(c, "Streamer");
		assertEquals(1.5f, c.pos("splits").scale);
		Profiles.apply(c, "Standard");
		assertEquals(1.0f, c.pos("splits").scale);
		c.pos("splits").scale = 1.3f;
		Profiles.apply(c, "Minimal");
		assertEquals(1.3f, c.pos("splits").scale, "eigene Größe bleibt, wenn man nicht von Streamer kommt");
	}

	@Test
	void customProfileSaveAndLoad() {
		BlazeConfig c = BlazeConfig.defaults();
		assertFalse(Profiles.apply(c, Profiles.CUSTOM), "noch nichts gespeichert");
		c.features.put("C1", false);
		c.features.put("D2", false);
		Profiles.saveCustom(c);
		Profiles.apply(c, "Everything");
		assertTrue(c.feature("C1"));
		assertTrue(Profiles.apply(c, Profiles.CUSTOM));
		assertFalse(c.feature("C1"));
		assertFalse(c.feature("D2"));
	}

	@Test
	void unknownProfileChangesNothing() {
		BlazeConfig c = BlazeConfig.defaults();
		var before = new java.util.HashMap<>(c.features);
		assertFalse(Profiles.apply(c, "Quatsch"));
		assertEquals(before, c.features);
	}

	@Test
	void allPanelsOffByDefault() {
		BlazeConfig c = BlazeConfig.defaults();
		for (String[] e : BlazeConfig.HUD_ELEMENTS.values()) {
			assertEquals(BlazeConfig.ALWAYS_ON.contains(e[0]), c.feature(e[0]), e[1]);
		}
	}

	@Test
	void standardTurnsOnRecommendedPanels() {
		BlazeConfig c = BlazeConfig.defaults();
		Profiles.apply(c, "Standard");
		for (String id : Profiles.RECOMMENDED) assertTrue(c.feature(id), id);
		assertFalse(c.feature("F12"));
	}
}
