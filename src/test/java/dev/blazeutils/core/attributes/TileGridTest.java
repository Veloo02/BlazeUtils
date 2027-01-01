package dev.blazeutils.core.attributes;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TileGridTest {
	/** Der Stand des Nutzers: fünf Reihen, die höchstens zwölf Kacheln lang sind. */
	@Test
	void everyRarityInOneLine() {
		TileGrid g = TileGrid.fit(347, 182, List.of(4, 8, 10, 12, 11));
		assertEquals(12, g.columns());
		assertEquals(347, 12 * g.width() + 11 * TileGrid.GAP, .01, "füllt die Zeile");
		assertEquals(36.4, g.height(), .01, "füllt die Höhe");
		assertEquals(36.4, g.height(12), .01);
		assertEquals(74.8, g.height(13), .01, "zwei Zeilen");
	}

	@Test
	void fewTilesAreBig() {
		TileGrid g = TileGrid.fit(347, 198, List.of(12));
		assertEquals(6, g.columns());
		assertTrue(g.width() > 50 && g.height(12) <= 198);
		assertEquals(5, TileGrid.fit(347, 198, List.of(1)).columns(), "eine allein wird nicht riesig");
		assertEquals(5, TileGrid.fit(347, 198, List.of()).columns());
	}

	/** Alle 325 offen: kleinste Kacheln, der Rest scrollt. */
	@Test
	void tooManyTilesStayReadable() {
		TileGrid g = TileGrid.fit(347, 182, List.of(49, 53, 87, 81, 55));
		assertEquals(12, g.columns());
		assertEquals(28, g.height());
		assertEquals(1, TileGrid.fit(20, 10, List.of(3)).columns());
		assertEquals(28, TileGrid.fit(-60, -10, List.of(3)).height(), "winziges Spielfenster");
	}

	@Test
	void fitsWheneverItCan() {
		for (int tiles = 1; tiles <= 24; tiles++) {
			List<Integer> groups = Collections.nCopies(5, tiles / 5 + 1);
			TileGrid g = TileGrid.fit(347, 182, groups);
			float used = 0;
			for (int n : groups) used += g.height(n);
			assertTrue(used <= 182.01, tiles + ": " + g);
		}
	}
}
