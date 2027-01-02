package dev.blazeutils.hud;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.Slayers;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.BlazeConfig.HudPos;
import dev.blazeutils.core.loot.TopDrops;
import dev.blazeutils.core.stats.PanelRow;
import dev.blazeutils.core.stats.PanelStats;
import dev.blazeutils.core.stats.PanelStats.View;
import dev.blazeutils.core.text.Fmt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * C3: Session-Panel. Zeilen und Reihenfolge wählt der Spieler (C37, {@link PanelRow}), die Ansicht wechselt zwischen
 * Session, heute und gesamt (C38). Gerechnet wird alle 250 ms, dazwischen nur gezeichnet.
 */
public final class SessionPanel {
	public static final int W = 120;
	private static final int LH = 10;
	private static final int HEAD = LH + 4;
	/** Zeile mit Fortschrittsstrich (Ziel): etwas Luft darüber und darunter. */
	private static final int BAR_ROW = LH + 5;
	private static final long REFRESH_MS = 250;
	private static final long TOP_REFRESH_MS = 500;

	private static List<PanelRow.Line> lines = List.of();
	private static boolean empty = true;
	private static String linesKey = "";
	private static long linesAt;

	private static List<TopDrops.Entry> top;
	private static View topView;
	private static dev.blazeutils.core.model.Slayer topSlayer;
	private static long topAt;

	private SessionPanel() {
	}

	/** Zahlen neu rechnen, wenn sie alt sind oder sich die Anzeige geändert hat. */
	private static void refresh(BlazeConfig cfg, View view, boolean preview) {
		long now = System.currentTimeMillis();
		String key = Slayers.active() + "/" + view + "/" + cfg.hideProfit + "/" + cfg.germanNumbers + "/" + preview + "/" + cfg.sessionRows;
		if (now - linesAt < REFRESH_MS && now >= linesAt && key.equals(linesKey)) return;
		linesAt = now;
		linesKey = key;
		PanelStats stats = BlazeUtils.panelStats(view);
		empty = stats.kills == 0;
		List<PanelRow> rows = PanelRow.visible(cfg.sessionRows);
		lines = preview ? previewLines(rows, stats, cfg) : PanelRow.lines(rows, stats, cfg.hideProfit, cfg.germanNumbers);
	}

	/** Vorschau: echte Zahlen; was es gerade nicht gibt (kein Gummy, kein Ziel, noch kein Boss), kommt aus den Beispielwerten. */
	private static List<PanelRow.Line> previewLines(List<PanelRow> rows, PanelStats stats, BlazeConfig cfg) {
		List<PanelRow.Line> out = new ArrayList<>();
		PanelStats sample = PanelStats.sample();
		for (PanelRow r : rows) {
			List<PanelRow.Line> l = stats.runs() == 0 ? List.of() : PanelRow.lines(List.of(r), stats, cfg.hideProfit, cfg.germanNumbers);
			out.addAll(l.isEmpty() ? PanelRow.lines(List.of(r), sample, cfg.hideProfit, cfg.germanNumbers) : l);
		}
		return out;
	}

	private static int height(BlazeConfig cfg) {
		if (cfg.sessionCollapsed) return LH; // 0.3.28: zugeklappt = nur Titel und Zeit
		int h = HEAD;
		for (PanelRow.Line l : lines) h += l.bar() >= 0 ? BAR_ROW : LH;
		return h;
	}

	/** Im HUD bzw. (mit Knöpfen darunter) im Inventar zeichnen. */
	static void render(GuiGraphicsExtractor g, Font font, BlazeConfig cfg, boolean inventory) {
		View view = cfg.sessionView();
		refresh(cfg, view, HudRenderer.previewAll);
		if (!inventory && empty && Slayers.current() == null && !HudRenderer.previewAll) return;
		HudPos p = HudRenderer.pos(cfg, "session");
		if (inventory) HudRenderer.style(p);
		int w = Math.round(W * p.scale), h = Math.round(height(cfg) * p.scale);
		int[] at = HudRenderer.place(p, w, h);
		HudRenderer.BOUNDS.put("session", new int[]{at[0], at[1], at[0] + w, at[1] + h});
		HudRenderer.background(g, cfg, at[0], at[1], w, h);
		int[] profit = draw(g, font, cfg, view, at[0], at[1], p.scale);
		if (!inventory) return;
		// 0.3.29: Maus über „Profit“ → Top 5 Items (nur hier, im HUD gibt es keine Maus)
		if (profit != null && !cfg.hideProfit && Ui.inside(HudRenderer.mouseX, HudRenderer.mouseY, profit[0], profit[1], profit[2], profit[3])) {
			tooltip(g, font, cfg, topDrops(view), view);
		}
		buttons(g, font, cfg, view, at[0], at[1], w, h, Math.round(LH * p.scale));
	}

