package dev.blazeutils.core.prep;

import dev.blazeutils.core.prep.FlareTimer.State;
import dev.blazeutils.core.prep.FlareTimer.Type;
import dev.blazeutils.core.prep.PetCheck.Pet;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** B42 Flare, E18 Loadout, E19 Pet – Zeilen aus den Logs des Nutzers. */
class GearTest {
	private static void scan(FlareTimer t, long now, Object... seen) {
		t.beginScan();
		for (int i = 0; i < seen.length; i += 4) {
			t.onSeen((int) seen[i], (Type) seen[i + 1], (int) seen[i + 2], (double) seen[i + 3], now);
		}
		t.endScan(now);
	}

	@Test
	void flareCountsDownAndExpires() {
		FlareTimer t = new FlareTimer();
		assertNull(t.view(0));
		scan(t, 1_000, 7, Type.SOS, 500, 5.0);
		assertEquals(179_500, t.view(1_000).leftMs());
		assertEquals(State.RUNNING, t.view(1_000).state());
		// Uhr läuft auch zwischen den Scans und richtet sich nicht nach einem neuen Alter desselben Ständers
		scan(t, 61_000, 7, Type.SOS, 100, 8.0);
		assertEquals(119_500, t.view(61_000).leftMs());
		scan(t, 180_000, 7, Type.SOS, 179_500, 8.0);
		assertEquals(500, t.view(180_000).leftMs());
		scan(t, 180_600);
		assertEquals(State.EXPIRED, t.view(180_600).state());
		assertEquals(Type.SOS, t.view(180_600).type());
		assertNull(t.view(180_600 + FlareTimer.END_NOTE_MS));
	}

	@Test
	void lateServerKeepsZeroUntilTheFlareIsGone() {
		FlareTimer t = new FlareTimer();
		scan(t, 0, 7, Type.ALERT, 0, 5.0);
		scan(t, 183_000, 7, Type.ALERT, 180_000, 5.0);
		assertEquals(0, t.view(183_000).leftMs());
		assertFalse(t.view(183_000).ended());
		scan(t, 183_500);
		assertTrue(t.view(183_500).ended());
	}

	@Test
	void leftoverArmorStandDoesNotStayAtZeroForever() {
		FlareTimer t = new FlareTimer();
		scan(t, 0, 7, Type.SOS, 0, 10.0);
		long over = FlareTimer.DURATION_MS + FlareTimer.LEFTOVER_MS;
		scan(t, over - 1, 7, Type.SOS, 0, 10.0);
		assertEquals(0, t.view(over - 1).leftMs());
		scan(t, over, 7, Type.SOS, 0, 10.0);
		assertNull(t.view(over));
		scan(t, over + 500, 7, Type.SOS, 0, 10.0, 8, Type.WARNING, 0, 5.0);
		assertEquals(Type.WARNING, t.view(over + 500).type(), "eine neue Flare daneben zählt wieder");
	}

	@Test
	void flareOutOfRange() {
		FlareTimer t = new FlareTimer();
		scan(t, 0, 7, Type.SOS, 0, 43.2);
		assertEquals(State.OUT_OF_RANGE, t.view(0).state());
		scan(t, 500, 7, Type.SOS, 500, 40.0);
		assertEquals(State.RUNNING, t.view(500).state());
		// zu weit weg: Hypixel entfernt sie
		assertTrue(t.onChat("Your flare disappeared because you were too far away!", 9_000));
		assertEquals(State.TOO_FAR, t.view(9_000).state());
		assertEquals(Type.SOS, t.view(9_000).type());
		assertNull(t.view(9_000 + FlareTimer.END_NOTE_MS));
	}

