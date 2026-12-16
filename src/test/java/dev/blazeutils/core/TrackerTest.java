package dev.blazeutils.core;

import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.SidebarParser;
import dev.blazeutils.core.state.Run;
import dev.blazeutils.core.state.SlayerTracker;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Simulierte Kämpfe mit fester Uhr (ms). */
class TrackerTest {

	private static SidebarParser.SidebarInfo sidebar(String tier, String progress) {
		return SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord " + tier, progress));
	}

	private static void chat(SlayerTracker t, String line, long now) {
		t.onChat(ChatParser.parse(line), now);
	}

	static final class Recorder implements SlayerTracker.Listener {
		final List<String> events = new ArrayList<>();
		final List<Run> finished = new ArrayList<>();

		@Override
		public void onQuestStarted(Run run) {
			events.add("start");
		}

		@Override
		public void onBossSpawned(Run run) {
			events.add("spawn");
		}

		@Override
		public void onSegmentCompleted(Run run, int segment) {
			events.add("seg" + segment);
		}

		@Override
		public void onDemonPhase(Run run, int index, boolean started) {
			events.add((started ? "demons+" : "demons-") + index);
		}

		@Override
		public void onRunFinished(Run run) {
			events.add("end");
			finished.add(run);
		}
	}

	@Test
	void fullTier4Run() {
		SlayerTracker t = new SlayerTracker();
		Recorder r = new Recorder();
		t.addListener(r);

		chat(t, "  SLAYER QUEST STARTED!", 0);
		chat(t, "   » Slay 28,000 Combat XP worth of Blazes.", 10);
		t.onSidebar(sidebar("IV", "(0/28,000) Combat XP"), 20);
		assertEquals(SlayerTracker.State.SPAWNING, t.state());
		t.onSidebar(sidebar("IV", "Slay the boss!"), 40_000);
		assertEquals(SlayerTracker.State.BOSS, t.state());
		t.onBossHp(150_000_000L, 40_100);
		t.onBossHp(99_000_000L, 60_000);          // < 2/3 → Dämonen 1 beginnt
		assertTrue(t.current().inDemonPhase());
		t.onDemonsVisible(true, 61_000);
		t.onDemonsVisible(false, 75_000);          // Dämonen 1 vorbei
		assertFalse(t.current().inDemonPhase());
		chat(t, "Strike using the ASHEN attunement on your dagger!", 80_000);
		t.onBossHp(49_000_000L, 90_000);           // < 1/3 → Dämonen 2
		t.onDemonsVisible(true, 91_000);
		t.onDemonsVisible(false, 100_000);
		t.onBossHp(10_000_000L, 110_000);
		chat(t, "  NICE! SLAYER BOSS SLAIN!", 120_000);
		chat(t, "  SLAYER QUEST COMPLETE!", 120_050);   // doppelt – darf nichts kaputt machen
		chat(t, "VERY RARE DROP!  (Kelvin Inverter) (+100% ✯ Magic Find)", 121_000);

		assertEquals(1, r.finished.size());
		Run run = r.finished.get(0);
		assertEquals(Run.Outcome.KILLED, run.outcome());
		assertTrue(run.countsForRecords());
		assertArrayEquals(new long[]{40_000, 60_000, 75_000, 90_000, 100_000, 120_000}, run.segmentEnds());
		assertEquals(120_000, run.totalMs());
		assertEquals(80_000, run.killMs());
		assertEquals(1, run.wrongHits());
		assertEquals(1, run.drops().size());
		assertEquals("Kelvin Inverter", run.drops().get(0).item());
		assertEquals(List.of("start", "seg0", "spawn", "seg1", "demons+0", "seg2", "demons-0", "seg3", "demons+1",
				"seg4", "demons-1", "seg5", "end"), r.events);
		assertEquals(SlayerTracker.State.IDLE, t.state());
	}

	@Test
	void tier2WithoutDemonDetectionUsesHpFallback() {
		SlayerTracker t = new SlayerTracker();
		chat(t, "SLAYER QUEST STARTED!", 0);
		t.onSidebar(sidebar("II", "(0/10,000) Combat XP"), 5);
		t.onSidebar(sidebar("II", "Slay the boss!"), 20_000);
		t.onBossHp(10_000_000L, 20_100);
		t.onBossHp(5_000_000L, 30_000);   // 50 % → Dämonen
		t.onBossHp(4_800_000L, 45_000);   // 48 % → Dämonenphase vorbei (Fallback)
		chat(t, "NICE! SLAYER BOSS SLAIN!", 60_000);
		Run run = t.lastFinished();
		assertArrayEquals(new long[]{20_000, 30_000, 45_000, 60_000}, run.segmentEnds());
	}

