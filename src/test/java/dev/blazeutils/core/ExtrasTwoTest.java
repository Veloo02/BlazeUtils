package dev.blazeutils.core;

import com.google.gson.GsonBuilder;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.FullBackup;
import dev.blazeutils.config.RecordStore;
import dev.blazeutils.core.rules.ModCompat;
import dev.blazeutils.core.text.Fmt;
import dev.blazeutils.core.text.ShareText;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** P7 Mod-Hinweise, F4 Teilen, Q1 Komplett-Export. */
class ExtrasTwoTest {

	@Test
	void detectsInstalledMods() {
		Set<String> loaded = Set.of("skyhanni", "fabric-api", "blazeslayerhelper");
		var mods = ModCompat.installed(loaded::contains);
		assertEquals(2, mods.size());
		assertEquals("SkyHanni", mods.get(0).name());
		assertEquals("skyhanni;blazeslayerhelper;", ModCompat.key(mods));
		assertTrue(ModCompat.hint(mods.get(1)).startsWith("BlazeOverlay ist auch installiert"));
		assertTrue(ModCompat.installed(id -> false).isEmpty());
	}

	@Test
	void shareTextLikeTheSpec() {
		String s = ShareText.build(4, 185_800, true, 18.2, 4_200_000, false);
		assertEquals("Inferno T4: " + Fmt.time(185_800) + " (PB) · 18 Bosse/h · " + Fmt.shortNumber(4_200_000, false) + "/h", s);
	}

	@Test
	void shareTextLeavesOutUnknownParts() {
		assertEquals("Inferno", ShareText.build(0, -1, false, 0, Double.NaN, false));
		assertEquals("Inferno T2 · 30 Bosse/h", ShareText.build(2, -1, false, 30, Double.NaN, true));
	}

	@Test
	void fullBackupRoundTrip() {
		var gson = new GsonBuilder().create();
		FullBackup b = new FullBackup();
		b.config = BlazeConfig.defaults();
		b.config.sessionGoal = 25;
		b.records = new RecordStore();
		b.records.slayerLevel = 7;
		b.records.forTier(dev.blazeutils.core.model.Tier.IV).add(new long[]{30_000, 60_000, 70_000, 90_000, 100_000, 140_000});
		FullBackup back = gson.fromJson(gson.toJson(b), FullBackup.class);
		assertTrue(back.valid());
		assertEquals(25, back.config.sessionGoal);
		assertEquals(7, back.records.slayerLevel);
		assertEquals(140_000, back.records.forTier(dev.blazeutils.core.model.Tier.IV).pbTotal());
		assertEquals(30_000, back.records.forTier(dev.blazeutils.core.model.Tier.IV).pbSpawn);
	}

	@Test
	void backupFromNewerVersionIsRejected() {
		FullBackup b = new FullBackup();
		b.config = BlazeConfig.defaults();
		b.records = new RecordStore();
		b.version = FullBackup.VERSION + 1;
		assertFalse(b.valid());
		b.version = FullBackup.VERSION;
		b.records = null;
		assertFalse(b.valid());
	}
}
