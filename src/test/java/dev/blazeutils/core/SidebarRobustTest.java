package dev.blazeutils.core;

import dev.blazeutils.core.parse.SidebarParser;
import dev.blazeutils.core.parse.SidebarParser.QuestState;
import dev.blazeutils.core.text.Text;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Sidebar-Erkennung mit Störzeichen, Leerzeilen und Zusatztext (HUD auf Hypixel). */
class SidebarRobustTest {

	@Test
	void invisibleCharactersAreRemoved() {
		assertEquals("Slayer Quest", Text.clean("§cSlayer​ Quest﻿"));
	}

	@Test
	void questWithBlankLineAndTrailingText() {
		var info = SidebarParser.parse(List.of("§eSlayer Quest ", "", "§4Inferno Demonlord §cIV", "§7(§e1,234§7/§c2.4k§7) Combat XP"));
		assertTrue(info.isBlazeQuest());
		assertEquals(4, info.tierNumber());
		assertEquals(QuestState.SPAWNING, info.state());
		assertEquals(1_234, info.xpCurrent());
	}

	@Test
	void progressNotDirectlyBelow() {
		var info = SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord II", "", "Slay the boss!"));
		assertEquals(QuestState.BOSS, info.state());
	}

	@Test
	void realHypixelSidebar() {
		// Nutzer-Dump 16.12.2026 21:28, Zeile für Zeile. Bis 0.3.31 blieb „§j“ stehen: keine Quest erkannt, Purse 53.776 statt 53.776.313
		var info = SidebarParser.parse(List.of("§712/16/26 §8m82§z§8CR", "  §y", " Early Summer 23§xrd", " §74:00pm §e§w", " §7 §5Stronghol§v§5d",
				"      §u", "Purse: §653,776,§t§6313", "Bits: §b110,905§s", "         §q", "Slayer Quest§p", "§4Inferno Demonl§j§4ord IV",
				" §7(§e560§7/§c28§i§ck§7) Combat XP", "             §h", "§ewww.hypixel.ne§g§et"));
		assertTrue(info.isBlazeQuest());
		assertEquals(4, info.tierNumber());
		assertEquals(QuestState.SPAWNING, info.state());
		assertEquals(560, info.xpCurrent());
		assertEquals(28_000, info.xpMax());
		assertEquals(53_776_313L, info.purse());
		assertEquals("m82CR", info.serverId().orElse(""));
		assertEquals(54_603_697L, SidebarParser.parse(List.of("Purse: §654,603,§j§6697 §e(+5)")).purse());
	}
}
