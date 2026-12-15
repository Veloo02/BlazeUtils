package dev.blazeutils.core;

import dev.blazeutils.core.color.ColorMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ColorMathTest {

	@Test
	void hsvRoundTrip() {
		for (int c : new int[]{0xFFFF6A1A, 0xFF4ADE80, 0xFF000000, 0xFFFFFFFF, 0xFF60A5FA, 0xFF808080}) {
			float[] h = ColorMath.toHsv(c);
			int back = ColorMath.hsv(h[0], h[1], h[2], 255);
			assertEquals(c, back, Integer.toHexString(c));
		}
		assertEquals(0xFFFF0000, ColorMath.hsv(0, 1, 1, 255));
		assertEquals(0xFF00FF00, ColorMath.hsv(120, 1, 1, 255));
		assertEquals(0x800000FF, ColorMath.hsv(240, 1, 1, 128));
	}

	@Test
	void hexParseAndFormat() {
		assertEquals(0xFFFF6A1A, ColorMath.parseHex("#ff6a1a"));
		assertEquals(0xFFFFFFFF, ColorMath.parseHex("fff"));
		assertEquals(0x80112233, ColorMath.parseHex("#80112233"));
		assertNull(ColorMath.parseHex("#12"));
		assertNull(ColorMath.parseHex("zzzzzz"));
		assertEquals("#FF6A1A", ColorMath.hex(0xFFFF6A1A));
		assertEquals("#80112233", ColorMath.hex(0x80112233));
	}

	@Test
	void darken() {
		assertEquals(0xFF803505, ColorMath.darken(0xFFFF6A0A, 0.5f));
	}

	@Test
	void contrast() {
		assertEquals(21.0, ColorMath.contrast(0xFFFFFFFF, 0xFF000000), 0.01);
		assertEquals(1.0, ColorMath.contrast(0xFF808080, 0xFF808080), 1e-9);
		assertTrue(ColorMath.contrast(0xFFF4F4F5, 0xFF0F0F11) > 4.5); // Standardtext auf Panel
		assertTrue(ColorMath.contrast(0xFF1E1E24, 0xFF0F0F11) < 4.5); // Dunkelgrau auf Panel
	}
}
