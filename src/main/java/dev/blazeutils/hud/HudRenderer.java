package dev.blazeutils.hud;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.BlazeConfig.HudPos;
import dev.blazeutils.core.model.Attunement;
import dev.blazeutils.core.model.DaggerLine;
import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.splits.SplitRecords;
import dev.blazeutils.core.state.Run;
import dev.blazeutils.core.state.Session;
import dev.blazeutils.core.state.SlayerTracker;
import dev.blazeutils.core.text.Fmt;
import dev.blazeutils.mc.ScanState;
import dev.blazeutils.mc.Simulation;
import dev.blazeutils.mc.SidebarReader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Zeichnet alle HUD-Panels im Minimal-Stil (DESIGN.md Abschnitt 0): nur Text mit Schatten + Haarlinien.
 * Merkt sich die zuletzt gezeichneten Rahmen je Panel für den HUD-Editor.
 */
public final class HudRenderer {
	/** Panel-Name → {x1, y1, x2, y2} der letzten Zeichnung (GUI-Pixel). */
	public static final Map<String, int[]> BOUNDS = new HashMap<>();
	private static final long SHOW_AFTER_RUN_MS = 15_000;
	/** Im HUD-Editor alle Panels mit Beispieldaten zeigen. */
	public static boolean previewAll;
	/** Einrichtungs-Assistent: Vorschau mit Beispieldaten, aber nur für eingeschaltete Elemente. */
	public static boolean previewOnlyEnabled;
	/** F2 Fokus-Modus: nur diese Elemente bleiben sichtbar. */
	public static final java.util.Set<String> FOCUS_ELEMENTS = java.util.Set.of("attunement", "boss", "bossline", "alert");
	/** F2: per Taste umgeschaltet. */
	public static boolean focus;

	/** F2: Fokus per Taste oder automatisch im eigenen Bosskampf. */
	public static boolean focusActive(BlazeConfig cfg) {
		return focus || (cfg.focusAuto && BlazeUtils.TRACKER.state() == SlayerTracker.State.BOSS);
	}

	/** A5 Demo-Modus: bis zu diesem Zeitpunkt (System-ms) alle Panels mit Beispieldaten zeigen, 0 = aus. */
	private static long demoUntil;

	/** A5: alle HUDs für {@code ms} mit Beispieldaten zeigen (/blazeutils test). */
	public static void demo(long ms) {
		demoUntil = System.currentTimeMillis() + ms;
		previewAll = true;
	}

