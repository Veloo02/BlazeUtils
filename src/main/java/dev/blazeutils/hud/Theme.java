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
	/** Haarlinie im Minimal-HUD (Weiß 14 %). */
	public static final int HAIR = 0x24FFFFFF;
	public static final int HAIR_TRACK = 0x2EFFFFFF;

	// Text
	public static final int TEXT = 0xFFF4F4F5;
	public static final int TEXT_2 = 0xFFB4B4BC;
	/** Nicht final: O3 (hoher Kontrast) hebt gedämpften Text an. */
	public static int TEXT_3 = 0xFF7C7C86;

	/** O3: hoher Kontrast an/aus. */
	public static void applyContrast(boolean high) {
		TEXT_3 = high ? 0xFFB4B4BC : 0xFF7C7C86;
	}
	public static final int TEXT_OFF = 0xFF45454C;

	// Akzent & Status
	public static final int ACCENT = 0xFFFF6A1A;
	public static final int ACCENT_DIM = 0xFF3A1A0A;
	/** Nicht final: O1 tauscht sie für Farbenblind-Modi aus ({@link #applyPalette}). */
	public static int GOOD = 0xFF4ADE80;
	public static int BAD = 0xFFF87171;

	public static final String[] PALETTES = {"Standard", "Rot-Grün-Schwäche", "Blau-Gelb-Schwäche"};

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
	public static final int WARN = 0xFFFBBF24;
	public static final int GOLD = 0xFFFACC15;
	public static final int INFO = 0xFF60A5FA;

	/** Panel-Hintergrund mit einstellbarer Deckkraft (0 = Minimal-Stil ohne Kasten). */
	public static int panel(int alpha) {
		return (Math.max(0, Math.min(255, alpha)) << 24) | 0x0F0F11;
	}

	public static int withAlpha(int argb, float alpha) {
		int a = Math.round(((argb >>> 24) & 0xFF) * Math.max(0, Math.min(1, alpha)));
		return (a << 24) | (argb & 0xFFFFFF);
	}
}
