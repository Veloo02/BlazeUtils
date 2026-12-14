package dev.infernokit.core;

import dev.infernokit.core.model.Attunement;
import dev.infernokit.core.model.Tier;
import dev.infernokit.core.parse.ChatParser;
import dev.infernokit.core.parse.ChatParser.Type;
import dev.infernokit.core.parse.NameplateParser;
import dev.infernokit.core.parse.SidebarParser;
import dev.infernokit.core.parse.SidebarParser.QuestState;
import dev.infernokit.core.text.Numbers;
import dev.infernokit.core.text.Text;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Beispielzeilen stammen aus HYPIXEL-SIGNALS.md (belegt durch SkyHanni/Skyblocker/NoFrills/Kaiser's Slayers). */
class ParserTest {

	// ---------------------------------------------------------------- Text & Zahlen

	@Test
	void cleanRemovesFormattingAndTrims() {
		assertEquals("RARE DROP! (Bundle of Magma Arrows)", Text.clean("§b§lRARE DROP! §r§7(§r§f§r§5Bundle of Magma Arrows§r§7)  "));
		assertEquals("SLAYER QUEST STARTED!", Text.clean("  §r§5§lSLAYER QUEST STARTED!"));
	}

	@Test
	void separators() {
		assertTrue(Text.isSeparator(""));
		assertTrue(Text.isSeparator("▬▬▬▬▬▬▬▬"));
		assertFalse(Text.isSeparator("Slay the boss!"));
	}

	@Test
	void shortNumbers() {
		assertEquals(61_200_000L, Numbers.parseShortLong("61.2M", -1));
		assertEquals(4_800L, Numbers.parseShortLong("4.8k", -1));
		assertEquals(1_234L, Numbers.parseShortLong("1,234", -1));
		assertEquals(2_500_000_000L, Numbers.parseShortLong("2.5B", -1));
		assertEquals(-1L, Numbers.parseShortLong("abc", -1));
		assertEquals(4, Numbers.roman("IV"));
		assertEquals(-1, Numbers.roman("XYZ"));
	}

	// ---------------------------------------------------------------- Nametags

	@Test
	void bossTagWithAttunement() {
		var tag = NameplateParser.boss("☠ Inferno Demonlord 45M❤ ASHEN ♨8").orElseThrow();
		assertEquals(45_000_000L, tag.hp());
		assertFalse(tag.dead());
		assertTrue(tag.tier().isEmpty());
		var att = NameplateParser.attunement("☠ Inferno Demonlord 45M❤ ASHEN ♨8").orElseThrow();
		assertEquals(Attunement.ASHEN, att.attunement());
		assertEquals(8, att.hitsLeft());
	}

	@Test
	void bossTagWithTierAndDead() {
		var tag = NameplateParser.boss("☠ Inferno Demonlord IV 150M❤").orElseThrow();
		assertEquals(Tier.IV, tag.tier().orElseThrow());
		assertTrue(NameplateParser.boss("☠ Inferno Demonlord 0❤").orElseThrow().dead());
		assertTrue(NameplateParser.boss("Revenant Horror 1M❤").isEmpty());
	}

	@Test
	void attunementVariants() {
		var a = NameplateParser.attunement("AURIC ♨5").orElseThrow();
		assertEquals(Attunement.AURIC, a.attunement());
		assertEquals(5, a.hitsLeft());
		var immune = NameplateParser.attunement("IMMUNE").orElseThrow();
		assertEquals(Attunement.IMMUNE, immune.attunement());
		assertEquals(-1, immune.hitsLeft());
		assertTrue(NameplateParser.attunement("Inferno Demonlord").isEmpty());
	}

	@Test
	void pillar() {
		var p = NameplateParser.pillar("7s 8 hits").orElseThrow();
		assertEquals(7, p.seconds());
		assertEquals(8, p.hits());
		assertEquals(1, NameplateParser.pillar("2s 1 hit").orElseThrow().hits());
		assertTrue(NameplateParser.pillar("Slay the boss!").isEmpty());
	}

	@Test
	void ownerIsExact() {
		assertEquals("Kaiserlingo", NameplateParser.owner("Kaiserlingo's SLAYER BOSS").orElseThrow());
		assertTrue(NameplateParser.isOwnedBy("Kaiserlingo's SLAYER BOSS", "Kaiserlingo"));
		assertFalse(NameplateParser.isOwnedBy("Kaiserlingo2's SLAYER BOSS", "Kaiserlingo"));
		assertFalse(NameplateParser.isOwnedBy("xKaiserlingo's SLAYER BOSS", "Kaiserlingo"));
		assertFalse(NameplateParser.isOwnedBy("Steve's SLAYER BOSS", "Kaiserlingo"));
		assertEquals("Chris", NameplateParser.owner("Chris' SLAYER BOSS").orElseThrow());
		assertTrue(NameplateParser.owner("NICE! SLAYER BOSS SLAIN!").isEmpty());
	}

	@Test
	void demonsTimerPoison() {
		assertTrue(NameplateParser.isTyphoeus("ⓉⓎⓅⒽⓄⒺⓊⓈ 2M❤"));
		assertTrue(NameplateParser.isDemon("ⓆⓊⒶⓏⒾⒾ 500k❤"));
		assertEquals(2_000_000L, NameplateParser.hp("ⓉⓎⓅⒽⓄⒺⓊⓈ 2M❤").value());
		assertEquals(161, NameplateParser.timerSeconds("02:41").getAsInt());
		assertTrue(NameplateParser.timerSeconds("12/14/26").isEmpty());
		assertTrue(NameplateParser.hasPoison("☠ Inferno Demonlord 45M❤ ᛤ"));
	}

	// ---------------------------------------------------------------- Sidebar

	@Test
	void sidebarSpawning() {
		var info = SidebarParser.parse(List.of("SKYBLOCK", "12/14/26 m42AB", "", "⏣ Smoldering Tomb", "",
				"§7Purse: §648,912,330 §e(+5)", "", "Slayer Quest", "Inferno Demonlord IV", "(10/2,400) Combat XP"));
		assertTrue(info.isBlazeQuest());
		assertEquals(4, info.tierNumber());
		assertEquals(QuestState.SPAWNING, info.state());
		assertEquals(10, info.xpCurrent());
		assertEquals(2_400, info.xpMax());
		assertEquals(48_912_330L, info.purse());
		assertEquals("Smoldering Tomb", info.area().orElseThrow());
		assertEquals("m42AB", info.serverId().orElseThrow());
	}

	@Test
	void sidebarStates() {
		assertEquals(4_800, SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord III", "(0/4.8k) Combat XP")).xpMax());
		assertEquals(QuestState.BOSS, SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord IV", "Slay the boss!")).state());
		assertEquals(QuestState.SLAIN, SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord IV", "Boss slain!")).state());
		assertEquals(QuestState.NONE, SidebarParser.parse(List.of("SKYBLOCK", "Purse: 5")).state());
		var rev = SidebarParser.parse(List.of("Slayer Quest", "Revenant Horror V", "(5/2,400) Combat XP"));
		assertFalse(rev.isBlazeQuest());
		assertEquals(5, rev.tierNumber());
	}

	// ---------------------------------------------------------------- Chat

	@Test
	void chatQuestMessages() {
		assertEquals(Type.QUEST_STARTED, ChatParser.parse("  §r§5§lSLAYER QUEST STARTED!").type());
		var goal = ChatParser.parse("   §5§l» §7Slay §c28,000 Combat XP §7worth of Blazes§7.");
		assertEquals(Type.QUEST_GOAL, goal.type());
		assertEquals(28_000L, goal.number());
		assertEquals("Blazes", goal.name());
		assertEquals(Type.BOSS_SLAIN, ChatParser.parse("  §r§6§lNICE! SLAYER BOSS SLAIN!").type());
		assertEquals(Type.QUEST_COMPLETE, ChatParser.parse("  §r§a§lSLAYER QUEST COMPLETE!").type());
		assertEquals(Type.QUEST_FAILED, ChatParser.parse("  SLAYER QUEST FAILED!").type());
		assertEquals(Type.QUEST_CANCELLED, ChatParser.parse("Your Slayer Quest has been cancelled!").type());
		assertEquals(Type.MADDOX_TALK, ChatParser.parse("   §r§5§l» §r§7Talk to Maddox to claim your Blaze Slayer XP!").type());
		assertEquals(Type.MADDOX_RING, ChatParser.parse("§e✆ RING... ").type());
	}

	@Test
	void chatPlayerMessagesDoNotTrigger() {
		assertEquals(Type.OTHER, ChatParser.parse("[MVP+] Steve: SLAYER QUEST STARTED!").type());
		assertEquals(Type.SEPARATOR, ChatParser.parse("§a▬▬▬▬▬▬▬▬▬▬▬▬").type());
	}

	@Test
	void chatHellionAndLevels() {
		var wrong = ChatParser.parse("§cStrike using the §r§f§lSPIRIT §r§cattunement on your dagger!");
		assertEquals(Type.WRONG_ATTUNEMENT, wrong.type());
		assertEquals(Attunement.SPIRIT, wrong.attunement().orElseThrow());
		assertEquals(Type.HELLION_REDUCED, ChatParser.parse("§cYour hit was reduced by Hellion Shield!").type());
		var lvl = ChatParser.parse("   Blaze Slayer LVL 7 - Next LVL in 81,500 XP!");
		assertEquals(Type.SLAYER_LEVEL, lvl.type());
		assertEquals("Blaze:7", lvl.name());
		assertEquals(81_500L, lvl.number());
		assertEquals(0L, ChatParser.parse("Blaze Slayer LVL 9 - LVL MAXED OUT!").number());
		assertEquals(8L, ChatParser.parse("  LVL UP! ➜ Blaze Slayer LVL 8").number());
		assertEquals(123_456L, ChatParser.parse("   §dRNG Meter §f- §d123,456 Stored XP").number());
		assertEquals(1_900L, ChatParser.parse("Took 1.9k coins from your bank for auto-slayer...").number());
		assertEquals("Burningsoul Demon", ChatParser.parse("MINIBOSS! The Burningsoul Demon spawned!").name());
		assertEquals(20L, ChatParser.parse("+20 Kill Combo +15☯ Combat Wisdom").number());
	}

	@Test
	void chatDrops() {
		var wisp = ChatParser.parse("§9§lVERY RARE DROP!  §r§7(§r§f§r§fWisp's Ice-Flavored Water I Splash Potion§r§7) (+123% ✯ Magic Find)");
		assertEquals(Type.DROP, wisp.type());
		assertEquals("Wisp's Ice-Flavored Water I Splash Potion", wisp.name());
		assertEquals("VERY RARE", wisp.rarity());
		assertEquals(1L, wisp.number());
		assertEquals(123.0, wisp.magicFind(), 0.001);
		var gaba = ChatParser.parse("RARE DROP! (5x Gabagool Distillate) (+80% ✯ Magic Find)");
		assertEquals("Gabagool Distillate", gaba.name());
		assertEquals(5L, gaba.number());
		var hcad = ChatParser.parse("PRAY TO RNGESUS DROP! (High Class Archfiend Dice) (+250% ✯ Magic Find)");
		assertEquals("High Class Archfiend Dice", hcad.name());
		assertEquals("PRAY TO RNGESUS", hcad.rarity());
		var book = ChatParser.parse("CRAZY RARE DROP! (Enchanted Book (Duplex I)) (+100% ✯ Magic Find)");
		assertEquals("Enchanted Book (Duplex I)", book.name());
	}
}
