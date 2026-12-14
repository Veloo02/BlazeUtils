package dev.blazeutils.core;

import dev.blazeutils.core.sound.SoundBoard;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Töne frei einstellbar, Vorlagen. */
class SoundBoardTest {

	@Test
	void everyPresetCoversEveryEventWithValidIds() {
		for (var p : SoundBoard.PRESETS.entrySet()) {
			assertEquals(SoundBoard.Event.values().length, p.getValue().size(), p.getKey());
			for (var s : p.getValue().values()) {
				assertTrue(SoundBoard.validId(s.id()), s.id());
				assertTrue(s.pitch() >= 0.5f && s.pitch() <= 2.0f);
			}
		}
		assertTrue(SoundBoard.PRESETS.containsKey("Lustig"));
	}

	@Test
	void catalogHasNoDuplicates() {
		var seen = new HashSet<String>();
		for (var s : SoundBoard.CATALOG) assertTrue(seen.add(s.id()), s.id());
		assertEquals("Aus", SoundBoard.CATALOG.get(0).name());
	}

	@Test
	void applyWritesAllEvents() {
		Map<String, String> ids = new HashMap<>();
		Map<String, Float> pitch = new HashMap<>(), vol = new HashMap<>();
		assertTrue(SoundBoard.apply("Lustig", ids, pitch, vol));
		assertEquals("minecraft:entity.goat.screaming.ambient", ids.get("rare"));
		assertEquals(5, ids.size());
		assertFalse(SoundBoard.apply("Gibtsnicht", ids, pitch, vol));
	}

	@Test
	void stepWrapsAndHandlesCustomIds() {
		assertEquals("Aus", SoundBoard.step(SoundBoard.CATALOG.get(SoundBoard.CATALOG.size() - 1).id(), 1).name());
		assertEquals(SoundBoard.CATALOG.get(SoundBoard.CATALOG.size() - 1), SoundBoard.step("", -1));
		assertEquals("Aus", SoundBoard.step("minecraft:entity.cat.ambient", 1).name());
		assertEquals("eigener: entity.cat.ambient", SoundBoard.nameOf("entity.cat.ambient"));
		assertEquals("Pling", SoundBoard.nameOf("block.note_block.pling"));
	}

	@Test
	void normalizeAndValidate() {
		assertEquals("minecraft:entity.cat.ambient", SoundBoard.normalize("  Entity.Cat.Ambient "));
		assertEquals("", SoundBoard.normalize(" "));
		assertTrue(SoundBoard.validId("mymod:boom"));
		assertFalse(SoundBoard.validId("minecraft:bad id!"));
	}

	@Test
	void pitchAndVolumeSteps() {
		assertEquals(1.2f, SoundBoard.stepPitch(1.0f, 1));
		assertEquals(0.5f, SoundBoard.stepPitch(2.0f, 1), "läuft rundherum");
		assertEquals(1.0f, SoundBoard.stepVolume(0.75f, 1));
		assertEquals(1.0f, SoundBoard.stepVolume(0.25f, -1));
	}
}
