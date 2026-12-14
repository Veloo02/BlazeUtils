package dev.blazeutils.gui;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.config.Profiles;
import dev.blazeutils.hud.HudRenderer;
import dev.blazeutils.hud.Theme;
import dev.blazeutils.hud.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * A15 Erst-Start-Assistent: (1) Willkommen + Regel-Hinweis, (2) Layout wählen mit Vorschau, (3) Chat-Filter und Zahlenformat.
 * Erscheint einmal beim ersten Betreten einer Welt; später über {@code /blazeutils setup} oder das Menü.
 */
public class SetupScreen extends Screen {
	private static final int W = 260, H = 170;
	private static final String[] LAYOUTS = {"Standard", "Minimal", "Alles"};
	private static final String[] LAYOUT_DESC = {
			"Splits, Boss-Panel, Attunement, Session – empfohlen",
			"Nur Attunement, Phase und große Warnungen",
			"Jede Anzeige an (Fire Pillar bleibt, wie du sie hast)"};

	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {
	}

	private final List<Hit> hits = new ArrayList<>();
	private int page;
	private int layout;

	public SetupScreen() {
		super(Component.literal("BlazeUtils einrichten"));
		String current = BlazeUtils.config().profile;
		for (int i = 0; i < LAYOUTS.length; i++) if (LAYOUTS[i].equals(current)) layout = i;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		// Seite 2 zeigt die Vorschau der Anzeigen dahinter → nur leicht abdunkeln
		g.fill(0, 0, width, height, page == 1 ? 0x40000000 : Theme.BG_BASE);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		super.extractRenderState(g, mx, my, delta);
		hits.clear();
		Font font = Minecraft.getInstance().font;
		BlazeConfig cfg = BlazeUtils.config();
		HudRenderer.previewAll = page == 1;

		int x1 = (width - W) / 2, y1 = page == 1 ? height - H - 8 : (height - H) / 2;
		int x2 = x1 + W, y2 = y1 + H;
		Ui.pixelRect(g, x1, y1, x2, y2, Theme.BG_RAISED);
		Ui.text(g, font, "BLAZE", x1 + 10, y1 + 9, 1, Theme.ACCENT, true);
		Ui.text(g, font, "UTILS", x1 + 10 + font.width("BLAZE"), y1 + 9, 1, Theme.TEXT, true);
		Ui.textRight(g, font, (page + 1) + " / 3", x2 - 10, y1 + 9, 1, Theme.TEXT_3);
		Ui.hair(g, x1, x2, y1 + 22, Theme.LINE);
		int y = y1 + 30;

		switch (page) {
			case 0 -> {
				Ui.text(g, font, "Willkommen!", x1 + 10, y, 1, Theme.TEXT, false);
				y += 16;
				for (String line : new String[]{
						"BlazeUtils hilft beim Blaze Slayer: Attunement,",
						"Phasen, Splits, Drops, Profit und Statistik.",
						"",
						"Wichtig: Der Mod zeigt nur an, was das Spiel",
						"ohnehin zeigt. Er klickt nie, wechselt keine Items",
						"und sendet nichts an den Server.",
						"SkyBlock-Hilfsmods laufen auf eigenes Risiko."}) {
					Ui.text(g, font, line, x1 + 10, y, 1, Theme.TEXT_2, false);
					y += 11;
				}
			}
			case 1 -> {
				Ui.text(g, font, "Welche Anzeigen? (Vorschau oben)", x1 + 10, y, 1, Theme.TEXT, false);
				y += 16;
				for (int i = 0; i < LAYOUTS.length; i++) {
					boolean sel = i == layout;
					boolean hover = Ui.inside(mx, my, x1 + 8, y, x2 - 8, y + 24);
					Ui.pixelRect(g, x1 + 8, y, x2 - 8, y + 24, sel ? Theme.ACCENT_DIM : hover ? Theme.BG_HOVER : Theme.BG_INPUT);
					Ui.text(g, font, LAYOUTS[i], x1 + 14, y + 3, 1, sel ? Theme.TEXT : Theme.TEXT_2, false);
					Ui.text(g, font, LAYOUT_DESC[i], x1 + 14, y + 13, 1, Theme.TEXT_3, false);
					final int idx = i;
					hits.add(new Hit(x1 + 8, y, x2 - 8, y + 24, () -> {
						layout = idx;
						Profiles.apply(cfg, LAYOUTS[idx]);
					}));
					y += 27;
				}
			}
			default -> {
				Ui.text(g, font, "Chat und Zahlen", x1 + 10, y, 1, Theme.TEXT, false);
				y += 16;
				y = toggleRow(g, font, mx, my, x1, x2, y, "Chat-Filter", "Slayer-Meldungen weg, nur seltene Drops",
						cfg.chat.enabled, () -> cfg.chat.enabled = !cfg.chat.enabled);
				y = toggleRow(g, font, mx, my, x1, x2, y, "Deutsches Zahlenformat", "„1,2 Mio.“ statt „1.2M“",
						cfg.germanNumbers, () -> cfg.germanNumbers = !cfg.germanNumbers);
				Ui.text(g, font, "Sprache: Deutsch. Alles lässt sich später ändern:", x1 + 10, y + 4, 1, Theme.TEXT_3, false);
				Ui.text(g, font, "Taste I, /blazeutils oder Knopf im Esc-Menü.", x1 + 10, y + 15, 1, Theme.TEXT_3, false);
			}
		}

		// Knöpfe unten
		int by = y2 - 24;
		if (page > 0) button(g, font, mx, my, x1 + 8, by, x1 + 78, by + 16, "Zurück", false, () -> page--);
		else button(g, font, mx, my, x1 + 8, by, x1 + 88, by + 16, "Überspringen", false, this::finish);
		if (page < 2) button(g, font, mx, my, x2 - 78, by, x2 - 8, by + 16, "Weiter", true, () -> page++);
		else button(g, font, mx, my, x2 - 78, by, x2 - 8, by + 16, "Fertig", true, this::finish);
	}

