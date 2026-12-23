package dev.blazeutils.gui;

import dev.blazeutils.core.color.ColorMath;
import dev.blazeutils.hud.Theme;
import dev.blazeutils.hud.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Farbwähler: Sättigung/Helligkeit-Feld, Farbton-Leiste, Hex-Eingabe, Vorschläge, zuletzt benutzte Farben.
 * Die Farbe wird live übernommen (Vorschau im HUD dahinter), „Abbrechen“ stellt die alte wieder her.
 */
public class ColorPickerScreen extends Screen {
	private static final int SV = 96, HUE_W = 10;
	private static final int[] SWATCHES = {
			0xFFFF6A1A, 0xFFF87171, 0xFFFB923C, 0xFFFBBF24, 0xFFFACC15, 0xFFA3E635, 0xFF4ADE80, 0xFF2DD4BF,
			0xFF67E8F9, 0xFF60A5FA, 0xFF818CF8, 0xFFC084FC, 0xFFF472B6, 0xFFF4F4F5, 0xFFB4B4BC, 0xFF55FFFF};
	/** Zuletzt bestätigte Farben (Spielsitzung). */
	private static final List<Integer> RECENT = new ArrayList<>();

	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {
	}

	private final Screen parent;
	private final String title;
	private final int original;
	private final int fallback;
	private final IntConsumer apply;
	private float h, s, v;
	private String hexText;
	private boolean hexFocused;
	/** 26.3: eigenes Textfeld beim Spiel anmelden, sonst kommt kein getippter Text an. */
	private boolean textInput;

	private void textInput(boolean on) {
		if (on == textInput) return;
		textInput = on;
		net.minecraft.client.Minecraft.getInstance().onTextInputFocusChange(this, on);
	}

	@Override
	public void removed() {
		textInput(false);
		super.removed();
	}
	private int dragging; // 0 = nichts, 1 = Feld, 2 = Farbton
	private final List<Hit> hits = new ArrayList<>();
	private int bx, by;

	/**
	 * @param current  aktuelle Farbe (ARGB)
	 * @param fallback Standardfarbe für „Standard“
	 * @param apply    wird bei jeder Änderung aufgerufen (live)
	 */
	/** Optional: „Standard“ setzt nicht eine Farbe, sondern führt das aus (z. B. „Theme-Farbe benutzen“) und schließt. */
	private Runnable onDefault;

	/** O8: Hintergrund, gegen den die Lesbarkeit geprüft wird (null = keine Prüfung, z. B. beim Hintergrund selbst). */
	private Integer contrastBg;

	public ColorPickerScreen withContrastAgainst(int bg) {
		this.contrastBg = bg | 0xFF000000;
		return this;
	}

	public ColorPickerScreen withDefault(Runnable r) {
		this.onDefault = r;
		return this;
	}

	public ColorPickerScreen(Screen parent, String title, int current, int fallback, IntConsumer apply) {
		super(Component.literal("Pick color"));
		this.parent = parent;
		this.title = title;
		this.original = current | 0xFF000000;
		this.fallback = fallback | 0xFF000000;
		this.apply = apply;
		set(this.original, true);
	}

	private int color() {
		return ColorMath.hsv(h, s, v, 255);
	}

	private void set(int argb, boolean updateHex) {
		float[] hsv = ColorMath.toHsv(argb);
		// Farbton bei Grau/Schwarz beibehalten, sonst springt die Leiste
		if (hsv[1] > 0 && hsv[2] > 0) h = hsv[0];
		s = hsv[1];
		v = hsv[2];
		if (updateHex) hexText = ColorMath.hex(argb | 0xFF000000);
	}

	private void changed() {
		hexText = ColorMath.hex(color());
		apply.accept(color());
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, width, height, 0x60000000); // HUD dahinter bleibt sichtbar
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		textInput(hexFocused);
		super.extractRenderState(g, mx, my, delta);
		hits.clear();
		Font font = Minecraft.getInstance().font;
		int w = 236, hgt = 176;
		bx = (width - w) / 2;
		by = Math.max(4, (height - hgt) / 2);
		Ui.pixelRect(g, bx, by, bx + w, by + hgt, Theme.BG_RAISED);
		Ui.text(g, font, title, bx + 8, by + 7, 1, Theme.TEXT, false);
		Ui.hair(g, bx, bx + w, by + 19, Theme.LINE);

