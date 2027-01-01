package dev.blazeutils.gui;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.blazeutils.BlazeUtils;
import dev.blazeutils.Messages;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.core.attributes.Attribute;
import dev.blazeutils.core.attributes.AttributeCalc;
import dev.blazeutils.core.attributes.AttributeCalc.Row;
import dev.blazeutils.core.attributes.AttributeCalc.Show;
import dev.blazeutils.core.attributes.AttributeCalc.Sort;
import dev.blazeutils.core.attributes.AttributeState;
import dev.blazeutils.core.attributes.FusionBook.Recipe;
import dev.blazeutils.core.attributes.FusionBook.Shard;
import dev.blazeutils.core.attributes.FusionPlan;
import dev.blazeutils.core.attributes.ShardRarity;
import dev.blazeutils.core.attributes.TileGrid;
import dev.blazeutils.core.text.Fmt;
import dev.blazeutils.hud.ShardIcon;
import dev.blazeutils.hud.Theme;
import dev.blazeutils.hud.Ui;
import dev.blazeutils.mc.AttributeCosts;
import dev.blazeutils.mc.AttributeReader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * U2/U3: Attribut-Rechner ({@code /attributecalc}). Links alle offenen Attribute nach Seltenheit, rechts das Rezept zum angeklickten als
 * Baum. Ein Klick auf einen Shard im Baum schreibt den Bazaar-Befehl nur ins Chatfeld, abschicken muss ihn der Spieler.
 */
public class AttributeCalcScreen extends Screen {
	/** Breite der Karte rechts, Abstand zwischen zwei Reihen, Höhe einer Überschrift und Rand unter den Kacheln. */
	private static final int CARD = 222, GAP = 5, HEAD = 15, PAD = 4;
	/** So hoch ist die Hilfe unter dem Rezept. */
	private static final int HINT = 25;
	private static final int[][] GEM = {{4, 8}, {2, 10}, {1, 11}, {1, 11}, {2, 10}, {3, 9}, {4, 8}, {5, 7}};

	/** Die Auswahl bleibt: Wer zwischendurch auf der Bazaar-Seite war, macht danach an derselben Stelle weiter. */
	private static Show show = Show.ALL;
	private static Sort sort = Sort.COST;
	/** Nur diese Seltenheit, null = alle. */
	private static ShardRarity only;
	/** ID des angeklickten Attributs, null = das teuerste. */
	private static String picked;
	/** Zeigt der Baum das Fusionieren (true) oder das Kaufen? Null = was billiger ist. */
	private static Boolean fusing;

	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {
	}

	/** Zeile mit einem Wert am rechten Rand. */
	private record Line(String left, int leftColor, String right, int rightColor) {
	}

	private record Group(ShardRarity rarity, AttributeCalc calc, boolean open) {
	}

	private final Screen parent;
	private final List<Hit> hits = new ArrayList<>();
	private final List<Line> tip = new ArrayList<>();
	private GuiGraphicsExtractor g;
	private float scale = 1;
	private int lw, lh, mx, my;
	/** Nur dazwischen kann man gerade etwas anklicken, der Rest ist weggescrollt. */
	private int clipTop, clipBottom;
	private int cardX, scroll, treeScroll;
	private boolean broken;

	/** @param parent dorthin geht es beim Schließen zurück, null = ins Spiel */
	public AttributeCalcScreen(Screen parent) {
		super(Component.literal("Attribute calculator"));
		this.parent = parent;
	}

	/** Nur ganze Vergrößerungen, sonst wird die Schrift unscharf. Ist das Spielfenster klein, zeigen wir alles eine Stufe kleiner. */
	@Override
	protected void init() {
		int gui = Math.max(1, (int) Math.round(minecraft.getWindow().getGuiScale())), s = gui;
		while (s > 1 && (width * gui / s < 540 || height * gui / s < 300)) s--;
		scale = s / (float) gui;
		lw = (int) (width / scale);
		lh = (int) (height / scale);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		graphics.fill(0, 0, width, height, 0x60000000);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		if (broken) return;
		try {
			draw(graphics, mouseX, mouseY);
		} catch (RuntimeException e) {
			broken = true;
			BlazeUtils.LOG.warn("Attribute window failed", e);
			BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Attribute window", e);
		}
	}

