package dev.blazeutils.core.attributes;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** U2: Die Bilder aus {@code shards.json} passen zu den Shards aus {@code fusions.txt}. */
class ShardLooksTest {
	@Test
	void everyShardHasAPicture() throws Exception {
		Path assets = Path.of("src/main/resources/assets/blazeutils");
		Map<String, String> looks = new Gson().fromJson(Files.readString(assets.resolve("shards.json")), new TypeToken<Map<String, String>>() {
		}.getType());
		FusionBook book = FusionBook.parseText(Files.readAllLines(assets.resolve("fusions.txt")));
		assertEquals(326, book.shards().size());
		for (FusionBook.Shard s : book.shards()) {
			String look = looks.get(s.id());
			assertNotNull(look, s.name());
			assertTrue(look.matches("[0-9a-f]{50,64}|minecraft:[a-z_]+"), s.name() + ": " + look);
		}
		assertEquals(7, looks.values().stream().filter(l -> l.startsWith("minecraft:")).count());
	}
}
