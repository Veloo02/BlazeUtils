package dev.blazeutils.hud;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * Zeichenfläche für alles mit eigenen Knöpfen. Sie merkt sich, was im letzten Bild wo anklickbar war und was im Tooltip steht.
 * Jedes Bild beginnt mit {@link #begin} und endet mit {@link #end}.
 */
public final class Canvas {
	/** Zeile mit einem Wert am rechten Rand. */
	public record Line(String left, int leftColor, String right, int rightColor) {
	}

	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {
	}

	public final Font font;
	public GuiGraphicsExtractor g;
	private final List<Hit> hits = new ArrayList<>();
	private final List<Line> tip = new ArrayList<>();
	private float scale = 1;
	private int width, height, mx, my;
	/** Nur dazwischen sieht man gerade etwas und kann es anklicken, der Rest ist weggescrollt. */
	private int clipTop, clipBottom;

	public Canvas(Font font) {
		this.font = font;
	}

	/** @param width Breite und @param height Höhe des Bildschirms, beides schon durch {@code scale} geteilt */
	public void begin(GuiGraphicsExtractor graphics, float scale, int width, int height, int mouseX, int mouseY) {
		g = graphics;
		this.scale = scale;
		this.width = width;
		this.height = height;
		mx = (int) (mouseX / scale);
		my = (int) (mouseY / scale);
		hits.clear();
		tip.clear();
		clip(0, height);
		g.pose().pushMatrix();
		g.pose().scale(scale, scale);
	}

	/** Zeichnet den Tooltip über alles andere. */
	public void end() {
		if (!tip.isEmpty()) {
			int w = 10 + tip.stream().mapToInt(l -> font.width(l.left) + (l.right.isEmpty() ? 0 : 12 + font.width(l.right))).max().orElse(0), h = tip.size() * 11 + 7;
			int x = Math.max(2, mx + 10 + w > width ? mx - 6 - w : mx + 10), y = Math.clamp(my + 8, 2, Math.max(2, height - h - 2));
			g.nextStratum();
			Ui.box(g, x, y, x + w, y + h, Theme.TOOLTIP_BG, Theme.TOOLTIP_LINE);
			lines(tip, x + 5, x + w - 5, y + 4);
		}
		g.pose().popMatrix();
	}

	public void text(String s, int x, int y, int color) {
		Ui.text(g, font, s, x, y, 1, color, true);
	}

	public void textRight(String s, int right, int y, int color) {
		text(s, right - font.width(s), y, color);
	}

	public void lines(List<Line> lines, int x, int right, int y) {
		for (Line l : lines) {
			text(l.left, x, y, l.leftColor);
			if (!l.right.isEmpty()) textRight(l.right, right, y, l.rightColor);
			y += 11;
		}
	}

	/** Zeigt nur noch diesen Ausschnitt. Rundum etwas Luft: Bei krummer Vergrößerung rundet das Spiel sonst den Rahmen am Rand weg. */
	public void cutOff(int x, int y, int right, int bottom) {
		g.enableScissor(x - 2, y - 1, right + 2, bottom + 2);
		clip(y, bottom);
	}

	public void cutOffEnd() {
		g.disableScissor();
		clip(0, height);
	}

	private void clip(int top, int bottom) {
		clipTop = top;
		clipBottom = bottom;
	}

	/** Liegt davon etwas im sichtbaren Ausschnitt? */
	public boolean visible(int y1, int y2) {
		return y2 > clipTop && y1 < clipBottom;
	}

	/** Ist die Maus auf dem sichtbaren Teil davon? */
	public boolean hover(int x1, int y1, int x2, int y2) {
		return Ui.inside(mx, my, x1, Math.max(y1, clipTop), x2, Math.min(y2, clipBottom));
	}

	/** Klickfläche, höchstens so groß wie das, was man davon sieht. Antwort: Ist die Maus gerade darauf? */
	public boolean hit(int x1, int y1, int x2, int y2, Runnable action) {
		hits.add(new Hit(x1, Math.max(y1, clipTop), x2, Math.min(y2, clipBottom), action));
		if (!hover(x1, y1, x2, y2)) return false;
		g.requestCursor(CursorTypes.POINTING_HAND);
		return true;
	}

	/** Nur sichtbar, wenn nicht alles hineinpasst. */
	public void scrollbar(int right, int top, int bottom, int total, int pos) {
		int view = bottom - top;
		if (total <= view) return;
		int bar = Math.max(10, view * view / total), y = top + (view - bar) * pos / (total - view);
		g.fill(right - 3, y, right, y + bar, Theme.LINE_STRONG);
	}

	public void tip(String left, int leftColor, String right, int rightColor) {
		tip.add(new Line(left, leftColor, right, rightColor));
	}

	public void tip(String text, int color) {
		tip(text, color, "", 0);
	}

	/** Linksklick an dieser Stelle des Bildschirms. Antwort: Gehörte er zu einem Knopf? */
	public boolean click(double x, double y) {
		for (Hit h : hits) {
			if (!Ui.inside(x / scale, y / scale, h.x1, h.y1, h.x2, h.y2)) continue;
			h.action.run();
			return true;
		}
		return false;
	}
}
