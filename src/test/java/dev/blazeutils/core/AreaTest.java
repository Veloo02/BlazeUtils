package dev.blazeutils.core;

import dev.blazeutils.core.parse.SidebarParser;
import dev.blazeutils.core.prep.ParticleRule;
import dev.blazeutils.core.state.Countdown;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Gebiet aus der Sidebar (S30) und was daran hängt: E4, E15, B11. */
class AreaTest {
	private static String area(String... lines) {
		return SidebarParser.parse(List.of(lines)).area().orElse("");
	}

	@Test
	void areaIsTheLineBelowTheClock() {
		// Nutzer-Dumps 16.12.: Das Gebiets-Symbol ist ein eigenes Zeichen aus dem Resource Pack und kommt hier nicht mehr an
		assertEquals("Stronghold", area("§712/16/26 §8m82§z§8CR", "  §y", " Early Summer 23§xrd", " §74:00pm §e§w", " §7 §5Stronghol§v§5d",
				"      §u", "Purse: §653,776,§t§6313"));
		assertEquals("Your Island", area("§712/16/26 §8m90§v§8R", "  §u", " Early Summer 24§tth", " §711:30am§s", " §7 §aYour Isla§q§and",
				"      §p", "Purse: §656,898,§j§6500"));
	}

	@Test
	void oldIconStillWorks() {
		assertEquals("Smoldering Tomb", area("12/14/26 m42AB", "", " §74:00pm", " §7⏣ §cSmoldering Tomb", "", "Purse: 5"));
		assertEquals("Smoldering Tomb", area("⏣ Smoldering Tomb"));
		assertEquals("Wyld Woods", area("7:10am", "ф Wyld Woods"));
	}

	@Test
	void noAreaWithoutClockOrWithBlankLine() {
		assertEquals("", area("Slayer Quest", "Inferno Demonlord IV", "(5/28k) Combat XP"));
		assertEquals("", area("4:00pm", "", "Purse: 5"));
		assertEquals("", area("4:00pm"));
	}

	@Test
	void whereBlazesCount() {
		assertTrue(SidebarParser.isBlazeArea("Smoldering Tomb"));
		assertTrue(SidebarParser.isBlazeArea("Stronghold"));
		assertTrue(SidebarParser.needsSmoldering("The Wasteland"));
		assertFalse(SidebarParser.needsSmoldering("Stronghold"));
		// E4 meldet sich nur auf der Crimson Isle, nicht auf der eigenen Insel
		assertTrue(SidebarParser.isCrimsonWithoutBlazes("Mystic Marsh"));
		assertFalse(SidebarParser.isCrimsonWithoutBlazes("Your Island"));
		assertFalse(SidebarParser.isCrimsonWithoutBlazes("Smoldering Tomb"));
		assertFalse(SidebarParser.isCrimsonWithoutBlazes(""));
	}

	@Test
	void particlesOnlyHiddenInTheTomb() {
		assertTrue(ParticleRule.hide("Smoldering Tomb", false, true));
		assertTrue(ParticleRule.hide("Smoldering Tomb", true, false));
		assertFalse(ParticleRule.hide("Smoldering Tomb", true, true), "im Bosskampf auf Wunsch sichtbar");
		assertFalse(ParticleRule.hide("Stronghold", false, false));
		assertFalse(ParticleRule.hide("", false, false));
	}

	@Test
	void gummyUnknownIsNotExpired() {
		Countdown c = new Countdown();
		assertFalse(c.knownExpired(0), "nie gesehen → keine Warnung");
		assertEquals(-1, c.save(0));
		c.add(0, 1_000);
		assertFalse(c.knownExpired(500));
		assertTrue(c.knownExpired(1_000));
		c.expire();
		assertTrue(c.knownExpired(5_000));
		assertEquals(0, c.save(5_000));
		c.add(6_000, 1_000);
		assertFalse(c.knownExpired(6_500));
		c.clear();
		assertFalse(c.knownExpired(9_000), "von Hand gestoppt → keine Warnung");
	}

	@Test
	void gummySurvivesARestart() {
		Countdown a = new Countdown();
		a.add(100, 60_000);
		long saved = a.save(40_100);
		assertEquals(20_000, saved);
		Countdown b = new Countdown();
		b.restore(7, saved);
		assertEquals(20_000, b.remaining(7));
		b.restore(7, 0);
		assertTrue(b.knownExpired(7));
		b.restore(7, -1);
		assertFalse(b.knownExpired(7));
	}
}