	@Override
	public void tick() {
		if (!broken) return;
		onClose();
		Messages.info("The attribute window had an error and closed.");
	}

	private void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		g = graphics;
		mx = (int) (mouseX / scale);
		my = (int) (mouseY / scale);
		hits.clear();
		tip.clear();
		int w = Math.min(600, lw - 16), h = Math.min(332, lh - 16), x = (lw - w) / 2, y = (lh - h) / 2;
		int left = x + 6, right = x + w - 6, top = y + 29, bottom = y + h - 6;
		cardX = right - CARD;
		AttributeState state = AttributeReader.state();
		AttributeCalc all = state.open().isEmpty() ? null : AttributeCosts.get();
		g.pose().pushMatrix();
		g.pose().scale(scale, scale);
		Ui.box(g, x, y, x + w, y + h, Theme.alpha(Theme.BG_BASE, 0xFF), Theme.LINE_STRONG); // deckend, sonst scheint das HUD durch
		g.fill(x + 1, y + 23, x + w - 1, y + 24, Theme.LINE);
		clip(0, lh);
		header(all, x + 8, y, right);
		if (all == null || all.rows().isEmpty()) {
			nothing(state, x + w / 2, y + h / 2);
		} else {
			AttributeCalc shown = all.only(show, only);
			Row row = shown.rows().stream().filter(r -> r.attribute().id().equals(picked)).findFirst()
					.orElse(shown.rows().isEmpty() ? null : shown.rows().getFirst());
			for (String note : notes(state, shown)) {
				bottom -= 11;
				text(Ui.cut(font, note, cardX - 10 - left), left, bottom + 3, Theme.WARN);
			}
			tiles(all, row, left, top, cardX - 10, bottom);
			card(state, shown, row, cardX, top, right, y + h - 6);
		}
		tooltip();
		g.pose().popMatrix();
	}

	// ------------------------------------------------------------------ Kopf

	private void header(AttributeCalc all, int x, int y, int right) {
		text("Attributes", x, y + 7, Theme.TEXT);
		if (all == null) return;
		x += font.width("Attributes") + 14;
		for (Show s : Show.values()) {
			String count = String.valueOf(all.only(s, only).rows().size());
			int name = font.width(s.label) + 4, w = name + font.width(count);
			boolean on = s == show, hover = hit(x - 5, y + 1, x + w + 5, y + 22, () -> {
				show = s;
				scroll = 0;
			});
			text(s.label, x, y + 7, on || hover ? Theme.TEXT : Theme.TEXT_3);
			text(count, x + name, y + 7, on ? Theme.TEXT_2 : Theme.TEXT_OFF);
			if (on) g.fill(x - 1, y + 21, x + w + 1, y + 23, Theme.ACCENT);
			x += w + 14;
		}
		BlazeConfig cfg = BlazeUtils.config();
		right = chip("Price", cfg.shardBuyOrders ? "Buy Order" : "Insta-Buy", right, y + 4, () -> {
			cfg.shardBuyOrders = !cfg.shardBuyOrders;
			ConfigManager.saveConfig(cfg);
		});
		chip("Sort", sort.label, right - 4, y + 4, () -> sort = Sort.values()[(sort.ordinal() + 1) % Sort.values().length]);
	}

	/** Knopf, der beim Klicken zum nächsten Wert springt. Antwort: seine linke Kante. */
	private int chip(String label, String value, int right, int y, Runnable next) {
		int name = font.width(label) + 5, x = right - name - font.width(value) - 10;
		boolean hover = hit(x, y, right, y + 15, next);
		Ui.box(g, x, y, right, y + 15, hover ? Theme.BG_HOVER : Theme.BG_RAISED, hover ? Theme.LINE_STRONG : Theme.LINE);
		text(label, x + 5, y + 4, Theme.TEXT_3);
		text(value, x + 5 + name, y + 4, Theme.TEXT);
		return x;
	}

	/** Was die Zahlen gerade falsch oder unvollständig macht. */
	private static List<String> notes(AttributeState state, AttributeCalc shown) {
		List<String> out = new ArrayList<>();
		if (shown != null && shown.unpriced() > 0) out.add(shown.unpriced() + " of them can't be bought or fused right now.");
		if (state.warning() != null) out.add(state.warning());
		if (!BlazeUtils.config().feature("U2")) out.add("\"Read Attribute Menu\" is off. Turn it on in the menu, tab Attributes.");
		return out;
	}

	/** Statt der Kacheln: was noch fehlt, damit man hier etwas sieht. */
	private void nothing(AttributeState state, int x, int y) {
		List<String> lines = new ArrayList<>();
		if (state.open().isEmpty()) {
			for (String s : state.status(System.currentTimeMillis(), german())) lines.addAll(List.of(s.split("(?<=\\.) ")));
			if (!BlazeUtils.config().feature("U2")) lines.addAll(notes(state, null));
		} else {
			lines.add("Waiting for Bazaar prices …");
			if (BlazeUtils.PRICES.shards().isEmpty() && !BlazeUtils.PRICES.lastError().isEmpty()) lines.add("Hypixel can't be reached right now. Trying again soon.");
		}
		y -= lines.size() * 6;
		for (int i = 0; i < lines.size(); i++) Ui.textCentered(g, font, lines.get(i), x, y + i * 12, 1, i == 0 ? Theme.TEXT : Theme.TEXT_2);
	}

	// ------------------------------------------------------------------ Links: Kacheln

	/** Eine Reihe je Seltenheit. Was nicht zum Filter passt, bleibt als schmale Überschrift stehen. */
	private void tiles(AttributeCalc all, Row chosen, int x, int y, int right, int bottom) {
		List<Group> groups = new ArrayList<>();
		for (ShardRarity r : List.of(ShardRarity.values()).reversed()) {
			AttributeCalc calc = all.only(show, r);
			groups.add(new Group(r, calc, !calc.rows().isEmpty() && (only == null || only == r)));
		}
		List<Integer> counts = groups.stream().filter(Group::open).map(o -> o.calc.rows().size()).toList();
		TileGrid grid = TileGrid.fit(right - x - 9, bottom - y - groups.size() * (HEAD + GAP) + GAP - counts.size() * PAD, counts);
		float total = groups.size() * (HEAD + GAP) - GAP;
		for (int n : counts) total += grid.height(n) + PAD;
		scroll = Math.clamp(scroll, 0, Math.max(0, Math.round(total) - (bottom - y)));
		cutOff(x, y, right, bottom);
		float top = y - scroll;
		for (Group o : groups) {
			float end = top + HEAD + (o.open ? grid.height(o.calc.rows().size()) + PAD : 0);
			group(o, x, Math.round(top), right, Math.round(end));
			if (o.open) group(o, grid, chosen, x + 5, top + HEAD);
			top = end + GAP;
		}
		g.disableScissor();
		clip(0, lh);
		scrollbar(right + 5, y, bottom, Math.round(total), scroll);
	}

	/** Kasten und Überschrift. Ein Klick zeigt nur noch diese Seltenheit, der nächste wieder alle. */
	private void group(Group o, int x, int y, int right, int bottom) {
		int c = color(o.rarity), n = o.calc.rows().size();
		boolean hover = (n > 0 || only == o.rarity) && hit(x, y, right, y + HEAD, () -> {
			only = only == o.rarity ? null : o.rarity;
			scroll = 0;
		});
		g.fill(x, y, right, bottom, 0xFF101012);
		g.fillGradient(x, y, right, bottom, Theme.alpha(c, hover ? 0x50 : 0x34), Theme.alpha(c, 0x08));
		Ui.frame(g, x, y, right, bottom, Theme.alpha(c, 0x60));
		g.fill(x, y, x + 2, bottom, Theme.light(c, .2f));
		for (int i = 0; i < GEM.length; i++) g.fill(x + 6 + GEM[i][0], y + 4 + i, x + 6 + GEM[i][1], y + 5 + i, i < 2 ? Theme.light(c, .35f) : c);
		String name = name(o.rarity), count = (n == 0 ? "none " : n + " ") + (show == Show.ALL ? "open" : show.label.toLowerCase(Locale.ROOT));
		if (only == o.rarity) count += " · click for all";
		String sum = n == 0 ? "" : sort == Sort.SAVED ? "saves " + number(o.calc.saved()) : total(o.calc);
		int after = x + 28 + font.width(name), end = right - 5 - font.width(sum);
		text(name, x + 22, y + 4, Theme.light(c, .4f));
		if (after + font.width(count) < end) text(count, after, y + 4, Theme.TEXT_3); // in einem sehr schmalen Fenster ist die Summe wichtiger
		if (after < end) text(sum, end, y + 4, Theme.TEXT);
		if (hover) tip(only == o.rarity ? "Click to show every rarity." : "Click to show only " + name + ".", Theme.TEXT_2);
	}

	private void group(Group o, TileGrid grid, Row chosen, int x, float y) {
		List<Row> rows = sort.apply(o.calc.rows());
		int[] glow = null;
		for (int i = 0; i < rows.size(); i++) {
			float left = x + i % grid.columns() * (grid.width() + TileGrid.GAP), top = y + i / grid.columns() * (grid.height() + TileGrid.GAP);
			int x1 = Math.round(left), y1 = Math.round(top), x2 = Math.round(left + grid.width()), y2 = Math.round(top + grid.height());
			if (y2 <= clipTop || y1 >= clipBottom) continue; // weggescrollt: Köpfe zu zeichnen ist teuer
			Row r = rows.get(i);
			boolean on = chosen != null && r.attribute().id().equals(chosen.attribute().id());
			tile(r, on, x1, y1, x2, y2);
			if (on) glow = new int[]{x1, y1, x2, y2};
		}
		if (glow != null) Ui.neon(g, glow[0], glow[1], glow[2], glow[3], color(o.rarity), 3);
	}

	/** Bild und darunter, was das Attribut kostet: grün = fusionieren ist billiger, blau = kaufen. */
	private void tile(Row r, boolean on, int x1, int y1, int x2, int y2) {
		Attribute a = r.attribute();
		int c = color(a.rarity());
		boolean hover = hit(x1, y1, x2, y2, () -> {
			picked = a.id();
			fusing = null;
			treeScroll = 0;
		});
		g.fill(x1, y1, x2, y2, on ? Theme.alpha(c, 0x40) : hover ? 0x28FFFFFF : 0x70000000);
		float size = Math.min(x2 - x1 - 3, y2 - y1 - 12);
		ShardIcon.draw(g, a.id(), (x1 + x2 - size) / 2, y1 + 1, size);
		boolean priced = r.cheapest() < Double.POSITIVE_INFINITY, saving = sort == Sort.SAVED;
		String value = !priced ? "?" : !saving ? Fmt.tiny(r.cheapest(), german()) : r.saved() > 0 ? Fmt.tiny(r.saved(), german()) : "–";
		int valueColor = !priced ? Theme.WARN : saving && r.saved() == 0 ? Theme.TEXT_3 : r.fuseWins() ? Theme.GOOD : buying();
		Ui.textCentered(g, font, value, (x1 + x2 + 1) / 2f, y2 - 9, 1, valueColor);
		if (!hover) return;
		tip(a.name(), Theme.TEXT);
		tip(a.shard() + " Shard", Theme.light(c, .4f), level(a), Theme.TEXT_2);
		tip("Missing", Theme.TEXT_3, Fmt.grouped(r.need(), german()), Theme.TEXT);
		tip("Buy", Theme.TEXT_3, number(r.buy()), priced && !r.fuseWins() ? buying() : Theme.TEXT_2);
		tip("Fuse", Theme.TEXT_3, r.fuse() == null ? "not possible" : number(r.fuseCost()), r.fuseWins() ? Theme.GOOD : Theme.TEXT_2);
	}

	// ------------------------------------------------------------------ Rechts: Karte mit dem Rezept

	private void card(AttributeState state, AttributeCalc shown, Row r, int x, int y, int right, int bottom) {
		int c = r == null ? Theme.LINE_STRONG : color(r.attribute().rarity());
		g.fill(x, y, right, bottom, 0xFF0E0E10);
		g.fillGradient(x, y, right, bottom, Theme.alpha(c, 0x50), Theme.alpha(c, 0x08));
		Ui.neon(g, x, y, right, bottom, c, 4);
		int low = totals(state, shown, x + 9, right - 9, bottom);
		if (r == null) {
			text("No attribute matches this filter.", x + 9, y + 10, Theme.TEXT_2);
			return;
		}
		Attribute a = r.attribute();
		int tx = x + 55, room = right - 6 - tx;
		ShardIcon.draw(g, a.id(), x + 8, y + 8, 40);
		text(Ui.cut(font, a.name(), room), tx, y + 10, Theme.TEXT);
		String rest = " · " + level(a) + " · " + Fmt.grouped(r.need(), german()) + "×";
		text(Ui.cut(font, a.shard(), room - font.width(rest)) + rest, tx, y + 21, Theme.TEXT_2);
		boolean priced = r.cheapest() < Double.POSITIVE_INFINITY;
		String cost = number(r.cheapest());
		text(cost, tx, y + 33, !priced ? Theme.WARN : r.fuseWins() ? Theme.GOOD : buying());
		if (priced) text(Ui.cut(font, compare(r), room - font.width(cost) - 8), tx + font.width(cost) + 8, y + 33, Theme.TEXT_2);

		boolean fuse = r.fuse() != null && (fusing == null ? r.fuseWins() : fusing);
		low = bars(r, fuse, x + 9, right - 9, low - 8);
		g.fill(x + 9, y + 53, right - 9, y + 54, Theme.HAIR);
		if (r.shard() == null) text("This shard is too new for our recipes.", x + 9, y + 62, Theme.WARN);
		else tree(r, fuse ? r.fuse().tree() : List.of(new FusionPlan.Line(0, r.shard(), r.need(), r.buy(), null, false)), x + 9, y + 58, right - 9, low - 8);
	}

	/** Ein Satz neben dem Preis: was der andere Weg kosten würde. */
	private static String compare(Row r) {
		if (r.fuseWins()) return r.buy() == Double.POSITIVE_INFINITY ? "only by fusing" : "saves " + number(r.saved());
		return r.fuse() == null ? "can't be fused" : "fusing costs " + number(r.fuseCost());
	}

	/** Summen über alles, was links zu sehen ist. Antwort: Oberkante. */
	private int totals(AttributeState state, AttributeCalc shown, int x, int right, int bottom) {
		long now = System.currentTimeMillis();
		int n = shown.rows().size(), done = state.totals() == null ? state.maxed() : state.totals().maxed();
		int of = state.totals() == null ? state.all().size() : state.totals().total();
		String what = (show == Show.ALL && only == null ? "all " : "") + n + (show == Show.ALL ? "" : " " + show.label.toLowerCase(Locale.ROOT))
				+ (only == null ? "" : " " + name(only).toLowerCase(Locale.ROOT));
		List<Line> lines = List.of(
				new Line("Total, " + what, Theme.TEXT_3, total(shown), Theme.TEXT),
				new Line("Saved by fusing", Theme.TEXT_3, number(shown.saved()), shown.saved() > 0 ? Theme.GOOD : Theme.TEXT),
				new Line("Shards missing", Theme.TEXT_3, Fmt.grouped(shown.shards(), german()), Theme.TEXT),
				new Line("Maxed", Theme.TEXT_3, done + " / " + of, Theme.TEXT),
				new Line("Last read", Theme.TEXT_3, Fmt.ago(now - state.menuAt()), Theme.TEXT_2));
		int y = bottom - 2 - lines.size() * 11;
		g.fill(x, y - 6, right, y - 5, Theme.HAIR);
		lines(lines, x, right, y);
		if (Ui.inside(mx, my, x, y - 3, right, bottom)) {
			tip("Attribute Menu", Theme.TEXT_3, Fmt.ago(now - state.menuAt()), Theme.TEXT);
			tip("Hunting Box", Theme.TEXT_3, state.boxAt() == 0 ? "not counted yet" : Fmt.ago(now - state.boxAt()), state.boxAt() == 0 ? Theme.WARN : Theme.TEXT);
			tip("Bazaar prices", Theme.TEXT_3, Fmt.ago(now - AttributeCosts.pricesAt()), Theme.TEXT);
		}
		return y - 6;
	}

	/** Kaufen gegen Fusionieren als Balken. Ein Klick zeigt diesen Weg im Baum. Antwort: Oberkante. */
	private int bars(Row r, boolean fuse, int x, int right, int bottom) {
		int y = bottom - 21, numbers = 34;
		for (double v : new double[]{r.buy(), r.fuseCost()}) if (v < Double.POSITIVE_INFINITY) numbers = Math.max(numbers, font.width(number(v)) + 6);
		boolean priced = r.cheapest() < Double.POSITIVE_INFINITY;
		double most = Math.max(r.buy() < Double.POSITIVE_INFINITY ? r.buy() : 0, r.fuse() == null ? 0 : r.fuseCost());
		bar("Buy", r.buy(), "no price", most, !fuse, priced && !r.fuseWins() ? buying() : 0, x, y, right, right - numbers, false);
		bar("Fuse", r.fuseCost(), "can't be fused", most, fuse, r.fuseWins() ? Theme.GOOD : 0, x, y + 13, right, right - numbers, true);
		return y;
	}

	/** @param color Farbe des billigeren Wegs, 0 = der andere ist billiger */
	private void bar(String label, double value, String missing, double most, boolean on, int color, int x, int y, int right, int end, boolean way) {
		boolean possible = value < Double.POSITIVE_INFINITY;
		boolean hover = possible && !on && hit(x, y - 2, right, y + 10, () -> {
			fusing = way;
			treeScroll = 0;
		});
		text(label, x, y, on || hover ? Theme.TEXT : Theme.TEXT_3);
		if (!possible) {
			text(missing, x + 30, y, Theme.TEXT_3);
			return;
		}
		g.fill(x + 30, y, end, y + 8, hover ? 0x38FFFFFF : 0x20FFFFFF);
		int fill = color == 0 ? 0xFF55555E : color;
		// Verlauf von links nach rechts: fillGradient kann nur von oben nach unten, also um 90° gedreht
		g.pose().pushMatrix();
		g.pose().translate(x + 30, y + 8);
		g.pose().rotate((float) -Math.PI / 2);
		g.fillGradient(0, 0, 8, (int) Math.round((end - x - 30) * value / Math.max(1, most)), Theme.alpha(fill, 0x90), fill);
		g.pose().popMatrix();
		Ui.textRight(g, font, number(value), right, y, 1, color == 0 ? Theme.TEXT_2 : color);
		if (hover) tip(way ? "Click to see how to fuse it." : "Click to buy it instead.", Theme.TEXT_2);
	}

	/** Oben der gesuchte Shard, eingerückt darunter, woraus man ihn macht. */
	private void tree(Row r, List<FusionPlan.Line> lines, int x, int y, int right, int bottom) {
		// Möglichst so hoch, dass die Hilfe darunter noch passt
		int step = Math.min(27, (bottom - y - HINT) / lines.size());
		if (step < 22) step = Math.clamp((bottom - y) / lines.size(), 15, 22);
		int gap = step > 20 ? 5 : 2, total = lines.size() * step - gap;
		int deepest = lines.stream().mapToInt(FusionPlan.Line::depth).max().orElse(0), indent = Math.min(16, 40 / Math.max(1, deepest));
		treeScroll = Math.clamp(treeScroll, 0, Math.max(0, total - (bottom - y)));
		boolean scrolls = total > bottom - y;
		int end = scrolls ? right - 5 : right, wire = Theme.alpha(Theme.light(color(r.attribute().rarity()), .3f), 0x90);
		int[] drawn = new int[deepest + 1]; // je Ebene: bis hier geht der senkrechte Strich schon
		cutOff(x, y, right, bottom);
		int top = y - treeScroll;
		for (FusionPlan.Line l : lines) {
			int left = x + l.depth() * indent, middle = top + (step - gap) / 2;
			if (l.depth() > 0) {
				int stem = left - indent + 7;
				g.fill(stem, drawn[l.depth() - 1], stem + 1, middle, wire);
				g.fill(stem, middle, left, middle + 1, wire);
				drawn[l.depth() - 1] = middle + 1;
			}
			drawn[l.depth()] = top + step - gap;
			node(r, l, left, top, end, top + step - gap);
			top += step;
		}
		g.disableScissor();
		clip(0, lh);
		scrollbar(right + 1, y, bottom, total, treeScroll);
		if (bottom - top < HINT) return;
		g.fill(x, top, right, top + 1, Theme.HAIR);
		if (r.cheapest() == Double.POSITIVE_INFINITY) {
			text("Nobody sells it right now.", x, top + 7, Theme.WARN);
		} else if (lines.size() == 1) {
			text("Click it, then press Enter to open", x, top + 7, Theme.TEXT_2);
			text("it on the Bazaar.", x, top + 17, Theme.TEXT_2);
		} else {
			text("Click the dark ones to buy them, then", x, top + 7, Theme.TEXT_2);
			text("fuse the rest from bottom to top.", x, top + 17, Theme.TEXT_2);
		}
	}

	/** Dunkel = kaufen (anklickbar), grün = selbst fusionieren. */
	private void node(Row r, FusionPlan.Line l, int x, int y, int right, int bottom) {
		Shard s = l.shard();
		int ty = y + (bottom - y - 8) / 2, icon = Math.min(16, bottom - y - 2), end;
		boolean buy = l.step() == null, hover;
		if (buy) {
			hover = hit(x, y, right, bottom, () -> searchBazaar(s));
			Ui.box(g, x, y, right, bottom, hover ? Theme.BG_HOVER : Theme.BG_RAISED, hover ? Theme.ACCENT : Theme.LINE);
			text("▶", right - 11, ty, hover ? Theme.ACCENT : Theme.TEXT_3);
			String cost = number(l.cost());
			end = right - 16 - font.width(cost);
			text(cost, end, ty, l.cost() < Double.POSITIVE_INFINITY ? Theme.TEXT : Theme.WARN);
		} else {
			hover = Ui.inside(mx, my, x, Math.max(y, clipTop), right, Math.min(bottom, clipBottom));
			g.fill(x, y, right, bottom, Theme.alpha(Theme.GOOD, hover ? 0x28 : 0x16));
			Ui.frame(g, x, y, right, bottom, Theme.alpha(Theme.GOOD, 0x50));
			String how = l.below() ? "see below" : "fuse " + Fmt.grouped(l.step().crafts(), german()) + "×";
			end = right - 5 - font.width(how);
			text(how, end, ty, l.below() ? Theme.TEXT_2 : Theme.GOOD);
		}
		ShardIcon.draw(g, s.id(), x + 4, y + (bottom - y - icon) / 2f, icon);
		int tx = x + 8 + icon;
		text(Ui.cut(font, Fmt.grouped(l.amount(), german()) + "× " + s.name(), end - 4 - tx), tx, ty, Theme.light(color(s.rarity()), .3f));
		if (hover) explain(r, l);
	}

	private void explain(Row r, FusionPlan.Line l) {
		Shard s = l.shard();
		tip(Fmt.grouped(l.amount(), german()) + "× " + s.name() + " Shard", Theme.light(color(s.rarity()), .4f));
		if (l.step() == null) {
			if (l.cost() < Double.POSITIVE_INFINITY) tip("Price each", Theme.TEXT_3, number(l.cost() / l.amount()), Theme.TEXT);
			int total = r.fuse() == null ? 0 : r.fuse().buy().stream().filter(b -> b.shard() == s).mapToInt(FusionPlan.Buy::amount).sum();
			if (l.depth() > 0 && total > l.amount()) tip("Needed in total", Theme.TEXT_3, Fmt.grouped(total, german()), Theme.TEXT);
			tip("Click, then press Enter to open the Bazaar.", Theme.TEXT_2);
		} else if (l.below()) {
			tip("You fuse them all at once further down.", Theme.TEXT_2);
		} else {
			Recipe recipe = l.step().recipe();
			tip("One fusion", Theme.TEXT_3, part(recipe.first(), recipe.first().fuseAmount()) + " + " + part(recipe.second(), recipe.second().fuseAmount()), Theme.TEXT);
			tip("You get", Theme.TEXT_3, part(s, recipe.amount()), Theme.TEXT);
			tip("All " + Fmt.grouped(l.step().crafts(), german()) + " fusions", Theme.TEXT_3, number(l.step().cost()), Theme.TEXT);
			if (l.step().made() > l.amount()) tip("Left over", Theme.TEXT_3, String.valueOf(l.step().made() - l.amount()), Theme.TEXT);
		}
	}

	private static String part(Shard s, int amount) {
		return amount + "× " + s.name();
	}

	/** Schreibt den Befehl fertig ins Chatfeld. Abschicken muss ihn der Spieler: Die Mod sendet selbst nie Befehle. */
	private void searchBazaar(Shard s) {
		minecraft.gui.setScreen(new ChatScreen(s.bazaarCommand(), false));
	}

	// ------------------------------------------------------------------ Helfer

	private static int color(ShardRarity r) {
		return switch (r) {
			case COMMON -> 0xFFB9C2D0;
			case UNCOMMON -> 0xFF22C55E;
			case RARE -> 0xFF338CED;
			case EPIC -> 0xFFA855F7;
			case LEGENDARY -> 0xFFF59E0B;
		};
	}

	private static String name(ShardRarity r) {
		return r.name().charAt(0) + r.name().substring(1).toLowerCase(Locale.ROOT);
	}

	/** Farbe fürs Kaufen. In einer Farbenblind-Palette ist „gut“ selbst blau. */
	private static int buying() {
		return Theme.GOOD == Theme.INFO ? Theme.WARN : Theme.INFO;
	}

	private static String level(Attribute a) {
		return a.locked() ? "locked" : "level " + a.level();
	}

	private static boolean german() {
		return BlazeUtils.config().germanNumbers;
	}

	private static String total(AttributeCalc c) {
		return number(c.unpriced() > 0 && c.unpriced() == c.rows().size() ? Double.POSITIVE_INFINITY : c.total());
	}

	private static String number(double coins) {
		return coins == Double.POSITIVE_INFINITY ? "no price" : Fmt.shortNumber(coins, german());
	}

	private void text(String s, int x, int y, int color) {
		Ui.text(g, font, s, x, y, 1, color, true);
	}

	private void lines(List<Line> lines, int x, int right, int y) {
		for (Line l : lines) {
			text(l.left, x, y, l.leftColor);
			if (!l.right.isEmpty()) text(l.right, right - font.width(l.right), y, l.rightColor);
			y += 11;
		}
	}

	/** Zeigt nur noch diesen Ausschnitt. Rundum etwas Luft: Bei krummer Vergrößerung rundet das Spiel sonst den Rahmen am Rand weg. */
	private void cutOff(int x, int y, int right, int bottom) {
		g.enableScissor(x - 2, y - 1, right + 2, bottom + 2);
		clip(y, bottom);
	}

	private void clip(int top, int bottom) {
		clipTop = top;
		clipBottom = bottom;
	}

	/** Klickfläche, höchstens so groß wie das, was man davon sieht. Antwort: Ist die Maus gerade darauf? */
	private boolean hit(int x1, int y1, int x2, int y2, Runnable action) {
		y1 = Math.max(y1, clipTop);
		y2 = Math.min(y2, clipBottom);
		hits.add(new Hit(x1, y1, x2, y2, action));
		if (!Ui.inside(mx, my, x1, y1, x2, y2)) return false;
		g.requestCursor(CursorTypes.POINTING_HAND);
		return true;
	}

	/** Nur sichtbar, wenn nicht alles hineinpasst. */
	private void scrollbar(int right, int top, int bottom, int total, int pos) {
		int view = bottom - top;
		if (total <= view) return;
		int bar = Math.max(10, view * view / total), y = top + (view - bar) * pos / (total - view);
		g.fill(right - 3, y, right, y + bar, Theme.LINE_STRONG);
	}

	private void tip(String left, int leftColor, String right, int rightColor) {
		tip.add(new Line(left, leftColor, right, rightColor));
	}

	private void tip(String text, int color) {
		tip(text, color, "", 0);
	}

	private void tooltip() {
		if (tip.isEmpty()) return;
		int w = 10 + tip.stream().mapToInt(l -> font.width(l.left) + (l.right.isEmpty() ? 0 : 12 + font.width(l.right))).max().orElse(0), h = tip.size() * 11 + 7;
		int x = Math.max(2, mx + 10 + w > lw ? mx - 6 - w : mx + 10), y = Math.clamp(my + 8, 2, Math.max(2, lh - h - 2));
		g.nextStratum();
		Ui.box(g, x, y, x + w, y + h, Theme.TOOLTIP_BG, Theme.TOOLTIP_LINE);
		lines(tip, x + 5, x + w - 5, y + 4);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (Hit h : List.copyOf(hits)) {
			if (!Ui.inside(event.x() / scale, event.y() / scale, h.x1, h.y1, h.x2, h.y2)) continue;
			h.action.run();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		int by = (int) Math.round(-v * 24);
		if (x / scale >= cardX) treeScroll += by;
		else scroll += by;
		return true;
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
