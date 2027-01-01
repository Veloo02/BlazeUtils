package dev.blazeutils.gui;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.Messages;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.core.attributes.Attribute;
import dev.blazeutils.core.attributes.AttributeCalc;
import dev.blazeutils.core.attributes.AttributeCalc.Material;
import dev.blazeutils.core.attributes.AttributeCalc.Order;
import dev.blazeutils.core.attributes.AttributeCalc.Row;
import dev.blazeutils.core.attributes.AttributeCalc.Show;
import dev.blazeutils.core.attributes.AttributeCalc.Sort;
import dev.blazeutils.core.attributes.AttributeCalc.Use;
import dev.blazeutils.core.attributes.AttributeState;
import dev.blazeutils.core.attributes.BazaarClick;
import dev.blazeutils.core.attributes.FusionBook.Shard;
import dev.blazeutils.core.attributes.FusionPlan;
import dev.blazeutils.core.attributes.FusionPlan.Buy;
import dev.blazeutils.core.attributes.ShardRarity;
import dev.blazeutils.core.attributes.Shopping;
import dev.blazeutils.core.attributes.TileGrid;
import dev.blazeutils.core.text.Fmt;
import dev.blazeutils.hud.Canvas;
import dev.blazeutils.hud.Canvas.Line;
import dev.blazeutils.hud.FusionTree;
import dev.blazeutils.hud.ShardIcon;
import dev.blazeutils.hud.Theme;
import dev.blazeutils.hud.Ui;
import dev.blazeutils.mc.AttributeCosts;
import dev.blazeutils.mc.AttributeReader;
import dev.blazeutils.mc.KeyCodes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * U2/U3: Attribut-Rechner ({@code /attributecalc}). Links alle offenen Attribute nach Seltenheit, rechts zum angeklickten die Einkaufsliste
 * und das Rezept als Baum. „Show Raw Materials“ zählt den Einkauf für alle zusammen. U4: Ein Klick auf einen Posten öffnet den Bazaar und
 * kopiert die Anzahl.
 */
public class AttributeCalcScreen extends Screen {
	/** Breite der Karte rechts, Abstand zwischen zwei Reihen, Höhe einer Überschrift und Rand unter den Kacheln. */
	private static final int CARD = 222, GAP = 5, HEAD = 15, PAD = 4;
	/** So breit ist ein Posten in der Liste für alle mindestens. */
	private static final int POST = 180;
	private static final int[][] GEM = {{4, 8}, {2, 10}, {1, 11}, {1, 11}, {2, 10}, {3, 9}, {4, 8}, {5, 7}};

	/** Die Auswahl bleibt: Wer zwischendurch auf der Bazaar-Seite war, macht danach an derselben Stelle weiter. */
	private static Show show = Show.ALL;
	private static Sort sort = Sort.COST;
	private static Order order = Order.COST;
	/** Nur diese Seltenheit, null = alle. */
	private static ShardRarity only;
	/** Die Einkaufsliste für alle statt der einzelnen Attribute. */
	private static boolean raw;
	/** ID des angeklickten Attributs, null = das teuerste. Gilt auch in der Fusion-Maschine ({@link FusionPanel}). */
	static String picked;
	/** Zeigt die Karte das Fusionieren (true) oder das Kaufen? Null = den Weg, der für dieses Attribut gilt. */
	private static Boolean fusing;
	private static int scroll, cardScroll, rawScroll;

	private record Group(ShardRarity rarity, AttributeCalc calc, boolean open) {
	}