	private int toggleRow(GuiGraphicsExtractor g, Font font, int mx, int my, int x1, int x2, int y, String label, String desc,
						  boolean on, Runnable toggle) {
		boolean hover = Ui.inside(mx, my, x1 + 8, y, x2 - 8, y + 24);
		Ui.pixelRect(g, x1 + 8, y, x2 - 8, y + 24, hover ? Theme.BG_HOVER : Theme.BG_INPUT);
		Ui.text(g, font, label, x1 + 14, y + 3, 1, Theme.TEXT, false);
		Ui.text(g, font, desc, x1 + 14, y + 13, 1, Theme.TEXT_3, false);
		int tx = x2 - 30, ty = y + 8;
		g.fill(tx, ty, tx + 16, ty + 8, on ? Theme.ACCENT_DIM : Theme.LINE_STRONG);
		g.fill(on ? tx + 9 : tx + 1, ty + 1, on ? tx + 15 : tx + 7, ty + 7, on ? Theme.ACCENT : Theme.TEXT_3);
		hits.add(new Hit(x1 + 8, y, x2 - 8, y + 24, toggle));
		return y + 27;
	}

	private void button(GuiGraphicsExtractor g, Font font, int mx, int my, int x1, int y1, int x2, int y2, String label,
						boolean primary, Runnable action) {
		boolean hover = Ui.inside(mx, my, x1, y1, x2, y2);
		Ui.pixelRect(g, x1, y1, x2, y2, primary ? (hover ? 0xFFFF8540 : Theme.ACCENT) : (hover ? Theme.BG_HOVER : Theme.BG_INPUT));
		Ui.textCentered(g, font, label, (x1 + x2) / 2f, y1 + 4, 1, primary ? 0xFF0A0A0B : Theme.TEXT_2);
		hits.add(new Hit(x1, y1, x2, y2, action));
	}

	private void finish() {
		BlazeUtils.config().setupDone = true;
		onClose();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (Ui.inside(event.x(), event.y(), h.x1, h.y1, h.x2, h.y2)) {
				h.action.run();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void onClose() {
		HudRenderer.previewAll = false;
		// Auch mit ESC gilt der Assistent als gesehen – er soll nicht bei jedem Start wiederkommen
		BlazeUtils.config().setupDone = true;
		ConfigManager.saveConfig(BlazeUtils.config());
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
