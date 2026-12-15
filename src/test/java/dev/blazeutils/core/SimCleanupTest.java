package dev.blazeutils.core;

import dev.blazeutils.config.RecordStore;
import dev.blazeutils.core.model.Tier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SimCleanupTest {
	private static RecordStore.RunEntry entry(long[] ends, String drop, String area) {
		var e = new RecordStore.RunEntry();
		e.tier = "IV";
		e.outcome = "KILLED";
		e.segmentEnds = ends;
		e.drops = new java.util.ArrayList<>(drop == null ? List.of() : List.of(drop));
		e.area = area;
		return e;
	}

	private static final long[] SIM = {13423, 25088, 29070, 40224, 40224, 54669};

	@Test
	void detectsSimulatedRunsOnly() {
		assertTrue(RecordStore.looksLikeOldSim(entry(SIM, "1x Bundle of Magma Arrows", "")));
		// halbes Tempo, gleiche Form
		long[] slow = new long[SIM.length];
		for (int i = 0; i < SIM.length; i++) slow[i] = SIM[i] * 2;
		assertTrue(RecordStore.looksLikeOldSim(entry(slow, "1x Bundle of Magma Arrows", "")));
		// echter Run: anderes Gebiet / anderer Drop / andere Form
		assertFalse(RecordStore.looksLikeOldSim(entry(SIM, "1x Bundle of Magma Arrows", "Smoldering Tomb")));
		assertFalse(RecordStore.looksLikeOldSim(entry(SIM, "2x Enchanted Blaze Powder", "")));
		assertFalse(RecordStore.looksLikeOldSim(entry(new long[]{20000, 30000, 33000, 38000, 41000, 45000}, "1x Bundle of Magma Arrows", "")));
	}

	@Test
	void removesSimsAndRecomputesPb() {
		var s = new RecordStore();
		int n = Tier.IV.segmentNames().size();
		assertEquals(SIM.length, n, "Sim-Form passt nicht mehr zur Abschnittszahl");
		long[] real = {30000, 50000, 55000, 62000, 66000, 70000};
		var r = entry(real, "2x Enchanted Blaze Powder", "Smoldering Tomb");
		s.history.add(r);
		s.forTier(Tier.IV).add(real);
		s.history.add(entry(SIM, "1x Bundle of Magma Arrows", ""));
		s.forTier(Tier.IV).add(SIM); // Sim hatte die PB
		s.ghosts.put("IV", new dev.blazeutils.core.splits.Ghost());
		assertEquals(54669, s.forTier(Tier.IV).pbTotal());
		assertEquals(1, s.removeOldSims(false));
		assertEquals(1, s.history.size());
		assertEquals(70000, s.forTier(Tier.IV).pbTotal());
		assertFalse(s.ghosts.containsKey("IV"));
		assertTrue(s.simCleanupDone);
		assertEquals(0, s.removeOldSims(false));
	}
}
