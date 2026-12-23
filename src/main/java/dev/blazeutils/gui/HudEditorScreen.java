package dev.blazeutils.gui;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.BlazeConfig.HudPos;
import dev.blazeutils.hud.HudRenderer;
import dev.blazeutils.hud.Theme;
import dev.blazeutils.hud.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * HUD-Editor (A4/N5, Nutzerwunsch): JEDES Element verschieben (ziehen, rastet auf 2 px), skalieren (Mausrad),
 * an/aus schalten und anpassen (Farbe, Schatten, Hintergrund). Rechts eine Liste aller Elemente mit Schaltern,
 * darunter die Eigenschaften des ausgewählten Elements. Ausgeschaltete Elemente erscheinen halb durchsichtig umrandet,
 * damit man sie trotzdem platzieren kann. Die Zeichnung der Elemente übernimmt {@link HudRenderer} (previewAll).
 */
public class HudEditorScreen extends Screen {
	/** Farbauswahl für „Hauptfarbe“: 0 = Standard. */
	private static final int LIST_W = 140;
	private static final int ROW = 12;

	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {
	}

	private final Screen parent;
	private final List<Hit> hits = new ArrayList<>();
	private String dragging;
	private String selected = "splits";
	/** Tab wechselt die Seite der Liste, falls sie ein Element verdeckt. */
	private boolean listLeft;
	private int grabX, grabY;