	@Test
	void otherSlayerIsDiscarded() {
		SlayerTracker t = new SlayerTracker();
		Recorder r = new Recorder();
		t.addListener(r);
		chat(t, "SLAYER QUEST STARTED!", 0);
		chat(t, "» Slay 2,400 Combat XP worth of Zombies.", 5);
		assertNull(t.current());
		chat(t, "SLAYER QUEST COMPLETE!", 50_000);
		assertTrue(r.finished.isEmpty());
	}

	@Test
	void failedAndCancelled() {
		SlayerTracker t = new SlayerTracker();
		chat(t, "SLAYER QUEST STARTED!", 0);
		t.onSidebar(sidebar("IV", "Slay the boss!"), 30_000);
		chat(t, "SLAYER QUEST FAILED!", 200_000);
		assertEquals(Run.Outcome.FAILED, t.lastFinished().outcome());
		assertFalse(t.lastFinished().countsForRecords());

		chat(t, "SLAYER QUEST STARTED!", 300_000);
		t.onSidebar(sidebar("IV", "(5/28,000) Combat XP"), 300_010);
		chat(t, "Your Slayer Quest has been cancelled!", 310_000);
		assertEquals(Run.Outcome.CANCELLED, t.lastFinished().outcome());
	}

	@Test
	void partialRunDoesNotCountAndInstantKill() {
		SlayerTracker t = new SlayerTracker();
		t.onSidebar(sidebar("III", "(100/14,000) Combat XP"), 0);   // Mod mitten in der Quest geladen
		assertTrue(t.current().partial);
		t.onSidebar(sidebar("III", "Boss slain!"), 50_000);            // Boss nie gesehen
		Run run = t.lastFinished();
		assertEquals(Run.Outcome.KILLED, run.outcome());
		assertEquals(-1, run.spawnMs());
		assertFalse(run.countsForRecords());
	}

	@Test
	void lobbyChangeAbortsBossButNotSpawning() {
		SlayerTracker t = new SlayerTracker();
		chat(t, "SLAYER QUEST STARTED!", 0);
		t.onSidebar(sidebar("IV", "(5/28,000) Combat XP"), 10);
		t.onLobbyChange(1_000);
		assertNotNull(t.current());
		t.onSidebar(sidebar("IV", "Slay the boss!"), 20_000);
		t.onLobbyChange(25_000);
		assertNull(t.current());
		assertEquals(Run.Outcome.ABORTED, t.lastFinished().outcome());
	}

	@Test
	void sidebarGraceBeforeAbort() {
		SlayerTracker t = new SlayerTracker();
		chat(t, "SLAYER QUEST STARTED!", 0);
		t.onSidebar(sidebar("IV", "(5/28,000) Combat XP"), 10);
		var none = SidebarParser.parse(List.of("SKYBLOCK"));
		t.onSidebar(none, 1_000);
		t.onSidebar(none, 5_000);
		assertNotNull(t.current());
		t.onSidebar(none, 11_500);
		assertNotNull(t.current(), "Spawnphase: volle Sidebar kann den Slayer-Abschnitt kurz verdrängen");
		t.onSidebar(none, 1_000 + SlayerTracker.SPAWN_NO_QUEST_GRACE_MS);
		assertNull(t.current());
	}

	@Test
	void blazeContextForChatFilter() {
		SlayerTracker t = new SlayerTracker();
		assertFalse(t.blazeContext(0));
		chat(t, "SLAYER QUEST STARTED!", 0);
		chat(t, "» Slay 28,000 Combat XP worth of Blazes.", 5);
		assertTrue(t.blazeContext(10));
		t.onSidebar(sidebar("IV", "Slay the boss!"), 20_000);
		chat(t, "NICE! SLAYER BOSS SLAIN!", 60_000);
		assertTrue(t.blazeContext(70_000));
		assertFalse(t.blazeContext(80_000));
	}