	/** Vorschau in einem Menü: Panel an eine feste Stelle, verkleinert, falls es nicht in {@code maxHeight} passt. */
	public static void preview(GuiGraphicsExtractor g, Font font, BlazeConfig cfg, int x, int y, int maxHeight) {
		refresh(cfg, cfg.sessionView(), true);
		HudRenderer.style(cfg.pos("session"));
		int h = height(cfg);
		draw(g, font, cfg, cfg.sessionView(), x, y, h > maxHeight ? maxHeight / (float) h : 1f);
		HudRenderer.endStyle();
	}

	/** @return Fläche der Profit-Zeile auf dem Bildschirm oder null */
	private static int[] draw(GuiGraphicsExtractor g, Font font, BlazeConfig cfg, View view, int x, int y, float s) {
		int[] profit = null;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(s, s);
		title(g, font, cfg, view);
		if (!cfg.sessionCollapsed) {
			Ui.hair(g, 0, W, LH + 1, Theme.HAIR);
			int ly = HEAD;
			for (PanelRow.Line l : lines) {
				boolean bar = l.bar() >= 0;
				int ty = bar ? ly + 2 : ly;
				Ui.text(g, font, fit(font, l.label(), W - font.width(l.value()) - 6), 0, ty, 1, Theme.TEXT_2, Ui.shadow);
				Ui.textRight(g, font, l.value(), W, ty, 1, color(l.tone()));
				if (bar) {
					g.fill(0, ty + LH, W, ty + LH + 1, Theme.HAIR);
					g.fill(0, ty + LH, (int) Math.round(W * l.bar()), ty + LH + 1, l.tone() == PanelRow.Tone.GOOD ? Theme.GOOD : HudRenderer.mainColor());
				}
				if (l.row() == PanelRow.PROFIT) {
					profit = new int[]{x, y + Math.round(ly * s), x + Math.round(W * s), y + Math.round((ly + LH) * s)};
				}
				ly += bar ? BAR_ROW : LH;
			}
		}
		g.pose().popMatrix();
		return profit;
	}

	private static void title(GuiGraphicsExtractor g, Font font, BlazeConfig cfg, View view) {
		var se = Slayers.session();
		String arrow = cfg.sessionCollapsed ? "▶ " : "▼ ", title = arrow + name(view) + (se.stopped() ? " (stopped)" : "");
		boolean afk = view != View.TOTAL && cfg.feature("C20") && !se.stopped() && se.paused(BlazeUtils.now());
		String time = (afk ? "PAUSE  " : "") + Fmt.timeShort(BlazeUtils.viewTimeMs(view));
		if (se.stopped() && font.width(title) + 6 + font.width(time) > W) title = arrow + "Stopped";
		title = fit(font, title, W - font.width(time) - 4);
		Ui.text(g, font, title, 0, 0, 1, se.stopped() ? Theme.WARN : Theme.TEXT_3, Ui.shadow);
		Ui.textRight(g, font, time, W, 0, 1, afk ? Theme.WARN : Theme.TEXT_3);
		// F3: Slayer-XP-Bonus vom Mayor, solange daneben Platz ist
		double bonus = BlazeUtils.slayerXpMultiplier();
		if (!cfg.feature("F3") || bonus <= 1.0) return;
		int from = font.width(title) + 8, room = W - font.width(time) - 4 - from;
		String number = "×" + String.format(Locale.ROOT, "%.2f", bonus).replaceAll("0+$", "").replaceAll("\\.$", "");
		String badge = font.width("XP " + number) <= room ? "XP " + number : font.width(number) <= room ? number : "";
		if (!badge.isEmpty()) Ui.text(g, font, badge, from, 0, 1, Theme.GOOD, Ui.shadow);
	}

	/** Blaze wie gehabt „Session“, sonst „Wolf“, „Wolf Today“, „Wolf Total“. */
	private static String name(View view) {
		if (!Slayers.other()) return view.label;
		return Slayers.active().label + (view == View.SESSION ? "" : " " + view.label);
	}

	private static int color(PanelRow.Tone tone) {
		return switch (tone) {
			case MUTED -> Theme.TEXT_3;
			case GOOD -> Theme.GOOD;
			case WARN -> Theme.WARN;
			case RNG -> 0xFFE879F9;
			default -> HudRenderer.mainColor();
		};
	}

	private static String fit(Font font, String t, int w) {
		if (font.width(t) <= w) return t;
		return font.plainSubstrByWidth(t, Math.max(0, w - font.width("…"))) + "…";
	}

	// ------------------------------------------------------------------ Inventar: Knöpfe und Top-Items