	public HudEditorScreen(Screen parent) {
		super(Component.literal("Edit HUD"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		HudRenderer.previewAll = true;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, width, height, 0x30000000);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		super.extractRenderState(g, mx, my, delta);
		hits.clear();
		Font font = Minecraft.getInstance().font;
		BlazeConfig cfg = BlazeUtils.config();

		// Rahmen um alle Elemente
		for (Map.Entry<String, int[]> e : HudRenderer.BOUNDS.entrySet()) {
			String name = e.getKey();
			String[] meta = BlazeConfig.HUD_ELEMENTS.get(name);
			boolean on = meta == null || cfg.feature(meta[0]);
			int[] b = e.getValue();
			boolean hot = name.equals(selected) || name.equals(dragging) || Ui.inside(mx, my, b[0], b[1], b[2], b[3]);
			int col = hot ? Theme.ACCENT : on ? 0x66FFFFFF : 0x33FFFFFF;
			outline(g, b, col);
			if (!on) g.fill(b[0], b[1], b[2], b[3], 0x66000000); // ausgeschaltet → abgedunkelt
			if (hot) Ui.text(g, font, (meta != null ? meta[1] : name) + (on ? "" : " (off)"), b[0], b[1] - 11, 1, Theme.ACCENT, true);
		}

		// Liste: alle Elemente mit Schaltern, rechts daneben die Eigenschaften – vertikal mittig (frei von Splits/Session)
		// Platz: rechts zwischen „Hinweise“ (oben) und „Session“ (unten); Tab setzt die Liste nach links
		int rows = BlazeConfig.HUD_ELEMENTS.size();
		int boxH = 14 + rows * ROW + 6;
		int x1 = listLeft ? 12 : width - LIST_W - 10, x2 = x1 + LIST_W;
		int y = 46;
		Ui.pixelRect(g, x1 - 4, y - 4, x2 + 4, y + boxH, 0xE60A0A0B);
		Ui.text(g, font, "ELEMENTS", x1, y, 1, Theme.TEXT_3, false);
		y += 14;
		for (Map.Entry<String, String[]> e : BlazeConfig.HUD_ELEMENTS.entrySet()) {
			String name = e.getKey();
			String id = e.getValue()[0];
			boolean on = cfg.feature(id);
			boolean sel = name.equals(selected);
			if (sel) g.fill(x1 - 2, y - 2, x2 + 2, y + ROW - 1, Theme.BG_RAISED);
			Ui.text(g, font, e.getValue()[1], x1 + 2, y, 1, sel ? Theme.TEXT : Theme.TEXT_2, false);
			toggle(g, x2 - 18, y, on);
			hits.add(new Hit(x2 - 22, y - 2, x2 + 2, y + 11, () -> cfg.features.put(id, !cfg.feature(id))));
			hits.add(new Hit(x1 - 2, y - 2, x2 - 22, y + 11, () -> selected = name));
			y += ROW;
		}

		// Eigenschaften des ausgewählten Elements (darunter)
		y += 14;
		HudPos p = cfg.pos(selected);
		String[] meta = BlazeConfig.HUD_ELEMENTS.get(selected);
		Ui.pixelRect(g, x1 - 4, y - 4, x2 + 4, y + 14 + 6 * ROW + 6, 0xE60A0A0B);
		Ui.text(g, font, ((meta != null ? meta[1] : selected) + " customize").toUpperCase(java.util.Locale.ROOT), x1, y, 1, Theme.TEXT_3, false);
		y += 14;
		y = property(g, font, x1, x2, y, "Size", String.format(java.util.Locale.ROOT, "%.2f×", p.scale),
				() -> update(p, q -> q.scale = q.scale >= 3f ? 0.5f : q.scale + 0.25f));
		String colName = p.color == 0 ? "Theme" : dev.blazeutils.core.color.ColorMath.hex(p.color);
		if (p.color != 0) g.fill(x2 - font.width(colName + "  ›") - 12, y, x2 - font.width(colName + "  ›") - 3, y + 8, p.color | 0xFF000000);
		final String sel = selected;
		y = property(g, font, x1, x2, y, "Color", colName, () -> dev.blazeutils.BlazeUtilsClient.open(new ColorPickerScreen(this,
				"Color: " + (meta != null ? meta[1] : sel), p.color == 0 ? Theme.ACCENT : p.color, Theme.ACCENT,
				c -> update(cfg.pos(sel), q -> q.color = c)).withDefault(() -> update(cfg.pos(sel), q -> q.color = 0))
				.withContrastAgainst(0xFF000000 | Theme.PANEL_RGB)));
		y = property(g, font, x1, x2, y, "Shadow", p.shadow ? "on" : "off", () -> update(p, q -> q.shadow = !q.shadow));
		String bg = p.bgAlpha < 0 ? "global" : p.bgAlpha == 0 ? "off" : Math.round(p.bgAlpha / 2.55) + " %";
		y = property(g, font, x1, x2, y, "Background", bg,
				() -> update(p, q -> q.bgAlpha = q.bgAlpha < 0 ? 0 : q.bgAlpha >= 200 ? -1 : q.bgAlpha + 50));
		y = property(g, font, x1, x2, y, "Anchor", p.anchor.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' '),
				() -> update(p, q -> {
					var values = BlazeConfig.Anchor.values();
					q.anchor = values[(q.anchor.ordinal() + 1) % values.length];
					q.dx = 0;
					q.dy = 0;
				}));
		property(g, font, x1, x2, y, "Reset", "›", () -> cfg.hud.put(selected, BlazeConfig.defaults().pos(selected).copy()));

		Ui.textCentered(g, font, "Drag · scroll = size · right-click = default · arrows = 1 px · Tab = list · ESC",
				width / 2f, height - 46, 1, Theme.TEXT_2);
	}

	private int property(GuiGraphicsExtractor g, Font font, int x1, int x2, int y, String label, String value, Runnable next) {
		boolean hover = false;
		Ui.text(g, font, label, x1 + 2, y, 1, Theme.TEXT_2, false);
		Ui.text(g, font, value + "  ›", x2 - font.width(value + "  ›"), y, 1, Theme.ACCENT, false);
		hits.add(new Hit(x1 - 2, y - 2, x2 + 2, y + 11, next));
		return y + ROW;
	}

	private static void toggle(GuiGraphicsExtractor g, int x, int y, boolean on) {
		g.fill(x, y, x + 16, y + 8, on ? Theme.ACCENT_DIM : Theme.LINE_STRONG);
		g.fill(on ? x + 9 : x + 1, y + 1, on ? x + 15 : x + 7, y + 7, on ? Theme.ACCENT : Theme.TEXT_3);
	}