	private final Screen parent;
	private final Canvas c = new Canvas(Minecraft.getInstance().font);
	private final BazaarClick bazaar = new BazaarClick();
	/** Merkt sich den angeklickten Posten, sobald der Bazaar aufgeht. Null = nichts angeklickt. */
	private Runnable clicked;
	/** Ausschnitte der Rechnung. Gezeichnet werden sie in jedem Bild, zusammengezählt nur einmal. */
	private final Map<String, AttributeCalc> parts = new HashMap<>();
	private AttributeCalc all;
	private GuiGraphicsExtractor g;
	private float scale = 1;
	private int lw, lh, cardX;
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
		int w = Math.min(600, lw - 16), h = Math.min(332, lh - 16), x = (lw - w) / 2, y = (lh - h) / 2;
		int left = x + 6, right = x + w - 6, top = y + 29, bottom = y + h - 6, end = raw ? right : right - CARD - 10;
		cardX = raw ? lw : right - CARD;
		AttributeState state = AttributeReader.state();
		AttributeCalc now = state.open().isEmpty() ? null : AttributeCosts.get();
		if (now != all) parts.clear();
		all = now;
		c.begin(g, scale, lw, lh, mouseX, mouseY);
		Ui.box(g, x, y, x + w, y + h, Theme.alpha(Theme.BG_BASE, 0xFF), Theme.LINE_STRONG); // deckend, sonst scheint das HUD durch
		g.fill(x + 1, y + 23, x + w - 1, y + 24, Theme.LINE);
		header(x + 8, y, right);
		if (all == null || all.rows().isEmpty()) {
			nothing(state, x + w / 2, y + h / 2);
		} else {
			AttributeCalc shown = part(show, only);
			for (String note : notes(state, shown)) {
				bottom -= 11;
				c.text(Ui.cut(font, note, end - left), left, bottom + 3, Theme.WARN);
			}
			if (raw) {
				materials(state, shown, left, top, right, bottom);
			} else {
				Row row = shown.rows().stream().filter(r -> r.attribute().id().equals(picked)).findFirst()
						.orElse(shown.rows().isEmpty() ? null : shown.rows().getFirst());
				tiles(row, left, top, end, bottom);
				card(state, shown, row, cardX, top, right, y + h - 6);
			}
		}
		c.end();
	}

	private AttributeCalc part(Show s, ShardRarity r) {
		return parts.computeIfAbsent(s + " " + r, k -> all.only(s, r));
	}

	// ------------------------------------------------------------------ Kopf

	private void header(int x, int y, int right) {
		if (all == null) {
			c.text("Attributes", x, y + 7, Theme.TEXT);
			return;
		}
		BlazeConfig cfg = BlazeUtils.config();
		right = chip("Price", cfg.shardBuyOrders ? "Buy Order" : "Insta-Buy", right, y + 4, () -> {
			cfg.shardBuyOrders = !cfg.shardBuyOrders;
			ConfigManager.saveConfig(cfg);
		}) - 4;
		right = chip("Sort", raw ? order.label : sort.label, right, y + 4, () -> {
			if (raw) order = Order.values()[(order.ordinal() + 1) % Order.values().length];
			else sort = Sort.values()[(sort.ordinal() + 1) % Sort.values().length];
		}) - 4;
		int tabs = 0, title = font.width("Attributes") + 14;
		for (Show s : Show.values()) tabs += tab(s) + 14;
		// Wird es eng, geht zuerst die Überschrift, dann ein Wort auf dem Knopf
		String button = raw ? "Show Attributes" : "Show Raw Materials";
		int room = right - x - tabs - font.width(button) - 10;
		if (room < 0) button = raw ? "Attributes" : "Raw Materials";
		button(button, right, y + 4);
		if (room >= title) {
			c.text("Attributes", x, y + 7, Theme.TEXT);
			x += title;
		}
		for (Show s : Show.values()) {
			int w = tab(s);
			boolean on = s == show, hover = c.hit(x - 5, y + 1, x + w + 5, y + 22, () -> {
				show = s;
				scroll = rawScroll = 0;
			});
			c.text(s.label, x, y + 7, on || hover ? Theme.TEXT : Theme.TEXT_3);
			c.textRight(count(s), x + w, y + 7, on ? Theme.TEXT_2 : Theme.TEXT_OFF);
			if (on) g.fill(x - 1, y + 21, x + w + 1, y + 23, Theme.ACCENT);
			x += w + 14;
		}
	}

	private String count(Show s) {
		return String.valueOf(part(s, only).rows().size());
	}

	private int tab(Show s) {
		return font.width(s.label) + 4 + font.width(count(s));
	}

	/** Wechselt zwischen den einzelnen Attributen und der Einkaufsliste für alle. */
	private void button(String label, int right, int y) {
		int x = right - font.width(label) - 10;
		boolean hover = c.hit(x, y, right, y + 15, () -> raw = !raw);
		Ui.box(g, x, y, right, y + 15, hover ? Theme.BG_HOVER : Theme.BG_RAISED, hover ? Theme.ACCENT : Theme.alpha(Theme.ACCENT, 0x90));
		c.text(label, x + 5, y + 4, Theme.TEXT);
	}

	/** Knopf, der beim Klicken zum nächsten Wert springt. Antwort: seine linke Kante. */
	private int chip(String label, String value, int right, int y, Runnable next) {
		int name = font.width(label) + 5, x = right - name - font.width(value) - 10;
		boolean hover = c.hit(x, y, right, y + 15, next);
		Ui.box(g, x, y, right, y + 15, hover ? Theme.BG_HOVER : Theme.BG_RAISED, hover ? Theme.LINE_STRONG : Theme.LINE);
		c.text(label, x + 5, y + 4, Theme.TEXT_3);
		c.text(value, x + 5 + name, y + 4, Theme.TEXT);
		return x;
	}

	/** Was die Zahlen gerade falsch oder unvollständig macht. */
	private static List<String> notes(AttributeState state, AttributeCalc shown) {
		List<String> out = new ArrayList<>();
		if (shown != null && shown.unpriced() > 0) out.add(shown.unpriced() + " of them can't be bought or fused right now.");
		if (raw && state.boxAt() == 0) out.add("Shards in your Hunting Box are not counted yet.");
		if (state.warning() != null) out.add(state.warning());
		if (!BlazeUtils.config().feature("U2")) out.add("\"Read Attribute Menu\" is off. Turn it on in the menu, tab Attributes.");
		return out;
	}

	/** Statt der Kacheln: was noch fehlt, damit man hier etwas sieht. */
	private void nothing(AttributeState state, int x, int y) {
		List<String> lines = new ArrayList<>();
		if (state.open().isEmpty()) {
			for (String s : state.status(System.currentTimeMillis(), german())) lines.addAll(List.of(s.split("(?<=\\.) ")));
			if (!BlazeUtils.config().feature("U2")) lines.add("\"Read Attribute Menu\" is off. Turn it on in the menu, tab Attributes.");
		} else {
			lines.add("Waiting for Bazaar prices …");
			if (BlazeUtils.PRICES.shards().isEmpty() && !BlazeUtils.PRICES.lastError().isEmpty()) lines.add("Hypixel can't be reached right now. Trying again soon.");
		}
		y -= lines.size() * 6;
		for (int i = 0; i < lines.size(); i++) Ui.textCentered(g, font, lines.get(i), x, y + i * 12, 1, i == 0 ? Theme.TEXT : Theme.TEXT_2);
	}

	// ------------------------------------------------------------------ Links: Kacheln

	/** Eine Reihe je Seltenheit. Was nicht zum Filter passt, bleibt als schmale Überschrift stehen. */
	private void tiles(Row chosen, int x, int y, int right, int bottom) {
		List<Group> groups = new ArrayList<>();
		for (ShardRarity r : List.of(ShardRarity.values()).reversed()) {
			AttributeCalc calc = part(show, r);
			groups.add(new Group(r, calc, !calc.rows().isEmpty() && (only == null || only == r)));
		}
		List<Integer> counts = groups.stream().filter(Group::open).map(o -> o.calc.rows().size()).toList();
		TileGrid grid = TileGrid.fit(right - x - 9, bottom - y - groups.size() * (HEAD + GAP) + GAP - counts.size() * PAD, counts);
		float total = groups.size() * (HEAD + GAP) - GAP;
		for (int n : counts) total += grid.height(n) + PAD;
		scroll = Math.clamp(scroll, 0, Math.max(0, Math.round(total) - (bottom - y)));
		c.cutOff(x, y, right, bottom);
		float top = y - scroll;
		for (Group o : groups) {
			float end = top + HEAD + (o.open ? grid.height(o.calc.rows().size()) + PAD : 0);
			group(o, x, Math.round(top), right, Math.round(end));
			if (o.open) group(o, grid, chosen, x + 5, top + HEAD);
			top = end + GAP;
		}
		c.cutOffEnd();
		c.scrollbar(right + 5, y, bottom, Math.round(total), scroll);
	}

	/** Kasten und Überschrift. Ein Klick zeigt nur noch diese Seltenheit, der nächste wieder alle. */
	private void group(Group o, int x, int y, int right, int bottom) {
		int color = ShardIcon.color(o.rarity), n = o.calc.rows().size();
		boolean hover = (n > 0 || only == o.rarity) && c.hit(x, y, right, y + HEAD, () -> {
			only = only == o.rarity ? null : o.rarity;
			scroll = 0;
		});
		g.fill(x, y, right, bottom, 0xFF101012);
		g.fillGradient(x, y, right, bottom, Theme.alpha(color, hover ? 0x50 : 0x34), Theme.alpha(color, 0x08));
		Ui.frame(g, x, y, right, bottom, Theme.alpha(color, 0x60));
		g.fill(x, y, x + 2, bottom, Theme.light(color, .2f));
		for (int i = 0; i < GEM.length; i++) g.fill(x + 6 + GEM[i][0], y + 4 + i, x + 6 + GEM[i][1], y + 5 + i, i < 2 ? Theme.light(color, .35f) : color);
		String name = name(o.rarity), count = (n == 0 ? "none " : n + " ") + (show == Show.ALL ? "open" : show.label.toLowerCase(Locale.ROOT));
		if (only == o.rarity) count += " · click for all";
		String sum = n == 0 ? "" : sort == Sort.SAVED ? "saves " + number(o.calc.saved()) : total(o.calc);
		int after = x + 28 + font.width(name), end = right - 5 - font.width(sum);
		c.text(name, x + 22, y + 4, Theme.light(color, .4f));
		if (after + font.width(count) < end) c.text(count, after, y + 4, Theme.TEXT_3); // in einem sehr schmalen Fenster ist die Summe wichtiger
		if (after < end) c.text(sum, end, y + 4, Theme.TEXT);
		if (hover) c.tip(only == o.rarity ? "Click to show every rarity." : "Click to show only " + name + ".", Theme.TEXT_2);
	}

	private void group(Group o, TileGrid grid, Row chosen, int x, float y) {
		List<Row> rows = sort.apply(o.calc.rows());
		int[] glow = null;
		for (int i = 0; i < rows.size(); i++) {
			float left = x + i % grid.columns() * (grid.width() + TileGrid.GAP), top = y + i / grid.columns() * (grid.height() + TileGrid.GAP);
			int x1 = Math.round(left), y1 = Math.round(top), x2 = Math.round(left + grid.width()), y2 = Math.round(top + grid.height());
			if (!c.visible(y1, y2)) continue; // Köpfe zu zeichnen ist teuer
			Row r = rows.get(i);
			boolean on = chosen != null && r.attribute().id().equals(chosen.attribute().id());
			tile(r, on, x1, y1, x2, y2);
			if (on) glow = new int[]{x1, y1, x2, y2};
		}
		if (glow != null) Ui.neon(g, glow[0], glow[1], glow[2], glow[3], ShardIcon.color(o.rarity), 3);
	}

	/** Bild und darunter, was das Attribut kostet: grün = fusionieren, blau = kaufen. */
	private void tile(Row r, boolean on, int x1, int y1, int x2, int y2) {
		Attribute a = r.attribute();
		int color = ShardIcon.color(a.rarity());
		boolean hover = c.hit(x1, y1, x2, y2, () -> {
			picked = a.id();
			fusing = null;
			cardScroll = 0;
		});
		g.fill(x1, y1, x2, y2, on ? Theme.alpha(color, 0x40) : hover ? 0x28FFFFFF : 0x70000000);
		float size = Math.min(x2 - x1 - 3, y2 - y1 - 12);
		ShardIcon.draw(g, a.id(), (x1 + x2 - size) / 2, y1 + 1, size);
		boolean saving = sort == Sort.SAVED;
		String value = !r.priced() ? "?" : !saving ? Fmt.tiny(r.cost(), german()) : r.saved() > 0 ? Fmt.tiny(r.saved(), german()) : "–";
		Ui.textCentered(g, font, value, (x1 + x2 + 1) / 2f, y2 - 9, 1, saving && r.priced() && r.saved() == 0 ? Theme.TEXT_3 : color(r));
		if (!hover) return;
		c.tip(a.name(), Theme.TEXT);
		c.tip(a.shard() + " Shard", Theme.light(color, .4f), level(a), Theme.TEXT_2);
		c.tip("Missing", Theme.TEXT_3, Fmt.grouped(r.need(), german()), Theme.TEXT);
		c.tip("Buy", Theme.TEXT_3, number(r.buy()), r.priced() && !r.fuseWins() ? buying() : Theme.TEXT_2);
		c.tip("Fuse", Theme.TEXT_3, r.fuse() == null ? "not possible" : number(r.fuseCost()), r.fuseWins() ? Theme.GOOD : Theme.TEXT_2);
		if (r.tooLittle()) c.tip(tooLittle(r), Theme.TEXT_2);
	}

	/** Warum wir zum Kaufen raten, obwohl Fusionieren billiger wäre. */
	private String tooLittle(Row r) {
		int fusions = r.fuse().fusions();
		double days = all.costs().days(r.fuse().buy());
		return "Fusing saves only " + number(r.buy() - r.fuseCost()) + " for " + Fmt.grouped(fusions, german()) + (fusions == 1 ? " fusion" : " fusions")
				+ (days >= 1 ? " and " + Fmt.atLeast(days) + " of waiting." : ".");
	}

	// ------------------------------------------------------------------ Rechts: Karte zu einem Attribut

	private void card(AttributeState state, AttributeCalc shown, Row r, int x, int y, int right, int bottom) {
		int color = r == null ? Theme.LINE_STRONG : ShardIcon.color(r.attribute().rarity());
		g.fill(x, y, right, bottom, 0xFF0E0E10);
		g.fillGradient(x, y, right, bottom, Theme.alpha(color, 0x50), Theme.alpha(color, 0x08));
		Ui.neon(g, x, y, right, bottom, color, 4);
		int low = totals(state, shown, x + 9, right - 9, bottom);
		if (r == null) {
			c.text("No attribute matches this filter.", x + 9, y + 10, Theme.TEXT_2);
			return;
		}
		Attribute a = r.attribute();
		int tx = x + 55, room = right - 6 - tx;
		ShardIcon.draw(g, a.id(), x + 8, y + 8, 40);
		c.text(Ui.cut(font, a.name(), room), tx, y + 10, Theme.TEXT);
		String rest = " · " + level(a) + " · " + Fmt.grouped(r.need(), german()) + "×";
		c.text(Ui.cut(font, a.shard(), room - font.width(rest)) + rest, tx, y + 21, Theme.TEXT_2);
		String cost = number(r.cost());
		c.text(cost, tx, y + 33, color(r));
		if (r.priced()) c.text(Ui.cut(font, compare(r), room - font.width(cost) - 8), tx + font.width(cost) + 8, y + 33, Theme.TEXT_2);

		boolean fuse = r.fuse() != null && (fusing == null ? r.fuses() : fusing);
		low = bars(r, fuse, x + 9, right - 9, low - 8);
		g.fill(x + 9, y + 53, right - 9, y + 54, Theme.HAIR);
		if (r.shard() == null) c.text("This shard is too new for our recipes.", x + 9, y + 62, Theme.WARN);
		else way(r, fuse, x + 9, y + 59, right - 9, low - 7);
	}

	/** Ein Satz neben dem Preis: was der andere Weg kosten würde. */
	private static String compare(Row r) {
		if (r.tooLittle() && !r.fuses()) return "fusing saves only " + number(r.buy() - r.fuseCost());
		if (!r.fuses()) return r.fuse() == null ? "can't be fused" : "fusing costs " + number(r.fuseCost());
		return r.buy() == Double.POSITIVE_INFINITY ? "only by fusing" : r.saved() > 0 ? "saves " + number(r.saved()) : "buying costs " + number(r.buy());
	}

	/** Summen über alles, was links zu sehen ist. Antwort: Oberkante. */
	private int totals(AttributeState state, AttributeCalc shown, int x, int right, int bottom) {
		int done = state.totals() == null ? state.maxed() : state.totals().maxed(), of = state.totals() == null ? state.all().size() : state.totals().total();
		List<Line> lines = List.of(
				new Line("Total for " + what(shown), Theme.TEXT_3, total(shown), Theme.TEXT),
				new Line("Saved by fusing", Theme.TEXT_3, number(shown.saved()), shown.saved() > 0 ? Theme.GOOD : Theme.TEXT),
				new Line("Maxed " + done + " / " + of, Theme.TEXT_3, Fmt.grouped(shown.shards(), german()) + " missing", Theme.TEXT),
				new Line("Last read", Theme.TEXT_3, Fmt.ago(System.currentTimeMillis() - state.menuAt()), Theme.TEXT_2));
		int y = bottom - 2 - lines.size() * 11;
		g.fill(x, y - 6, right, y - 5, Theme.HAIR);
		c.lines(lines, x, right, y);
		if (c.hover(x, y - 3, right, bottom)) ages(state);
		return y - 6;
	}

	/** Worüber die Summen gehen: „all 45“, „12 locked“, „3 started rare“. */
	private static String what(AttributeCalc shown) {
		return (show == Show.ALL && only == null && shown.rows().size() > 1 ? "all " : "") + shown.rows().size() + (show == Show.ALL ? "" : " " + show.label.toLowerCase(Locale.ROOT))
				+ (only == null ? "" : " " + name(only).toLowerCase(Locale.ROOT));
	}

	/** Tooltip: von wann die Zahlen sind. */
	private void ages(AttributeState state) {
		long now = System.currentTimeMillis();
		c.tip("Attribute Menu", Theme.TEXT_3, Fmt.ago(now - state.menuAt()), Theme.TEXT);
		c.tip("Hunting Box", Theme.TEXT_3, state.boxAt() == 0 ? "not counted yet" : Fmt.ago(now - state.boxAt()), state.boxAt() == 0 ? Theme.WARN : Theme.TEXT);
		c.tip("Bazaar prices", Theme.TEXT_3, Fmt.ago(now - AttributeCosts.pricesAt()), Theme.TEXT);
	}

	/** Kaufen gegen Fusionieren als Balken, farbig ist, was sich lohnt. Ein Klick zeigt diesen Weg. Antwort: Oberkante. */
	private int bars(Row r, boolean fuse, int x, int right, int bottom) {
		int y = bottom - 21, numbers = 34;
		for (double v : new double[]{r.buy(), r.fuseCost()}) if (v < Double.POSITIVE_INFINITY) numbers = Math.max(numbers, font.width(number(v)) + 6);
		double most = Math.max(r.buy() < Double.POSITIVE_INFINITY ? r.buy() : 0, r.fuseCost() < Double.POSITIVE_INFINITY ? r.fuseCost() : 0);
		bar("Buy", r.buy(), "no price", most, !fuse, r.fuseWins() ? 0 : buying(), x, y, right, right - numbers, false);
		if (r.tooLittle() && c.hover(x, y + 11, right, y + 23)) c.tip(tooLittle(r), Theme.TEXT_2);
		bar("Fuse", r.fuseCost(), r.fuse() == null ? "can't be fused" : "no price", most, fuse, r.fuseWins() ? Theme.GOOD : 0, x, y + 13, right, right - numbers, true);
		return y;
	}

	/** @param color Farbe des Wegs, der sich lohnt, 0 = es ist der andere */
	private void bar(String label, double value, String missing, double most, boolean on, int color, int x, int y, int right, int end, boolean way) {
		boolean possible = value < Double.POSITIVE_INFINITY;
		boolean hover = possible && !on && c.hit(x, y - 2, right, y + 10, () -> {
			fusing = way;
			cardScroll = 0;
		});
		c.text(label, x, y, on || hover ? Theme.TEXT : Theme.TEXT_3);
		if (!possible) {
			c.text(missing, x + 30, y, Theme.TEXT_3);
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
		c.textRight(number(value), right, y, color == 0 ? Theme.TEXT_2 : color);
		if (hover) c.tip(way ? "Click to see how to fuse it." : "Click to buy it instead.", Theme.TEXT_2);
	}

	/** Erst einkaufen, dann fusionieren. In der Einkaufsliste steht jeder Shard nur einmal, auch wenn er im Baum öfter vorkommt. */
	private void way(Row r, boolean fuse, int x, int y, int right, int bottom) {
		List<Buy> buys = r.shopping(fuse);
		boolean priced = (fuse ? r.fuseCost() : r.buy()) < Double.POSITIVE_INFINITY;
		double days = all.costs().days(buys);
		String todo = (fuse ? "1. Click to buy" : "Click to buy") + (days > 0 ? " · " + Fmt.atLeast(days) : "");
		if (!priced) todo = fuse ? "Some of it isn't for sale right now." : "Nobody sells it right now.";
		shopping(todo, priced, r.kept() != null && r.kept() == fuse ? List.of(r) : List.of(), x, y, right);
		y += 12;
		// Je mehr drinsteht, desto schmaler die Zeilen. Passt es dann noch nicht, kann man scrollen.
		int less = 0, fusions = fuse ? r.fuse().tree().size() : 0, heading = fuse ? 16 : 0;
		while (less < 3 && buys.size() * (18 - less) + heading + fusions * (15 - less) > bottom - y) less++;
		int post = 18 - less, line = 15 - less, total = buys.size() * post + heading + fusions * line;
		cardScroll = Math.clamp(cardScroll, 0, Math.max(0, total - (bottom - y)));
		int top = y - cardScroll, end = total > bottom - y ? right - 5 : right;
		c.cutOff(x, y, right, bottom);
		for (Buy b : buys) {
			if (c.visible(top, top + post - 2)) post(new Material(b, List.of(new Use(r.attribute(), b.amount()))), () -> keep(r, fuse), x, top, end, top + post - 2);
			top += post;
		}
		if (fuse) {
			c.text("2. Fuse from bottom to top", x, top + 4, Theme.TEXT_2);
			FusionPlan.Line over = FusionTree.draw(c, r.fuse(), x, top + heading, end, line, german());
			if (over != null && over.step() == null) c.tip("Buy it in the list above.", Theme.TEXT_2);
		}
		c.cutOffEnd();
		c.scrollbar(right + 1, y, bottom, total, cardScroll);
	}

	/** Ab dem ersten Einkauf bleibt es bei diesem Weg, auch wenn sich die Preise ändern. */
	private static void keep(Row r, boolean fuse) {
		if (r.shard() == null || (fuse ? r.fuseCost() : r.buy()) == Double.POSITIVE_INFINITY) return;
		AttributeReader.state().shopping().keep(r.attribute().id(), fuse ? r.fuse().way() : null);
	}

	// ------------------------------------------------------------------ Einkaufsliste

	/** Für alles, was die Reiter gerade zeigen, jeder Shard einmal. Gefüllt wird Zeile für Zeile, das Wichtigste steht also oben. */
	private void materials(AttributeState state, AttributeCalc shown, int x, int y, int right, int bottom) {
		List<Material> list = order.apply(shown.materials());
		String title = "Raw materials for " + what(shown) + " attribute" + (shown.rows().size() == 1 ? "" : "s"), sum = total(shown);
		if (only != null) title += " · click for all";
		if (only != null && c.hit(x, y - 2, x + font.width(title) + 4, y + 10, () -> only = null)) c.tip("Click to show every rarity.", Theme.TEXT_2);
		c.text(title, x + 2, y, Theme.TEXT);
		c.textRight(sum, right - 2, y, Theme.TEXT);
		String count = Fmt.grouped(list.stream().mapToInt(m -> m.buy().amount()).sum(), german()) + " shards";
		double days = all.costs().days(list.stream().map(Material::buy).toList());
		String longest = days > 0 ? "longest order " + Fmt.atLeast(days) + " · " + count : count;
		if (font.width(title + longest + sum) + 30 < right - x) count = longest;
		c.textRight(count, right - 10 - font.width(sum), y, Theme.TEXT_3);
		if (c.hover(right - 130, y - 2, right, y + 10)) ages(state);
		if (list.isEmpty()) {
			c.text("No attribute matches this filter.", x + 2, y + 14, Theme.TEXT_2);
			return;
		}
		shopping("Click one to open the Bazaar and copy the amount.", true, shown.rows().stream().filter(r -> r.kept() != null).toList(), x + 2, y + 13, right - 2);
		y += 27;
		int columns = Math.max(1, (right - x + GAP) / (POST + GAP)), rows = (list.size() + columns - 1) / columns;
		int height = Math.clamp((bottom - y) / rows, 16, 20), total = rows * height - 2;
		rawScroll = Math.clamp(rawScroll, 0, Math.max(0, total - (bottom - y)));
		int end = total > bottom - y ? right - 5 : right;
		float width = (end - x - (columns - 1) * GAP) / (float) columns;
		c.cutOff(x, y, right, bottom);
		for (int i = 0; i < list.size(); i++) {
			float left = x + i % columns * (width + GAP);
			int top = y - rawScroll + i / columns * height;
			if (c.visible(top, top + height - 2)) post(list.get(i), () -> shown.rows().forEach(r -> keep(r, r.fuses())), Math.round(left), top,
					Math.round(left + width), top + height - 2);
		}
		c.cutOffEnd();
		c.scrollbar(right, y, bottom, total, rawScroll);
	}

	/**
	 * Zeile über der Einkaufsliste. Nach einem Klick steht dort, was passiert ist.
	 *
	 * @param kept dafür kauft der Spieler schon ein. „Recalculate“ gibt sie wieder frei, zuerst nur die, für die es einen viel besseren Weg gibt.
	 */
	private void shopping(String todo, boolean priced, List<Row> kept, int x, int y, int right) {
		if (bazaar.waiting(now())) {
			c.text(copied(), x, y, Theme.GOOD);
			return;
		}
		if (bazaar.failed(now())) {
			c.text("Nothing opened? Look in the chat.", x, y, Theme.WARN);
			return;
		}
		c.text(todo, x, y, priced ? Theme.TEXT_2 : Theme.WARN);
		if (kept.isEmpty()) return;
		List<Row> old = kept.stream().filter(Row::old).toList();
		int left = right - font.width("Recalculate");
		boolean hover = c.hit(left - 3, y - 2, right + 3, y + 10, () -> {
			(old.isEmpty() ? kept : old).forEach(r -> AttributeReader.state().shopping().forget(r.attribute().id()));
			AttributeReader.changed();
			fusing = null;
		});
		int color = hover ? Theme.ACCENT : old.isEmpty() ? Theme.TEXT_2 : Theme.WARN;
		c.text("Recalculate", left, y, color);
		g.fill(left, y + 9, right, y + 10, Theme.alpha(color, 0x80));
		if (!hover) return;
		c.tip("You started buying, so the recipe stays the same.", Theme.TEXT_2);
		if (old.isEmpty()) c.tip("Click to go for the best one again.", Theme.TEXT_2);
		else c.tip(kept.size() == 1 ? "There is a much better one now. Click to use it."
				: old.size() + " of " + kept.size() + (old.size() == 1 ? " has" : " have") + " a much better one now. Click to use it.", Theme.WARN);
	}

	/**
	 * Ein Posten der Einkaufsliste. Wer ihn schon im Bazaar offen hatte, sieht statt des Pfeils einen Haken, in beiden Listen: Sonst bestellt
	 * man ihn leicht doppelt.
	 *
	 * @param started läuft, sobald der Bazaar nach einem Klick aufgeht
	 */
	private void post(Material m, Runnable started, int x, int y, int right, int bottom) {
		Buy b = m.buy();
		Shard s = b.shard();
		int opened = AttributeReader.state().shopping().opened(m), icon = Math.min(16, bottom - y - 2), ty = y + (bottom - y - 7) / 2, tx = x + 8 + icon;
		boolean done = opened == b.amount(), hover = c.hit(x, y, right, bottom, () -> openBazaar(m, started));
		int color = ShardIcon.color(s.rarity());
		Ui.box(g, x, y, right, bottom, hover ? Theme.BG_HOVER : Theme.BG_RAISED, hover ? Theme.ACCENT : Theme.LINE);
		c.text(done ? "✔" : "▶", right - 11, ty, hover ? Theme.ACCENT : done ? Theme.GOOD : opened > 0 ? Theme.WARN : Theme.TEXT_3);
		String cost = number(b.cost());
		int end = right - 16 - font.width(cost);
		c.text(cost, end, ty, !b.priced() ? Theme.WARN : done ? Theme.TEXT_3 : Theme.TEXT);
		ShardIcon.draw(g, s.id(), x + 4, y + (bottom - y - icon) / 2f, icon);
		c.text(Ui.cut(font, FusionTree.amount(b.amount(), s, german()), end - 4 - tx), tx, ty, done ? Theme.TEXT_3 : Theme.light(color, .3f));
		if (!hover) return;
		c.tip(FusionTree.amount(b.amount(), s, german()) + " Shard", Theme.light(color, .4f));
		if (b.priced()) c.tip("Price each", Theme.TEXT_3, Fmt.price(b.cost() / b.amount(), german()), Theme.TEXT);
		double days = all.costs().days(s, b.amount());
		if (days > 0) c.tip("Order fills in", Theme.TEXT_3, Fmt.atLeast(days), days >= 1 ? Theme.WARN : Theme.TEXT);
		if (raw) usedFor(m);
		if (opened > 0) c.tip("Bazaar already opened for " + (done ? "it." : Fmt.grouped(opened, german()) + " of them."), done ? Theme.GOOD : Theme.WARN);
		String amount = (opened > 0 && !done ? "the other " : "") + Fmt.grouped(AttributeReader.state().shopping().next(m), german());
		if (bazaar.waiting(now())) c.tip(copied(), Theme.GOOD);
		else c.tip(direct() ? "Click to open the Bazaar and copy " + amount + "." : "Click to copy " + amount + ", then press Enter.", Theme.TEXT_2);
	}

	/** Tooltip: für welche Attribute man diesen Shard braucht und wie viele davon, das meiste zuerst. */
	private void usedFor(Material m) {
		m.uses().stream().sorted(Comparator.comparingInt(u -> -u.amount())).limit(8)
				.forEach(u -> c.tip(u.attribute().name(), Theme.TEXT_3, Fmt.grouped(u.amount(), german()), Theme.TEXT));
		if (m.uses().size() > 8) c.tip("and " + (m.uses().size() - 8) + " more", Theme.TEXT_3);
	}

	/**
	 * U4: Ein Klick schickt genau einen Befehl, so als hätte der Spieler ihn getippt (Ausnahme von Regel 1, vom Nutzer erlaubt). Ausgeschaltet
	 * steht er nur fertig im Chatfeld. Die Anzahl liegt danach in der Zwischenablage, für „Custom Amount“ im Bazaar.
	 */
	private void openBazaar(Material m, Runnable started) {
		Shopping shopping = AttributeReader.state().shopping();
		int amount = shopping.next(m);
		if (minecraft.player == null || direct() && !bazaar.click(amount, now())) return;
		clicked = () -> {
			started.run();
			shopping.open(m);
			AttributeReader.changed();
		};
		minecraft.keyboardHandler.setClipboard(String.valueOf(amount));
		String command = m.buy().shard().bazaarCommand();
		if (direct()) minecraft.player.connection.sendCommand(command.substring(1));
		else minecraft.gui.setScreen(new ChatScreen(command, false));
	}

	/** Schickt der Klick den Befehl selbst ab? */
	private static boolean direct() {
		return BlazeUtils.config().feature("U4");
	}

	private String copied() {
		return "Copied " + Fmt.grouped(bazaar.amount(), german()) + ". Opening the Bazaar …";
	}

	private static long now() {
		return System.nanoTime() / 1_000_000;
	}

	// ------------------------------------------------------------------ Helfer

	private static String name(ShardRarity r) {
		return r.name().charAt(0) + r.name().substring(1).toLowerCase(Locale.ROOT);
	}

	/** Grün = fusionieren, blau = kaufen, gelb = geht gerade beides nicht. */
	private static int color(Row r) {
		return !r.priced() ? Theme.WARN : r.fuses() ? Theme.GOOD : buying();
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

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return event.button() == KeyCodes.MOUSE_LEFT && c.click(event.x(), event.y()) || super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		int by = (int) Math.round(-v * 24);
		if (raw) rawScroll += by;
		else if (x / scale >= cardX) cardScroll += by;
		else scroll += by;
		return true;
	}

	/** Ein anderes Fenster geht auf. Nach einem Klick ist das der Bazaar, erst jetzt gilt der Posten als erledigt. */
	@Override
	public void removed() {
		if (clicked != null) clicked.run();
		clicked = null;
	}

	@Override
	public void onClose() {
		if (!bazaar.waiting(now())) clicked = null; // der Server hat abgelehnt
		Minecraft.getInstance().gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