	/** Echte Zeilen aus dem Spiel-Log des Nutzers (15.12.): Quest-Start und „SLAYER QUEST COMPLETE!“ kamen nicht an. */
	@Test
	void killFromSpawnLineAndRngMeterWhenQuestLinesAreHidden() {
		SlayerTracker t = new SlayerTracker();
		Recorder r = new Recorder();
		t.addListener(r);
		chat(t, "§c§lSLAYER BOSS! §7The §cInferno Demonlord IV §7spawned!", 0);
		assertNotNull(t.current());
		assertEquals(dev.blazeutils.core.model.Tier.IV, t.current().tier());
		chat(t, "VERY RARE DROP! (Duplex I) (+140 Magic Find)", 20_000); // vor der RNG-Zeile: zählt zum Run
		chat(t, "   §dRNG Meter §f- §d24,750 Stored XP", 25_800);
		assertEquals(1, r.finished.size());
		Run run = r.finished.get(0);
		assertEquals(Run.Outcome.KILLED, run.outcome());
		assertEquals(25_800, run.killAt() - run.spawnAt());
		assertNull(t.current());
		chat(t, "   §dRNG Meter §f- §d25,300 Stored XP", 30_000);
		assertEquals(1, r.finished.size(), "RNG-Zeile ohne Boss zählt nichts");
	}

	/** Nutzer-Log 15.12. 19:35: Slayer-Abschnitt verschwand im Kampf aus der Sidebar → Run wurde nach 13 s abgebrochen. */
	@Test
	void missingQuestInSidebarDuringBossDoesNotAbort() {
		SlayerTracker t = new SlayerTracker();
		Recorder r = new Recorder();
		t.addListener(r);
		t.onSidebar(sidebar("IV", "(100/28k) Combat XP"), 0);
		chat(t, "SLAYER BOSS! The Inferno Demonlord IV spawned!", 10_000);
		var empty = SidebarParser.parse(List.of("SKYBLOCK", "Smoldering Tomb", "Purse: 1,000"));
		for (long now = 11_000; now <= 40_000; now += 1_000) t.onSidebar(empty, now);
		assertTrue(r.finished.isEmpty(), "kein Abbruch im Bosskampf");
		chat(t, "   RNG Meter - 41,250 Stored XP", 36_000);
		assertEquals(1, r.finished.size());
		assertEquals(Run.Outcome.KILLED, r.finished.get(0).outcome());
		assertEquals(26_000, r.finished.get(0).killAt() - r.finished.get(0).spawnAt());
	}

	@Test
	void bossWithoutAnyEndSignalTimesOut() {
		SlayerTracker t = new SlayerTracker();
		Recorder r = new Recorder();
		t.addListener(r);
		chat(t, "SLAYER BOSS! The Inferno Demonlord IV spawned!", 0);
		var empty = SidebarParser.parse(List.of("SKYBLOCK", "Purse: 1,000"));
		t.onSidebar(empty, 1_000);
		t.onSidebar(empty, SlayerTracker.BOSS_TIMEOUT_MS - 1);
		assertTrue(r.finished.isEmpty());
		t.onSidebar(empty, SlayerTracker.BOSS_TIMEOUT_MS + 1);
		assertEquals(Run.Outcome.ABORTED, r.finished.get(0).outcome());
	}

	@Test
	void rngLineUsesLastLowHpSightingAsKillTime() {
		SlayerTracker t = new SlayerTracker();
		Recorder r = new Recorder();
		t.addListener(r);
		chat(t, "SLAYER BOSS! The Inferno Demonlord IV spawned!", 0);
		t.onBossHp(150_000_000L, 1_000);
		t.onBossHp(4_000_000L, 25_800); // letzter Blick auf den Boss, fast tot
		chat(t, "   RNG Meter - 41,250 Stored XP", 27_900);
		assertEquals(25_800, r.finished.get(0).killAt() - r.finished.get(0).spawnAt());
	}

	@Test
	void timerStartsWithFirstBlazeKill() {
		SlayerTracker t = new SlayerTracker();
		chat(t, "  SLAYER QUEST STARTED!", 0);
		t.onSidebar(sidebar("IV", "(0/28,000) Combat XP"), 1_000);
		assertFalse(t.current().timerStarted());
		assertEquals(0, t.current().elapsed(30_000));            // Uhr steht, solange keine Blaze tot ist
		t.onSidebar(sidebar("IV", "(0/28,000) Combat XP"), 40_000);
		t.onSidebar(sidebar("IV", "(120/28,000) Combat XP"), 45_000); // erste Blaze getötet
		assertTrue(t.current().timerStarted());
		assertEquals(5_000, t.current().elapsed(50_000));
		t.onSidebar(sidebar("IV", "Slay the boss!"), 105_000);
		assertEquals(60_000, t.current().spawnMs());
	}

