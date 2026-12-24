package dev.blazeutils.core.loot;

import dev.blazeutils.core.model.Tier;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/** K6: Aatrox-Erkennung (Mayor-API) und Questpreis. */
class MayorTest {
	private static String mayor(String name, String perks, String minister) {
		return "{\"success\":true,\"lastUpdated\":1797445907000,\"mayor\":{\"key\":\"x\",\"name\":\"" + name + "\",\"perks\":[" + perks + "]"
				+ minister + ",\"election\":{\"year\":531,\"candidates\":[{\"key\":\"slayer\",\"name\":\"Aatrox\",\"perks\":["
				+ perk("SLASHED Pricing") + "],\"votes\":5}]}},\"current\":{\"year\":532,\"candidates\":[{\"key\":\"slayer\",\"name\":\"Aatrox\",\"perks\":["
				+ perk("SLASHED Pricing") + "],\"votes\":9}]}}";
	}

	private static String perk(String name) {
		return "{\"name\":\"" + name + "\",\"description\":\"…\",\"minister\":false}";
	}

	private static String minister(String name, String perk) {
		return ",\"minister\":{\"key\":\"y\",\"name\":\"" + name + "\",\"perk\":{\"name\":\"" + perk + "\",\"description\":\"…\"}}";
	}

	@Test
	void aatroxWithThePerk() {
		Mayor m = Mayor.parse(mayor("Aatrox", perk("Slayer XP Buff") + "," + perk("SLASHED Pricing"), minister("Cole", "Prospection")));
		assertTrue(m.halfPrice());
		assertEquals("Aatrox", m.name());
		assertEquals("Cole", m.minister());
	}

	@Test
	void aatroxWithoutThePerkIsFullPrice() {
		assertFalse(Mayor.parse(mayor("Aatrox", perk("Slayer XP Buff") + "," + perk("Pathfinder"), "")).halfPrice());
	}

	@Test
	void ministerPerkCountsToo() {
		assertTrue(Mayor.parse(mayor("Cole", perk("Prospection"), minister("Aatrox", "SLASHED Pricing"))).halfPrice());
		assertFalse(Mayor.parse(mayor("Cole", perk("Prospection"), minister("Aatrox", "Pathfinder"))).halfPrice());
	}

	private static String perk(String name, String description) {
		return "{\"name\":\"" + name + "\",\"description\":\"" + description + "\"}";
	}

	@Test
	void slayerXpBonusComesFromTheDescription() {
		assertEquals(1.25, Mayor.parse(mayor("Aatrox", perk("Slayer XP Buff", "Earn §a25% §7more Slayer XP."), "")).slayerXp(), 1e-9);
		assertEquals(1.4, Mayor.parse(mayor("Aatrox", perk("Slayer XP Buff", "Earn 40% more Slayer XP."), "")).slayerXp(), 1e-9);
		assertEquals(1.25, Mayor.parse(mayor("Aatrox", perk("Slayer XP Buff", "…"), "")).slayerXp(), 1e-9, "ohne Zahl der übliche Wert");
		assertEquals(1.25, Mayor.parse(mayor("Cole", perk("Prospection"), minister("Aatrox", "Slayer XP Buff"))).slayerXp(), 1e-9);
		assertEquals(1, Mayor.parse(mayor("Aatrox", perk("SLASHED Pricing", "Slayer quests are 50% cheaper."), "")).slayerXp(), 1e-9);
		assertEquals(1, Mayor.UNKNOWN.slayerXp(), 1e-9);
	}

	@Test
	void runningElectionDoesNotCount() {
		// Aatrox steht mit dem Perk nur zur Wahl (election/current), regiert aber nicht
		assertFalse(Mayor.parse(mayor("Diana", perk("Mythological Ritual"), "")).halfPrice());
	}

