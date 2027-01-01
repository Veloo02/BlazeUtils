package dev.blazeutils.hud;

/** Farb-Tokens aus docs/DESIGN.md („Obsidian“, Standard-Stil Minimal). ARGB – Alpha immer mitgeben. */
public final class Theme {
	private Theme() {
	}

	// Flächen (Menü)
	public static final int BG_BASE = 0xF20A0A0B;
	public static final int BG_RAISED = 0xFF17171A;
	public static final int BG_HOVER = 0xFF1E1E22;
	public static final int BG_INPUT = 0xFF0C0C0E;
	public static final int LINE = 0xFF222226;
	public static final int LINE_STRONG = 0xFF2F2F35;
	public static final int TOOLTIP_BG = 0xFF101012;
	public static final int TOOLTIP_LINE = 0xFF3A3A40;
	/** Haarlinie im Minimal-HUD (Weiß 14 %). */
	public static final int HAIR = 0x24FFFFFF;
	public static final int HAIR_TRACK = 0x2EFFFFFF;

	// Text
	public static int TEXT = 0xFFF4F4F5;
	public static int TEXT_2 = 0xFFB4B4BC;
	/** Nicht final: O3 (hoher Kontrast) hebt gedämpften Text an. */
	public static int TEXT_3 = 0xFF7C7C86;

	/** O3: hoher Kontrast an/aus. */
	public static void applyContrast(boolean high) {
		TEXT_3 = high ? 0xFFB4B4BC : 0xFF7C7C86;
	}
	public static final int TEXT_OFF = 0xFF45454C;

	// Akzent & Status
	public static int ACCENT = 0xFFFF6A1A;
	public static int ACCENT_DIM = 0xFF3A1A0A;
	/** Nicht final: O1 tauscht sie für Farbenblind-Modi aus ({@link #applyPalette}). */
	public static int GOOD = 0xFF4ADE80;
	public static int BAD = 0xFFF87171;

	public static final String[] PALETTES = {"Standard", "Red-green deficiency", "Blue-yellow deficiency"};

	/** O1: 0 = grün/rot, 1 = blau/orange (Deuteranopie/Protanopie), 2 = grün/pink (Tritanopie). */
	public static void applyPalette(int mode) {
		switch (Math.floorMod(mode, PALETTES.length)) {
			case 1 -> {
				GOOD = 0xFF60A5FA;
				BAD = 0xFFFB923C;
			}
			case 2 -> {
				GOOD = 0xFF4ADE80;
				BAD = 0xFFF472B6;
			}
			default -> {
				GOOD = 0xFF4ADE80;
				BAD = 0xFFF87171;
			}
		}
	}
	public static int WARN = 0xFFFBBF24;
	public static int GOLD = 0xFFFACC15;
	public static int INFO = 0xFF60A5FA;