	@Test
	void leavingAFlareBehindIsNotAnExpiry() {
		FlareTimer t = new FlareTimer();
		scan(t, 0, 7, Type.SOS, 0, 10.0);
		scan(t, 60_000); // außer Sicht
		assertNull(t.view(60_000));
		scan(t, 90_000, 7, Type.SOS, 0, 10.0); // wieder da: Alter des Ständers beginnt neu, die Restzeit nicht
		assertEquals(90_000, t.view(90_000).leftMs());
		scan(t, 100_000);
		scan(t, 180_500);
		assertNull(t.view(180_500));
	}

	@Test
	void replacedFlareRestartsTheClock() {
		FlareTimer t = new FlareTimer();
		scan(t, 0, 7, Type.SOS, 0, 10.0);
		assertTrue(t.onChat("Your previous SOS Flare was removed!", 100_000));
		scan(t, 100_300, 8, Type.SOS, 200, 3.0);
		assertEquals(179_800, t.view(100_300).leftMs());
		scan(t, 280_000);
		scan(t, 281_000);
		assertTrue(t.view(281_000).ended(), "eine Flare, ein Ende");
		assertNull(t.view(289_000));
	}

	@Test
	void chatAloneIsEnough() {
		// Ständer nicht erkannt (z. B. neue Textur) → Uhr läuft nach der Chatzeile
		FlareTimer t = new FlareTimer();
		assertTrue(t.onChat("Your previous Alert Flare was removed!", 5_000));
		scan(t, 6_000);
		assertEquals(Type.ALERT, t.view(6_000).type());
		assertEquals(179_000, t.view(6_000).leftMs());
		assertEquals(-1, t.view(6_000).distance());
		scan(t, 185_000);
		assertEquals(State.EXPIRED, t.view(185_000).state());
		assertFalse(t.onChat("[MVP+] Steve: Your previous SOS Flare was removed!", 0));
		assertFalse(t.onChat("Your previous Umberella was removed!", 0));
	}

	@Test
	void strongestFlareInRangeWins() {
		FlareTimer t = new FlareTimer();
		scan(t, 0, 1, Type.WARNING, 0, 2.0, 2, Type.SOS, 100_000, 30.0, 3, Type.SOS, 50_000, 60.0, 4, Type.ALERT, 0, 5.0);
		assertEquals(Type.SOS, t.view(0).type());
		assertEquals(80_000, t.view(0).leftMs());
		t.clear();
		assertNull(t.view(0));
	}

	@Test
	void flareTextures() {
		assertEquals(Type.SOS, Type.byTexture("c0062cc98ebda72a6a4b89783adcef2815b483a01d73ea87b3df76072a89d13b"));
		assertNull(Type.byTexture("abc"));
	}

	@Test
	void loadoutFromChat() {
		Loadout l = new Loadout();
		l.restore(4);
		assertEquals(4, l.active());
		assertEquals(-1, l.since());
		assertTrue(l.onChat("You equipped Loadout 6!", 10));
		assertEquals(6, l.active());
		assertEquals(10, l.since());
		assertFalse(l.onChat("You equipped Loadout 6!", 20));
		assertEquals(10, l.since());
		assertTrue(l.onChat("Loadout 1 is already equipped!", 30));
		assertEquals(1, l.active());
		assertFalse(l.onChat("Loadout 9 needs to be customized before you can equip it!", 40));
		assertFalse(l.onChat("[VIP] Steve: You equipped Loadout 3!", 40));
		assertEquals(1, l.active());
		l.restore(7);
		assertEquals(1, l.active());
	}

	@Test
	void loadoutNames() {
		assertEquals(Map.of(1, "Boss", 6, "Mob grind"), Loadout.names("1 Boss, 6=Mob grind"));
		assertEquals(Map.of(1, "Boss", 12, "Mining"), Loadout.names(" 1: Boss ;12 - Mining, ,x"));
		assertTrue(Loadout.names("").isEmpty());
		assertTrue(Loadout.names(null).isEmpty());
	}