	@Test
	void brokenAnswersThrowAndUnknownIsFullPrice() {
		assertThrows(RuntimeException.class, () -> Mayor.parse("{\"success\":false,\"cause\":\"…\"}"));
		assertThrows(RuntimeException.class, () -> Mayor.parse("<html>"));
		assertThrows(RuntimeException.class, () -> Mayor.parse("{\"mayor\":{}}"));
		assertFalse(Mayor.UNKNOWN.halfPrice());
		assertFalse(Mayor.UNKNOWN.known());
	}

	@Test
	void termStartsOnLateSpring27() {
		// Nutzer-Dump 16.12.2026 19:31:47 (MEZ): Sidebar „Early Summer 17th, 8:10pm“ → Wechsel war 21 Tage à 20 min vorher
		long dump = Instant.parse("2026-12-16T18:31:47Z").toEpochMilli();
		long start = Mayor.termStart(dump);
		assertEquals(Instant.parse("2026-12-16T11:15:00Z").toEpochMilli(), start);
		assertEquals(start, Mayor.termStart(start));
		assertEquals(Instant.parse("2026-12-21T15:15:00Z").toEpochMilli(), Mayor.termStart(Instant.parse("2026-12-23T12:00:00Z").toEpochMilli()));
	}

	@Test
	void refreshInterval() {
		Mayor known = new Mayor("Cole", "", java.util.List.of());
		long start = Mayor.termStart(Instant.parse("2026-12-23T12:00:00Z").toEpochMilli());
		long mid = start + 5 * 3_600_000L;
		assertTrue(known.due(mid, -1), "erster Abruf");
		assertFalse(known.due(mid, mid - 599_000));
		assertTrue(known.due(mid, mid - 600_000));
		assertTrue(Mayor.UNKNOWN.due(mid, mid - 60_000), "ohne Daten jede Minute");
		assertTrue(known.due(start + 1_000, start - 1_000), "neue Amtszeit: sofort");
		assertTrue(known.due(start + 5 * 60_000, start + 4 * 60_000), "kurz danach jede Minute");
		assertFalse(known.due(start + 5 * 60_000, start + 4 * 60_000 + 30_000));
	}

	@Test
	void priceFollowsTheMayorWithoutACharge() {
		assertEquals(150_000, QuestPrice.of(Tier.IV, -1, 0, false));
		assertEquals(75_000, QuestPrice.of(Tier.IV, -1, 0, true));
		assertEquals(5_000, QuestPrice.of(Tier.I, -1, 0, true));
	}

	@Test
	void seenChargeBeatsTheMayor() {
		assertEquals(75_000, QuestPrice.of(Tier.IV, -1, 74_880, false), "Jerry: Perk steht nicht in der API");
		assertEquals(150_000, QuestPrice.of(Tier.IV, -1, 149_640, true), "Mayor gerade abgelöst");
		assertEquals(75_000, QuestPrice.of(Tier.IV, -1, 900, true), "kleiner Abzug ist nicht der Questpreis");
		assertEquals(150_000, QuestPrice.of(Tier.IV, -1, 2_000_000, false), "Einkauf ist nicht der Questpreis");
	}

	@Test
	void bankLineMayOnlyBeTheMissingPart() {
		assertEquals(150_000, QuestPrice.of(Tier.IV, 150_000, 0, false));
		assertEquals(75_000, QuestPrice.of(Tier.IV, 75_000, 0, false));
		assertEquals(150_000, QuestPrice.of(Tier.IV, 120_000, 30_000, true), "Rest aus der Purse");
		assertEquals(150_000, QuestPrice.of(Tier.IV, 120_000, 0, true), "mehr als die Hälfte kann nicht der halbe Preis sein");
		assertEquals(150_000, QuestPrice.of(Tier.IV, 1_900, 0, false), "„Took 1.9k coins“ ist nur der fehlende Rest");
		assertEquals(200_000, QuestPrice.of(Tier.IV, 200_000, 0, false), "Hypixel hat den Preis erhöht");
	}
}