	/** Panel-Hintergrund mit einstellbarer Deckkraft (0 = Minimal-Stil ohne Kasten). */
	public static int panel(int alpha) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | (PANEL_RGB & 0xFFFFFF);
	}

	/** Grundfarbe der Panel-Hintergründe (ohne Alpha). */
	public static int PANEL_RGB = 0x0F0F11;

	/** Frei einstellbare HUD-Farben: Schlüssel, Name, Standardwert. */
	public static final String[][] CUSTOM = {
			{"accent", "Accent (titles, bars, toggles)"},
			{"text", "Text"},
			{"text2", "Secondary text"},
			{"good", "Good (faster, correct)"},
			{"bad", "Bad (slower, wrong)"},
			{"warn", "Warning"},
			{"gold", "Gold (PB, rare drops)"},
			{"panel", "Panel background"},
	};

	public static int defaultColor(String key) {
		return switch (key) {
			case "accent" -> 0xFFFF6A1A;
			case "text" -> 0xFFF4F4F5;
			case "text2" -> 0xFFB4B4BC;
			case "good" -> 0xFF4ADE80;
			case "bad" -> 0xFFF87171;
			case "warn" -> 0xFFFBBF24;
			case "gold" -> 0xFFFACC15;
			case "panel" -> 0xFF0F0F11;
			default -> 0xFFFFFFFF;
		};
	}

	/** Fertige Farb-Vorlagen: Name → Farben (fehlende Schlüssel = Standard). */
	public static final java.util.Map<String, java.util.Map<String, Integer>> PRESETS = new java.util.LinkedHashMap<>();

	static {
		PRESETS.put("Standard", java.util.Map.of());
		PRESETS.put("SkyHanni style", java.util.Map.of("accent", 0xFF55FFFF, "text", 0xFFE0E0E0, "text2", 0xFFA0A0A0, "panel", 0xFF202026,
				"good", 0xFF55FF55, "bad", 0xFFFF5555, "gold", 0xFFFFAA00, "warn", 0xFFFFFF55));
		PRESETS.put("Ice", java.util.Map.of("accent", 0xFF60A5FA, "text", 0xFFEFF6FF, "text2", 0xFF9FB4CC, "panel", 0xFF0B1220));
		PRESETS.put("Purple", java.util.Map.of("accent", 0xFFC084FC, "text", 0xFFF5F3FF, "text2", 0xFFB8A9D9, "panel", 0xFF140F1F));
		PRESETS.put("Emerald", java.util.Map.of("accent", 0xFF34D399, "text", 0xFFECFDF5, "text2", 0xFFA7C4B8, "panel", 0xFF0A1410));
		PRESETS.put("Inferno", java.util.Map.of("accent", 0xFFF87171, "text", 0xFFFFF1F2, "text2", 0xFFD4A5A5, "panel", 0xFF1A0A0A, "gold", 0xFFFDBA74));
		PRESETS.put("Classic (Minecraft)", java.util.Map.of("accent", 0xFFFFAA00, "text", 0xFFFFFFFF, "text2", 0xFFAAAAAA, "panel", 0xFF000000,
				"good", 0xFF55FF55, "bad", 0xFFFF5555, "gold", 0xFFFFFF55, "warn", 0xFFFFAA00));
	}

	/** Aktuell wirksame Farbe eines Schlüssels. */
	public static int current(String key) {
		return switch (key) {
			case "accent" -> ACCENT;
			case "text" -> TEXT;
			case "text2" -> TEXT_2;
			case "good" -> GOOD;
			case "bad" -> BAD;
			case "warn" -> WARN;
			case "gold" -> GOLD;
			case "panel" -> 0xFF000000 | PANEL_RGB;
			default -> 0xFFFFFFFF;
		};
	}

	/** Alles anwenden: Farbenblind-Palette (O1), Kontrast (O3), danach eigene Farben. */
	public static void apply(int palette, boolean highContrast, java.util.Map<String, Integer> custom) {
		ACCENT = defaultColor("accent");
		TEXT = defaultColor("text");
		TEXT_2 = defaultColor("text2");
		WARN = defaultColor("warn");
		GOLD = defaultColor("gold");
		PANEL_RGB = defaultColor("panel") & 0xFFFFFF;
		applyPalette(palette);
		applyContrast(highContrast);
		if (custom != null) {
			for (var e : custom.entrySet()) {
				Integer v = e.getValue();
				if (v == null) continue;
				int c = v | 0xFF000000;
				switch (e.getKey()) {
					case "accent" -> ACCENT = c;
					case "text" -> TEXT = c;
					case "text2" -> TEXT_2 = c;
					case "good" -> GOOD = c;
					case "bad" -> BAD = c;
					case "warn" -> WARN = c;
					case "gold" -> GOLD = c;
					case "panel" -> PANEL_RGB = c & 0xFFFFFF;
					default -> {
					}
				}
			}
		}
		ACCENT_DIM = dev.blazeutils.core.color.ColorMath.darken(ACCENT, 0.23f);
	}

	/** Dieselbe Farbe mit dieser Deckkraft (0 bis 255). */
	public static int alpha(int color, int alpha) {
		return color & 0xFFFFFF | alpha << 24;
	}

	/** Heller Richtung Weiß, 0 = unverändert, 1 = weiß. Die Deckkraft bleibt. */
	public static int light(int color, float by) {
		int out = color & 0xFF000000;
		for (int shift = 0; shift <= 16; shift += 8) {
			int c = color >> shift & 0xFF;
			out |= Math.round(c + (255 - c) * by) << shift;
		}
		return out;
	}

	public static int withAlpha(int argb, float alpha) {
		int a = Math.round(((argb >>> 24) & 0xFF) * Math.max(0, Math.min(1, alpha)));
		return (a << 24) | (argb & 0xFFFFFF);
	}
}