	@Test
	void laggingSidebarAfterKillStartsNoGhostRun() {
		SlayerTracker t = new SlayerTracker();
		Recorder r = new Recorder();
		t.addListener(r);
		chat(t, "  SLAYER QUEST STARTED!", 0);
		t.onSidebar(sidebar("IV", "(0/28,000) Combat XP"), 10);
		t.onSidebar(sidebar("IV", "(200/28,000) Combat XP"), 5_000);
		t.onSidebar(sidebar("IV", "Slay the boss!"), 40_000);
		chat(t, "  SLAYER QUEST COMPLETE!", 90_000);
		assertEquals(1, r.finished.size());
		// Sidebar zeigt noch kurz den alten Kampf
		t.onSidebar(sidebar("IV", "Slay the boss!"), 90_500);
		t.onSidebar(sidebar("IV", "Boss slain!"), 91_000);
		assertNull(t.current());
		assertEquals(1, r.finished.size());
		// Auto-Slayer: neue Quest, nur über die Sidebar erkannt
		t.onSidebar(sidebar("IV", "(0/28,000) Combat XP"), 93_000);
		assertNotNull(t.current());
		assertFalse(t.current().timerStarted());
		t.onSidebar(sidebar("IV", "(150/28,000) Combat XP"), 98_000);
		assertEquals(98_000, t.current().questStart);
	}

	@Test
	void spawnProgressWithoutBrackets() {
		var info = sidebar("IV", "1,234/28k Combat XP");
		assertEquals(dev.blazeutils.core.parse.SidebarParser.QuestState.SPAWNING, info.state());
		assertEquals(1_234, info.xpCurrent());
		assertEquals(28_000, info.xpMax());
	}

	@Test
	void autoSlayerStaleSidebarDoesNotKillNewQuest() {
		// Nutzer-Dump 16.12.: Drops → QUEST COMPLETE → sofort QUEST STARTED, Sidebar zeigt noch den alten Kampf
		SlayerTracker t = new SlayerTracker();
		Recorder r = new Recorder();
		t.addListener(r);
		chat(t, "  SLAYER QUEST STARTED!", 0);
		t.onSidebar(sidebar("IV", "(0/28,000) Combat XP"), 100);
		t.onSidebar(sidebar("IV", "(500/28,000) Combat XP"), 5_000);
		chat(t, "SLAYER BOSS! The Inferno Demonlord IV spawned!", 20_000);
		t.onSidebar(sidebar("IV", "Slay the boss!"), 20_500);
		chat(t, "VERY RARE DROP! (Bundle of Magma Arrows) (+179 Magic Find)", 60_000);
		chat(t, "  SLAYER QUEST COMPLETE!", 60_400);
		chat(t, "  SLAYER QUEST STARTED!", 60_401);
		t.onSidebar(sidebar("IV", "Slay the boss!"), 60_500);
		t.onSidebar(sidebar("IV", "Boss slain!"), 61_000);
		t.onSidebar(sidebar("IV", "Boss slain!"), 62_000);
		t.onSidebar(sidebar("IV", "(0/28,000) Combat XP"), 63_000);
		assertEquals(1, r.finished.size(), "nur der echte Kill");
		assertEquals(1, r.finished.get(0).drops().size());
		assertNotNull(t.current());
		assertEquals(SlayerTracker.State.SPAWNING, t.state());
	}

