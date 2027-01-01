package dev.blazeutils.core;

import dev.blazeutils.core.chat.ChatFilter;
import dev.blazeutils.core.chat.ChatFilterSettings;
import dev.blazeutils.core.loot.DropTable;
import dev.blazeutils.core.loot.LuckMath;
import dev.blazeutils.core.model.Attunement;
import dev.blazeutils.core.model.DaggerLine;
import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.splits.SplitRecords;
import dev.blazeutils.core.stats.Stats;
import dev.blazeutils.core.text.Fmt;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LogicTest {

	// ---------------------------------------------------------------- Modelle

	@Test
	void attunementCycleAndDaggers() {
		assertEquals(Attunement.SPIRIT, Attunement.ASHEN.next());
		assertEquals(Attunement.AURIC, Attunement.SPIRIT.next());
		assertEquals(Attunement.CRYSTAL, Attunement.AURIC.next());
		assertEquals(Attunement.ASHEN, Attunement.CRYSTAL.next());
		assertEquals(Attunement.CRYSTAL, Attunement.SPIRIT.nextWithin(DaggerLine.TWILIGHT));
		assertEquals(DaggerLine.FIREDUST, DaggerLine.forAttunement(Attunement.AURIC).orElseThrow());
		assertEquals(DaggerLine.TWILIGHT, DaggerLine.forAttunement(Attunement.CRYSTAL).orElseThrow());
		assertTrue(DaggerLine.forAttunement(Attunement.IMMUNE).isEmpty());
		assertEquals(DaggerLine.FIREDUST, DaggerLine.fromItemName("✦ Heroic Pyrochaos Dagger ✪✪").orElseThrow());
		assertEquals(3, DaggerLine.FIREDUST.stage("Heroic Pyrochaos Dagger"));
		assertEquals(DaggerLine.TWILIGHT, DaggerLine.fromItemName("Mawdredge Dagger").orElseThrow());
	}

	@Test
	void tierPhases() {
		assertEquals(2, Tier.II.bossPhases());
		assertEquals(3, Tier.IV.bossPhases());
		assertEquals(1, Tier.IV.phaseFor(0.9));
		assertEquals(2, Tier.IV.phaseFor(0.5));
		assertEquals(3, Tier.IV.phaseFor(0.2));
		assertEquals(100_000_000L, Tier.IV.nextSplitHp(140_000_000L, 150_000_000L));
		assertEquals(50_000_000L, Tier.IV.nextSplitHp(61_200_000L, 150_000_000L));
		assertEquals(-1L, Tier.IV.nextSplitHp(40_000_000L, 150_000_000L));
		assertEquals(4, Tier.I.segmentNames().size());
		assertEquals(6, Tier.III.segmentNames().size());
		assertTrue(Tier.III.hasFirePits());
		assertFalse(Tier.II.hasFirePits());
	}

	// ---------------------------------------------------------------- Splits

	@Test
	void splitRecords() {
		SplitRecords rec = new SplitRecords(4);
		assertTrue(rec.add(new long[]{40_000, 60_000, 75_000, 100_000}));    // erste Runde = PB
		assertEquals(100_000, rec.pbTotal());
		long[] second = {35_000, 60_000, 80_000, 110_000};                      // langsamer, aber Spawn besser
		assertTrue(rec.isGold(second, 0));
		assertFalse(rec.isGold(second, 2));
		assertEquals(-5_000L, rec.deltaAt(second, 0));
		assertFalse(rec.add(second));
		assertEquals(100_000, rec.pbTotal());
		assertEquals(35_000, rec.bestSegments[0]);
		assertEquals(35_000 + 20_000 + 15_000 + 25_000, rec.sumOfBest());
		assertNull(rec.liveDelta(1, 55_000));                                  // vor PB → nichts zeigen
		assertEquals(2_000L, rec.liveDelta(1, 62_000));
	}

	@Test
	void splitDurationsWithUnknown() {
		assertArrayEquals(new long[]{40, -1, -1, 20}, SplitRecords.durations(new long[]{40, -1, 60, 80}));
	}

	// ---------------------------------------------------------------- Chat-Filter

	@Test
	void chatFilterDefaults() {
		ChatFilter f = new ChatFilter();
		ChatFilterSettings s = ChatFilterSettings.defaults();
		assertTrue(hide(f, s, "  SLAYER QUEST STARTED!", true, 0));
		assertTrue(hide(f, s, "  NICE! SLAYER BOSS SLAIN!", true, 1_000));
		assertTrue(hide(f, s, "Strike using the AURIC attunement on your dagger!", true, 2_000));
		assertTrue(hide(f, s, "   RNG Meter - 1,234 Stored XP", true, 3_000));
		assertFalse(hide(f, s, "SLAYER QUEST FAILED!", true, 4_000));
		assertFalse(hide(f, s, "[MVP+] Steve: hi", true, 5_000));
	}

	@Test
	void chatFilterDrops() {
		ChatFilter f = new ChatFilter();
		ChatFilterSettings s = ChatFilterSettings.defaults();
		assertFalse(hide(f, s, "PRAY TO RNGESUS DROP! (High Class Archfiend Dice) (+250% ✯ Magic Find)", true, 0));
		assertTrue(hide(f, s, "RARE DROP! (Bundle of Magma Arrows) (+80% ✯ Magic Find)", true, 0));
		assertFalse(hide(f, s, "RARE DROP! (Brand New Item) (+80% ✯ Magic Find)", true, 0));      // unbekannt → zeigen
		// bekannte Blaze-Drops auch ohne erkannten Blaze-Kontext filtern, unbekannte dann zeigen
		assertTrue(hide(f, s, "RARE DROP! (Bundle of Magma Arrows) (+80% ✯ Magic Find)", false, 0));
		assertTrue(hide(f, s, "VERY RARE DROP! (Kelvin Inverter) (+180 Magic Find)", false, 0)); // Zeile vom Nutzer
		assertFalse(hide(f, s, "RARE DROP! (Brand New Item) (+80% ✯ Magic Find)", false, 0));
		s.showDrop.put("Bundle of Magma Arrows", true);
		assertFalse(hide(f, s, "RARE DROP! (Bundle of Magma Arrows) (+80% ✯ Magic Find)", true, 0));
		ChatFilter.applyThreshold(s, 1.0);
		assertTrue(ChatFilter.visible("Archfiend Dice", s));
		assertFalse(ChatFilter.visible("Kelvin Inverter", s));
		s.enabled = false;
		assertFalse(hide(f, s, "RARE DROP! (Kelvin Inverter)", true, 0));
	}

	@Test
	void frameAfterASingleHiddenLineStays() {
		ChatFilter f = new ChatFilter();
		ChatFilterSettings s = ChatFilterSettings.defaults();
		var separator = ChatParser.parse("§3§l▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
		// Nutzer-Log: „You equipped Loadout 6!“ kam im selben Moment wie ein Level-up mit Rahmen
		assertTrue(f.decide(ChatParser.parse("You equipped Loadout 6!"), s, true, 1_000).hide());
		assertFalse(f.decide(separator, s, true, 1_000).hide(), "Rahmen der nächsten Meldung");
		assertTrue(f.decide(ChatParser.parse("SLAYER QUEST COMPLETE!"), s, true, 2_000).hide());
		assertTrue(f.decide(separator, s, true, 2_050).hide(), "Rahmen der Slayer-Meldung");
	}

	@Test
	void chatFilterAllToggleSeparatorsAndLog() {
		ChatFilter f = new ChatFilter();
		ChatFilterSettings s = ChatFilterSettings.defaults();
		assertTrue(hide(f, s, "SLAYER QUEST COMPLETE!", true, 10_000));
		assertTrue(hide(f, s, "▬▬▬▬▬▬▬▬", true, 10_050));
		assertFalse(hide(f, s, "▬▬▬▬▬▬▬▬", true, 20_000));
		assertEquals(2, f.hiddenLog().size());
		assertEquals("Separator line", f.hiddenLog().get(0).reason());
		s.setAll(false);
		assertFalse(hide(f, s, "SLAYER QUEST STARTED!", true, 30_000));
	}

	private static boolean hide(ChatFilter f, ChatFilterSettings s, String line, boolean blaze, long now) {
		return f.decide(ChatParser.parse(line), s, blaze, now).hide();
	}

	// ---------------------------------------------------------------- Drops & Glück

	@Test
	void dropTableMatching() {
		assertEquals("High Class Archfiend Dice", DropTable.find("High Class Archfiend Dice").orElseThrow().name());
		assertEquals("Archfiend Dice", DropTable.find("Archfiend Dice").orElseThrow().name());
		assertEquals("Lavatears Rune", DropTable.find("◆ Lavatears Rune I").orElseThrow().name());
		assertEquals("Enchanted Book (Duplex I)", DropTable.find("enchanted book (duplex i)").orElseThrow().name());
		assertTrue(DropTable.find("Dirt").isEmpty());
		assertTrue(DropTable.find("High Class Archfiend Dice").orElseThrow().defaultVisible());
		assertFalse(DropTable.find("Kelvin Inverter").orElseThrow().defaultVisible());
	}

	@Test
	void luckMath() {
		assertEquals(0.2214, LuckMath.atLeastOne(0.0025, 100), 0.001);
		assertEquals(0.25, LuckMath.expected(0.0025, 100), 1e-9);
		assertEquals(2.0, LuckMath.luckIndex(2, 1.0), 1e-9);
		assertTrue(Double.isNaN(LuckMath.luckIndex(1, 0)));
	}

	// ---------------------------------------------------------------- Statistik & Format

	@Test
	void stats() {
		long[] v = {100, 110, 90, -1, 100};
		assertEquals(100.0, Stats.mean(v), 1e-9);
		assertEquals(100.0, Stats.median(v), 1e-9);
		assertEquals(90, Stats.min(v));
		assertTrue(Stats.consistency(v) > 50);
		assertEquals(18.0, Stats.perHour(9, 30 * 60_000), 1e-9);
		assertEquals(163, Stats.bossesUntil(81_500, 500, 1.0));
		assertEquals(131, Stats.bossesUntil(81_500, 500, 1.25));
		int lever = Stats.biggestLever(List.of(new long[]{50, 30, 40}, new long[]{52, 50, 41}, new long[]{51, 31, 42}));
		assertEquals(1, lever);
	}

	@Test
	void formatting() {
		assertEquals("2:01.9", Fmt.time(121_900));
		assertEquals("0:48.2", Fmt.time(48_200));
		assertEquals("2:58", Fmt.timeShort(178_000));
		assertEquals("-2.1", Fmt.delta(-2_100));
		assertEquals("+0.8", Fmt.delta(800));
		assertEquals("61.2M", Fmt.shortNumber(61_200_000, false));
		assertEquals("61,2 Mio.", Fmt.shortNumber(61_200_000, true));
		assertEquals("150M", Fmt.shortNumber(150_000_000, false));
		assertEquals("48.912.330", Fmt.grouped(48_912_330, true));
		assertEquals("just now", Fmt.ago(59_999));
		assertEquals("5 min ago", Fmt.ago(301_000));
	}

	@Test
	void tinyNumbers() {
		assertEquals(java.util.List.of("0", "950", "1k", "9.9k", "10k", "906k", "1M", "7.8M", "7M", "10M", "79M", "1.3B"), java.util.stream.DoubleStream.of(
				0, 950, 999.6, 9_940, 9_960, 906_400, 999_600, 7_800_000, 7_000_000, 9_960_000, 78_900_000, 1_250_000_001).mapToObj(v -> Fmt.tiny(v, false)).toList());
		assertEquals("7,8M", Fmt.tiny(7_800_000, true));
	}

	@Test
	void exactPrices() {
		assertEquals(java.util.List.of("0", "12.7", "90", "90", "999.9", "1,000", "21,329.2", "8,000,000"),
				java.util.stream.DoubleStream.of(0, 12.7, 90, 90.04, 999.94, 999.96, 21_329.2, 8_000_000).mapToObj(v -> Fmt.price(v, false)).toList());
		assertEquals("21.329,2", Fmt.price(21_329.2, true));
	}
}