		// Sättigung (x) / Helligkeit (y)
		int fx = bx + 8, fy = by + 26;
		for (int i = 0; i < SV; i++) {
			int top = ColorMath.hsv(h, i / (float) (SV - 1), 1, 255);
			g.fillGradient(fx + i, fy, fx + i + 1, fy + SV, top, 0xFF000000);
		}
		int cx = fx + Math.round(s * (SV - 1)), cy = fy + Math.round((1 - v) * (SV - 1));
		g.fill(cx - 2, cy - 2, cx + 3, cy - 1, 0xFFFFFFFF);
		g.fill(cx - 2, cy + 2, cx + 3, cy + 3, 0xFFFFFFFF);
		g.fill(cx - 2, cy - 1, cx - 1, cy + 2, 0xFFFFFFFF);
		g.fill(cx + 2, cy - 1, cx + 3, cy + 2, 0xFFFFFFFF);

		// Farbton-Leiste
		int hx = fx + SV + 6;
		for (int i = 0; i < SV; i++) g.fill(hx, fy + i, hx + HUE_W, fy + i + 1, ColorMath.hsv(i * 360f / SV, 1, 1, 255));
		int hy = fy + Math.round(h / 360f * (SV - 1));
		g.fill(hx - 2, hy - 1, hx + HUE_W + 2, hy, 0xFFFFFFFF);
		g.fill(hx - 2, hy + 1, hx + HUE_W + 2, hy + 2, 0xFFFFFFFF);

		// Vorschau alt/neu
		int px = hx + HUE_W + 8, pw = bx + w - 8 - px;
		Ui.text(g, font, "new", px, fy, 1, Theme.TEXT_3, false);
		g.fill(px, fy + 10, px + pw, fy + 30, color());
		Ui.text(g, font, "before", px, fy + 34, 1, Theme.TEXT_3, false);
		g.fill(px, fy + 44, px + pw, fy + 56, original);
		hits.add(new Hit(px, fy + 44, px + pw, fy + 56, () -> {
			set(original, true);
			apply.accept(color());
		}));

		// Hex
		Ui.text(g, font, "Hex", px, fy + 62, 1, Theme.TEXT_3, false);
		g.fill(px, fy + 72, px + pw, fy + 86, hexFocused ? Theme.ACCENT : Theme.LINE);
		g.fill(px + 1, fy + 73, px + pw - 1, fy + 85, Theme.BG_INPUT);
		Ui.text(g, font, hexText + (hexFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : ""), px + 3, fy + 75, 1, Theme.TEXT, false);
		hits.add(new Hit(px, fy + 72, px + pw, fy + 86, () -> hexFocused = true));
		// O8: Lesbarkeit auf dem Panel (WCAG: ab 4,5 : 1 gut lesbar)
		if (contrastBg != null) {
			double cr = ColorMath.contrast(color(), contrastBg);
			String ct = String.format(java.util.Locale.ROOT, "Contrast %.1f:1", cr) + (cr < 4.5 ? " – hard to read" : "");
			Ui.text(g, font, fit(font, ct, pw), px, fy + 89, 1, cr >= 4.5 ? Theme.GOOD : Theme.WARN, false);
		}

		// Vorschläge + zuletzt benutzt
		int sy = fy + SV + 6;
		int sw = (w - 16) / SWATCHES.length;
		for (int i = 0; i < SWATCHES.length; i++) {
			int c = SWATCHES[i], x = bx + 8 + i * sw;
			g.fill(x, sy, x + sw - 2, sy + 10, c);
			hits.add(new Hit(x, sy, x + sw - 2, sy + 10, () -> {
				set(c, true);
				apply.accept(color());
			}));
		}
		for (int i = 0; i < RECENT.size() && i < SWATCHES.length; i++) {
			int c = RECENT.get(i), x = bx + 8 + i * sw;
			g.fill(x, sy + 13, x + sw - 2, sy + 21, c);
			hits.add(new Hit(x, sy + 13, x + sw - 2, sy + 21, () -> {
				set(c, true);
				apply.accept(color());
			}));
		}
		if (RECENT.isEmpty()) Ui.text(g, font, "recently used appear here", bx + 8, sy + 13, 1, Theme.TEXT_OFF, false);