	private static void buttons(GuiGraphicsExtractor g, Font font, BlazeConfig cfg, View view, int x, int y, int w, int h, int titleH) {
		HudRenderer.SESSION_BUTTONS.clear();
		// Titelzeile mit Pfeil klappt das Panel auf und zu (Aktion 4)
		HudRenderer.SESSION_BUTTONS.add(new int[]{x, y, x + w, y + titleH, 4});
		boolean stopped = Slayers.session().stopped();
		String[] labels = {stopped ? "Resume" : "Stop", "Reset", cfg.hideProfit ? "Show profit" : "Hide profit", view.next().label};
		int[] colors = {stopped ? 0xFF55FF55 : 0xFFFFAA00, 0xFFFF5555, 0xFF55FFFF, 0xFFFFFF55};
		// Breite für den längsten Text, der dort stehen kann – sonst rutscht nach einem Klick „Reset“ unter die Maus
		int[] bw = {Math.max(font.width("Stop"), font.width("Resume")), font.width("Reset"), Math.max(font.width("Show profit"), font.width("Hide profit")), 0};
		for (View v : View.values()) bw[3] = Math.max(bw[3], font.width(v.label));
		int all = 4 * (labels.length - 1);
		for (int i = 0; i < bw.length; i++) all += bw[i] += 10;
		var win = Minecraft.getInstance().getWindow();
		int screenW = win.getGuiScaledWidth(), screenH = win.getGuiScaledHeight();
		// Eine Reihe ist breiter als das Panel. Würde sie über den Slots in der Mitte liegen, wird umgebrochen
		int left = Math.max(2, Math.min(x, screenW - all - 2));
		boolean overSlots = left < screenW / 2 + 90 && left + all > screenW / 2 - 90;
		int max = overSlots ? Math.max(w, W) : all;
		int[] bx = new int[labels.length], row = new int[labels.length];
		for (int i = 0, at = 0, r = 0; i < labels.length; i++) {
			if (at > 0 && at + bw[i] > max) {
				at = 0;
				r++;
			}
			bx[i] = at;
			row[i] = r;
			at += bw[i] + 4;
		}
		left = Math.max(2, Math.min(x, screenW - max - 2));
		int rowsH = (row[labels.length - 1] + 1) * 14 - 2;
		int top = y + h + 4 + rowsH + 2 > screenH ? y - 6 - rowsH : y + h + 4; // Panel unten am Rand → Knöpfe darüber
		for (int i = 0; i < labels.length; i++) {
			int x1 = left + bx[i], y1 = top + row[i] * 14, x2 = x1 + bw[i];
			g.fill(x1, y1, x2, y1 + 12, 0xFF1E1E1E);
			g.fill(x1, y1 + 11, x2, y1 + 12, colors[i]);
			Ui.text(g, font, labels[i], x1 + (bw[i] - font.width(labels[i])) / 2f, y1 + 2, 1, colors[i], true);
			HudRenderer.SESSION_BUTTONS.add(new int[]{x1, y1, x2, y1 + 12, i});
		}
	}

	/** Liste nur alle 500 ms neu rechnen, nicht jedes Bild. */
	private static List<TopDrops.Entry> topDrops(View view) {
		long now = System.currentTimeMillis();
		if (top == null || topView != view || topSlayer != Slayers.active() || now - topAt > TOP_REFRESH_MS) {
			top = BlazeUtils.topDrops(view, 5);
			topView = view;
			topSlayer = Slayers.active();
			topAt = now;
		}
		return top;
	}

	private static void tooltip(GuiGraphicsExtractor g, Font font, BlazeConfig cfg, List<TopDrops.Entry> top, View view) {
		List<String[]> rows = new ArrayList<>();
		for (var e : top) rows.add(new String[]{e.amount() + "x " + e.name(), Fmt.shortNumber(e.value(), cfg.germanNumbers)});
		String head = "Top items (" + (Slayers.other() ? Slayers.active().label + " " : "") + view.label.toLowerCase(Locale.ROOT) + ")";
		int lw = font.width(head);
		for (String[] l : rows) lw = Math.max(lw, font.width(l[0]) + 12 + font.width(l[1]));
		if (rows.isEmpty()) lw = Math.max(lw, font.width("No drops yet"));
		int bw = lw + 8, bh = LH * (1 + Math.max(1, rows.size())) + 6;
		var win = Minecraft.getInstance().getWindow();
		int x = HudRenderer.mouseX + 10, y = HudRenderer.mouseY - 4;
		if (x + bw > win.getGuiScaledWidth()) x = HudRenderer.mouseX - bw - 6;
		if (y + bh > win.getGuiScaledHeight()) y = win.getGuiScaledHeight() - bh;
		if (y < 0) y = 0;
		g.fill(x, y, x + bw, y + bh, 0xF0101012);
		g.fill(x, y, x + bw, y + 1, 0xFF3A3A40);
		g.fill(x, y + bh - 1, x + bw, y + bh, 0xFF3A3A40);
		Ui.text(g, font, head, x + 4, y + 4, 1, Theme.TEXT_3, true);
		int yy = y + 4 + LH + 1;
		if (rows.isEmpty()) Ui.text(g, font, "No drops yet", x + 4, yy, 1, Theme.TEXT_2, true);
		for (String[] l : rows) {
			Ui.text(g, font, l[0], x + 4, yy, 1, Theme.TEXT_2, true);
			Ui.textRight(g, font, l[1], x + bw - 4, yy, 1, Theme.GOOD);
			yy += LH;
		}
	}
}
