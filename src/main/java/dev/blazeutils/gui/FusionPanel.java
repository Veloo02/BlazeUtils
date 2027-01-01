package dev.blazeutils.gui;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.attributes.Attribute;
import dev.blazeutils.core.attributes.AttributeCalc;
import dev.blazeutils.core.attributes.AttributeCalc.Row;
import dev.blazeutils.core.attributes.MenuTitle;
import dev.blazeutils.core.text.Fmt;
import dev.blazeutils.core.text.Text;
import dev.blazeutils.hud.Canvas;
import dev.blazeutils.hud.FusionTree;
import dev.blazeutils.hud.HudRenderer;
import dev.blazeutils.hud.ShardIcon;
import dev.blazeutils.hud.Theme;
import dev.blazeutils.hud.Ui;
import dev.blazeutils.mc.AttributeCosts;
import dev.blazeutils.mc.AttributeReader;
import dev.blazeutils.mc.KeyCodes;
import dev.blazeutils.mc.PanelClicks;
import dev.blazeutils.mc.SidebarReader;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.Comparator;
import java.util.List;

/**
 * U5: kleine Ansicht neben der Fusion-Maschine. Oben wählt man einen Shard, darunter steht sein Rezept als Baum. Nur zum Ablesen:
 * Einlegen und fusionieren muss man selbst.
 */
public final class FusionPanel {
	/** Breite des Panels und einer Kiste, Abstand dazwischen, Rand innen, Platz für einen Kopf. Mehr Reihen Köpfe muss man scrollen. */
	private static final int W = 204, CHEST = 176, GAP = 5, PAD = 7, CELL = 20, ROWS = 4;
	/** Höhe über den Köpfen und zwischen Köpfen und Baum. */
	private static final int TOP = 19, BETWEEN = 21;
	/** So weit ist gescrollt (Reihen, Pixel). Bleibt beim Wechsel zwischen den Menüs der Maschine. */
	private static int headScroll, treeScroll;

	private final Canvas c = new Canvas(Minecraft.getInstance().font);
	private float scale = 1;
	private int x, y, right, bottom, treeTop;
	private boolean shown, broken;

