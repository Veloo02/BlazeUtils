package dev.blazeutils.gui;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.core.stats.PanelRow;
import dev.blazeutils.hud.SessionPanel;
import dev.blazeutils.hud.Theme;
import dev.blazeutils.hud.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/**
 * C37: Zeilen des Session-Panels wählen. Links alle Zeilen (ziehen = umsortieren, klicken = an/aus),
 * rechts das Panel als Vorschau, so wie es im HUD steht.
 */
public class PanelRowsScreen extends Screen {
	private static final int ROW = 13;
	private static final int SIDE = SessionPanel.W + 24;

	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {
	}

	private final Screen parent;
	private final List<Hit> hits = new ArrayList<>();
	private double scroll;
	/** Gerade gezogene Zeile; {@code moved} = sie hat ihren Platz schon einmal gewechselt. */
	private PanelRow dragging;
	private boolean moved;
	private double pressY;
	private int listX1, listX2, listY1, listY2;

	public PanelRowsScreen(Screen parent) {
		super(Component.literal("Session panel rows"));
		this.parent = parent;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, width, height, 0x90000000);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		super.extractRenderState(g, mx, my, delta);
		hits.clear();
		Font font = Minecraft.getInstance().font;
		BlazeConfig cfg = BlazeUtils.config();
		int w = Math.min(width - 16, 390), h = Math.min(height - 16, 264);
		int bx = (width - w) / 2, by = (height - h) / 2;
		Ui.pixelRect(g, bx, by, bx + w, by + h, Theme.BG_RAISED);
		Ui.text(g, font, "SESSION PANEL ROWS", bx + 10, by + 8, 1, Theme.TEXT, false);
		Ui.textRight(g, font, "Drag to sort, click to toggle", bx + w - 10, by + 8, 1, Theme.TEXT_3);
		Ui.hair(g, bx, bx + w, by + 21, Theme.LINE);

		// ---- Liste
		listX1 = bx + 6;
		listX2 = bx + w - SIDE - 6;
		listY1 = by + 26;
		listY2 = by + h - 40;
		LinkedHashMap<PanelRow, Boolean> layout = PanelRow.layout(cfg.sessionRows);
		dragTo(my, layout);
		layout = PanelRow.layout(cfg.sessionRows);
		scroll = Math.max(0, Math.min(maxScroll(layout.size()), scroll));
		PanelRow hovered = null;
		g.enableScissor(listX1, listY1, listX2, listY2);
		int y = listY1 - (int) scroll;
		for (var e : layout.entrySet()) {
			PanelRow row = e.getKey();
			boolean on = e.getValue();
			if (y + ROW > listY1 && y < listY2) {
				boolean hot = dragging == row || (dragging == null && Ui.inside(mx, my, listX1, Math.max(y, listY1), listX2 - 5, Math.min(y + ROW, listY2)));
				if (hot) {
					hovered = row;
					g.fill(listX1, y, listX2 - 5, y + ROW, Theme.BG_HOVER);
				}
				for (int i = 0; i < 3; i++) g.fill(listX1 + 4, y + 3 + i * 3, listX1 + 11, y + 4 + i * 3, hot ? Theme.TEXT_2 : Theme.TEXT_OFF);
				Ui.text(g, font, row.label, listX1 + 17, y + 3, 1, on ? Theme.TEXT : Theme.TEXT_3, false);
				HudEditorScreen.toggle(g, listX2 - 27, y + 3, on);
			}
			y += ROW;
		}
		g.disableScissor();
		scrollbar(g, layout.size());

		// ---- Beschreibung der Zeile unter der Maus, darunter die Knöpfe
		int foot = by + h - 36;
		Ui.hair(g, bx, bx + w, foot, Theme.LINE);
		if (hovered != null) Ui.text(g, font, hovered.description, bx + 10, foot + 4, 1, Theme.TEXT_2, false);
		int y2 = by + h - 19;
		button(g, font, mx, my, bx + 8, y2, bx + 70, "Default", false, () -> cfg.sessionRows = new LinkedHashMap<>());
		button(g, font, mx, my, bx + w - 70, y2, bx + w - 8, "Done", true, this::onClose);