	@Test
	void petFromChatWithLevelAndRarity() {
		PetCheck p = new PetCheck();
		assertEquals(Pet.NONE, p.pet());
		assertTrue(p.onChat("§cAutopet §eequipped your §7[Lvl 200] §6Golden Dragon§e! §a§lVIEW RULE", 1_000));
		assertEquals(new Pet("Golden Dragon", 200, "6"), p.pet());
		assertTrue(p.pet().isMax());
		assertEquals(1_000, p.since());
		assertTrue(p.onChat("§cAutopet §eequipped your §7[Lvl 99] §5Magma Cube§e! §a§lVIEW RULE", 5_000));
		assertEquals(new Pet("Magma Cube", 99, "5"), p.pet());
		assertFalse(p.pet().isMax());
		// ohne Level in der Zeile: Werte vom letzten Mal
		assertTrue(p.onChat("§aYou summoned your §6Golden Dragon§a!", 6_000));
		assertEquals(new Pet("Golden Dragon", 200, "6"), p.pet());
		// dasselbe Pet noch einmal: Wechselzeit bleibt
		assertTrue(p.onChat("Autopet equipped your [Lvl 200] Golden Dragon! VIEW RULE", 9_000));
		assertEquals(6_000, p.since());
		assertEquals("6", p.pet().rarity());
		assertTrue(p.onChat("§aYou despawned your §6Golden Dragon§a!", 10_000));
		assertEquals(Pet.NONE, p.pet());
	}

	@Test
	void petLevelUp() {
		PetCheck p = new PetCheck();
		p.onChat("§cAutopet §eequipped your §7[Lvl 41] §6Subzero Wisp§e! §a§lVIEW RULE", 0);
		assertFalse(p.onChat("§aYour §6Subzero Wisp §aleveled up to level §942§a!", 5));
		assertEquals(42, p.pet().level());
		p.onChat("§aYour §6Magma Cube §aleveled up to level §950§a!", 6); // anderes Pet (Exp Share)
		assertEquals(42, p.pet().level());
	}

	@Test
	void dragonsGoTo200() {
		assertFalse(new Pet("Golden Dragon", 100, "6").isMax());
		assertTrue(new Pet("Ender Dragon", 100, "6").isMax());
		assertFalse(new Pet("Bee", 99, "6").isMax());
	}

	@Test
	void petFromTabList() {
		PetCheck p = new PetCheck();
		p.onTab(List.of("§e§lPet:", " §7[Lvl 87] §6Ankylosaurus", " §e15,986.6§6/§e29k XP §6(53.6%)"), 0);
		assertEquals(new Pet("Ankylosaurus", 87, "6"), p.pet());
		assertEquals(0.536, p.progress(), 1e-9);
		p.onTab(List.of("Pet:", "[Lvl 200] [108✦] Golden Dragon ✦", "MAX LEVEL"), 10_000);
		assertEquals("Golden Dragon", p.active());
		assertEquals(-1, p.progress());
		// Der Chat ist schneller als die Tab-Liste
		p.onChat("§cAutopet §eequipped your §7[Lvl 100] §6Wither Skeleton§e! §a§lVIEW RULE", 20_000);
		p.onTab(List.of("Pet:", "[Lvl 200] Golden Dragon", "MAX LEVEL"), 21_000);
		assertEquals("Wither Skeleton", p.active());
		p.onTab(List.of("Pet:", "No pet selected"), 30_000);
		assertTrue(p.known());
		assertEquals("", p.active());
		p.onTab(List.of("Skills:", " Combat 60"), 40_000);
		assertEquals("", p.active());
	}

	@Test
	void restoredPetIsShownButNotWarnedAbout() {
		PetCheck p = new PetCheck();
		p.restore(new Pet("Phoenix", 100, "6"));
		assertEquals("Phoenix", p.pet().name());
		assertFalse(p.known());
		assertTrue(p.warning("Golden Dragon").isEmpty());
		assertTrue(p.onChat("Autopet equipped your [Lvl 100] Phoenix! VIEW RULE", 50));
		assertEquals("6", p.pet().rarity());
	}
}