	private FusionPanel() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof AbstractContainerScreen<?>) || !MenuTitle.fusion(Text.clean(screen.getTitle().getString()))) return;
			FusionPanel p = new FusionPanel();
			ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> p.draw(s, g, mx, my)); // noch unter den Tooltips der Kiste
			PanelClicks.register(screen, p::click);
			ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, dx, dy) -> !p.scroll(mx, my, dy));
		});
	}

	private void draw(Screen screen, GuiGraphicsExtractor g, int mouseX, int mouseY) {
		shown = !broken && BlazeUtils.config().feature("U5") && SidebarReader.onSkyBlock(Minecraft.getInstance());
		if (!shown) return;
		try {
			place(screen);
			c.begin(g, scale, (int) (screen.width / scale), (int) (screen.height / scale), mouseX, mouseY);
			AttributeCalc calc = AttributeReader.state().open().isEmpty() ? null : AttributeCosts.get();
			List<Row> rows = calc == null ? List.of() : calc.rows().stream().filter(r -> r.fuses() && r.fuse() != null)
					.sorted(Comparator.comparing(r -> r.kept() == null)).toList(); // wofür man schon einkauft, zuerst
			if (rows.isEmpty()) note(screen, AttributeReader.state().all().isEmpty() ? "Open your Attribute Menu once, then your recipes show up here."
					: AttributeReader.state().open().isEmpty() ? "All your attributes are maxed."
					: calc == null ? "Waiting for Bazaar prices …" : "Nothing to fuse. Buying is cheaper right now.");
			else recipes(screen, rows);
			c.end();
		} catch (RuntimeException e) {
			broken = true;
			BlazeUtils.LOG.warn("Fusion panel failed", e);
			BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Fusion panel", e);
		}
	}

	/** Links neben die Kiste, rechts nur, wenn dort schon das Session-Panel steht. Reicht der Platz nicht, wird alles eine Stufe kleiner. */
	private void place(Screen screen) {
		int gui = Math.max(1, (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale())), s = gui, side = (screen.width - CHEST) / 2 - 3;
		while (s > 1 && (side * gui / s < W + GAP || screen.height * gui / s < 300)) s--;
		scale = s / (float) gui;
		int w = Math.min(W, (int) (side / scale) - GAP);
		int[] session = HudRenderer.SESSION_BUTTONS.isEmpty() ? null : HudRenderer.BOUNDS.get("session");
		boolean taken = session != null && session[0] < side && session[2] < screen.width - side;
		x = taken ? (int) Math.ceil((screen.width + CHEST) / 2f / scale) + GAP : (int) ((screen.width - CHEST) / 2f / scale) - GAP - w;
		right = x + w;
	}

	private void box(int top, int height) {
		y = top;
		bottom = top + height;
		Ui.box(c.g, x, y, right, bottom, Theme.alpha(Theme.BG_BASE, 0xFF), Theme.LINE_STRONG);
	}

	/** Oberkante einer Kiste mit sechs Reihen, höher nur, wenn es sonst unten nicht passt. */
	private int top(Screen screen, int height) {
		int all = (int) (screen.height / scale);
		return Math.max(6, Math.min((int) ((screen.height - 222) / 2f / scale), all - 6 - height));
	}

	private void note(Screen screen, String text) {
		List<String> lines = SettingsScreen.wrap(c.font, text, right - x - 2 * PAD);
		box(top(screen, 0), lines.size() * 11 + 2 * PAD - 2);
		for (int i = 0; i < lines.size(); i++) c.text(lines.get(i), x + PAD, y + PAD + i * 11, Theme.TEXT_2);
		treeTop = bottom;
	}

	private void recipes(Screen screen, List<Row> rows) {
		Row row = rows.stream().filter(r -> r.attribute().id().equals(AttributeCalcScreen.picked)).findFirst().orElse(rows.getFirst());
		int left = x + PAD, end = right - PAD, columns = Math.max(1, (end - left + 2) / CELL), all = Math.ceilDiv(rows.size(), columns), seen = Math.min(ROWS, all);
		int above = TOP + seen * CELL + BETWEEN, room = (int) (screen.height / scale) - 12 - above - PAD;
		// Die Oberkante richtet sich nach dem größten Baum, sonst springen die Köpfe beim Auswählen unter der Maus weg
		int most = rows.stream().mapToInt(r -> treeHeight(r, room)).max().orElse(0), tree = treeHeight(row, room), line = line(row, room);
		box(top(screen, above + most + PAD), above + tree + PAD);
		treeTop = y + above;

		c.text("Pick a shard to fuse", left, y + PAD, Theme.TEXT);
		headScroll = Math.clamp(headScroll, 0, all - seen);
		for (int i = headScroll * columns; i < Math.min(rows.size(), (headScroll + seen) * columns); i++) {
			head(rows.get(i), rows.get(i) == row, left + i % columns * CELL, y + TOP + (i / columns - headScroll) * CELL);
		}
		c.scrollbar(right - 2, y + TOP, y + TOP + seen * CELL - 2, all * CELL - 2, headScroll * CELL);

		c.g.fill(left, treeTop - BETWEEN + 2, end, treeTop - BETWEEN + 3, Theme.HAIR);
		c.text("Fuse from bottom to top", left, treeTop - 13, Theme.TEXT_2);
		int total = row.fuse().tree().size() * line;
		treeScroll = Math.clamp(treeScroll, 0, Math.max(0, total - tree));
		c.cutOff(left, treeTop, end, treeTop + tree);
		FusionTree.draw(c, row.fuse(), left, treeTop - treeScroll, end, line, german());
		c.cutOffEnd();
		c.scrollbar(right - 2, treeTop, treeTop + tree, total, treeScroll);
	}

	/** So hoch ist eine Zeile im Baum: niedriger, wenn er sonst nicht ganz zu sehen wäre. */
	private static int line(Row r, int room) {
		return Math.clamp(room / r.fuse().tree().size(), 12, 15);
	}

	private static int treeHeight(Row r, int room) {
		return Math.min(room, r.fuse().tree().size() * line(r, room));
	}

	private void head(Row r, boolean on, int x, int y) {
		Attribute a = r.attribute();
		int color = ShardIcon.color(a.rarity()), size = CELL - 2;
		boolean hover = c.hit(x, y, x + size, y + size, () -> {
			AttributeCalcScreen.picked = a.id();
			treeScroll = 0;
		});
		c.g.fill(x, y, x + size, y + size, Theme.alpha(color, on ? 0x60 : hover ? 0x40 : 0x1C));
		ShardIcon.draw(c.g, a.id(), x + 1, y + 1, size - 2);
		if (r.kept() != null) c.g.fill(x, y + size - 1, x + size, y + size, Theme.GOOD);
		if (on) Ui.frame(c.g, x, y, x + size, y + size, Theme.light(color, .3f));
		if (!hover) return;
		c.tip(Fmt.grouped(r.need(), german()) + "× " + a.shard() + " Shard", Theme.light(color, .4f));
		c.tip(a.name(), Theme.TEXT_2);
		if (r.kept() != null) c.tip("You already buy for this one.", Theme.GOOD);
	}

	private boolean over(double mouseX, double mouseY) {
		return shown && Ui.inside(mouseX / scale, mouseY / scale, x, y, right, bottom);
	}

	/** Jeder Klick auf das Panel gehört ihm, auch neben die Köpfe: Für das Spiel wäre es ein Klick neben die Kiste. */
	private boolean click(MouseButtonEvent event) {
		if (!over(event.x(), event.y())) return false;
		if (event.button() == KeyCodes.MOUSE_LEFT) c.click(event.x(), event.y());
		return true;
	}

	private boolean scroll(double mouseX, double mouseY, double amount) {
		if (!over(mouseX, mouseY)) return false;
		if (mouseY / scale < treeTop) headScroll -= (int) Math.signum(amount);
		else treeScroll -= (int) Math.round(amount * 16);
		return true;
	}

	private static boolean german() {
		return BlazeUtils.config().germanNumbers;
	}
}
