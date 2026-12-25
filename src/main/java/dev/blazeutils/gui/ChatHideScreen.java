package dev.blazeutils.gui;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.core.chat.ChatStacker;
import dev.blazeutils.core.chat.HideRule;
import dev.blazeutils.hud.Theme;
import dev.blazeutils.hud.Ui;
import dev.blazeutils.mc.ChatDisplay;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * G16: eigenes Chatfenster ({@code /blazeutils hide}). „Chat“ zeigt die letzten Zeilen mit [Hide], „Hidden“ alles, was schon
 * ausgeblendet ist. Die Liste ist ein Stand vom Öffnen: Geklickte Zeilen bleiben an ihrem Platz und neue kommen erst auf
 * Knopfdruck dazu, damit unter der Maus nichts springt.
 */
public class ChatHideScreen extends Screen {
	private static final int LINE = 9, PAD = 3, BUTTON = 38, BAR = 5;
	private static final String WORDS = "Numbers can always change. Click a word that changes too, like a name.";

	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {
	}

	/** Ein Wort einer Regel mit seinem Platz im Text. */
	private record Word(int index, List<String> parts, int x, int line, int width) {
	}

	private static final class Row {
		/** Zeile, wie sie im Chat stand; null im Reiter „Hidden“. */
		final Component chat;
		/** Regel dieser Zeile. Im Reiter „Chat“ gilt sie erst nach dem Klick auf [Hide]. */
		final HideRule rule;
		List<FormattedCharSequence> lines = List.of();
		List<Word> words = List.of();
		int height;

		Row(Component chat, HideRule rule) {
			this.chat = chat;
			this.rule = rule;
		}
	}

	private final Screen parent;
	private final List<Hit> hits = new ArrayList<>();
	private final List<Row> rows = new ArrayList<>();
	private boolean hiddenTab;
	private String hint = "";
	/** Stand von {@code RECENT.added()} beim Laden der Liste. */
	private long seen;
	private double scroll;
	private boolean dragging;
	private int layoutWidth = -1;
	private int contentHeight;
	private int listX1, listX2, listY1, listY2;

	public ChatHideScreen(Screen parent) {
		super(Component.literal("Hide chat lines"));
		this.parent = parent;
		load(false);
	}

	private static List<HideRule> rules() {
		return BlazeUtils.config().chat.hideLines;
	}

	private void load(boolean hidden) {
		hiddenTab = hidden;
		rows.clear();
		seen = ChatDisplay.RECENT.added();
		if (hidden) {
			for (HideRule r : rules().reversed()) rows.add(new Row(null, r)); // zuletzt ausgeblendete zuerst
		} else {
			for (var e : ChatDisplay.RECENT.list()) {
				if (HideRule.find(rules(), e.text()) != null) continue;
				Component line = e.count() == 1 ? e.line()
						: e.line().copy().append(Component.literal(ChatStacker.suffix(e.count())).withStyle(ChatFormatting.GRAY));
				rows.add(new Row(line, HideRule.of(e.text())));
			}
		}
		hint = hidden ? WORDS : "Hide a line and you never see it again.";
		scroll = hidden ? 0 : Double.MAX_VALUE;
		layoutWidth = -1;
	}

	private void hide(HideRule rule) {
		rules().add(rule);
		ChatDisplay.hide(rule);
		hint = WORDS;
	}

	private void unhide(HideRule rule) {
		rules().remove(rule);
		ChatDisplay.unhide(rule);
	}

	private void free(HideRule rule, int word) {
		if (rule.toggle(word)) {
			ChatDisplay.unhide(rule);
			ChatDisplay.hide(rule);
		} else hint = "One word has to stay, or every line would be hidden.";
	}

