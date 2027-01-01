package dev.blazeutils.core.attributes;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** U3: Fusion-Rezepte aus der Jar und aus dem Netz. */
class FusionBookTest {
	/** Die echte Datei, die in der Jar liegt. */
	static FusionBook bundled() {
		try {
			return FusionBook.parseText(Files.readAllLines(Path.of("src/main/resources/assets/blazeutils/fusions.txt")));
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	@Test
	void bundledData() {
		FusionBook book = bundled();
		assertEquals(326, book.shards().size(), "325 Attribute und Chameleon");
		assertEquals(132_314, book.recipeCount());
		var molthorn = book.shard("L42");
		assertEquals("Molthorn", molthorn.name());
		assertEquals(List.of(new FusionBook.Recipe(book.shard("L36"), book.shard("L39"), 2)), book.recipes(molthorn));
		assertEquals("Jormung", book.shard("L36").name());
		assertEquals("Etherdrake", book.shard("L39").name());
		assertEquals(5, book.shard("L36").fuseAmount());
		assertEquals(1, book.shard("L4").fuseAmount(), "Chameleon");
		assertEquals(List.of(), book.recipes(book.shard("L4")));
		assertEquals(5, book.shards().stream().map(FusionBook.Shard::rarity).distinct().count());
	}

	/** Die Bazaar-ID passt nicht immer zum Namen. Kontrollfälle vom Nutzer. */
	@Test
	void bazaarIds() {
		FusionBook book = bundled();
		for (var s : book.shards()) {
			if (s.name().equals("Loch Emperor")) assertEquals("SHARD_SEA_EMPEROR", s.bazaarId());
			if (s.name().equals("Seashine")) assertEquals("SHARD_SEA_SHINE", s.bazaarId());
			if (s.name().equals("Inferno Demonlord")) assertEquals("SHARD_BURNINGSOUL", s.bazaarId());
			assertTrue(s.bazaarId().startsWith("SHARD_"), s.id());
		}
		assertEquals(326, book.shards().stream().map(FusionBook.Shard::bazaarId).distinct().count());
	}

	@Test
	void bazaarCommand() {
		FusionBook book = bundled();
		assertEquals("/bz Loch Emperor Shard", book.shard("E20").bazaarCommand());
		for (var s : book.shards()) assertEquals("/bz " + s.name() + " Shard", s.bazaarCommand());
		var strange = new FusionBook.Shard(0, "C1", "A§c/B\n;C", 2, "SHARD_A");
		assertEquals("/bz AcBC Shard", strange.bazaarCommand());
	}

	@Test
	void textAndJsonSayTheSame() {
		FusionBook text = FusionBook.parseText(List.of("# Kommentar", "", "C1 2 SHARD_GROVE Grove", "C2 2 SHARD_MIST Mist", "C3 5 SHARD_BIG_ONE Big One",
				"C1 2 C2-3 + C3", "C1 1 C2 + C1 C3"));
		FusionBook json = FusionBook.parseJson("""
				{"recipes": {"C1": {"2": [["C2","C3"],["C3","C3"]], "1": [["C2","C1"],["C2","C3"]]}},
				 "shards": {"C1": {"name":"Grove","family":"Elemental","rarity":"common","fuse_amount":2,"internal_id":"SHARD_GROVE"},
				            "C2": {"name":"Mist","fuse_amount":2,"internal_id":"SHARD_MIST"},
				            "C3": {"name":"Big One","fuse_amount":5,"internal_id":"SHARD_BIG_ONE"}}}""");
		assertEquals(text.shards(), json.shards());
		assertEquals(text.recipes(text.shard("C1")), json.recipes(json.shard("C1")));
		assertEquals(4, json.recipeCount());
		assertEquals("Big One", text.shard("C3").name());
	}

	/** Heruntergeladene Rezepte dürfen mehr werden, aber nicht plötzlich fehlen. */
	@Test
	void halfEmptyDownloadsAreRefused() {
		List<String> lines = List.of("C1 2 SHARD_A A", "C2 2 SHARD_B B", "C3 2 SHARD_C C", "C4 2 SHARD_D D", "C1 2 C2-4 + C2-4", "C2 1 C4 + C4");
		FusionBook old = FusionBook.parseText(lines);
		assertEquals(10, old.recipeCount());
		assertTrue(old.canReplace(old));
		assertTrue(FusionBook.parseText(lines.subList(0, 5)).canReplace(old), "ein Rezept abgeschafft");
		assertFalse(FusionBook.parseText(lines.subList(0, 4)).canReplace(old), "keine Rezepte");
		assertFalse(FusionBook.parseText(List.of("C2 2 SHARD_B B", "C3 2 SHARD_C C", "C4 2 SHARD_D D", "C2 1 C2-4 + C2-4", "C3 1 C2-4 + C2-4")).canReplace(old), "ein Shard fehlt");
	}

	@Test
	void brokenDataIsRefused() {
		String shard = "\"shards\": {\"C1\": {\"name\":\"Grove\",\"fuse_amount\":2,\"internal_id\":\"SHARD_GROVE\"}}";
		for (String json : List.of("", "[]", "<html>", "{}", "{" + shard + "}",
				"{" + shard + ", \"recipes\": {\"C1\": {\"2\": [[\"C1\"]]}}}",
				"{" + shard + ", \"recipes\": {\"C1\": {\"2\": [[\"C1\",\"C9\"]]}}}",
				"{" + shard + ", \"recipes\": {\"C1\": {\"0\": [[\"C1\",\"C1\"]]}}}",
				"{\"shards\": {\"C1\": {\"name\":\"Grove\"}}, \"recipes\": {}}"))
			assertThrows(IllegalArgumentException.class, () -> FusionBook.parseJson(json), json);
	}
}
