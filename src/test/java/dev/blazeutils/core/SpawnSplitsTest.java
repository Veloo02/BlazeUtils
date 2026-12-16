package dev.blazeutils.core;

import dev.blazeutils.core.state.SpawnSplits;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpawnSplitsTest {
	@Test
	void minibossPossibleAfterGap() {
		SpawnSplits s = new SpawnSplits();
		assertFalse(s.minibossPossible(4), "ohne Fortschritt nicht");
		s.onProgress(0.20);
		assertTrue(s.minibossPossible(4));
		assertFalse(s.minibossPossible(2), "erst ab T3");
		s.onMiniboss();
		s.onProgress(0.30);
		assertFalse(s.minibossPossible(4), "nach Miniboss erst wieder nach 19 %");
		s.onProgress(0.40);
		assertTrue(s.minibossPossible(4));
	}
}