		// ---- Vorschau
		int px = bx + w - SIDE;
		g.fill(px, by + 22, px + 1, foot, Theme.LINE);
		String shows = "Shows: " + cfg.sessionView().label + "  ›";
		Ui.text(g, font, shows, px + 12, by + 28, 1, Theme.ACCENT, false);
		hits.add(new Hit(px + 8, by + 25, px + SIDE - 4, by + 38, () -> cfg.sessionView(cfg.sessionView().next())));
		int top = by + 44;
		SessionPanel.preview(g, font, cfg, px + 12, top, foot - 6 - top);
	}

	private int maxScroll(int rows) {
		return Math.max(0, rows * ROW - (listY2 - listY1));
	}

	private void scrollbar(GuiGraphicsExtractor g, int rows) {
		int max = maxScroll(rows), track = listY2 - listY1;
		if (max == 0) return;
		int size = Math.max(16, track * track / (rows * ROW));
		int at = listY1 + (int) Math.round((track - size) * scroll / max);
		g.fill(listX2 - 3, listY1, listX2 - 1, listY2, Theme.LINE);
		g.fill(listX2 - 3, at, listX2 - 1, at + size, Theme.TEXT_3);
	}

	/** Gezogene Zeile an die Stelle unter der Maus setzen; am Rand der Liste rollt sie weiter. */
	private void dragTo(double my, LinkedHashMap<PanelRow, Boolean> layout) {
		if (dragging == null || (!moved && Math.abs(my - pressY) < 4)) return;
		moved = true;
		if (my < listY1 + 6) scroll -= 3;
		else if (my > listY2 - 6) scroll += 3;
		scroll = Math.max(0, Math.min(maxScroll(layout.size()), scroll));
		int to = (int) Math.floor((Math.max(listY1, Math.min(listY2 - 1, my)) - listY1 + scroll) / ROW);
		to = Math.max(0, Math.min(layout.size() - 1, to));
		if (new ArrayList<>(layout.keySet()).indexOf(dragging) != to) {
			BlazeUtils.config().sessionRows = PanelRow.move(BlazeUtils.config().sessionRows, dragging, to);
		}
	}

	private void button(GuiGraphicsExtractor g, Font font, int mx, int my, int x1, int y1, int x2, String label, boolean primary, Runnable action) {
		int y2 = y1 + 14;
		boolean hover = Ui.inside(mx, my, x1, y1, x2, y2);
		Ui.pixelRect(g, x1, y1, x2, y2, primary ? Theme.ACCENT : hover ? Theme.BG_HOVER : Theme.BG_INPUT);
		Ui.shadow = false;
		Ui.textCentered(g, font, label, (x1 + x2) / 2f, y1 + 3, 1, primary ? 0xFF0A0A0B : hover ? Theme.TEXT : Theme.TEXT_2);
		Ui.shadow = true;
		hits.add(new Hit(x1, y1, x2, y2, action));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		for (Hit h : hits) {
			if (Ui.inside(mx, my, h.x1, h.y1, h.x2, h.y2)) {
				h.action.run();
				return true;
			}
		}
		if (Ui.inside(mx, my, listX1, listY1, listX2 - 5, listY2)) {
			List<PanelRow> order = new ArrayList<>(PanelRow.layout(BlazeUtils.config().sessionRows).keySet());
			int i = (int) ((my - listY1 + scroll) / ROW);
			if (i >= 0 && i < order.size()) {
				dragging = order.get(i);
				moved = false;
				pressY = my;
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) {
			PanelRow row = dragging;
			dragging = null;
			if (!moved) { // nur geklickt → an/aus
				BlazeConfig cfg = BlazeUtils.config();
				cfg.sessionRows = PanelRow.set(cfg.sessionRows, row, !PanelRow.layout(cfg.sessionRows).get(row));
			}
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		scroll -= v * ROW * 2;
		return true;
	}

	@Override
	public void onClose() {
		ConfigManager.saveConfig(BlazeUtils.config());
		Minecraft.getInstance().gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Kurzer Stand für den Menüeintrag: „8 of 31 rows“. */
	static String summary(BlazeConfig cfg) {
		return String.format(Locale.ROOT, "%d of %d", PanelRow.visible(cfg.sessionRows).size(), PanelRow.values().length);
	}
}
