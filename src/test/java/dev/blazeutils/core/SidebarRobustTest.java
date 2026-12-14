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
}