	// ------------------------------------------------------------------ Zeichnen

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, width, height, 0x90000000);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		super.extractRenderState(g, mx, my, delta);
		hits.clear();
		Font font = Minecraft.getInstance().font;
		int w = Math.min(width - 16, 440), h = Math.min(height - 16, 300);
		int bx = (width - w) / 2, by = (height - h) / 2;
		Ui.pixelRect(g, bx, by, bx + w, by + h, Theme.BG_RAISED);
		Ui.text(g, font, "HIDE CHAT LINES", bx + 10, by + 8, 1, Theme.TEXT, false);
		int x = tab(g, font, mx, my, bx + w - 10, by, rules().isEmpty() ? "Hidden" : "Hidden (" + rules().size() + ")", true);
		tab(g, font, mx, my, x - 14, by, "Chat", false);
		Ui.hair(g, bx, bx + w, by + 21, Theme.LINE);

		listX1 = bx + 6;
		listX2 = bx + w - 6;
		listY1 = by + 25;
		listY2 = by + h - 39;
		list(g, font, mx, my);
		footer(g, font, mx, my, bx, by, w, h);
	}

	/** Reiter rechtsbündig vor {@code right}. @return seine linke Kante */
	private int tab(GuiGraphicsExtractor g, Font font, int mx, int my, int right, int by, String label, boolean hidden) {
		int x1 = right - font.width(label);
		boolean on = hiddenTab == hidden, hover = Ui.inside(mx, my, x1 - 5, by + 2, right + 5, by + 21);
		Ui.text(g, font, label, x1, by + 8, 1, on ? Theme.ACCENT : hover ? Theme.TEXT : Theme.TEXT_3, false);
		if (on) g.fill(x1, by + 20, right, by + 22, Theme.ACCENT);
		hits.add(new Hit(x1 - 5, by + 2, right + 5, by + 21, () -> load(hidden)));
		return x1;
	}

	private void footer(GuiGraphicsExtractor g, Font font, int mx, int my, int bx, int by, int w, int h) {
		Ui.hair(g, bx, bx + w, by + h - 35, Theme.LINE);
		int y = by + h - 31, y2 = by + h - 18;
		boolean off = !ChatDisplay.hides();
		Ui.text(g, font, off ? "Hiding is off, so every line stays visible." : hint, bx + 10, y, 1, off ? Theme.WARN : Theme.TEXT_2, false);
		if (off) {
			button(g, font, mx, my, bx + 8, y2, bx + 70, "Turn on", false, () -> {
				BlazeUtils.config().chat.enabled = true;
				BlazeUtils.config().features.put("G16", true);
				rules().forEach(ChatDisplay::hide);
			});
		} else if (!hiddenTab && ChatDisplay.RECENT.added() > seen) {
			long n = ChatDisplay.RECENT.added() - seen;
			String label = n == 1 ? "Show 1 new line" : "Show " + n + " new lines";
			button(g, font, mx, my, bx + 8, y2, bx + 20 + font.width(label), label, false, () -> load(false));
		}
		button(g, font, mx, my, bx + w - 70, y2, bx + w - 8, "Done", true, this::onClose);
	}

	private void list(GuiGraphicsExtractor g, Font font, int mx, int my) {
		if (rows.isEmpty()) {
			Ui.textCentered(g, font, hiddenTab ? "Nothing hidden yet." : "No chat lines yet.", (listX1 + listX2) / 2f, (listY1 + listY2) / 2f - 4, 1, Theme.TEXT_3);
			return;
		}
		int textWidth = listX2 - listX1 - BAR - BUTTON - 12 - (hiddenTab ? font.width("9999×") : 0);
		if (textWidth != layoutWidth) layout(font, textWidth);
		int view = listY2 - listY1, max = Math.max(0, contentHeight - view);
		int thumb = Math.max(16, view * view / Math.max(1, contentHeight));
		if (dragging) scroll = (my - listY1 - thumb / 2.0) * max / Math.max(1, view - thumb);
		scroll = Math.max(0, Math.min(max, scroll));

		g.enableScissor(listX1, listY1, listX2, listY2);
		int y = listY1 - (int) scroll + Math.max(0, hiddenTab ? 0 : view - contentHeight); // wenige Zeilen stehen unten, wie im Chat
		for (Row row : rows) {
			if (y + row.height > listY1 && y < listY2) row(g, font, mx, my, row, y, textWidth);
			y += row.height;
		}
		g.disableScissor();
		if (max > 0) {
			int at = listY1 + (int) Math.round((view - thumb) * scroll / max);
			g.fill(listX2 - 3, listY1, listX2 - 1, listY2, Theme.LINE);
			g.fill(listX2 - 3, at, listX2 - 1, at + thumb, dragging ? Theme.TEXT_2 : Theme.TEXT_3);
		}
	}

	private void row(GuiGraphicsExtractor g, Font font, int mx, int my, Row row, int y, int textWidth) {
		int right = listX2 - BAR;
		boolean inList = my >= listY1 && my < listY2 && !dragging;
		if (inList && Ui.inside(mx, my, listX1, y, right, y + row.height)) g.fill(listX1, y, right, y + row.height, Theme.BG_HOVER);
		// Eigene Regel dieser Zeile, sonst vielleicht eine andere, die sie mittrifft
		HideRule by = rules().contains(row.rule) ? row.rule : hiddenTab ? null : HideRule.find(rules(), row.rule.text);
		int x = listX1 + 4, top = y + PAD;
		if (by == null && row.chat != null) {
			for (FormattedCharSequence line : row.lines) {
				g.text(font, line, x, top, 0xFFFFFFFF, true);
				top += LINE;
			}
		} else words(g, font, mx, my, row, x, top, by == row.rule, inList);
		if (hiddenTab && row.rule.hidden > 0) {
			String n = row.rule.hidden > 9_999 ? "9999×" : row.rule.hidden + "×";
			Ui.text(g, font, n, right - BUTTON - 6 - font.width(n), y + PAD, 1, Theme.TEXT_3, false);
		}
		int x1 = right - BUTTON - 2, y1 = y + (row.height - 12) / 2;
		boolean hover = inList && Ui.inside(mx, my, x1, y1, x1 + BUTTON, y1 + 12);
		Ui.pixelRect(g, x1, y1, x1 + BUTTON, y1 + 12, hover ? Theme.LINE_STRONG : Theme.BG_INPUT);
		String label = by == null ? "Hide" : hiddenTab ? "Show" : "Undo";
		Ui.text(g, font, label, x1 + (BUTTON - font.width(label)) / 2f, y1 + 2, 1, hover ? Theme.TEXT : by == null ? Theme.TEXT_2 : Theme.ACCENT, false);
		int top1 = Math.max(y1, listY1), bottom1 = Math.min(y1 + 12, listY2);
		if (top1 < bottom1) hits.add(new Hit(x1, top1, x1 + BUTTON, bottom1, () -> {
			if (by == null) hide(row.rule);
			else unhide(by);
		}));
	}

	/** Ausgeblendete Zeile Wort für Wort; was abweichen darf, steht in der Akzentfarbe. */
	private void words(GuiGraphicsExtractor g, Font font, int mx, int my, Row row, int x, int y, boolean active, boolean inList) {
		int base = active && hiddenTab ? Theme.TEXT_2 : Theme.TEXT_3;
		for (Word w : row.words) {
			int wx = x + w.x, wy = y + w.line * LINE;
			boolean any = row.rule.isAny(w.index);
			if (active) {
				if (inList && Ui.inside(mx, my, wx - 1, wy - 1, wx + w.width + 1, wy + LINE - 1)) g.fill(wx - 1, wy - 1, wx + w.width + 1, wy + LINE - 1, Theme.LINE_STRONG);
				int top = Math.max(wy - 1, listY1), bottom = Math.min(wy + LINE - 1, listY2);
				if (top < bottom) hits.add(new Hit(wx - 1, top, wx + w.width + 1, bottom, () -> free(row.rule, w.index)));
			}
			for (int i = 0; i < w.parts.size(); i++) {
				String part = w.parts.get(i);
				g.text(font, part, wx, wy, active && (any || i % 2 == 1) ? Theme.ACCENT : base, false);
				wx += font.width(part);
			}
		}
	}

	/** Umbrüche und Höhen berechnen; jede Zeile bekommt gleich Platz für beide Darstellungen. */
	private void layout(Font font, int width) {
		layoutWidth = width;
		contentHeight = 0;
		int space = font.width(" ");
		for (Row row : rows) {
			if (row.chat != null) row.lines = font.split(row.chat, width);
			List<Word> words = new ArrayList<>();
			int x = 0, line = 0, i = 0;
			for (String s : row.rule.words()) {
				String fit = font.plainSubstrByWidth(s, width);
				int w = font.width(fit);
				if (x > 0 && x + w > width) {
					x = 0;
					line++;
				}
				words.add(new Word(i++, HideRule.parts(fit), x, line, w));
				x += w + space;
			}
			row.words = words;
			row.height = Math.max(row.lines.size(), line + 1) * LINE + 2 * PAD - 1;
			contentHeight += row.height;
		}
	}

	private void button(GuiGraphicsExtractor g, Font font, int mx, int my, int x1, int y1, int x2, String label, boolean primary, Runnable action) {
		int y2 = y1 + 14;
		boolean hover = Ui.inside(mx, my, x1, y1, x2, y2);
		Ui.pixelRect(g, x1, y1, x2, y2, primary ? Theme.ACCENT : hover ? Theme.BG_HOVER : Theme.BG_INPUT);
		Ui.text(g, font, label, (x1 + x2 - font.width(label)) / 2f, y1 + 3, 1, primary ? 0xFF0A0A0B : hover ? Theme.TEXT : Theme.TEXT_2, false);
		hits.add(new Hit(x1, y1, x2, y2, action));
	}

	// ------------------------------------------------------------------ Maus

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		for (Hit h : hits) {
			if (Ui.inside(mx, my, h.x1, h.y1, h.x2, h.y2)) {
				h.action.run();
				return true;
			}
		}
		if (Ui.inside(mx, my, listX2 - BAR, listY1, listX2 + 4, listY2)) {
			dragging = true;
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		scroll -= v * 45;
		return true;
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().gui.setScreen(parent);
	}

	/** Auch wenn der Server ein anderes Menü darüber öffnet. */
	@Override
	public void removed() {
		ConfigManager.saveConfig(BlazeUtils.config());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