		// Knöpfe
		int y2 = by + hgt - 22;
		button(g, font, mx, my, bx + 8, y2, bx + 70, y2 + 15, "Standard", false, () -> {
			if (onDefault != null) {
				onDefault.run();
				close();
				return;
			}
			set(fallback, true);
			apply.accept(color());
		});
		button(g, font, mx, my, bx + w - 136, y2, bx + w - 74, y2 + 15, "Cancel", false, () -> {
			apply.accept(original);
			close();
		});
		button(g, font, mx, my, bx + w - 70, y2, bx + w - 8, y2 + 15, "Done", true, () -> {
			RECENT.remove(Integer.valueOf(color()));
			RECENT.add(0, color());
			if (RECENT.size() > SWATCHES.length) RECENT.remove(RECENT.size() - 1);
			close();
		});
	}

	private void button(GuiGraphicsExtractor g, Font font, int mx, int my, int x1, int y1, int x2, int y2, String label, boolean primary, Runnable action) {
		boolean hover = Ui.inside(mx, my, x1, y1, x2, y2);
		Ui.pixelRect(g, x1, y1, x2, y2, primary ? (hover ? ColorMath.darken(Theme.ACCENT, 1.15f) | 0xFF000000 : Theme.ACCENT) : (hover ? Theme.BG_HOVER : Theme.BG_INPUT));
		Ui.textCentered(g, font, label, (x1 + x2) / 2f, y1 + 4, 1, primary ? 0xFF0A0A0B : Theme.TEXT_2);
		hits.add(new Hit(x1, y1, x2, y2, action));
	}

	private boolean pickAt(double mx, double my) {
		int fx = bx + 8, fy = by + 26, hx = fx + SV + 6;
		if (dragging == 1) {
			s = (float) Math.max(0, Math.min(1, (mx - fx) / (SV - 1)));
			v = 1 - (float) Math.max(0, Math.min(1, (my - fy) / (SV - 1)));
			changed();
			return true;
		}
		if (dragging == 2) {
			h = (float) Math.max(0, Math.min(359.9, (my - fy) / (SV - 1) * 360));
			changed();
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		hexFocused = false;
		int fx = bx + 8, fy = by + 26, hx = fx + SV + 6;
		if (Ui.inside(mx, my, fx, fy, fx + SV, fy + SV)) {
			dragging = 1;
			return pickAt(mx, my);
		}
		if (Ui.inside(mx, my, hx - 2, fy, hx + HUE_W + 2, fy + SV)) {
			dragging = 2;
			return pickAt(mx, my);
		}
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (Ui.inside(mx, my, h.x1, h.y1, h.x2, h.y2)) {
				h.action.run();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging != 0) return pickAt(event.x(), event.y());
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = 0;
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (hexFocused) {
			int key = event.key();
			if (key == dev.blazeutils.mc.KeyCodes.BACKSPACE && !hexText.isEmpty()) {
				hexText = hexText.substring(0, hexText.length() - 1);
				applyHex();
				return true;
			}
			if (key == dev.blazeutils.mc.KeyCodes.V && event.hasControlDown()) {
				String clip = Minecraft.getInstance().keyboardHandler.getClipboard().strip();
				if (clip.length() <= 11) hexText = clip;
				applyHex();
				return true;
			}
			if (key == dev.blazeutils.mc.KeyCodes.ENTER || key == dev.blazeutils.mc.KeyCodes.KP_ENTER) {
				hexFocused = false;
				return true;
			}
		}
		if (event.key() == dev.blazeutils.mc.KeyCodes.ESCAPE) { // ESC = Abbrechen
			apply.accept(original);
			close();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (hexFocused && hexText.length() < 9) {
			String c = event.codepointAsString();
			if (c.matches("[#0-9a-fA-F]")) {
				hexText += c.toUpperCase(java.util.Locale.ROOT);
				applyHex();
			}
			return true;
		}
		return super.charTyped(event);
	}

	private void applyHex() {
		Integer c = ColorMath.parseHex(hexText);
		if (c != null && (hexText.replace("#", "").length() == 6 || hexText.replace("#", "").length() == 3)) {
			set(c, false);
			apply.accept(color());
		}
	}

	private void close() {
		Minecraft.getInstance().gui.setScreen(parent);
	}

	@Override
	public void onClose() {
		close();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private static String fit(Font font, String t, int w) {
		if (font.width(t) <= w) return t;
		while (t.length() > 1 && font.width(t + "…") > w) t = t.substring(0, t.length() - 1);
		return t + "…";
	}
}
