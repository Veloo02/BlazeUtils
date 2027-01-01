package dev.blazeutils.core.chat;

import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.state.SlayerTracker;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/** G14: ruhiger Chat im Bosskampf. Zeilen aus echten Kämpfen des Nutzers (12/2026), Spielernamen ersetzt. */
class QuietChatTest {
	private static void shown(String... lines) {
		for (String l : lines) assertTrue(QuietChat.important(l, false), l);
	}

	private static void waits(String... lines) {
		for (String l : lines) assertFalse(QuietChat.important(l, false), l);
	}

	@Test
	void bossLinesAndWarningsStay() {
		shown("§r§c§lSLAYER BOSS! §r§fThe Inferno Demonlord IV spawned!",
				"  YOU COCOONED YOUR SLAYER BOSS",
				"  SLAYER QUEST FAILED!",
				"Strike using the ASHEN attunement on your dagger!",
				"You took 1,500 true damage from Quazii's beam!",
				"You took 750 true damage from Typhoeus's fire!",
				"You took 2,865 true damage from a fire pit!",
				" ☠ You were killed by Typhoeus.",
				"   » You died! Maddox will be disappointed!",
				"Ragnarock was cancelled due to taking damage!",
				"This ability is on cooldown for 12s.",
				"Your flare disappeared because you were too far away!",
				"Loadout 3 needs to be customized before you can equip it!",
				"RARE DROP! Inferno Fragment (3.5% Chance)",
				"VERY RARE DROP! (Kelvin Inverter) (+175✯ Magic Find)",
				"◆ T4 0:42.7  · +306k",
				"[Dump] Seite 3 gespeichert (28 Items)",
				"▌ [119] ᛝ [MVP+] Alex: Steve?");
	}

	@Test
	void thingsThatCannotWaitStay() {
		shown("From [MVP+] Alex: hi", "§dFrom §r§b[MVP§r§c+§r§b] Alex§r§7: §r§7hi", "From ☠ [VIP] Alex: hi", "To [MVP+] Alex: hi",
				"[Important] This server will restart soon: Scheduled Reboot",
				"You have 60 seconds to warp out! CLICK to warp now!",
				"-----------------------------\n[MVP+] Alex has invited you to join their party!\nYou have 60 seconds to accept. Click here to join!\n-----------------------------",
				"[MVP+] Alex has sent you a trade request. Click here to accept!",
				"Warping you to your SkyBlock island...", "Sending to server mini193N...");
	}

	@Test
	void everythingElseWaits() {
		waits("[119] ᛝ [MVP+] Alex: can someone maybe carry bladesoul?",
				"[368] 〣 [MVP++] Alex: [SkyHanni] +Tracker Drop: Pyroclasm VI (6.7M)",
				"[MVP+] Alex: You took my kill",
				"[MVP+] Alex slid into the lobby!",
				" ☠ Alex was killed by Typhoeus.",
				"Friend > Alex left.",
				"Party > [MVP+] Alex: ready?", "Guild > Alex: gg", "Co-op > [VIP] Alex: hi",
				"[Sacks] +24 items. (Last 5s.)",
				"[SkyHanni] You have gained 32 Bits.",
				"[Skyblocker] Click to display waypoint at x: -341 y: 121 z: -705 at Double Hook Chance ",
				"[Bazaar] Bought 4x Re-heated Gummy Polar Bear for 1,234,567 coins!",
				"Your radio is weak. Find another enjoyer to boost it.",
				"You earned 489 Event EXP from playing SkyBlock!",
				"You are playing on profile: Kiwi (Co-op)",
				"CAUGHT! You cocooned a Smoldering Blaze!",
				"HOPPITY'S HUNT A Chocolate Lunch Egg has appeared!",
				"Subzero Wisp upgraded to +225❤ & +23❁ against Blazes!",
				"", "       ", "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬",
				"                       You are now Event Level 12!");
	}

	@Test
	void partyAndGuildOnlyWhenWanted() {
		for (String l : List.of("Party > [MVP+] Alex: ready?", "§r§2Guild > §r§a[VIP] Alex§r§f: gg", "Officer > Alex: hi", "Co-op > [VIP] Alex: hi", "P > Alex: hi"))
			assertTrue(QuietChat.important(l, true), l);
		assertFalse(QuietChat.important("Guild > Alex joined.", true));
		assertFalse(QuietChat.important("[119] ᛝ [MVP+] Alex: Party > hi", true));
	}

	private static void chat(SlayerTracker t, String line, long now) {
		t.onChat(ChatParser.parse(line), now);
	}

	@Test
	void holdsFromSpawnToKill() {
		var t = new SlayerTracker();
		var q = new QuietChat();
		assertFalse(q.holds(true, t.current(), false, 0));
		chat(t, "SLAYER QUEST STARTED!", 1_000);
		assertFalse(q.holds(true, t.current(), false, 1_000), "Spawnphase");
		chat(t, "SLAYER BOSS! The Inferno Demonlord IV spawned!", 40_000);
		assertTrue(q.holds(true, t.current(), false, 40_000));
		assertFalse(q.holds(false, t.current(), false, 40_000), "ausgeschaltet");
		chat(t, "NICE! SLAYER BOSS SLAIN!", 80_000);
		assertFalse(q.holds(true, t.current(), false, 80_000));
	}

	@Test
	void openChatShowsEverything() {
		var t = new SlayerTracker();
		var q = new QuietChat();
		chat(t, "SLAYER BOSS! The Inferno Demonlord IV spawned!", 1_000);
		assertTrue(q.holds(true, t.current(), false, 2_000));
		assertFalse(q.holds(true, t.current(), true, 3_000));
		assertFalse(q.holds(true, t.current(), false, 3_000 + QuietChat.AFTER_CHAT_MS - 1), "Antwort auf die eigene Zeile");
		assertTrue(q.holds(true, t.current(), false, 3_000 + QuietChat.AFTER_CHAT_MS));
	}

	@Test
	void deathOrMissingEndDoNotHoldForever() {
		var t = new SlayerTracker();
		var q = new QuietChat();
		chat(t, "SLAYER QUEST STARTED!", 0);
		chat(t, " ☠ You were killed by Smoldering Blaze.", 5_000);
		chat(t, "SLAYER BOSS! The Inferno Demonlord IV spawned!", 40_000);
		assertTrue(q.holds(true, t.current(), false, 41_000), "Tod in der Spawnphase zählt nicht");
		assertFalse(q.holds(true, t.current(), false, 40_000 + SlayerTracker.BOSS_TIMEOUT_MS));
		chat(t, " ☠ You were killed by Typhoeus.", 50_000);
		assertFalse(q.holds(true, t.current(), false, 50_000));
	}

	@Test
	void framesOfLinesThatWereShownDisappear() {
		String line = "▬▬▬▬▬▬▬▬";
		Function<String, String> same = s -> s;
		assertEquals(List.of("a", "b"), QuietChat.withoutEmptyFrames(List.of("a", line, "", "  ", line, "b"), same));
		var full = List.of(line, "   LEVEL UP", "", line, "a", "", "b");
		assertEquals(full, QuietChat.withoutEmptyFrames(full, same));
		assertEquals(List.of(), QuietChat.withoutEmptyFrames(List.of(line, line, line, line), same));
		assertEquals(List.of(line, "-----"), QuietChat.withoutEmptyFrames(List.of(line, "-----"), same), "verschiedene Linien");
	}
}
