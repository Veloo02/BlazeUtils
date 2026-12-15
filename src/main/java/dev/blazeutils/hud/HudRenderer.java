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
	public static final java.util.Set<String> FOCUS_ELEMENTS = java.util.Set.of("attunement", "pillar", "boss", "bossline", "alert");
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
						case "pillar" -> pillar(g, font, cfg);
						case "session" -> session(g, font, cfg);
						case "carry" -> carry(g, font, cfg);
						case "hint" -> flash(g, font, cfg);
						case "alert" -> alert(g, font, cfg);
						case "subtitle" -> subtitle(g, font, cfg);
						case "status" -> status(g, font, cfg);
						case "perf" -> perf(g, font, cfg);
						case "invworth" -> invWorth(g, font, cfg);
						case "target" -> target(g, font, cfg);
						case "pace" -> pace(g, font, cfg);
						case "watch" -> watch(g, font, cfg);
						default -> {
						}
					}
				} catch (Exception ex) {
					BlazeUtils.LOG.warn("HUD-Element {} fehlerhaft", name, ex);
					dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "HUD-Element fehlerhaft", ex);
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
		long elapsed = run != null ? (run.outcome() == Run.Outcome.RUNNING ? now - run.questStart : run.totalMs()) : 0;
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
		boolean extra = cfg.feature("B14") || cfg.feature("B15") || cfg.feature("B33");
		boolean timeline = cfg.feature("B35");
		int baseH = extra ? 52 : 42;
		int w = 140, h = baseH + (timeline ? 6 : 0);
		int[] at = place(p, Math.round(w * s), Math.round(h * s));
		BOUNDS.put("boss", new int[]{at[0], at[1], at[0] + Math.round(w * s), at[1] + Math.round(h * s)});
		background(g, cfg, at[0], at[1], Math.round(w * s), Math.round(h * s));

		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(s, s);
		String phase = run != null && run.inDemonPhase() ? "Dämonen" : "Phase " + Math.max(1, tier.phaseFor((double) hp / max)) + "/" + tier.bossPhases();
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
		String info = next > 0 ? "Dämonen bei " + Fmt.shortNumber(next, cfg.germanNumbers)
				: tier.hasFirePits() ? "Fire Pits aktiv" : "letzte Phase";
		// B41: Sekunden bis zur Dämonen-Schwelle bei aktuellen DPS
		int demonEta = cfg.feature("B41") && next > 0
				? dev.blazeutils.core.stats.PhaseEta.seconds(hp, next, previewAll ? 1_400_000 : BlazeUtils.DPS.dps(BlazeUtils.now())) : -1;
		if (demonEta > 0) info += " (" + demonEta + "s)";
		// B29: Immolate-Aura (True DMG/s) dieser Phase
		if (cfg.feature("B29") && !(run != null && run.inDemonPhase())) {
			int aura = dev.blazeutils.core.model.Aura.dps(tier.number, (double) hp / max);
			if (aura > 0) info += " · Aura " + aura + "/s";
		}
		// B9: Twilight-Arrow-Poison – Restzeit vorne, Aura weicht bei Platzmangel
		int poisonLeft = BlazeUtils.POISON.secondsLeft(BlazeUtils.now());
		if (previewAll && poisonLeft < 0) poisonLeft = 14;
		if (cfg.feature("B9") && poisonLeft >= 0) {
			String pz = "ᛤ " + (poisonLeft > 0 ? poisonLeft + "s" : "läuft");
			if (font.width(pz + " · " + info) > w) info = next > 0
					? (demonEta > 0 ? "Dämonen in " + demonEta + "s" : "Dämonen " + Fmt.shortNumber(next, cfg.germanNumbers)) : info.split(" · ")[0];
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
				String t = String.format(java.util.Locale.GERMANY, "Ghost %s%.1f %%", lead >= 0 ? "+" : "", lead);
				Ui.textCentered(g, font, t, w / 2f, 28, 1, lead >= 0 ? Theme.GOOD : Theme.BAD);
			}
		} else if (previewAll) {
			Ui.textCentered(g, font, "Ghost +3,0 %", w / 2f, 28, 1, Theme.GOOD);
		}
		// B14 DPS · B15 Kill-Prognose · B33 Trefferquote – eine ruhige Zeile
		if (extra) {
			boolean live = show && run != null;
			long now = BlazeUtils.now();
			double dps = live ? BlazeUtils.DPS.dps(now) : 1_400_000;
			long eta = live ? BlazeUtils.killEtaMs : 44_000;
			double acc = live ? dev.blazeutils.core.stats.KillForecast.accuracy(BlazeUtils.correctHits, run.wrongHits()) : 0.94;
			if (cfg.feature("B14") && dps > 0) Ui.text(g, font, Fmt.shortNumber(dps, cfg.germanNumbers) + "/s", 0, 39, 1, Theme.TEXT_3, Ui.shadow);
			if (cfg.feature("B15") && eta >= 0) Ui.textCentered(g, font, "Kill ~" + Fmt.timeShort(eta), w / 2f, 39, 1, Theme.TEXT_2);
			if (cfg.feature("B33") && !Double.isNaN(acc)) {
				Ui.textRight(g, font, Math.round(acc * 100) + " %", w, 39, 1, acc >= 0.95 ? Theme.GOOD : acc >= 0.85 ? Theme.TEXT_3 : Theme.WARN);
			}
		}
		if (timeline) timelineBar(g, run, tier, w, baseH + 1);
		g.pose().popMatrix();
	}

	/**
	 * B35: dünne Zeitleiste. Breite = erwartete Kampfdauer (Kill-PB, mindestens die bisherige Zeit).
	 * Säulen orange, Dämonen violett, Phasengrenzen weiß, Fire Pits rot, Tode rot und hoch, falsche Treffer kurz und rot.
	 */
	private static void timelineBar(GuiGraphicsExtractor g, Run run, Tier tier, int w, int y) {
		List<dev.blazeutils.core.state.FightTimeline.Event> events;
		long elapsed;
		if (run != null && run.spawnAt() >= 0) {
			events = run.timeline().events();
			elapsed = BlazeUtils.now() - run.spawnAt();
		} else if (previewAll) {
			var demo = new dev.blazeutils.core.state.FightTimeline();
			demo.add(dev.blazeutils.core.state.FightTimeline.Type.PILLAR, 9_000);
			demo.add(dev.blazeutils.core.state.FightTimeline.Type.DEMONS_START, 24_000);
			demo.add(dev.blazeutils.core.state.FightTimeline.Type.WRONG_HIT, 27_000);
			demo.add(dev.blazeutils.core.state.FightTimeline.Type.DEMONS_END, 36_000);
			events = demo.events();
			elapsed = 41_000;
		} else {
			return;
		}
		long pbKill = BlazeUtils.records().forTier(tier).pbKill;
		long span = Math.max(Math.max(elapsed, pbKill > 0 ? pbKill : 90_000), 1);
		Ui.hair(g, 0, w, y + 2, Theme.HAIR);
		for (var e : events) {
			int x = (int) Math.min(w - 1, e.atMs() * w / span);
			switch (e.type()) {
				case PILLAR -> g.fill(x, y, x + 1, y + 4, 0xFFFB923C);
				case DEMONS_START -> g.fill(x, y, x + 1, y + 4, 0xFFC084FC);
				case DEMONS_END -> g.fill(x, y, x + 1, y + 4, 0xFFF4F4F5);
				case FIRE_PITS -> g.fill(x, y, x + 1, y + 4, Theme.BAD);
				case DEATH -> g.fill(x, y - 1, x + 2, y + 5, Theme.BAD);
				case WRONG_HIT -> g.fill(x, y + 2, x + 1, y + 4, Theme.BAD);
			}
		}
		// Jetzt-Marker
		int now = (int) Math.min(w - 1, elapsed * w / span);
		g.fill(now, y + 1, now + 1, y + 3, main);
	}

	// ------------------------------------------------------------------ C4/H1 Spawnphase (an der Boss-Position)

	private static void spawn(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		boolean spawning = BlazeUtils.TRACKER.current() != null && BlazeUtils.TRACKER.state() == SlayerTracker.State.SPAWNING;
		double progress = spawning ? BlazeUtils.SPAWN_ETA.progress() : (previewAll ? 0.62 : -1);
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

	/** H12 Zwischenzeiten gegen die besten, H4 „Miniboss möglich“. */
	private static String spawnExtra(BlazeConfig cfg, int tier) {
		StringBuilder b = new StringBuilder();
		if (cfg.feature("H12")) {
			var best = BlazeUtils.records().spawnQuarters == null ? null
					: BlazeUtils.records().spawnQuarters.get(dev.blazeutils.core.model.Tier.fromNumber(tier).map(Enum::name).orElse("IV"));
			for (int i = 0; i < dev.blazeutils.core.state.SpawnSplits.MARKS.length; i++) {
				Long d = previewAll ? Long.valueOf(i == 0 ? -1_200 : 800) : BlazeUtils.SPAWN_SPLITS.delta(i, best);
				if (d == null || (previewAll && i == 2)) continue;
				if (b.length() > 0) b.append("  ");
				b.append(Math.round(dev.blazeutils.core.state.SpawnSplits.MARKS[i] * 100)).append("% ").append(Fmt.delta(d));
			}
		}
		// H2: Mob-Kills dieser Quest und Rest bis zum Boss
		if (cfg.feature("H2")) {
			int k = previewAll ? 17 : BlazeUtils.MOBS.kills();
			int left = previewAll ? 26 : BlazeUtils.MOBS.killsLeft(BlazeUtils.spawnXpMax);
			if (k > 0) {
				if (b.length() > 0) b.append("  ·  ");
				b.append(k).append(" Kills").append(left >= 0 ? " · ~" + left + " bis Boss" : "");
			}
		}
		// H11: Kill-Combo
		if (cfg.feature("H11")) {
			long combo = previewAll ? 20 : BlazeUtils.COMBO.current(BlazeUtils.now());
			if (combo > 0) {
				if (b.length() > 0) b.append("  ·  ");
				b.append("Combo ").append(combo);
			}
		}
		// H7: Spawn-Tempo der letzten Quests (XP/min) mit Pfeil
		if (cfg.feature("H7")) {
			var tr = previewAll ? List.of(900.0, 1000.0, 1150.0) : BlazeUtils.spawnTrend(dev.blazeutils.core.model.Tier.fromNumber(tier).orElse(null));
			if (tr.size() >= 3) {
				if (b.length() > 0) b.append("  ·  ");
				int dir = dev.blazeutils.core.stats.SpawnTrend.direction(tr);
				b.append(dev.blazeutils.core.stats.SpawnTrend.sparkline(tr)).append(dir > 0 ? " ↑" : dir < 0 ? " ↓" : " →");
			}
		}
		if (cfg.feature("H4") && (previewAll || BlazeUtils.SPAWN_SPLITS.minibossPossible(tier))) {
			if (b.length() > 0) b.append("  ·  ");
			b.append("◆ Miniboss möglich");
		}
		return b.toString();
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
		String text = need == 0 ? "PB nicht mehr drin"
				: "PB-Tempo " + Fmt.shortNumber(need, cfg.germanNumbers) + "/s" + (now > 0 ? "  ·  du " + Fmt.shortNumber(now, cfg.germanNumbers) + "/s" : "");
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

	/** K2: Blaze-Loot im Inventar mit Wert, die drei wertvollsten Posten darunter. */
	private static void invWorth(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		var w = BlazeUtils.INV_WORTH;
		List<String[]> rows = new java.util.ArrayList<>();
		double total = w.total();
		if (previewAll && total <= 0) {
			total = 14_350_000;
			rows.add(new String[]{"Kelvin Inverter", Fmt.shortNumber(9_800_000, cfg.germanNumbers)});
			rows.add(new String[]{"Blaze Rod Distillate", Fmt.shortNumber(3_100_000, cfg.germanNumbers)});
			rows.add(new String[]{"Glowstone Distillate", Fmt.shortNumber(1_450_000, cfg.germanNumbers)});
		} else {
			if (total <= 0) {
				BOUNDS.remove("invworth");
				return;
			}
			for (int i = 0; i < w.rows().size() && i < 3; i++) {
				var r = w.rows().get(i);
				rows.add(new String[]{r.getKey(), Fmt.shortNumber(r.getValue(), cfg.germanNumbers)});
			}
		}
		HudPos p = pos(cfg, "invworth");
		String head = "Loot im Inventar  " + Fmt.shortNumber(total, cfg.germanNumbers);
		int wdt = font.width(head);
		for (String[] r : rows) wdt = Math.max(wdt, font.width(r[0] + "  " + r[1]));
		int h = 10 + rows.size() * 10;
		int sw = Math.round(wdt * p.scale), sh = Math.round(h * p.scale);
		int[] at = place(p, sw, sh);
		BOUNDS.put("invworth", new int[]{at[0], at[1], at[0] + sw, at[1] + sh});
		background(g, cfg, at[0], at[1], sw, sh);
		Ui.text(g, font, "Loot im Inventar", at[0], at[1], p.scale, Theme.TEXT_2, Ui.shadow);
		Ui.textRight(g, font, Fmt.shortNumber(total, cfg.germanNumbers), at[0] + sw, at[1], p.scale, p.color != 0 ? p.color : Theme.GOLD);
		for (int i = 0; i < rows.size(); i++) {
			float y = at[1] + (i + 1) * 10 * p.scale;
			Ui.text(g, font, rows.get(i)[0], at[0], y, p.scale, Theme.TEXT_3, Ui.shadow);
			Ui.textRight(g, font, rows.get(i)[1], at[0] + sw, y, p.scale, main);
		}
	}

	private static void perf(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		var pm = BlazeUtils.PERF;
		List<String> lines = new java.util.ArrayList<>();
		double frame = pm.mean("frame");
		lines.add(String.format(java.util.Locale.ROOT, "HUD %.0f µs/Frame (max %.0f)", Double.isNaN(frame) ? 0 : frame, Double.isNaN(frame) ? 0 : pm.peak("frame")));
		for (String k : pm.top(3, "frame")) lines.add(String.format(java.util.Locale.ROOT, "  %s %.0f µs", k, pm.mean(k)));
		lines.add("Scan " + BlazeUtils.SCAN.lastScan + " µs · alle " + dev.blazeutils.mc.EntityScanner.interval() + " Ticks · "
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

	/** Rote Vignette (max. 25 % Deckkraft, 2 Hz) bei Säule ≤ 2 s oder wenig eigenen HP im Bosskampf. */
	private static void edgePulse(GuiGraphicsExtractor g, Minecraft mc, BlazeConfig cfg) {
		boolean fight = BlazeUtils.TRACKER.current() != null && BlazeUtils.TRACKER.state() == SlayerTracker.State.BOSS;
		if (!fight || mc.player == null) return;
		int ps = BlazeUtils.SCAN.pillarSeconds;
		boolean lowHp = mc.player.getMaxHealth() > 0 && mc.player.getHealth() / mc.player.getMaxHealth() * 100 < cfg.lowHpPercent;
		if (!(ps >= 0 && ps <= 2) && !lowHp) return;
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
			long ms = run != null ? now - run.questStart : -1;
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
		Ui.text(g, font, "Signale", 0, 0, 1, Theme.TEXT_3, Ui.shadow);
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
		// M10: Neuling-Modus – Erklärzeile über dem Attunement (bis 25 Kills)
		if (cfg.feature("M10") && (previewAll || BlazeUtils.newbie())) {
			Ui.textCentered(g, font, dev.blazeutils.core.coach.Wiki.attunementHint(a), cx, at[1] - 11, 1, Theme.TEXT_3);
		}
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
			String dagger = DaggerLine.forAttunement(next).map(l -> l == DaggerLine.TWILIGHT ? "Twilight" : "Firedust").orElse("");
			int col = hits <= 2 ? next.color : Theme.TEXT_3;
			Ui.textCentered(g, font, "dann " + next.name() + (hits <= 2 ? "  (" + dagger + ")" : ""), cx, at[1] + Math.round(9 * s) + 5, 1, col);
		} else if (a == Attunement.IMMUNE) {
			Ui.textCentered(g, font, "kein Schaden möglich", cx, at[1] + Math.round(9 * s) + 4, 1, Theme.TEXT_3);
		}
		// B2: passt der Dolch in der Hand?
		DaggerLine.Check check = cfg.feature("B2") ? HeldItem.daggerCheck(a) : DaggerLine.Check.NO_DAGGER;
		String hint = switch (check) {
			case CORRECT -> "Dolch passt";
			case SWITCH_ATTUNEMENT -> "Rechtsklick: auf " + a.name() + " stellen";
			case OTHER_DAGGER -> "anderer Dolch: " + DaggerLine.forAttunement(a).map(l -> l == DaggerLine.TWILIGHT ? "Twilight-Linie" : "Firedust-Linie").orElse("")
					+ slotHint(cfg, a);
			default -> "";
		};
		if (!hint.isEmpty()) {
			int col = check == DaggerLine.Check.CORRECT ? Theme.GOOD : Theme.BAD;
			Ui.textCentered(g, font, hint, cx, at[1] + Math.round(9 * s) + 15, 1, col);
		}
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
		Ui.text(g, font, "Dämonen", 0, 0, 1, Theme.TEXT_3, Ui.shadow);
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
			if (eta >= 0) Ui.textRight(g, font, "Boss zurück ~" + Fmt.timeShort(eta), w, y, 1, Theme.TEXT_2);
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
			Ui.textRight(g, font, immune ? "IMMUN" : att.name(), w, y, 1, att.color);
		}
	}

	// ------------------------------------------------------------------ B6 Pillar (Standard aus)

	private static void pillar(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		ScanState scan = BlazeUtils.SCAN;
		int sec = scan.pillarSeconds >= 0 ? scan.pillarSeconds : (previewAll ? 4 : -1);
		if (sec < 0) return;
		HudPos p = pos(cfg, "pillar");
		int w = 80, h = 30;
		int[] at = place(p, w, h);
		BOUNDS.put("pillar", new int[]{at[0], at[1], at[0] + w, at[1] + h});
		int col = sec <= 2 ? Theme.BAD : sec <= 4 ? Theme.WARN : main;
		Ui.textCentered(g, font, sec + "s", at[0] + w / 2f, at[1], p.scale, col);
		int hits = scan.pillarHits >= 0 ? scan.pillarHits : (previewAll ? 5 : 8);
		Ui.textCentered(g, font, hits + " Treffer", at[0] + w / 2f, at[1] + Math.round(9 * p.scale) + 2, 1, Theme.TEXT_3);
		// B22: 8 Segmente, je Treffer eines weniger
		if (cfg.feature("B22")) {
			int sy = at[1] + Math.round(9 * p.scale) + 13, seg = 8, gap = 2, sw = (w - (seg - 1) * gap) / seg;
			for (int i = 0; i < seg; i++) {
				int x = at[0] + i * (sw + gap);
				g.fill(x, sy, x + sw, sy + 2, i < hits ? col : Theme.HAIR_TRACK);
			}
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
		boolean lvl = cfg.feature("L1") && (BlazeUtils.records().slayerLevel >= 0 || previewAll);
		long mobCoins = previewAll && BlazeUtils.MOB_COINS.session() == 0 ? 84_200 : BlazeUtils.MOB_COINS.session();
		boolean coins = cfg.feature("K10") && mobCoins > 0;
		var rng = BlazeUtils.RNG;
		boolean rngRow = cfg.feature("D4") && (previewAll || !rng.item().isEmpty() && rng.progress(0) >= 0);
		double rngPerHour = cfg.feature("K16") && !rng.item().isEmpty()
				? rng.valuePerHour(BlazeUtils.PRICES.price(rng.item()).orElse(Double.NaN), se.killsPerHour(), 0) : -1;
		if (previewAll && cfg.feature("K16") && rngPerHour < 0) rngPerHour = 410_000;
		boolean rngValue = rngPerHour > 0;
		boolean profitRows = cfg.feature("D2") && (BlazeUtils.PRICES.known() > 0 || previewAll);
		int lh = 10, w = 120, h = lh * (7 + (profitRows ? 1 : 0) + (cfg.sessionGoal > 0 || previewAll ? 2 : 0) + (lvl ? 1 : 0) + (coins ? 1 : 0) + (rngRow ? 1 : 0) + (rngValue ? 1 : 0)) + 6;
		int[] at = place(p, Math.round(w * s), Math.round(h * s));
		BOUNDS.put("session", new int[]{at[0], at[1], at[0] + Math.round(w * s), at[1] + Math.round(h * s)});
		background(g, cfg, at[0], at[1], Math.round(w * s), Math.round(h * s));
		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(s, s);
		Ui.text(g, font, "Session", 0, 0, 1, Theme.TEXT_3, Ui.shadow);
		// F3: Mayor-Badge, wenn ein Slayer-XP-Bonus eingestellt ist
		if (cfg.feature("F3") && cfg.slayerXpMultiplier > 1.0) {
			String badge = "XP ×" + String.format(java.util.Locale.GERMANY, "%.2f", cfg.slayerXpMultiplier).replaceAll("0+$", "").replaceAll(",$", "");
			Ui.text(g, font, badge, font.width("Session  "), 0, 1, Theme.GOOD, Ui.shadow);
		}
		long nowMs = BlazeUtils.now();
		boolean afk = cfg.feature("C20") && se.paused(nowMs);
		Ui.textRight(g, font, (afk ? "PAUSE  " : "") + Fmt.timeShort(se.activeMs(nowMs)), w, 0, 1, afk ? Theme.WARN : Theme.TEXT_3);
		Ui.hair(g, 0, w, lh + 1, Theme.HAIR);
		int y = lh + 4;
		row(g, font, "Bosse", Integer.toString(se.kills()), w, y);
		String arrow = "";
		if (cfg.feature("C19")) {
			List<Long> kt = new java.util.ArrayList<>();
			for (Run r : se.runs()) if (r.outcome() == Run.Outcome.KILLED) kt.add(r.killAt());
			arrow = dev.blazeutils.core.stats.Trend.arrow(se.killsPerHour(),
					dev.blazeutils.core.stats.Trend.recentPerHour(kt, BlazeUtils.now(), dev.blazeutils.core.stats.Trend.WINDOW_MS), se.activeMs());
		}
		row(g, font, "pro Stunde", (arrow.isEmpty() ? "" : arrow + " ") + String.format(java.util.Locale.ROOT, "%.1f", se.killsPerHour()), w, y += lh);
		row(g, font, "Ø Kill", Fmt.timeShort(se.averageKillMs()), w, y += lh);
		row(g, font, "Slayer-XP/h", Fmt.shortNumber(se.xpPerHour(cfg.slayerXpMultiplier), cfg.germanNumbers), w, y += lh);
		if (profitRows) {
			// D2: Profit + Profit/h, alle 15 s mit aktuellen Preisen (Sell Offer / Lowest BIN) neu bewertet
			double profit = previewAll && BlazeUtils.sessionProfit == 0 ? 6_400_000 : BlazeUtils.sessionProfit;
			double perHour = previewAll && BlazeUtils.sessionProfit == 0 ? 12_800_000
					: dev.blazeutils.core.loot.SessionProfit.perHour(BlazeUtils.sessionProfit, se.activeMs());
			row(g, font, "Profit", Fmt.shortNumber(profit, cfg.germanNumbers), w, y += lh);
			row(g, font, "Profit/h", Double.isNaN(perHour) ? "–" : Fmt.shortNumber(perHour, cfg.germanNumbers), w, y += lh);
		}
		if (coins) row(g, font, "Mob-Coins", Fmt.shortNumber(mobCoins, cfg.germanNumbers), w, y += lh); // K10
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
		if (rngValue) row(g, font, "RNG-Wert/h", Fmt.shortNumber(rngPerHour, cfg.germanNumbers), w, y += lh); // K16
		long gummy = BlazeUtils.GUMMY.remaining(BlazeUtils.now());
		if (gummy > 0 && cfg.feature("E2")) {
			Ui.text(g, font, "Smoldering", 0, y + lh, 1, Theme.TEXT_2, Ui.shadow);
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
			Ui.textRight(g, font, bosses < 0 ? "max" : "noch " + bosses + "× T" + tt.number, w, y, 1, Theme.TEXT_3);
		}
		// L3: Session-Ziel – Zahl + dünner Balken + Restzeit
		int goal = cfg.sessionGoal > 0 ? cfg.sessionGoal : (previewAll ? 50 : 0);
		if (goal > 0) {
			int kills = previewAll && se.kills() == 0 ? 23 : se.kills();
			double kph = previewAll && se.kills() == 0 ? 24.0 : se.killsPerHour();
			long eta = dev.blazeutils.core.goals.SessionGoal.etaMs(kills, goal, kph);
			y += lh + 2;
			Ui.text(g, font, "Ziel " + Math.min(kills, goal) + "/" + goal, 0, y, 1, Theme.TEXT_2, Ui.shadow);
			Ui.textRight(g, font, kills >= goal ? "✔" : eta < 0 ? "–" : "noch " + Fmt.timeShort(eta), w, y, 1, kills >= goal ? Theme.GOOD : Theme.TEXT_3);
			int bw = (int) Math.round(w * dev.blazeutils.core.goals.SessionGoal.progress(kills, goal));
			g.fill(0, y + lh, w, y + lh + 1, Theme.HAIR);
			g.fill(0, y + lh, bw, y + lh + 1, kills >= goal ? Theme.GOOD : main);
		}
		g.pose().popMatrix();
	}

	// ------------------------------------------------------------------ J3 Carry

	private static void carry(GuiGraphicsExtractor g, Font font, BlazeConfig cfg) {
		var current = BlazeUtils.CARRY.current();
		if (current.isEmpty() && !previewAll) return;
		String name = current.map(c -> c.name).orElse("Steve");
		String progress = current.map(c -> c.done + "/" + c.ordered + " T" + c.tier).orElse("4/10 T4");
		long owed = current.map(dev.blazeutils.core.carry.CarryBook.Customer::owed).orElse(3_000_000L);
		long waiting = BlazeUtils.CARRY.customers.stream().filter(c -> !c.finished()).count() - 1;
		// J8: Kunden-Bosse in der Nähe, parallel zum eigenen Boss
		java.util.Map<String, long[]> bosses = new java.util.LinkedHashMap<>(BlazeUtils.SCAN.customerBosses);
		if (bosses.isEmpty() && previewAll) bosses.put("Steve", new long[]{61_000_000, 150_000_000, 4});
		HudPos p = pos(cfg, "carry");
		float s = p.scale;
		boolean hasNote = cfg.feature("J7") && (previewAll || current.map(c -> c.note != null && !c.note.isEmpty()).orElse(false));
		int lh = 10, w = 120, h = lh * 4 + 6 + bosses.size() * (lh + 4) + (hasNote ? lh : 0);
		int[] at = place(p, Math.round(w * s), Math.round(h * s));
		BOUNDS.put("carry", new int[]{at[0], at[1], at[0] + Math.round(w * s), at[1] + Math.round(h * s)});
		background(g, cfg, at[0], at[1], Math.round(w * s), Math.round(h * s));
		g.pose().pushMatrix();
		g.pose().translate(at[0], at[1]);
		g.pose().scale(s, s);
		Ui.text(g, font, "Carry", 0, 0, 1, Theme.TEXT_3, Ui.shadow);
		if (waiting > 0) Ui.textRight(g, font, "+" + waiting + " warten", w, 0, 1, Theme.TEXT_3);
		Ui.hair(g, 0, w, lh + 1, Theme.HAIR);
		row(g, font, name, progress, w, lh + 4);
		row(g, font, owed >= 0 ? "offen" : "Guthaben", Fmt.shortNumber(Math.abs(owed), cfg.germanNumbers), w, lh * 2 + 4);
		int y = lh * 3 + 6;
		// J7: Kunden-Notiz
		String note = current.map(c -> c.note == null ? "" : c.note).orElse(previewAll ? "zahlt vorab" : "");
		if (cfg.feature("J7") && !note.isEmpty()) {
			Ui.text(g, font, font.plainSubstrByWidth(note, w), 0, y - 2, 1, Theme.TEXT_3, Ui.shadow);
			y += lh;
		}
		for (var b : bosses.entrySet()) {
			long hp = b.getValue()[0], max = b.getValue()[1];
			var tier = Tier.fromNumber((int) b.getValue()[2]);
			String phase = tier.isPresent() && max > 0 ? "  P" + Math.max(1, tier.get().phaseFor((double) hp / max)) : "";
			Ui.text(g, font, b.getKey() + phase, 0, y, 1, Theme.TEXT_2, Ui.shadow);
			Ui.textRight(g, font, Fmt.shortNumber(hp, cfg.germanNumbers), w, y, 1, main);
			if (max > 0) Ui.hairBar(g, 0, y + 10, w, (double) hp / max, main);
			y += lh + 4;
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
		String text = live ? BlazeUtils.alertText : "FIRE PITS!";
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
		String text = live ? BlazeUtils.subtitleText : "♪ Warnung";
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
		String text = live ? BlazeUtils.flashText : "Bester Abschnitt  Dämonen 1";
		HudPos p = pos(cfg, "hint");
		int w = Math.round(font.width(text) * p.scale), h = Math.round(9 * p.scale);
		int[] at = place(p, w, h);
		BOUNDS.put("hint", new int[]{at[0], at[1], at[0] + w, at[1] + h});
		background(g, cfg, at[0], at[1], w, h);
		Ui.text(g, font, text, at[0], at[1], p.scale, p.color != 0 ? p.color : Theme.GOLD, Ui.shadow);
	}
}
