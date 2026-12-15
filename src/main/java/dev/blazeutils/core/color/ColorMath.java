package dev.blazeutils.core.color;

import java.util.Locale;

/** Farb-Umrechnung für den Farbwähler: HSV ↔ ARGB, Hex-Texte. Reines Java, getestet. */
public final class ColorMath {
	private ColorMath() {
	}

	/** h 0..360, s/v 0..1, a 0..255 → ARGB. */
	public static int hsv(float h, float s, float v, int alpha) {
		h = ((h % 360) + 360) % 360;
		s = clamp01(s);
		v = clamp01(v);
		float c = v * s;
		float x = c * (1 - Math.abs((h / 60f) % 2 - 1));
		float m = v - c;
		float r, g, b;
		if (h < 60) { r = c; g = x; b = 0; }
		else if (h < 120) { r = x; g = c; b = 0; }
		else if (h < 180) { r = 0; g = c; b = x; }
		else if (h < 240) { r = 0; g = x; b = c; }
		else if (h < 300) { r = x; g = 0; b = c; }
		else { r = c; g = 0; b = x; }
		int ri = Math.round((r + m) * 255), gi = Math.round((g + m) * 255), bi = Math.round((b + m) * 255);
		return (Math.max(0, Math.min(255, alpha)) << 24) | (ri << 16) | (gi << 8) | bi;
	}

	/** ARGB → {h 0..360, s 0..1, v 0..1}. */
	public static float[] toHsv(int argb) {
		float r = ((argb >> 16) & 0xFF) / 255f, g = ((argb >> 8) & 0xFF) / 255f, b = (argb & 0xFF) / 255f;
		float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
		float d = max - min;
		float h;
		if (d == 0) h = 0;
		else if (max == r) h = 60 * (((g - b) / d) % 6);
		else if (max == g) h = 60 * ((b - r) / d + 2);
		else h = 60 * ((r - g) / d + 4);
		if (h < 0) h += 360;
		return new float[]{h, max == 0 ? 0 : d / max, max};
	}

	public static int alpha(int argb) {
		return (argb >>> 24) & 0xFF;
	}

	/** „#FF6A1A“ (ohne Alpha) bzw. „#80FF6A1A“ mit Alpha < 255. */
	public static String hex(int argb) {
		int a = alpha(argb);
		return a == 255 ? String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF) : String.format(Locale.ROOT, "#%08X", argb);
	}

	/** Liest „#RGB“, „#RRGGBB“, „#AARRGGBB“ (Raute optional). Ungültig → null. */
	public static Integer parseHex(String s) {
		if (s == null) return null;
		String t = s.strip();
		if (t.startsWith("#")) t = t.substring(1);
		if (t.startsWith("0x") || t.startsWith("0X")) t = t.substring(2);
		if (!t.matches("[0-9a-fA-F]+")) return null;
		try {
			return switch (t.length()) {
				case 3 -> {
					int r = Integer.parseInt(t.substring(0, 1), 16), g = Integer.parseInt(t.substring(1, 2), 16), b = Integer.parseInt(t.substring(2, 3), 16);
					yield 0xFF000000 | (r * 17 << 16) | (g * 17 << 8) | b * 17;
				}
				case 6 -> 0xFF000000 | Integer.parseInt(t, 16);
				case 8 -> (int) Long.parseLong(t, 16);
				default -> null;
			};
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** Dunklere Variante (z. B. Akzent → gedimmter Akzent für Schalter-Hintergründe). */
	public static int darken(int argb, float factor) {
		int r = Math.round(((argb >> 16) & 0xFF) * factor), g = Math.round(((argb >> 8) & 0xFF) * factor), b = Math.round((argb & 0xFF) * factor);
		return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
	}

	/** O8: Kontrastverhältnis nach WCAG (1 … 21), Alpha wird ignoriert. */
	public static double contrast(int a, int b) {
		double la = luminance(a), lb = luminance(b);
		return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
	}

	/** Relative Helligkeit (WCAG 2), 0 = schwarz, 1 = weiß. */
	public static double luminance(int argb) {
		return 0.2126 * channel((argb >> 16) & 0xFF) + 0.7152 * channel((argb >> 8) & 0xFF) + 0.0722 * channel(argb & 0xFF);
	}

	private static double channel(int c) {
		double v = c / 255.0;
		return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
	}

	private static float clamp01(float f) {
		return Math.max(0, Math.min(1, f));
	}
}
