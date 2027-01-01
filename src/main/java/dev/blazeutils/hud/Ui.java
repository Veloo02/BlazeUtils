package dev.blazeutils.hud;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Zeichenhelfer (N2). Alle HUDs und Menüs zeichnen nur hierüber → Design an einer Stelle änderbar. */
public final class Ui {
	/** Schatten für text…-Helfer; wird pro HUD-Element aus dessen Einstellungen gesetzt. */
	public static boolean shadow = true;

	private Ui() {
	}

	/** Text mit Skalierung; Minimal-Stil = immer mit Minecraft-Schatten. */
	public static void text(GuiGraphicsExtractor g, Font font, String s, float x, float y, float scale, int color, boolean shadow) {
		if (scale == 1f) {
			g.text(font, s, Math.round(x), Math.round(y), color, shadow);
			return;
		}
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.text(font, s, 0, 0, color, shadow);
		g.pose().popMatrix();
	}

	public static void textRight(GuiGraphicsExtractor g, Font font, String s, float rightX, float y, float scale, int color) {
		text(g, font, s, rightX - font.width(s) * scale, y, scale, color, shadow);
	}

	public static void textCentered(GuiGraphicsExtractor g, Font font, String s, float centerX, float y, float scale, int color) {
		text(g, font, s, centerX - font.width(s) * scale / 2f, y, scale, color, shadow);
	}

	/** 1-px-Haarlinie. */
	public static void hair(GuiGraphicsExtractor g, int x1, int x2, int y, int color) {
		g.fill(x1, y, x2, y + 1, color);
	}

	/** Rechteck mit „pixel-runden“ Ecken (Eckpixel ausgespart). */
	public static void pixelRect(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
		if ((color >>> 24) == 0) return;
		g.fill(x1 + 1, y1, x2 - 1, y2, color);
		g.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
		g.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
	}

	/** Kasten mit Haarlinie, Eckpixel ausgespart. */
	public static void box(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int fill, int line) {
		g.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, fill);
		g.fill(x1 + 1, y1, x2 - 1, y1 + 1, line);
		g.fill(x1 + 1, y2 - 1, x2 - 1, y2, line);
		g.fill(x1, y1 + 1, x1 + 1, y2 - 1, line);
		g.fill(x2 - 1, y1 + 1, x2, y2 - 1, line);
	}

	/** Nur der Rahmen, mit Ecken. */
	public static void frame(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
		g.fill(x1, y1, x2, y1 + 1, color);
		g.fill(x1, y2 - 1, x2, y2, color);
		g.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
		g.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
	}

	private static final int[] HALO = {0x48, 0x2A, 0x16, 0x0A};

	/** Leuchtender Rahmen. Der Schein liegt {@code reach} Pixel weit außen herum (höchstens 4). */
	public static void neon(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color, int reach) {
		for (int i = 0; i < reach; i++) frame(g, x1 - 1 - i, y1 - 1 - i, x2 + 1 + i, y2 + 1 + i, Theme.alpha(color, HALO[i]));
		frame(g, x1, y1, x2, y2, Theme.light(color, .4f));
	}

	/** Text, der in diese Breite passt, notfalls mit „…“ am Ende. */
	public static String cut(Font font, String s, int width) {
		return font.width(s) <= width ? s : font.plainSubstrByWidth(s, Math.max(0, width - font.width("…"))) + "…";
	}

	/** Haarlinien-Balken (Minimal-Stil): Spur + Füllung, optionale Marker (Anteile 0..1). */
	public static void hairBar(GuiGraphicsExtractor g, int x, int y, int width, double fraction, int fill, double... markers) {
		g.fill(x, y, x + width, y + 1, Theme.HAIR_TRACK);
		int w = (int) Math.round(width * Math.max(0, Math.min(1, fraction)));
		g.fill(x, y, x + w, y + 1, fill);
		for (double m : markers) {
			int mx = x + (int) Math.round(width * m);
			g.fill(mx, y - 1, mx + 1, y + 2, Theme.TEXT_3);
		}
	}

	/** Segment-Striche (Attunement-Treffer): {@code done} von {@code total} gefüllt. */
	public static void dots(GuiGraphicsExtractor g, int centerX, int y, int total, int done, int color) {
		int w = total * 3 + (total - 1) * 2;
		int x = centerX - w / 2;
		for (int i = 0; i < total; i++) {
			g.fill(x, y, x + 3, y + 1, i < done ? color : Theme.HAIR_TRACK);
			x += 5;
		}
	}

	public static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
		return mx >= x1 && mx < x2 && my >= y1 && my < y2;
	}
}
