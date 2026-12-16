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
		assertTrue(SoundBoard.PRESETS.containsKey("Funny"));
	}

	@Test
	void catalogHasNoDuplicates() {
		var seen = new HashSet<String>();
		for (var s : SoundBoard.CATALOG) assertTrue(seen.add(s.id()), s.id());
		assertEquals("Off", SoundBoard.CATALOG.get(0).name());
	}

	@Test
	void applyWritesAllEvents() {
		Map<String, String> ids = new HashMap<>();
		Map<String, Float> pitch = new HashMap<>(), vol = new HashMap<>();
		assertTrue(SoundBoard.apply("Funny", ids, pitch, vol));
		assertEquals("minecraft:entity.goat.screaming.ambient", ids.get("rare"));
		assertEquals(5, ids.size());
		assertFalse(SoundBoard.apply("Gibtsnicht", ids, pitch, vol));
	}

	@Test
	void stepWrapsAndHandlesCustomIds() {
		assertEquals("Off", SoundBoard.step(SoundBoard.CATALOG.get(SoundBoard.CATALOG.size() - 1).id(), 1).name());
		assertEquals(SoundBoard.CATALOG.get(SoundBoard.CATALOG.size() - 1), SoundBoard.step("", -1));
		assertEquals("Off", SoundBoard.step("minecraft:entity.cat.ambient", 1).name());
		assertEquals("custom: entity.cat.ambient", SoundBoard.nameOf("entity.cat.ambient"));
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
		assertEquals(3.0f, SoundBoard.stepVolume(0.25f, -1));
		assertEquals(5.0f, SoundBoard.stepMasterVolume(4.0f, 1));
		assertEquals(0.25f, SoundBoard.stepMasterVolume(5.0f, 1), "läuft rundherum");
	}

	@Test
	void loudSoundsAreStacked() {
		assertEquals(0, SoundBoard.stack(0).length);
		assertArrayEquals(new float[]{0.8f}, SoundBoard.stack(0.8f));
		assertArrayEquals(new float[]{1f, 1f}, SoundBoard.stack(2.0f));
		assertArrayEquals(new float[]{0.875f, 0.875f, 0.875f, 0.875f}, SoundBoard.stack(3.5f));
		assertEquals(SoundBoard.MAX_STACK, SoundBoard.stack(15f).length);
		for (float v : SoundBoard.stack(15f)) assertEquals(1f, v);
	}
}