	private static void outline(GuiGraphicsExtractor g, int[] b, int col) {
		g.fill(b[0] - 2, b[1] - 2, b[2] + 2, b[1] - 1, col);
		g.fill(b[0] - 2, b[3] + 1, b[2] + 2, b[3] + 2, col);
		g.fill(b[0] - 2, b[1] - 1, b[0] - 1, b[3] + 1, col);
		g.fill(b[2] + 1, b[1] - 1, b[2] + 2, b[3] + 1, col);
	}

	private void update(HudPos current, java.util.function.Consumer<HudPos> change) {
		HudPos copy = current.copy();
		change.accept(copy);
		BlazeUtils.config().hud.put(selected, copy);
	}

	private String panelAt(double mx, double my) {
		for (Map.Entry<String, int[]> e : HudRenderer.BOUNDS.entrySet()) {
			int[] b = e.getValue();
			if (Ui.inside(mx, my, b[0], b[1], b[2], b[3])) return e.getKey();
		}
		return null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (Ui.inside(mx, my, h.x1, h.y1, h.x2, h.y2)) {
				h.action.run();
				return true;
			}
		}
		String p = panelAt(mx, my);
		if (p == null) return super.mouseClicked(event, doubleClick);
		selected = p;
		BlazeConfig cfg = BlazeUtils.config();
		if (event.button() == dev.blazeutils.mc.KeyCodes.MOUSE_RIGHT) {
			cfg.hud.put(p, BlazeConfig.defaults().pos(p).copy());
			return true;
		}
		int[] b = HudRenderer.BOUNDS.get(p);
		dragging = p;
		grabX = (int) mx - b[0];
		grabY = (int) my - b[1];
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging == null) return super.mouseDragged(event, dx, dy);
		BlazeConfig cfg = BlazeUtils.config();
		HudPos pos = cfg.pos(dragging);
		int[] b = HudRenderer.BOUNDS.get(dragging);
		if (b == null) return true;
		int w = b[2] - b[0], h = b[3] - b[1];
		int newX = ((int) event.x() - grabX) / 2 * 2;
		int newY = ((int) event.y() - grabY) / 2 * 2;
		int baseX = switch (pos.anchor) {
			case TOP_LEFT, CENTER_LEFT, BOTTOM_LEFT -> 0;
			case TOP_CENTER, CENTER, BOTTOM_CENTER -> (width - w) / 2;
			default -> width - w;
		};
		int baseY = switch (pos.anchor) {
			case TOP_LEFT, TOP_CENTER, TOP_RIGHT -> 0;
			case CENTER_LEFT, CENTER, CENTER_RIGHT -> (height - h) / 2;
			default -> height - h;
		};
		cfg.hud.put(dragging, pos.moved(newX - baseX, newY - baseY));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		String p = panelAt(x, y);
		if (p == null) return false;
		selected = p;
		HudPos pos = BlazeUtils.config().pos(p);
		HudPos copy = pos.copy();
		copy.scale = Math.max(0.5f, Math.min(3f, pos.scale + (v > 0 ? 0.25f : -0.25f)));
		BlazeUtils.config().hud.put(p, copy);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		// Pfeiltasten verschieben das ausgewählte Element um 1 px (O7)
		int key = event.key();
		if (key == dev.blazeutils.mc.KeyCodes.TAB) { // Tab
			listLeft = !listLeft;
			return true;
		}
		int ddx = key == dev.blazeutils.mc.KeyCodes.RIGHT ? 1 : key == dev.blazeutils.mc.KeyCodes.LEFT ? -1 : 0;
		int ddy = key == dev.blazeutils.mc.KeyCodes.DOWN ? 1 : key == dev.blazeutils.mc.KeyCodes.UP ? -1 : 0;
		if (ddx != 0 || ddy != 0) {
			HudPos pos = BlazeUtils.config().pos(selected);
			BlazeUtils.config().hud.put(selected, pos.moved(pos.dx + ddx, pos.dy + ddy));
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		HudRenderer.previewAll = false;
		ConfigManager.saveConfig(BlazeUtils.config());
		Minecraft.getInstance().gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
