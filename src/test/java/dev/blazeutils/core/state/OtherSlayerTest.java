package dev.blazeutils.core.state;

import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.SidebarParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** G17: Macht der Spieler gerade einen anderen Slayer als Blaze? */
class OtherSlayerTest {
	private final OtherSlayer other = new OtherSlayer();

	private void chat(String line, long now) {
		other.onChat(ChatParser.parse(line), now);
	}

	private void sidebar(long now, String... lines) {
		other.onSidebar(SidebarParser.parse(List.of(lines)), now);
	}

	@Test
	void questByChatUntilTheBlazeQuest() {
		assertFalse(other.active(0));
		chat("SLAYER QUEST STARTED!", 0);
		assertFalse(other.active(0), "welcher Slayer, steht erst in der nächsten Zeile");
		chat("» Slay 10,000 Combat XP worth of Wolves.", 5);
		assertTrue(other.active(10));
		chat("» Slay 28,000 Combat XP worth of Blazes.", 1_000);
		assertFalse(other.active(1_001));
	}

	@Test
	void autoSlayerKeepsTheKind() {
		chat("SLAYER BOSS! The Sven Packmaster IV spawned!", 0);
		assertTrue(other.active(60_000));
		chat("SLAYER QUEST COMPLETE!", 60_000);
		assertTrue(other.active(74_000), "Drops kommen kurz nach dem Kill");
		assertFalse(other.active(75_000));
		chat("SLAYER BOSS! The Sven Packmaster IV spawned!", 100_000);
		chat("SLAYER QUEST COMPLETE!", 160_000);
		chat("SLAYER QUEST STARTED!", 160_000);
		assertTrue(other.active(300_000));
		chat("SLAYER BOSS! The Inferno Demonlord IV spawned!", 300_000);
		assertFalse(other.active(300_001));
	}

	@Test
	void sidebarShowsTheBoss() {
		for (String boss : List.of("Revenant Horror V", "Tarantula Broodfather IV", "Sven Packmaster IV", "Packmaster Soul V", "Voidgloom Seraph IV")) {
			other.clear();
			sidebar(0, "Slayer Quest", boss, "Slay the boss!");
			assertTrue(other.active(14_999), boss);
			assertFalse(other.active(15_000), boss);
		}
		sidebar(20_000, "Slayer Quest", "Sven Packmaster IV", "Slay the boss!");
		sidebar(21_000, "Slayer Quest", "Inferno Demonlord IV", "Slay the boss!");
		assertFalse(other.active(21_000));
	}

	/** Eine offene Quest steht auch beim Farmen in der Sidebar. Dann gehören Drops nicht zum Slayer. */
	@Test
	void openQuestCountsOnlyWhileItProgresses() {
		sidebar(0, "Slayer Quest", "Sven Packmaster IV", "(1,000/30,000) Combat XP");
		sidebar(1_000, "Slayer Quest", "Sven Packmaster IV", "(1,000/30,000) Combat XP");
		assertFalse(other.active(1_000), "nur offen");
		sidebar(2_000, "Slayer Quest", "Sven Packmaster IV", "(1,250/30,000) Combat XP");
		assertTrue(other.active(61_999));
		sidebar(50_000, "Slayer Quest", "Sven Packmaster IV", "(1,250/30,000) Combat XP");
		assertFalse(other.active(62_000), "seit einer Minute kein Fortschritt");
	}

	@Test
	void linesAfterTheKillNameTheSlayer() {
		chat("» Talk to Maddox to claim your Wolf Slayer XP!", 0);
		assertTrue(other.active(1_000));
		chat("» Talk to Maddox to claim your Blaze Slayer XP!", 2_000);
		assertFalse(other.active(2_000));
		chat("Wolf Slayer LVL 7 - Next LVL in 1,000 XP!", 3_000);
		assertTrue(other.active(4_000));
		chat("Strike using the AURIC attunement on your dagger!", 5_000);
		assertFalse(other.active(5_000), "gibt es nur beim Blaze-Boss");
	}

	@Test
	void leavingEndsIt() {
		chat("SLAYER BOSS! The Voidgloom Seraph IV spawned!", 0);
		other.clear();
		assertFalse(other.active(1));
	}
}
