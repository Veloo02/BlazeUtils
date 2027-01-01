package dev.blazeutils.core.attributes;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** U1: Attribut-Dump. Titel und Lore wie im Spiel (belegt aus dem Quellcode von SkyHanni und den Item-Daten von NEU). */
class AttributeDumpTest {
	private static final MenuItem GLASS = MenuItem.of(0, "§r ", 1, List.of());

	private final AttributeDump dump = new AttributeDump();
	private int opened;

	private static MenuItem shard(int slot, String name, String... lore) {
		return MenuItem.of(slot, name, 1, List.of(lore));
	}

	private AttributeDump.Menu open(String title, MenuItem... items) {
		return new AttributeDump.Menu(++opened, title, List.of(items));
	}

	/** Menü so viele Ticks offen lassen. */
	private List<AttributeDump.Page> hold(AttributeDump.Menu menu, int ticks) {
		List<AttributeDump.Page> out = new ArrayList<>();
		for (int i = 0; i < ticks; i++) {
			AttributeDump.Page p = dump.tick(menu);
			if (p != null) out.add(p);
		}
		return out;
	}

	@Test
	void titles() {
		assertEquals(new MenuTitle("Attribute Menu", 11, 13), MenuTitle.parse("(11/13) Attribute Menu"));
		assertEquals(new MenuTitle("Hunting Box", 0, 0), MenuTitle.parse("Hunting Box"));
		for (String t : List.of("Attribute Menu", "(1/3) Attribute Menu", "(10/13) Hunting Box", "attributes", "Fusion Box", "(1/3) Fusion Box",
				"Shard Fusion", "Confirm Fusion")) assertTrue(MenuTitle.wanted(t), t);
		for (String t : List.of("SkyBlock Menu", "Large Chest", "")) assertFalse(MenuTitle.wanted(t), t);
		for (String t : List.of("Fusion Box", "(1/3) Fusion Box", "Shard Fusion", "Confirm Fusion")) assertTrue(MenuTitle.fusion(t), t);
		for (String t : List.of("(1/3) Attribute Menu", "(10/13) Hunting Box", "(1/3) Oddities ➜ Shards", "")) assertFalse(MenuTitle.fusion(t), t);
	}

	@Test
	void pageTextKeepsBlankLinesAndDropsColors() {
		var pages = hold(open("(1/13) Attribute Menu", GLASS,
				MenuItem.of(10, "§aNature Elemental IV", 1, List.of("§7Grants §a+8❤ Health§7.", "§7", "§7Syphon §b7 §7shards to level up!", "", "§7Enabled: §aYes")),
				MenuItem.of(11, "§fGrove Shard", 64, List.of())), 11);
		assertEquals("""
				=== (1/13) Attribute Menu | Seite 1 ===

				Slot 10 | Nature Elemental IV | Anzahl 1
				  Grants +8❤ Health.

				  Syphon 7 shards to level up!

				  Enabled: Yes

				Slot 11 | Grove Shard | Anzahl 64

				""", pages.getFirst().text());
		assertEquals(2, pages.getFirst().items().size(), "Glasscheibe zählt nicht");
	}

	@Test
	void waitsUntilThePageIsLoaded() {
		var a = shard(10, "Grove Shard");
		var b = shard(11, "Mist Shard");
		assertEquals(List.of(), hold(open("Hunting Box", GLASS), 50), "nur Glas");
		int id = opened;
		assertEquals(List.of(), hold(new AttributeDump.Menu(id, "Hunting Box", List.of(GLASS, a)), 9), "lädt noch");
		var pages = hold(new AttributeDump.Menu(id, "Hunting Box", List.of(GLASS, a, b)), 100);
		assertEquals(1, pages.size());
		assertEquals(List.of(a, b), pages.getFirst().items());
	}

	@Test
	void fastFlippingLosesNothing() {
		assertEquals(List.of(), hold(open("(1/2) Hunting Box", shard(10, "Grove Shard")), 3));
		var second = open("(2/2) Hunting Box", shard(10, "Mist Shard"));
		assertEquals("(1/2) Hunting Box", dump.tick(second).title());
		hold(second, 3);
		var last = dump.tick(null);
		assertEquals("(2/2) Hunting Box", last.title());
		assertEquals("Hunting Box", last.completes());
		assertEquals(2, dump.pages());
	}

	@Test
	void halfLoadedPageIsReportedAsMissing() {
		hold(open("(1/2) Hunting Box", shard(10, "Grove Shard")), 11);
		dump.tick(open("(2/2) Hunting Box", shard(10, "Mist Shard")));
		assertNull(dump.tick(null));
		assertEquals(List.of(new AttributeDump.Progress("Hunting Box", 1, 2, List.of(2))), dump.progress());
	}

	@Test
	void samePageIsWrittenOnce() {
		var grove = shard(10, "Grove Shard", "Owned: 5 Shards");
		assertEquals(1, hold(open("(1/2) Hunting Box", grove), 40).size());
		assertEquals(0, hold(open("(2/2) Hunting Box", grove), 40).size(), "gleicher Inhalt");
		assertEquals(1, hold(open("(1/2) Hunting Box", shard(10, "Grove Shard", "Owned: 4 Shards")), 40).size(), "Inhalt geändert");
		assertEquals(2, dump.pages());
	}

	@Test
	void clickedItemDoesNotWriteThePageAgain() {
		var grove = shard(10, "Grove Shard", "Owned: 5 Shards");
		var next = shard(53, "Next Page");
		var full = open("(1/3) Hunting Box", grove, next);
		assertEquals(1, hold(full, 11).size());
		assertEquals(0, hold(new AttributeDump.Menu(full.id(), full.title(), List.of(grove)), 5).size());
		var second = open("(2/3) Hunting Box", shard(10, "Mist Shard"), next);
		assertNull(dump.tick(second), "nur der angeklickte Pfeil fehlt");
		hold(second, 11);
		var used = new AttributeDump.Menu(second.id(), second.title(), List.of(shard(10, "Mist Shard", "Owned: 4 Shards"), next));
		hold(used, 5);
		assertEquals(used.items(), dump.tick(null).items(), "echte Änderung kurz vor dem Weiterblättern");
	}

	@Test
	void pageNumberFromTheTitleOrCounted() {
		assertEquals(7, hold(open("(7/13) Attribute Menu", shard(10, "A")), 11).getFirst().number());
		assertEquals(1, hold(open("Hunting Box", shard(10, "B")), 11).getFirst().number());
		assertEquals(2, hold(open("Hunting Box", shard(10, "C")), 11).getFirst().number());
	}

	@Test
	void summaryNamesMissingPagesAndOtherMenus() {
		for (int p : new int[]{1, 3, 4, 8}) hold(open("(" + p + "/9) Attribute Menu", shard(10, "Shard " + p)), 11);
		hold(open("(1/2) Attribute Menu", shard(10, "gefiltert")), 11);
		hold(open("Hunting Box", shard(10, "A")), 11);
		dump.other("SkyBlock Menu");
		dump.other("Shard Market");
		dump.other("SkyBlock Menu");
		assertEquals("""
				=== Ende | 6 Seiten ===
				Attribute Menu: 4 von 9 Seiten, es fehlt Seite 2, 5–7, 9
				Hunting Box: 1 Seite
				Andere Menüs (nicht gespeichert): SkyBlock Menu, Shard Market
				""", dump.summary());
	}
}