	private HudRenderer() {
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		BlazeConfig cfg = BlazeUtils.config();
		if (demoUntil > 0 && System.currentTimeMillis() > demoUntil) {
			demoUntil = 0;
			if (!(mc.gui.screen() instanceof dev.blazeutils.gui.HudEditorScreen)) previewAll = false;
		}
		if (cfg == null || !cfg.hudEnabled || mc.player == null || mc.gui.hud.isHidden()) return;
		if (!previewAll && !Simulation.active() && !SidebarReader.onSkyBlock(mc)) return;
		try {
			Font font = mc.font;
			if (!previewAll && cfg.feature("B17")) crosshairRing(g, mc, cfg);
			if (!previewAll && cfg.feature("B40")) hotbarMark(g, mc);
			boolean focus = !previewAll && focusActive(cfg);
			long frameUs = 0;
			if (!previewAll && cfg.feature("I6") && !cfg.reduceMotion) edgePulse(g, mc, cfg);
			for (var e : BlazeConfig.HUD_ELEMENTS.entrySet()) {
				String name = e.getKey();
				boolean on = cfg.feature(e.getValue()[0]) && (!focus || FOCUS_ELEMENTS.contains(name));
				if (!on && (!previewAll || previewOnlyEnabled)) {
					BOUNDS.remove(name);
					continue;
				}
				// Spawn- und Boss-Panel teilen sich den Platz (nie gleichzeitig) – in der Vorschau nur das Boss-Panel
				if (previewOnlyEnabled && name.equals("spawn") && cfg.feature("B3")) continue;
				style(pos(cfg, name));
				long t0 = System.nanoTime();
				try {
					switch (name) {
						case "splits" -> splits(g, font, cfg);
						case "boss" -> boss(g, font, cfg);
						case "spawn" -> spawn(g, font, cfg);
						case "miniboss" -> miniboss(g, font, cfg);
						case "bossline" -> bossLine(g, font, cfg);
						case "signals" -> signals(g, font, cfg);
						case "attunement" -> attunement(g, font, cfg);
						case "demons" -> demons(g, font, cfg);
						case "session" -> session(g, font, cfg);
						case "hint" -> flash(g, font, cfg);
						case "alert" -> alert(g, font, cfg);
						case "subtitle" -> subtitle(g, font, cfg);
						case "status" -> status(g, font, cfg);
						case "perf" -> perf(g, font, cfg);
						case "loot" -> loot(g, font, cfg);
						case "target" -> target(g, font, cfg);
						case "pace" -> pace(g, font, cfg);
						case "watch" -> watch(g, font, cfg);
						default -> {
						}
					}
				} catch (Exception ex) {
					BlazeUtils.LOG.warn("HUD-Element {} fehlerhaft", name, ex);
					dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "HUD element failed", ex);
				}
				long us = (System.nanoTime() - t0) / 1000;
				frameUs += us;
				if (cfg.feature("R8")) BlazeUtils.PERF.record(name, us);
			}
			if (cfg.feature("R8")) BlazeUtils.PERF.record("frame", frameUs);
		} finally {
			Ui.shadow = true;
			main = Theme.TEXT;
			panelBg = -1;
		}
	}

	/** Hauptfarbe für Werte im aktuell gezeichneten Element. */
	private static int main = Theme.TEXT;
	private static int panelBg = -1;

	private static void style(HudPos p) {
		Ui.shadow = p.shadow;
		main = p.color != 0 ? p.color : Theme.TEXT;
		panelBg = p.bgAlpha;
	}

	// ------------------------------------------------------------------ Layout

	/** Linke obere Ecke eines Blocks der Größe w×h am Anker. */
	static int[] place(HudPos p, int w, int h) {
		Minecraft mc = Minecraft.getInstance();
		int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
		int x = switch (p.anchor) {
			case TOP_LEFT, CENTER_LEFT, BOTTOM_LEFT -> 0;
			case TOP_CENTER, CENTER, BOTTOM_CENTER -> (sw - w) / 2;
			default -> sw - w;
		};
		int y = switch (p.anchor) {
			case TOP_LEFT, TOP_CENTER, TOP_RIGHT -> 0;
			case CENTER_LEFT, CENTER, CENTER_RIGHT -> (sh - h) / 2;
			default -> sh - h;
		};
		x = Math.max(0, Math.min(sw - w, x + p.dx));
		y = Math.max(0, Math.min(sh - h, y + p.dy));
		return new int[]{x, y};
	}

	private static void background(GuiGraphicsExtractor g, BlazeConfig cfg, int x, int y, int w, int h) {
		int a = panelBg >= 0 ? panelBg : cfg.panelBackgroundAlpha;
		if (cfg.highContrast) {
			// O3: deckender Hintergrund mit Rahmen
			g.fill(x - 5, y - 4, x + w + 5, y + h + 4, Theme.TEXT_2);
			g.fill(x - 4, y - 3, x + w + 4, y + h + 3, 0xFF0F0F11);
			return;
		}
		if (a > 0) Ui.pixelRect(g, x - 4, y - 3, x + w + 4, y + h + 3, Theme.panel(a));
	}

	// ------------------------------------------------------------------ C1 Splits

	private static void splits(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		SlayerTracker t = BlazeUtils.TRACKER;
		Run run = t.current();
		long now = BlazeUtils.now();
		if (run == null) {
			Run last = t.lastFinished();
			if (last != null && now - last.endAt() <= SHOW_AFTER_RUN_MS) run = last;
		}
		if (run == null && !previewAll) return;
		Tier tier = run != null && run.tier() != null ? run.tier() : Tier.IV;
		List<String> names = tier.segmentNames();
		long[] ends = run != null ? run.segmentEnds() : new long[names.size()];
		if (run == null) java.util.Arrays.fill(ends, -1);
		SplitRecords rec = BlazeUtils.records().forTier(tier);
		long[] target = compareTarget(cfg, tier, rec, names.size());
		int current = run != null ? run.currentSegment() : -1;
		long elapsed = run != null ? (run.outcome() == Run.Outcome.RUNNING ? run.elapsed(now) : run.totalMs()) : 0;
		String cmpLabel = cfg.splitCompare.label;

		HudPos p = pos(cfg, "splits");
		float s = p.scale;
		int layout = cfg.splitsLayout;
		int lh = 10, w = layout == 2 ? 90 : 130;
		int h = switch (layout) {
			case 2 -> lh;
			case 1 -> lh * 2 + 8 + 18;
			default -> lh * (names.size() + 1) + 8 + 18 + (cfg.feature("C17") ? lh : 0);
		};
		int[] at = place(p, Math.round(w * s), Math.round(h * s));
		BOUNDS.put("splits", new int[]{at[0], at[1], at[0] + Math.round(w * s), at[1] + Math.round(h * s)});
		background(g, cfg, at[0], at[1], Math.round(w * s), Math.round(h * s));

		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(s, s);
		if (layout == 2) {
			// Mini: eine Zeile „2:01.9  +1.2“
			Ui.text(g, font, Fmt.time(elapsed), 0, 0, 1, main, Ui.shadow);
			Long d = lastDelta(ends, target, current, elapsed);
			if (d != null) Ui.textRight(g, font, Fmt.delta(d), w, 0, 1, d <= 0 ? Theme.GOOD : Theme.BAD);
			g.pose().popMatrix();
			return;
		}
		Ui.text(g, font, "T" + tier.number, 0, 0, 1, Theme.TEXT_3, Ui.shadow);
		Ui.textRight(g, font, cmpLabel + " " + Fmt.time(dev.blazeutils.core.splits.SplitCompare.total(target)), w, 0, 1, Theme.TEXT_3);
		Ui.hair(g, 0, w, lh + 1, Theme.HAIR);
		int y = lh + 4;
		for (int i = 0; i < names.size(); i++) {
			if (layout == 1 && i != (current >= 0 ? current : names.size() - 1)) continue;
			boolean known = ends.length > i && ends[i] >= 0;
			boolean running = i == current;
			Ui.text(g, font, names.get(i), 0, y, 1, running ? main : known ? Theme.TEXT_2 : Theme.TEXT_3, Ui.shadow);
			if (known) {
				Ui.textRight(g, font, Fmt.time(ends[i]), w - 34, y, 1, main);
				Long d = dev.blazeutils.core.splits.SplitCompare.delta(ends, target, i);
				if (d != null) {
					int col = rec.isGold(ends, i) ? Theme.GOLD : d <= 0 ? Theme.GOOD : Theme.BAD;
					Ui.textRight(g, font, Fmt.delta(d), w, y, 1, col);
				}
			} else if (running) {
				Long live = dev.blazeutils.core.splits.SplitCompare.liveDelta(target, i, elapsed);
				if (live != null) Ui.textRight(g, font, Fmt.delta(live), w, y, 1, Theme.BAD);
			}
			y += lh;
		}
		Ui.hair(g, 0, w, y + 1, Theme.HAIR);
		Ui.textRight(g, font, Fmt.time(elapsed), w, y + 5, 2, main);
		// C17: getrennte Bestzeiten Kill/Spawn, klein unter der Gesamtzeit (nur Detail-Layout)
		if (layout == 0 && cfg.feature("C17")) {
			String k = rec.pbKill >= 0 ? Fmt.time(rec.pbKill) : "–", sp = rec.pbSpawn >= 0 ? Fmt.time(rec.pbSpawn) : "–";
			Ui.text(g, font, "PB Kill " + k + "  ·  Spawn " + sp, 0, y + 24, 1, Theme.TEXT_3, Ui.shadow);
		}
		g.pose().popMatrix();
	}

	/** C9: Ziel-Enden für den gewählten Vergleich (Ø10 aus den letzten getöteten Runs). */
	private static long[] compareTarget(BlazeConfig cfg, Tier tier, SplitRecords rec, int segments) {
		// Pro Bild aufgerufen: Ergebnis merken, bis sich Historie, Tier, Modus oder Bestzeiten ändern
		var hist = BlazeUtils.records().history;
		String key = cfg.splitCompare + "/" + tier + "/" + segments + "/" + hist.size() + "/" + System.identityHashCode(rec) + "/" + rec.pbTotal() + "/" + rec.sumOfBest();
		if (key.equals(targetKey)) return targetCache;
		List<long[]> recent = new java.util.ArrayList<>();
		if (cfg.splitCompare == dev.blazeutils.core.splits.SplitCompare.Mode.AVERAGE_10) {
			for (var e : hist) {
				if ("KILLED".equals(e.outcome) && tier.name().equals(e.tier) && !e.partial && e.segmentEnds != null) recent.add(e.segmentEnds);
			}
		}
		targetCache = dev.blazeutils.core.splits.SplitCompare.target(cfg.splitCompare, rec, recent, segments);
		targetKey = key;
		return targetCache;
	}

	private static String targetKey = "";
	private static long[] targetCache;

	/** Mini-Layout: Δ des letzten fertigen Abschnitts bzw. Live-Δ. */
	private static Long lastDelta(long[] ends, long[] target, int current, long elapsed) {
		if (current >= 0) {
			Long live = dev.blazeutils.core.splits.SplitCompare.liveDelta(target, current, elapsed);
			if (live != null) return live;
		}
		for (int i = ends.length - 1; i >= 0; i--) {
			Long d = dev.blazeutils.core.splits.SplitCompare.delta(ends, target, i);
			if (d != null) return d;
		}
		return null;
	}

	// ------------------------------------------------------------------ B3 Boss

	private static void boss(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		Run run = BlazeUtils.TRACKER.current();
		ScanState scan = BlazeUtils.SCAN;
		boolean show = run != null && BlazeUtils.TRACKER.state() == SlayerTracker.State.BOSS;
		if (!show && !previewAll) return;
		Tier tier = run != null && run.tier() != null ? run.tier() : Tier.IV;
		long max = run != null && run.maxHp() > 0 ? run.maxHp() : tier.bossHp;
		long hp = scan.bossHp > 0 ? scan.bossHp : (run != null && run.lastHp() > 0 ? run.lastHp() : max);

		HudPos p = pos(cfg, "boss");
		float s = p.scale;
		boolean extra = cfg.feature("B14") || cfg.feature("B15");
		int baseH = extra ? 52 : 42;
		int w = 140, h = baseH;
		int[] at = place(p, Math.round(w * s), Math.round(h * s));
		BOUNDS.put("boss", new int[]{at[0], at[1], at[0] + Math.round(w * s), at[1] + Math.round(h * s)});
		background(g, cfg, at[0], at[1], Math.round(w * s), Math.round(h * s));

		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(s, s);
		String phase = run != null && run.inDemonPhase() ? "Demons" : "Phase " + Math.max(1, tier.phaseFor((double) hp / max)) + "/" + tier.bossPhases();
		Ui.text(g, font, phase, 0, 0, 1, Theme.TEXT_2, Ui.shadow);
		String hpPct = Math.round(100.0 * hp / max) + " %";
		String hpText = switch (cfg.bossHpMode) {
			case 1 -> hpPct;
			case 2 -> Fmt.shortNumber(hp, cfg.germanNumbers) + " · " + hpPct;
			default -> Fmt.shortNumber(hp, cfg.germanNumbers);
		};
		Ui.textCentered(g, font, hpText, w / 2f, 0, 1, main);
		if (scan.timerSeconds >= 0) {
			int col = scan.timerSeconds < 10 ? Theme.BAD : scan.timerSeconds < 30 ? Theme.WARN : Theme.TEXT_3;
			Ui.textRight(g, font, Fmt.timeShort(scan.timerSeconds * 1000L), w, 0, 1, col);
		}
		double[] splits = tier.splitFractions();
		Ui.hairBar(g, 0, 12, w, (double) hp / max, main, splits);
		long next = tier.nextSplitHp(hp, max);
		String info = next > 0 ? "Demons at " + Fmt.shortNumber(next, cfg.germanNumbers)
				: "last phase";
		// B41: Sekunden bis zur Dämonen-Schwelle bei aktuellen DPS
		int demonEta = cfg.feature("B41") && next > 0
				? dev.blazeutils.core.stats.PhaseEta.seconds(hp, next, previewAll ? 1_400_000 : BlazeUtils.DPS.dps(BlazeUtils.now())) : -1;
		if (demonEta > 0) info += " (" + demonEta + "s)";
		// B9: Twilight-Arrow-Poison – Restzeit vorne, Zusatz weicht bei Platzmangel
		int poisonLeft = BlazeUtils.POISON.secondsLeft(BlazeUtils.now());
		if (previewAll && poisonLeft < 0) poisonLeft = 14;
		if (cfg.feature("B9") && poisonLeft >= 0) {
			String pz = "ᛤ " + (poisonLeft > 0 ? poisonLeft + "s" : "running");
			if (font.width(pz + " · " + info) > w) info = next > 0
					? (demonEta > 0 ? "Demons in " + demonEta + "s" : "Demons " + Fmt.shortNumber(next, cfg.germanNumbers)) : info.split(" · ")[0];
			int pw = font.width(pz + " · ");
			int total = pw + font.width(info);
			float x0 = w / 2f - total / 2f;
			Ui.text(g, font, pz, x0, 17, 1, poisonLeft <= 3 ? Theme.WARN : Theme.GOOD, Ui.shadow);
			Ui.text(g, font, " · " + info, x0 + font.width(pz), 17, 1, Theme.TEXT_3, Ui.shadow);
		} else {
			Ui.textCentered(g, font, info, w / 2f, 17, 1, Theme.TEXT_3);
		}
		// C13: Ghost-Vergleich mit dem HP-Verlauf der PB
		var ghost = BlazeUtils.records().ghosts.get(tier.name());
		if (cfg.feature("C13") && ghost != null && run != null && run.spawnAt() >= 0 && !run.inDemonPhase()) {
			double lead = ghost.leadPercent(BlazeUtils.now() - run.spawnAt(), (double) hp / max);
			if (!Double.isNaN(lead)) {
				String t = String.format(java.util.Locale.ROOT, "Ghost %s%.1f %%", lead >= 0 ? "+" : "", lead);
				Ui.textCentered(g, font, t, w / 2f, 28, 1, lead >= 0 ? Theme.GOOD : Theme.BAD);
			}
		} else if (previewAll) {
			Ui.textCentered(g, font, "Ghost +3,0 %", w / 2f, 28, 1, Theme.GOOD);
		}
		// B14 DPS · B15 Kill-Prognose – eine ruhige Zeile
		if (extra) {
			boolean live = show && run != null;
			long now = BlazeUtils.now();
			double dps = live ? BlazeUtils.DPS.dps(now) : 1_400_000;
			long eta = live ? BlazeUtils.killEtaMs : 44_000;
			if (cfg.feature("B14") && dps > 0) Ui.text(g, font, Fmt.shortNumber(dps, cfg.germanNumbers) + "/s", 0, 39, 1, Theme.TEXT_3, Ui.shadow);
			if (cfg.feature("B15") && eta >= 0) Ui.textCentered(g, font, "Kill ~" + Fmt.timeShort(eta), w / 2f, 39, 1, Theme.TEXT_2);
		}
		g.pose().popMatrix();
	}

	// ------------------------------------------------------------------ C4/H1 Spawnphase (an der Boss-Position)

	private static void spawn(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		boolean spawning = BlazeUtils.TRACKER.current() != null && BlazeUtils.TRACKER.state() == SlayerTracker.State.SPAWNING;
		double progress = spawning ? Math.max(0, BlazeUtils.SPAWN_ETA.progress()) : (previewAll ? 0.62 : -1); // Quest erkannt → sofort zeigen, auch ohne Fortschritt
		if (progress < 0) return;
		if (cfg.feature("H14") && !(Minecraft.getInstance().gui.screen() instanceof dev.blazeutils.gui.HudEditorScreen)) {
			BOUNDS.remove("spawn");
			spawnCompact(g, font, progress);
			return;
		}
		HudPos p = pos(cfg, "spawn");
		float s = p.scale;
		Run curRun = BlazeUtils.TRACKER.current();
		int tierNo = curRun != null && curRun.tier() != null ? curRun.tier().number : 4;
		String extraLine = spawnExtra(cfg, tierNo);
		int checkRows = Math.max(1, dev.blazeutils.hud.Checklist.missing(previewAll).size());
		int w = 140, h = 22 + 10 * checkRows + (extraLine.isEmpty() ? 0 : 10);
		int[] at = place(p, Math.round(w * s), Math.round(h * s));
		BOUNDS.put("spawn", new int[]{at[0], at[1], at[0] + Math.round(w * s), at[1] + Math.round(h * s)});
		background(g, cfg, at[0], at[1], Math.round(w * s), Math.round(h * s));
		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(s, s);
		Ui.text(g, font, "Spawn", 0, 0, 1, Theme.TEXT_2, Ui.shadow);
		Ui.textCentered(g, font, Math.round(progress * 100) + " %", w / 2f, 0, 1, main);
		long eta = BlazeUtils.SPAWN_ETA.etaMs();
		if (eta >= 0) Ui.textRight(g, font, "Boss ~" + Fmt.timeShort(eta), w, 0, 1, progress >= 0.9 ? Theme.WARN : Theme.TEXT_3);
		Ui.hairBar(g, 0, 12, w, progress, progress >= 0.9 ? Theme.WARN : main);
		// E5: Minibosse dieser Quest
		Run sr = BlazeUtils.TRACKER.current();
		int mini = sr != null ? sr.minibosses() : (previewAll ? 2 : 0);
		if (cfg.feature("E5") && mini > 0) Ui.text(g, font, mini + "× Miniboss", 0, 16, 1, Theme.TEXT_3, Ui.shadow);
		// E1: Checkliste – nur was fehlt, rot
		if (cfg.feature("E1")) {
			int y = 16;
			for (String miss : dev.blazeutils.hud.Checklist.missing(previewAll)) {
				Ui.textRight(g, font, "✘ " + miss, w, y, 1, Theme.BAD);
				y += 10;
			}
		}
		if (!extraLine.isEmpty()) Ui.text(g, font, extraLine, 0, 16 + 10 * checkRows, 1, Theme.TEXT_3, Ui.shadow);
		g.pose().popMatrix();
	}

	/** H4 „Miniboss möglich“. */
	private static String spawnExtra(BlazeConfig cfg, int tier) {
		return cfg.feature("H4") && (previewAll || BlazeUtils.SPAWN_SPLITS.minibossPossible(tier)) ? "◆ Miniboss possible" : "";
	}

	/** K18: Preis-Watchlist – gewählte Items mit Preis und 24-h-Trend. */
	private static void watch(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		List<String[]> rows = new java.util.ArrayList<>();
		long nowMs = System.currentTimeMillis();
		for (String item : cfg.watchItems) {
			var pr = BlazeUtils.PRICES.price(item);
			if (pr.isEmpty()) continue;
			double ch = BlazeUtils.records().priceHistory.changePercent(item, pr.getAsDouble(), nowMs);
			rows.add(new String[]{item.replace("Enchanted Book (", "").replace(")", ""), Fmt.shortNumber(pr.getAsDouble(), cfg.germanNumbers),
					dev.blazeutils.core.loot.PriceHistory.arrow(ch), Double.isNaN(ch) ? "0" : Double.toString(ch)});
		}
		if (rows.isEmpty() && previewAll) {
			rows.add(new String[]{"High Class Archfiend Dice", "7.9M", "▲ 4 %", "4"});
			rows.add(new String[]{"Kelvin Inverter", "380k", "▼ 2 %", "-2"});
		}
		if (rows.isEmpty()) {
			BOUNDS.remove("watch");
			return;
		}
		HudPos p = pos(cfg, "watch");
		int nameW = 0, valW = 0, arW = 0;
		for (String[] r : rows) {
			nameW = Math.max(nameW, font.width(r[0]));
			valW = Math.max(valW, font.width(r[1]));
			arW = Math.max(arW, font.width(r[2]));
		}
		int w = nameW + 8 + valW + (arW > 0 ? 6 + arW : 0), h = rows.size() * 10;
		int sw = Math.round(w * p.scale), sh = Math.round(h * p.scale);
		int[] at = place(p, sw, sh);
		BOUNDS.put("watch", new int[]{at[0], at[1], at[0] + sw, at[1] + sh});
		background(g, cfg, at[0], at[1], sw, sh);
		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(p.scale, p.scale);
		for (int i = 0; i < rows.size(); i++) {
			String[] r = rows.get(i);
			int y = i * 10;
			Ui.text(g, font, r[0], 0, y, 1, Theme.TEXT_2, Ui.shadow);
			Ui.textRight(g, font, r[1], nameW + 8 + valW, y, 1, p.color != 0 ? p.color : Theme.GOLD);
			if (!r[2].isEmpty()) {
				double ch = Double.parseDouble(r[3]);
				Ui.textRight(g, font, r[2], w, y, 1, Math.abs(ch) < 0.5 ? Theme.TEXT_3 : ch > 0 ? Theme.GOOD : Theme.BAD);
			}
		}
		g.pose().popMatrix();
	}

	/** B39: PB-Tempo – nötige DPS für eine neue PB gegen deine aktuellen DPS. */
	private static void pace(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		double need = BlazeUtils.pbPaceDps;
		double now = BlazeUtils.DPS.dps(BlazeUtils.now());
		if (need < 0 && previewAll) {
			need = 1_800_000;
			now = 1_950_000;
		}
		if (need < 0) {
			BOUNDS.remove("pace");
			return;
		}
		HudPos p = pos(cfg, "pace");
		String text = need == 0 ? "PB out of reach"
				: "PB pace " + Fmt.shortNumber(need, cfg.germanNumbers) + "/s" + (now > 0 ? "  ·  du " + Fmt.shortNumber(now, cfg.germanNumbers) + "/s" : "");
		int col = need == 0 ? Theme.TEXT_3 : now >= need ? Theme.GOOD : Theme.BAD;
		if (p.color != 0 && need > 0 && now >= need) col = p.color;
		int sw = Math.round(font.width(text) * p.scale), sh = Math.round(9 * p.scale);
		int[] at = place(p, sw, sh);
		BOUNDS.put("pace", new int[]{at[0], at[1], at[0] + sw, at[1] + sh});
		background(g, cfg, at[0], at[1], sw, sh);
		Ui.text(g, font, text, at[0], at[1], p.scale, col, Ui.shadow);
	}

	/** B19: Mob unter dem Fadenkreuz – Name, Level, HP-Balken, Attunement. */
	private static void target(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		var t = dev.blazeutils.mc.TargetReader.visible() ? dev.blazeutils.mc.TargetReader.tag : null;
		Attunement att = dev.blazeutils.mc.TargetReader.attunement;
		int hits = dev.blazeutils.mc.TargetReader.hitsLeft;
		if (t == null && previewAll) {
			t = new dev.blazeutils.core.parse.MobTag(250, "Flare Demon", 4_500_000, 6_000_000);
			att = Attunement.CRYSTAL;
			hits = 6;
		}
		if (t == null) {
			BOUNDS.remove("target");
			return;
		}
		HudPos p = pos(cfg, "target");
		String name = (t.level() > 0 ? "Lv" + t.level() + " " : "") + t.name();
		String hp = Fmt.shortNumber(t.hp(), cfg.germanNumbers) + (t.maxHp() > 0 ? "/" + Fmt.shortNumber(t.maxHp(), cfg.germanNumbers) : "") + " ❤";
		String attText = att == null ? null : att.name() + (hits >= 0 && att.isShield() ? " " + hits : "");
		int w = Math.max(90, Math.max(font.width(name), font.width(hp) + (attText != null ? font.width(attText) + 8 : 0)));
		int h = 9 + 4 + 10;
		int sw = Math.round(w * p.scale), sh = Math.round(h * p.scale);
		int[] at = place(p, sw, sh);
		BOUNDS.put("target", new int[]{at[0], at[1], at[0] + sw, at[1] + sh});
		background(g, cfg, at[0], at[1], sw, sh);
		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(p.scale, p.scale);
		Ui.text(g, font, name, 0, 0, 1, p.color != 0 ? p.color : Theme.TEXT, Ui.shadow);
		double f = t.fraction();
		int col = f < 0 ? Theme.ACCENT : f < 0.25 ? Theme.BAD : f < 0.5 ? Theme.WARN : Theme.GOOD;
		if (f >= 0) Ui.hairBar(g, 0, 10, w, f, col);
		Ui.text(g, font, hp, 0, 13, 1, col, Ui.shadow);
		if (attText != null) Ui.textRight(g, font, attText, w, 13, 1, att.color);
		g.pose().popMatrix();
	}

	// ------------------------------------------------------------------ R8 Performance-Overlay

	/** K22: Profit-Tracker auf dem HUD (im Inventar zeichnet {@link #lootTracker} mit Knöpfen). */
	private static void loot(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		Screen sc = Minecraft.getInstance().gui.screen();
		if (sc instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) return; // dort zeichnet der Inventar-Hook
		if (cfg.lootInventoryOnly && !previewAll) {
			BOUNDS.remove("loot");
			return;
		}
		var data = BlazeUtils.lootData(cfg.lootMode == 1);
		if (!previewAll && data.view().kills() == 0 && data.view().lines().isEmpty()) {
			BOUNDS.remove("loot");
			return;
		}
		lootTracker(g, font, cfg, data, false);
	}

	/** Knopf-Bereiche des Trackers im Inventar: {x1, y1, x2, y2, Aktion 0=Session 1=Total 2=Reset}. */
	public static final List<int[]> LOOT_BUTTONS = new java.util.ArrayList<>();

	private static final int C_TITLE = 0xFFFFAA00, C_AMOUNT = 0xFFAAAAAA, C_VALUE = 0xFFFFAA00, C_LABEL = 0xFFFFFF55,
			C_COST = 0xFFFF5555, C_GOOD = 0xFF55FF55;

	/** Zeichnet den Tracker an seiner HUD-Position; mit {@code buttons} darunter [Session] [Total] [Reset]. */
	public static void lootTracker(GuiGraphicsExtractor g, Font font, BlazeConfig cfg, BlazeUtils.LootData data, boolean buttons) {
		boolean de = cfg.germanNumbers, total = cfg.lootMode == 1;
		var v = data.view();
		List<Object[]> rows = new java.util.ArrayList<>(); // {Text links, Farbe, Text Mitte, Farbe, Text rechts, Farbe}
		rows.add(new Object[]{"Inferno Demonlord" + data.tierLabel() + " Profit Tracker" + (total ? " (Total)" : ""), C_TITLE, "", 0, "", 0});
		var lines = v.lines();
		if (lines.isEmpty() && previewAll) {
			lines = List.of(new dev.blazeutils.core.loot.ProfitTracker.Line("High Class Archfiend Dice", 1, 21_000_000),
					new dev.blazeutils.core.loot.ProfitTracker.Line("Kelvin Inverter", 2, 274_000),
					new dev.blazeutils.core.loot.ProfitTracker.Line("Blaze Ashes", 44, 88_000));
		}
		int shown = 0;
		for (var l : lines) {
			if (shown++ >= 12) break;
			rows.add(new Object[]{" " + fmtAmount(l.amount(), de) + "x", C_AMOUNT, l.item(), dev.blazeutils.core.loot.DropRarity.forItem(l.item()),
					l.value() > 0 ? Fmt.shortNumber(l.value(), de) : "?", C_VALUE});
		}
		if (lines.isEmpty()) rows.add(new Object[]{" No drops yet", C_AMOUNT, "", 0, "", 0});
		rows.add(new Object[]{" Slayer Spawn Costs: ", C_AMOUNT, "", 0, (v.spawnCost() > 0 ? "-" : "") + Fmt.shortNumber(v.spawnCost(), de), C_COST});
		rows.add(new Object[]{"Bosses killed: " + v.kills(), C_LABEL, "", 0, "", 0});
		double profit = v.profit();
		rows.add(new Object[]{(total ? "Total" : "Session") + " Profit: ", C_LABEL, "", 0, coins(profit, de), profit < 0 ? C_COST : C_VALUE});
		double ph = v.perHour(data.uptimeMs());
		rows.add(new Object[]{"Profit Per Hour: ", C_LABEL, "", 0, Double.isNaN(ph) ? "–" : coins(ph, de), ph < 0 ? C_COST : C_VALUE});
		rows.add(new Object[]{(total ? "Total" : "Session") + " Uptime: ", C_LABEL, "", 0, uptime(data.uptimeMs()), C_GOOD});
		if (BlazeUtils.PRICES.known() == 0) {
			String err = BlazeUtils.PRICES.lastError();
			rows.add(new Object[]{"Prices: " + (err == null || err.isEmpty() ? "loading…" : err), C_COST, "", 0, "", 0});
		} else if (v.unpriced() > 0) {
			rows.add(new Object[]{v.unpriced() + " item(s) without price", C_AMOUNT, "", 0, "", 0});
		}

		// Spaltenbreiten: Item-Zeilen haben Menge | Name | Wert, die übrigen Label + Wert direkt dahinter
		int amountW = 0, nameW = 0, valueW = 0, plainW = 0;
		for (Object[] r : rows) {
			if (!((String) r[2]).isEmpty()) {
				amountW = Math.max(amountW, font.width((String) r[0]));
				nameW = Math.max(nameW, font.width((String) r[2]));
				valueW = Math.max(valueW, font.width((String) r[4]));
			} else plainW = Math.max(plainW, font.width((String) r[0]) + font.width((String) r[4]));
		}
		int itemW = amountW + 4 + nameW + 8 + valueW;
		int w = Math.max(itemW, plainW);
		if (buttons) w = Math.max(w, font.width("Session") + font.width("Total") + font.width("Reset Session") + 32);
		int lh = 10;
		int h = rows.size() * lh + (buttons ? 14 : 0);
		HudPos p = pos(cfg, "loot");
		float s = p.scale;
		int[] at;
		int sw, sh;
		if (buttons) {
			// Im Inventar: links neben das Inventar (176 px breit, mittig), notfalls kleiner, damit nichts verdeckt wird
			var win = Minecraft.getInstance().getWindow();
			int free = (win.getGuiScaledWidth() - 176) / 2 - 12;
			if (w * s > free && free > 40) s = (float) free / w;
			sw = Math.round(w * s);
			sh = Math.round(h * s);
			at = new int[]{Math.max(4, (win.getGuiScaledWidth() - 176) / 2 - 8 - sw), Math.max(4, (win.getGuiScaledHeight() - sh) / 2)};
		} else {
			sw = Math.round(w * s);
			sh = Math.round(h * s);
			at = place(p, sw, sh);
		}
		BOUNDS.put("loot", new int[]{at[0], at[1], at[0] + sw, at[1] + sh});
		if (buttons) {
			int a = p.bgAlpha <= 0 ? 0x90 : p.bgAlpha;
			g.fill(at[0] - 4, at[1] - 3, at[0] + sw + 4, at[1] + sh + 3, (a << 24));
		} else background(g, cfg, at[0], at[1], sw, sh);
		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(s, s);
		for (int i = 0; i < rows.size(); i++) {
			Object[] r = rows.get(i);
			int y = i * lh;
			String left = (String) r[0], mid = (String) r[2], right = (String) r[4];
			if (!mid.isEmpty()) {
				Ui.textRight(g, font, left, amountW, y, 1, (int) r[1]);
				Ui.text(g, font, mid, amountW + 4, y, 1, (int) r[3], true);
				Ui.text(g, font, right, amountW + 4 + nameW + 8, y, 1, (int) r[5], true);
			} else {
				Ui.text(g, font, left, 0, y, 1, (int) r[1], true);
				if (!right.isEmpty()) Ui.text(g, font, right, font.width(left), y, 1, (int) r[5], true);
			}
		}
		g.pose().popMatrix();
		LOOT_BUTTONS.clear();
		if (buttons) {
			// Knöpfe in Tracker-Koordinaten zeichnen (mitskaliert), Trefferflächen in Bildschirm-Koordinaten merken
			float by = rows.size() * lh + 2;
			float bx = 0;
			String[] labels = {"Session", "Total", "Reset Session"};
			g.pose().pushMatrix();
			g.pose().translate(at[0], at[1]);
			g.pose().scale(s, s);
			for (int i = 0; i < 3; i++) {
				int bw = font.width(labels[i]) + 8;
				boolean active = (i == 0 && !total) || (i == 1 && total);
				int x0 = Math.round(bx), y0 = Math.round(by);
				g.fill(x0, y0, x0 + bw, y0 + 12, active ? 0xFF3A3A3A : 0xFF1E1E1E);
				g.fill(x0, y0 + 11, x0 + bw, y0 + 12, active ? C_TITLE : 0xFF555555);
				Ui.text(g, font, labels[i], x0 + 4, y0 + 2, 1, i == 2 ? C_COST : active ? C_TITLE : C_AMOUNT, true);
				LOOT_BUTTONS.add(new int[]{Math.round(at[0] + x0 * s), Math.round(at[1] + y0 * s), Math.round(at[0] + (x0 + bw) * s),
						Math.round(at[1] + (y0 + 12) * s), i});
				bx += bw + 4;
			}
			g.pose().popMatrix();
		}
	}

	private static String fmtAmount(long n, boolean de) {
		String s = String.format(java.util.Locale.ROOT, "%,d", n);
		return de ? s.replace(',', '.') : s;
	}

	private static String coins(double v, boolean de) {
		String s = String.format(java.util.Locale.ROOT, "%,d", Math.round(v));
		return (de ? s.replace(',', '.') : s) + " coins";
	}

	private static String uptime(long ms) {
		long sec = Math.max(0, ms) / 1000;
		long h = sec / 3600, m = sec % 3600 / 60, sc = sec % 60;
		return h > 0 ? h + "h " + m + "m " + sc + "s" : m + "m " + sc + "s";
	}

	private static void perf(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		var pm = BlazeUtils.PERF;
		List<String> lines = new java.util.ArrayList<>();
		double frame = pm.mean("frame");
		lines.add(String.format(java.util.Locale.ROOT, "HUD %.0f µs/frame (max %.0f)", Double.isNaN(frame) ? 0 : frame, Double.isNaN(frame) ? 0 : pm.peak("frame")));
		for (String k : pm.top(3, "frame")) lines.add(String.format(java.util.Locale.ROOT, "  %s %.0f µs", k, pm.mean(k)));
		lines.add("Scan " + BlazeUtils.SCAN.lastScan + " µs · every " + dev.blazeutils.mc.EntityScanner.interval() + " ticks · "
				+ dev.blazeutils.mc.EntityScanner.lastTags() + " Tags");
		HudPos p = pos(cfg, "perf");
		int w = 0;
		for (String l : lines) w = Math.max(w, font.width(l));
		int h = lines.size() * 10;
		int[] at = place(p, Math.round(w * p.scale), Math.round(h * p.scale));
		BOUNDS.put("perf", new int[]{at[0], at[1], at[0] + Math.round(w * p.scale), at[1] + Math.round(h * p.scale)});
		background(g, cfg, at[0], at[1], Math.round(w * p.scale), Math.round(h * p.scale));
		for (int i = 0; i < lines.size(); i++) Ui.text(g, font, lines.get(i), at[0], at[1] + Math.round(i * 10 * p.scale), p.scale, i == 0 ? main : Theme.TEXT_3, Ui.shadow);
	}

	// ------------------------------------------------------------------ I6 Bildschirmrand-Puls

	/** Rote Vignette (max. 25 % Deckkraft, 2 Hz) bei wenig eigenen HP im Bosskampf. */
	private static void edgePulse(GuiGraphicsExtractor g, Minecraft mc, BlazeConfig cfg) {
		boolean fight = BlazeUtils.TRACKER.current() != null && BlazeUtils.TRACKER.state() == SlayerTracker.State.BOSS;
		if (!fight || mc.player == null) return;
		boolean lowHp = mc.player.getMaxHealth() > 0 && mc.player.getHealth() / mc.player.getMaxHealth() * 100 < cfg.lowHpPercent;
		if (!lowHp) return;
		double phase = (System.currentTimeMillis() % 500) / 500.0;
		double strength = 0.5 + 0.5 * Math.sin(phase * Math.PI * 2);
		int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
		int steps = 8, depth = 24;
		for (int i = 0; i < steps; i++) {
			int alpha = (int) Math.round(255 * 0.25 * strength * (1 - i / (double) steps) / 2);
			int c = (alpha << 24) | 0xEF4444;
			int d = depth * i / steps, d2 = depth * (i + 1) / steps;
			g.fill(0, d, sw, d2, c);
			g.fill(0, sh - d2, sw, sh - d, c);
			g.fill(d, d2, d2, sh - d2, c);
			g.fill(sw - d2, d2, sw - d, sh - d2, c);
		}
	}

	// ------------------------------------------------------------------ H14 Spawn-Kompaktbalken

	/** Dünner Balken über der Hotbar statt Panel. */
	private static void spawnCompact(GuiGraphicsExtractor g, Font font, double progress) {
		Minecraft mc = Minecraft.getInstance();
		int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
		int w = 182, x = sw / 2 - w / 2, y = sh - 22 - 14 - 6;
		int col = progress >= 0.9 ? Theme.WARN : main;
		g.fill(x, y, x + w, y + 2, Theme.HAIR_TRACK);
		g.fill(x, y, x + (int) Math.round(w * Math.min(1, progress)), y + 2, col);
		long eta = BlazeUtils.SPAWN_ETA.etaMs();
		String t = Math.round(progress * 100) + " %" + (eta >= 0 ? "  ·  Boss ~" + Fmt.timeShort(eta) : "");
		Ui.textCentered(g, font, t, sw / 2f, y - 10, 1, col);
	}

	// ------------------------------------------------------------------ F12 Statuszeile

	private static void status(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		Run run = BlazeUtils.TRACKER.current();
		var se = BlazeUtils.SESSION;
		if (run == null && se.kills() == 0 && !previewAll) return;
		String text;
		if (run == null && previewAll) {
			text = dev.blazeutils.core.text.CompactLine.status(4, 121_900, 1_200L, 17.8, 7_700_000, cfg.germanNumbers);
		} else {
			long now = BlazeUtils.now();
			int tier = run != null && run.tier() != null ? run.tier().number : 0;
			long ms = run != null ? run.elapsed(now) : -1;
			Long delta = null;
			if (run != null && run.tier() != null && run.eligibleForRecords()) {
				var rec = BlazeUtils.records().records.get(run.tier().name());
				if (rec != null) delta = rec.liveDelta(run.currentSegment(), ms);
			}
			long active = se.activeMs(now);
			double pph = active > 60_000 && BlazeUtils.sessionProfit != 0 ? BlazeUtils.sessionProfit * 3_600_000.0 / active : Double.NaN;
			text = dev.blazeutils.core.text.CompactLine.status(tier, ms, delta, se.killsPerHour(), pph, cfg.germanNumbers);
		}
		HudPos p = pos(cfg, "status");
		int w = Math.round(font.width(text) * p.scale), h = Math.round(9 * p.scale);
		int[] at = place(p, w, h);
		BOUNDS.put("status", new int[]{at[0], at[1], at[0] + w, at[1] + h});
		background(g, cfg, at[0], at[1], w, h);
		Ui.text(g, font, text, at[0], at[1], p.scale, p.color != 0 ? p.color : Theme.TEXT, Ui.shadow);
	}

	// ------------------------------------------------------------------ R1 Signal-Monitor

	private static void signals(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		var list = BlazeUtils.SIGNALS.entries();
		if (list.isEmpty() && !previewAll) return;
		if (list.isEmpty()) {
			var demo = new dev.blazeutils.core.perf.SignalLog();
			demo.add(BlazeUtils.now() - 4_000, "Chat", "QUEST_STARTED");
			demo.add(BlazeUtils.now() - 2_000, "Sidebar", "SPAWNING T4");
			demo.add(BlazeUtils.now(), "Tag", "Attunement ASHEN ♨8");
			list = demo.entries();
		}
		HudPos p = pos(cfg, "signals");
		float s = p.scale;
		int w = 170, lh = 9, h = lh * (list.size() + 1);
		int[] at = place(p, Math.round(w * s), Math.round(h * s));
		BOUNDS.put("signals", new int[]{at[0], at[1], at[0] + Math.round(w * s), at[1] + Math.round(h * s)});
		background(g, cfg, at[0], at[1], Math.round(w * s), Math.round(h * s));
		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(s, s);
		Ui.text(g, font, "Signals", 0, 0, 1, Theme.TEXT_3, Ui.shadow);
		long now = BlazeUtils.now();
		int y = lh;
		for (var e : list) {
			String age = Math.max(0, (now - e.at()) / 1000) + "s";
			String text = e.kind() + ": " + e.text() + (e.repeats() > 1 ? " ×" + e.repeats() : "");
			if (font.width(text) > w - 24) text = font.plainSubstrByWidth(text, w - 30) + "…";
			Ui.text(g, font, text, 0, y, 1, main, Ui.shadow);
			Ui.textRight(g, font, age, w, y, 1, Theme.TEXT_3);
			y += lh;
		}
		g.pose().popMatrix();
	}

	// ------------------------------------------------------------------ H5 Miniboss

	private static void miniboss(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		var mb = BlazeUtils.MINIBOSS;
		long now = BlazeUtils.now();
		boolean live = mb.active(now);
		if (!live && !previewAll) return;
		String name = live ? mb.name() : "Burningsoul Demon";
		long hp = live ? mb.hp() : 1_200_000, max = live ? mb.maxHp() : 2_000_000;
		long age = live ? mb.ageMs(now) : 7_000;
		HudPos p = pos(cfg, "miniboss");
		float s = p.scale;
		int w = 140, h = 16;
		int[] at = place(p, Math.round(w * s), Math.round(h * s));
		BOUNDS.put("miniboss", new int[]{at[0], at[1], at[0] + Math.round(w * s), at[1] + Math.round(h * s)});
		background(g, cfg, at[0], at[1], Math.round(w * s), Math.round(h * s));
		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(s, s);
		Ui.text(g, font, name.isEmpty() ? "Miniboss" : name, 0, 0, 1, Theme.WARN, Ui.shadow);
		Ui.textRight(g, font, (hp >= 0 ? Fmt.shortNumber(hp, cfg.germanNumbers) + "  ·  " : "") + Fmt.timeShort(Math.max(0, age)), w, 0, 1, main);
		if (hp >= 0 && max > 0) Ui.hairBar(g, 0, 12, w, (double) hp / max, Theme.WARN);
		g.pose().popMatrix();
	}

	// ------------------------------------------------------------------ B13 Boss-Kompaktzeile

	private static void bossLine(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		Run run = BlazeUtils.TRACKER.current();
		var scan = BlazeUtils.SCAN;
		boolean show = run != null && BlazeUtils.TRACKER.state() == SlayerTracker.State.BOSS;
		if (!show && !previewAll) return;
		String text;
		if (show) {
			Tier tier = run.tier();
			long max = run.maxHp() > 0 ? run.maxHp() : tier == null ? -1 : tier.bossHp;
			long hp = scan.bossHp > 0 ? scan.bossHp : run.lastHp();
			int phase = run.inDemonPhase() ? 0 : tier == null || max <= 0 || hp < 0 ? 1 : Math.max(1, tier.phaseFor((double) hp / max));
			text = dev.blazeutils.core.text.CompactLine.boss(tier == null ? 0 : tier.number, phase, tier == null ? 3 : tier.bossPhases(), hp,
					cfg.germanNumbers, scan.attunement == null ? null : scan.attunement.name(), scan.hitsLeft, scan.timerSeconds);
		} else {
			text = dev.blazeutils.core.text.CompactLine.boss(4, 2, 3, 61_200_000, cfg.germanNumbers, "AURIC", 5, 161);
		}
		HudPos p = pos(cfg, "bossline");
		int w = Math.round(font.width(text) * p.scale), h = Math.round(9 * p.scale);
		int[] at = place(p, w, h);
		BOUNDS.put("bossline", new int[]{at[0], at[1], at[0] + w, at[1] + h});
		background(g, cfg, at[0], at[1], w, h);
		int color = p.color != 0 ? p.color : scan.attunement != null && show ? scan.attunement.color : Theme.TEXT;
		Ui.text(g, font, text, at[0], at[1], p.scale, color, Ui.shadow);
	}

	// ------------------------------------------------------------------ B1 Attunement

	private static void attunement(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		ScanState scan = BlazeUtils.SCAN;
		Attunement a = scan.attunement != null ? scan.attunement : (previewAll ? Attunement.AURIC : null);
		if (a == null) return;
		int hits = scan.hitsLeft >= 0 ? scan.hitsLeft : (previewAll ? 5 : -1);

		HudPos p = pos(cfg, "attunement");
		float s = p.scale;
		String main = a.name() + (hits >= 0 && a.isShield() ? " " + hits : "");
		boolean ring = cfg.feature("B16") && a.isShield();
		int w = Math.max(70, Math.round(font.width(main) * s) + 4), h = Math.round(9 * s) + 14 + (ring ? 12 : 0);
		int[] at = place(p, w, h);
		BOUNDS.put("attunement", new int[]{at[0], at[1], at[0] + w, at[1] + h});
		int cx = at[0] + w / 2;
		Ui.textCentered(g, font, main, cx, at[1], s, a.color);
		// B18: kurzes Treffer-Feedback rechts neben dem Attunement
		String fb = cfg.feature("B18") ? BlazeUtils.HIT_FEEDBACK.current(BlazeUtils.now()) : (previewAll ? "−1" : null);
		if (fb != null) {
			int fx = cx + Math.round(font.width(main) * s / 2f) + 4;
			Ui.text(g, font, fb, fx, at[1], s, "✖".equals(fb) ? Theme.BAD : Theme.GOOD, Ui.shadow);
		}
		// B16: Ring der vier Schild-Attunements, aktuelles hervorgehoben, nächstes umrandet
		if (ring) {
			int ry = at[1] + Math.round(9 * s) + 26, size = 6, gap = 4;
			int x0 = cx - (4 * size + 3 * gap) / 2;
			Attunement next = a.next();
			for (Attunement r : new Attunement[]{Attunement.ASHEN, Attunement.SPIRIT, Attunement.AURIC, Attunement.CRYSTAL}) {
				if (r == a) g.fill(x0 - 1, ry - 1, x0 + size + 1, ry + size + 1, r.color);
				else if (r == next) {
					g.fill(x0, ry, x0 + size, ry + size, Theme.HAIR_TRACK);
					g.fill(x0 + 1, ry + 1, x0 + size - 1, ry + size - 1, r.color & 0x80FFFFFF);
				} else g.fill(x0 + 1, ry + 1, x0 + size - 1, ry + size - 1, Theme.HAIR_TRACK);
				x0 += size + gap;
			}
		}
		if (a.isShield() && hits >= 0) {
			int done = Attunement.HITS_PER_ATTUNEMENT - hits;
			Ui.dots(g, cx, at[1] + Math.round(9 * s) + 2, Attunement.HITS_PER_ATTUNEMENT, done, a.color);
			Attunement next = a.next();
			int col = hits <= 2 ? next.color : Theme.TEXT_3;
			Ui.textCentered(g, font, "Next: " + next.name(), cx, at[1] + Math.round(9 * s) + 5, 1, col);
		} else if (a == Attunement.IMMUNE) {
			Ui.textCentered(g, font, "no damage possible", cx, at[1] + Math.round(9 * s) + 4, 1, Theme.TEXT_3);
		}
		// B2-Hinweiszeile entfernt (Nutzerwunsch): Panel zeigt nur Attunement + nächstes; der passende Dolch steht über den Hotbar-Rahmen (B40)
	}

	/**
	 * B40: welches Attunement gerade zählt – das des Bosses; in der Dämonenphase das des angeschauten Dämons (B19),
	 * sonst das des einzigen angreifbaren Dämons. null = nichts Sinnvolles.
	 */
	private static Attunement markAttunement() {
		var scan = BlazeUtils.SCAN;
		if (scan.attunement != null && scan.attunement.isShield()) return scan.attunement;
		if (!scan.demonsVisible) return null;
		var t = dev.blazeutils.mc.TargetReader.attunement;
		if (dev.blazeutils.mc.TargetReader.visible() && t != null && t.isShield()) return t;
		Attunement q = scan.quaziiHp != 0 ? scan.quaziiAttunement : null, ty = scan.typhoeusHp != 0 ? scan.typhoeusAttunement : null;
		boolean qs = q != null && q.isShield(), ts = ty != null && ty.isShield();
		if (qs && !ts) return q;
		if (ts && !qs) return ty;
		return null;
	}

	/** B40: „ (Slot 3)“, wenn der passende Dolch in der Hotbar liegt. */
	private static String slotHint(BlazeConfig cfg, Attunement a) {
		if (!cfg.feature("B40")) return "";
		int slot = DaggerLine.slotFor(HeldItem.hotbar(), a);
		return slot >= 0 ? " (Slot " + (slot + 1) + ")" : "";
	}

	/**
	 * B40: Rahmen in Attunement-Farbe um den Hotbar-Slot mit dem passenden Dolch – nur solange er nicht gewählt ist.
	 * Nur Anzeige; gewechselt wird vom Spieler.
	 */
	private static void hotbarMark(GuiGraphicsExtractor g, Minecraft mc) {
		Attunement a = markAttunement();
		if (a == null || BlazeUtils.TRACKER.state() != SlayerTracker.State.BOSS || mc.gui.hud.isHidden()) return;
		int slot = DaggerLine.slotFor(HeldItem.hotbar(), a);
		if (slot < 0 || slot == HeldItem.selectedSlot()) return;
		int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
		int x = w / 2 - 91 + 1 + slot * 20, y = h - 22 + 1;
		int c = a.color;
		g.fill(x, y, x + 20, y + 1, c);
		g.fill(x, y + 19, x + 20, y + 20, c);
		g.fill(x, y, x + 1, y + 20, c);
		g.fill(x + 19, y, x + 20, y + 20, c);
	}

	// ------------------------------------------------------------------ B17 Fadenkreuz-Markierung

	/**
	 * Vier kurze Striche um das Fadenkreuz: Attunement-Farbe, wenn der Dolch passt; rot, wenn nicht.
	 * Das Vanilla-Fadenkreuz bleibt unverändert (kein Mixin nötig). Nur bei eigenem Boss mit Schild-Attunement.
	 */
	private static void crosshairRing(GuiGraphicsExtractor g, Minecraft mc, BlazeConfig cfg) {
		Attunement a = BlazeUtils.SCAN.attunement;
		if (a == null || !a.isShield() || mc.gui.hud.isHidden()) return;
		DaggerLine.Check check = HeldItem.daggerCheck(a);
		int col = switch (check) {
			case CORRECT -> a.color;
			case SWITCH_ATTUNEMENT, OTHER_DAGGER -> Theme.BAD;
			default -> 0;
		};
		if (col == 0) return;
		int cx = mc.getWindow().getGuiScaledWidth() / 2, cy = mc.getWindow().getGuiScaledHeight() / 2;
		int r = 7, len = 3;
		g.fill(cx - r - len, cy, cx - r, cy + 1, col);
		g.fill(cx + r + 1, cy, cx + r + 1 + len, cy + 1, col);
		g.fill(cx, cy - r - len, cx + 1, cy - r, col);
		g.fill(cx, cy + r + 1, cx + 1, cy + r + 1 + len, col);
	}

	// ------------------------------------------------------------------ B4/B20 Dämonen

	private static void demons(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		ScanState scan = BlazeUtils.SCAN;
		boolean live = scan.demonsVisible;
		if (!live && !previewAll) return;
		HudPos p = pos(cfg, "demons");
		float s = p.scale;
		boolean prog = cfg.feature("B21");
		int lh = 10, w = 130, h = lh * (prog ? 4 : 3) + 4;
		int[] at = place(p, Math.round(w * s), Math.round(h * s));
		BOUNDS.put("demons", new int[]{at[0], at[1], at[0] + Math.round(w * s), at[1] + Math.round(h * s)});
		background(g, cfg, at[0], at[1], Math.round(w * s), Math.round(h * s));
		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(s, s);
		Ui.text(g, font, "Demons", 0, 0, 1, Theme.TEXT_3, Ui.shadow);
		Ui.hair(g, 0, w, lh + 1, Theme.HAIR);
		demonRow(g, font, "Quazii", live ? scan.quaziiHp : 3_200_000, live ? scan.quaziiAttunement : Attunement.SPIRIT, w, lh + 4, cfg);
		demonRow(g, font, "Typhoeus", live ? scan.typhoeusHp : 5_000_000, live ? scan.typhoeusAttunement : Attunement.IMMUNE, w, lh * 2 + 4, cfg);
		// B21: gemeinsamer Fortschritt + „Boss zurück ~0:12“
		if (prog) {
			double rem = live ? BlazeUtils.DEMON_PROGRESS.remaining() : 0.4;
			long eta = live ? BlazeUtils.DEMON_PROGRESS.etaMs() : 12_000;
			int y = lh * 3 + 6, bw = 60;
			if (rem >= 0) {
				g.fill(0, y + 3, bw, y + 5, Theme.HAIR_TRACK);
				g.fill(0, y + 3, (int) Math.round(bw * (1 - rem)), y + 5, Theme.GOOD);
			}
			if (eta >= 0) Ui.textRight(g, font, "Boss back ~" + Fmt.timeShort(eta), w, y, 1, Theme.TEXT_2);
		}
		g.pose().popMatrix();
	}

	private static void demonRow(GuiGraphicsExtractor g, Font font, String name, long hp, Attunement att, int w, int y, BlazeConfig cfg) {
		boolean dead = hp == 0;
		Ui.text(g, font, name, 0, y, 1, dead ? Theme.TEXT_3 : main, Ui.shadow);
		String hpText = hp < 0 ? "–" : dead ? "tot" : Fmt.shortNumber(hp, cfg.germanNumbers);
		Ui.text(g, font, hpText, 52, y, 1, Theme.TEXT_2, Ui.shadow);
		if (att != null && !dead) {
			boolean immune = att == Attunement.IMMUNE;
			Ui.textRight(g, font, immune ? "IMMUNE" : att.name(), w, y, 1, att.color);
		}
	}

	/** O2: Großschrift – alle Elemente eine Stufe (×1,25) größer, ohne die gespeicherte Größe zu ändern. */
	public static final float LARGE_TEXT_FACTOR = 1.25f;

	private static HudPos pos(BlazeConfig cfg, String name) {
		HudPos p = cfg.pos(name);
		if (!cfg.largeText) return p;
		HudPos c = p.copy();
		c.scale = p.scale * LARGE_TEXT_FACTOR;
		return c;
	}

	// ------------------------------------------------------------------ C3 Session

	private static void session(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		Session se = BlazeUtils.SESSION;
		if (se.kills() == 0 && BlazeUtils.TRACKER.current() == null && !previewAll) return;
		HudPos p = pos(cfg, "session");
		float s = p.scale;
		boolean lvl = false; // Nutzerwunsch: LVL nicht im Session-Panel
		var rng = BlazeUtils.RNG;
		boolean rngRow = false; // Nutzerwunsch: RNG-Meter nicht im Session-Panel
		double rngPerHour = cfg.feature("K16") && !rng.item().isEmpty()
				? rng.valuePerHour(BlazeUtils.PRICES.price(rng.item()).orElse(Double.NaN), se.killsPerHour(), 0) : -1;
		if (previewAll && cfg.feature("K16") && rngPerHour < 0) rngPerHour = 410_000;
		boolean rngValue = false; // Nutzerwunsch: RNG-Wert/h nicht im Session-Panel
		boolean profitRows = cfg.feature("D2") && (BlazeUtils.PRICES.known() > 0 || previewAll);
		int lh = 10, w = 120, h = lh * (5 + (profitRows ? 1 : 0) + (cfg.sessionGoal > 0 || previewAll ? 2 : 0) + (lvl ? 1 : 0) + (rngRow ? 1 : 0) + (rngValue ? 1 : 0)) + 6;
		int[] at = place(p, Math.round(w * s), Math.round(h * s));
		BOUNDS.put("session", new int[]{at[0], at[1], at[0] + Math.round(w * s), at[1] + Math.round(h * s)});
		background(g, cfg, at[0], at[1], Math.round(w * s), Math.round(h * s));
		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(s, s);
		Ui.text(g, font, "Session", 0, 0, 1, Theme.TEXT_3, Ui.shadow);
		// F3: Mayor-Badge, wenn ein Slayer-XP-Bonus eingestellt ist
		if (cfg.feature("F3") && cfg.slayerXpMultiplier > 1.0) {
			String badge = "XP ×" + String.format(java.util.Locale.ROOT, "%.2f", cfg.slayerXpMultiplier).replaceAll("0+$", "").replaceAll("\\.$", "");
			Ui.text(g, font, badge, font.width("Session  "), 0, 1, Theme.GOOD, Ui.shadow);
		}
		long nowMs = BlazeUtils.now();
		boolean afk = cfg.feature("C20") && se.paused(nowMs);
		Ui.textRight(g, font, (afk ? "PAUSE  " : "") + Fmt.timeShort(se.activeMs(nowMs)), w, 0, 1, afk ? Theme.WARN : Theme.TEXT_3);
		Ui.hair(g, 0, w, lh + 1, Theme.HAIR);
		int y = lh + 4;
		row(g, font, "Bosses", Integer.toString(se.kills()), w, y);
		row(g, font, "per hour", String.format(java.util.Locale.ROOT, "%.1f", se.killsPerHour()), w, y += lh);
		if (profitRows) {
			// D2: Profit + Profit/h, alle 15 s mit aktuellen Preisen (Sell Offer / Lowest BIN) neu bewertet
			double profit = previewAll && BlazeUtils.sessionProfit == 0 ? 6_400_000 : BlazeUtils.sessionProfit;
			double perHour = previewAll && BlazeUtils.sessionProfit == 0 ? 12_800_000
					: dev.blazeutils.core.loot.SessionProfit.perHour(BlazeUtils.sessionProfit, se.activeMs());
			row(g, font, "Profit", Fmt.shortNumber(profit, cfg.germanNumbers), w, y += lh);
			row(g, font, "Profit/h", Double.isNaN(perHour) ? "–" : Fmt.shortNumber(perHour, cfg.germanNumbers), w, y += lh);
		}
		// D4: RNG-Meter „RNG Duplex I   62 % ~38“
		if (rngRow) {
			boolean demo = previewAll && rng.item().isEmpty();
			String item = demo ? "Duplex I" : rng.item().replace("Enchanted Book (", "").replace(")", "");
			double pr = demo ? 0.62 : rng.progress(0);
			int left = demo ? 38 : BlazeUtils.rngBossesLeft();
			String val = Math.round(pr * 100) + " %" + (left >= 0 ? " ~" + left : "");
			String label = font.plainSubstrByWidth("RNG " + item, w - font.width(val) - 6);
			y += lh;
			Ui.text(g, font, label, 0, y, 1, Theme.TEXT_2, Ui.shadow);
			Ui.textRight(g, font, val, w, y, 1, pr >= 1 ? Theme.GOOD : 0xFFE879F9);
		}
		if (rngValue) row(g, font, "RNG value/h", Fmt.shortNumber(rngPerHour, cfg.germanNumbers), w, y += lh); // K16
		long gummy = BlazeUtils.GUMMY.remaining(BlazeUtils.now());
		if (gummy > 0 && cfg.feature("E2")) {
			Ui.text(g, font, "Gummy", 0, y + lh, 1, Theme.TEXT_2, Ui.shadow);
			Ui.textRight(g, font, Fmt.timeShort(gummy), w, y + lh, 1, gummy < 5 * 60_000 ? Theme.WARN : main);
			y += lh;
		}
		// L1: Level + Bosse bis zum Level-Up mit dem aktuellen Tier
		if (lvl) {
			int level = previewAll && BlazeUtils.records().slayerLevel < 0 ? 8 : BlazeUtils.records().slayerLevel;
			long toNext = previewAll && BlazeUtils.records().slayerLevel < 0 ? 312_000 : BlazeUtils.records().xpToNext;
			Run cur = BlazeUtils.TRACKER.current();
			Tier tt = cur != null && cur.tier() != null ? cur.tier() : Tier.IV;
			int bosses = dev.blazeutils.core.goals.SlayerLevel.bossesToNext(toNext, tt.slayerXp, cfg.slayerXpMultiplier);
			y += lh;
			Ui.text(g, font, "LVL " + level, 0, y, 1, Theme.TEXT_2, Ui.shadow);
			Ui.textRight(g, font, bosses < 0 ? "max" : "" + bosses + "× T" + tt.number, w, y, 1, Theme.TEXT_3);
		}
		// L3: Session-Ziel – Zahl + dünner Balken + Restzeit
		int goal = cfg.sessionGoal > 0 ? cfg.sessionGoal : (previewAll ? 50 : 0);
		if (goal > 0) {
			int kills = previewAll && se.kills() == 0 ? 23 : se.kills();
			double kph = previewAll && se.kills() == 0 ? 24.0 : se.killsPerHour();
			long eta = dev.blazeutils.core.goals.SessionGoal.etaMs(kills, goal, kph);
			y += lh + 2;
			Ui.text(g, font, "Goal " + Math.min(kills, goal) + "/" + goal, 0, y, 1, Theme.TEXT_2, Ui.shadow);
			Ui.textRight(g, font, kills >= goal ? "✔" : eta < 0 ? "–" : "" + Fmt.timeShort(eta), w, y, 1, kills >= goal ? Theme.GOOD : Theme.TEXT_3);
			int bw = (int) Math.round(w * dev.blazeutils.core.goals.SessionGoal.progress(kills, goal));
			g.fill(0, y + lh, w, y + lh + 1, Theme.HAIR);
			g.fill(0, y + lh, bw, y + lh + 1, kills >= goal ? Theme.GOOD : main);
		}
		g.pose().popMatrix();
	}

	private static void row(GuiGraphicsExtractor g, Font font, String label, String value, int w, int y) {
		Ui.text(g, font, label, 0, y, 1, Theme.TEXT_2, Ui.shadow);
		Ui.textRight(g, font, value, w, y, 1, main);
	}

	// ------------------------------------------------------------------ I1 Alert (Mitte, groß)

	private static void alert(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		long left = BlazeUtils.alertUntil - System.currentTimeMillis();
		boolean live = left > 0 && !BlazeUtils.alertText.isEmpty();
		if (!live && !previewAll) return;
		String text = live ? BlazeUtils.alertText : "BOSS SPAWNED!";
		int color = live ? BlazeUtils.alertColor : Theme.BAD;
		HudPos p = pos(cfg, "alert");
		int w = Math.round(font.width(text) * p.scale), h = Math.round(9 * p.scale);
		int[] at = place(p, w, h);
		BOUNDS.put("alert", new int[]{at[0], at[1], at[0] + w, at[1] + h});
		float alpha = live && !cfg.reduceMotion ? Math.min(1f, left / 200f) : 1f;
		Ui.text(g, font, text, at[0], at[1], p.scale, Theme.withAlpha(p.color != 0 ? p.color : color, alpha), Ui.shadow);
	}

	// ------------------------------------------------------------------ O6 Untertitel

	private static void subtitle(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		boolean live = System.currentTimeMillis() <= BlazeUtils.subtitleUntil && !BlazeUtils.subtitleText.isEmpty();
		if (!live && !previewAll) return;
		String text = live ? BlazeUtils.subtitleText : "♪ Warning";
		HudPos p = pos(cfg, "subtitle");
		int w = Math.round(font.width(text) * p.scale), h = Math.round(9 * p.scale);
		int[] at = place(p, w, h);
		BOUNDS.put("subtitle", new int[]{at[0], at[1], at[0] + w, at[1] + h});
		background(g, cfg, at[0], at[1], w, h);
		Ui.text(g, font, text, at[0], at[1], p.scale, p.color != 0 ? p.color : Theme.TEXT_2, Ui.shadow);
	}

	// ------------------------------------------------------------------ Hinweis oben rechts

	private static void flash(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		boolean live = System.currentTimeMillis() <= BlazeUtils.flashUntil && !BlazeUtils.flashText.isEmpty();
		if (!live && !previewAll) return;
		String text = live ? BlazeUtils.flashText : "Best segment  Demons 1";
		HudPos p = pos(cfg, "hint");
		int w = Math.round(font.width(text) * p.scale), h = Math.round(9 * p.scale);
		int[] at = place(p, w, h);
		BOUNDS.put("hint", new int[]{at[0], at[1], at[0] + w, at[1] + h});
		background(g, cfg, at[0], at[1], w, h);
		Ui.text(g, font, text, at[0], at[1], p.scale, p.color != 0 ? p.color : Theme.GOLD, Ui.shadow);
	}
}