	@Test
	void killsAfterIslandWarpAreCounted() {
		// Nutzer-Log 0.3.8: Kill → Auto-Slayer → Insel → zurück → Boss → Kill (zweimal), nur der erste Kill wurde gemeldet
		SlayerTracker t = new SlayerTracker();
		Recorder r = new Recorder();
		t.addListener(r);
		var noQuest = SidebarParser.parse(List.of("Your Island", "Purse: 1,000"));
		long now = 0;
		t.onSidebar(sidebar("IV", "Slay the boss!"), now); // Mod mitten im Kampf gestartet
		chat(t, "SLAYER BOSS! The Inferno Demonlord IV spawned!", now += 1_000);
		for (int k = 0; k < 3; k++) {
			chat(t, "  SLAYER QUEST COMPLETE!", now += 24_000);
			chat(t, "  SLAYER QUEST STARTED!", now + 1);
			t.onSidebar(sidebar("IV", "Boss slain!"), now += 500);
			t.onSidebar(sidebar("IV", "Boss slain!"), now += 1_000);
			// Insel: Sidebar ohne Quest, dann zurück
			for (int i = 0; i < 8; i++) t.onSidebar(noQuest, now += 1_000);
			for (int i = 0; i < 20; i++) t.onSidebar(sidebar("IV", "(" + (i * 1400) + "/28,000) Combat XP"), now += 1_000);
			chat(t, "SLAYER BOSS! The Inferno Demonlord IV spawned!", now += 1_000);
			t.onSidebar(sidebar("IV", "Slay the boss!"), now += 500);
		}
		assertEquals(3, r.finished.stream().filter(x -> x.outcome() == Run.Outcome.KILLED).count(), r.finished.toString());
	}

	@Test
	void tierFromChatWithoutSidebar() {
		// Nutzer-Dump 0.3.10: Sidebar ohne Slayer-Abschnitt (Event) → Tier fehlte → keine Zusammenfassung, kein Questpreis
		SlayerTracker t = new SlayerTracker();
		Recorder r = new Recorder();
		t.addListener(r);
		chat(t, "  SLAYER QUEST STARTED!", 0);
		chat(t, "   \u00a75\u00a7l\u00bb \u00a77Slay \u00a7c28,000 Combat XP \u00a77worth of Blazes\u00a77.", 1);
		assertEquals(dev.blazeutils.core.model.Tier.IV, t.current().tier());
		chat(t, "  SLAYER QUEST COMPLETE!", 60_000);
		chat(t, "  SLAYER QUEST STARTED!", 60_001); // ohne Ziel-Zeile → Tier aus der Boss-Zeile
		chat(t, "SLAYER BOSS! The Inferno Demonlord IV spawned!", 90_000);
		assertEquals(dev.blazeutils.core.model.Tier.IV, t.current().tier());
		chat(t, "  SLAYER QUEST COMPLETE!", 120_000);
		assertEquals(2, r.finished.size());
		assertTrue(r.finished.stream().allMatch(x -> x.tier() == dev.blazeutils.core.model.Tier.IV));
	}

	@Test
	void cocoonedBossAutoSlayerWithoutGoalLine() {
		// Nutzer-Dump 20:52: nach „YOU COCOONED YOUR SLAYER BOSS“ kommt „SLAYER QUEST STARTED!“ ohne Ziel- und ohne Spawn-Zeile,
		// der nächste Boss ist sofort da → Run war unbestätigt, Kill wurde nicht gezählt
		SlayerTracker t = new SlayerTracker();
		Recorder r = new Recorder();
		t.addListener(r);
		chat(t, "  SLAYER QUEST STARTED!", 0);
		chat(t, "   \u00bb Slay 28,000 Combat XP worth of Blazes.", 1);
		chat(t, "SLAYER BOSS! The Inferno Demonlord IV spawned!", 20_000);
		chat(t, "  YOU COCOONED YOUR SLAYER BOSS", 50_000);
		chat(t, "  SLAYER QUEST COMPLETE!", 57_000);
		chat(t, "  SLAYER QUEST STARTED!", 57_010);
		chat(t, "Your hit was reduced by Hellion Shield!", 57_300);
		chat(t, "Strike using the ASHEN attunement on your dagger!", 57_301);
		chat(t, "  YOU COCOONED YOUR SLAYER BOSS", 85_000);
		chat(t, "VERY RARE DROP! (16x Enchanted Blaze Powder) (+179 Magic Find)", 86_000);
		chat(t, "  SLAYER QUEST COMPLETE!", 91_000);
		chat(t, "  SLAYER QUEST STARTED!", 91_010);
		assertEquals(2, r.finished.size());
		Run second = r.finished.get(1);
		assertEquals(Run.Outcome.KILLED, second.outcome());
		assertEquals(dev.blazeutils.core.model.Tier.IV, second.tier());
		assertEquals(1, second.drops().size());
		assertEquals(dev.blazeutils.core.model.Tier.IV, t.current().tier());
	}
}
