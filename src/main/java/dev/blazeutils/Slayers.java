package dev.blazeutils;

import dev.blazeutils.core.loot.ProfitCalc;
import dev.blazeutils.core.loot.SessionProfit;
import dev.blazeutils.core.loot.TopDrops;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.SidebarParser;
import dev.blazeutils.core.state.Run;
import dev.blazeutils.core.state.Session;
import dev.blazeutils.core.state.SlayerTracker;
import dev.blazeutils.core.stats.AllTime;
import dev.blazeutils.core.stats.PanelStats;
import dev.blazeutils.core.stats.SlayerBook;
import dev.blazeutils.core.stats.TierStats;
import dev.blazeutils.core.text.Fmt;
import dev.blazeutils.mc.Sounds;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/**
 * C40: Session, heute und gesamt für alle Slayer außer Blaze, jeder mit eigenen Zählern. Blaze läuft unverändert über
 * {@link BlazeUtils}; hier steht auch, welcher Slayer gerade dran ist und deshalb im Session-Panel steht.
 */
public final class Slayers {
	public static final SlayerTracker TRACKER = SlayerTracker.others();
	private static final Map<Slayer, SlayerBook> BOOKS = new EnumMap<>(Slayer.class);
	/** Drops kommen kurz nach dem Kill. */
	private static final long WAIT_MS = 2_500;

	private record Pending(Run run, long at) {
	}

	private static final ArrayDeque<Pending> PENDING = new ArrayDeque<>();
	private static Slayer active = Slayer.BLAZE;
	private static Run soonShown;

	private Slayers() {
	}

	private static boolean on() {
		return BlazeUtils.config() != null && BlazeUtils.config().trackAllSlayers;
	}

	/** Der Slayer, den du zuletzt gemacht hast. */
	public static Slayer active() {
		return on() ? active : Slayer.BLAZE;
	}

	public static boolean other() {
		return active() != Slayer.BLAZE;
	}

	static void activate(Slayer s) {
		if (s == active) return;
		active = s;
		session().skip(BlazeUtils.now());
	}

	/** Session, die das Panel zeigt und die Knöpfe steuern. */
	public static Session session() {
		return other() ? book(active).session : BlazeUtils.SESSION;
	}

	/** Laufende Quest des angezeigten Slayers oder null. */
	public static Run current() {
		return other() ? quest() : BlazeUtils.TRACKER.current();
	}

	/** Laufende Quest eines anderen Slayers, sobald feststeht, welcher es ist. */
	public static Run quest() {
		Run r = TRACKER.current();
		return r != null && r.blazeConfirmed() ? r : null;
	}

	public static SlayerBook book(Slayer s) {
		return BOOKS.computeIfAbsent(s, k -> {
			SlayerBook b = new SlayerBook(k);
			b.session.setAutoSplit(BlazeUtils.SESSION_SPLIT_MS, old -> b.clearLoot());
			b.session.setTimeListener(ms -> today(k).activeMillis += ms, ms -> counters(k).forEach(a -> a.recordIdle(ms)));
			b.session.setPauseAfterMs(BlazeUtils.SESSION.pauseAfterMs());
			return b;
		});
	}

	private static AllTime today(Slayer s) {
		return BlazeUtils.records().otherToday(s, LocalDate.now());
	}

	private static List<AllTime> counters(Slayer s) {
		return List.of(BlazeUtils.records().other(s), today(s));
	}

	/** Marktpreis: Die festen Blaze-Preise (Runen 1 Coin) gelten hier nicht, sonst wäre eine Endersnake Rune wertlos. */
	private static OptionalDouble price(String item) {
		return BlazeUtils.PRICES.market(item);
	}

	private static double tax() {
		return Math.max(0, BlazeUtils.config().sellTaxPercent);
	}

	private static boolean profitOn() {
		return BlazeUtils.config().feature("D2") && BlazeUtils.PRICES.known() > 0;
	}

	// ------------------------------------------------------------------ Ereignisse

	static void init() {
		TRACKER.addListener(new SlayerTracker.Listener() {
			@Override
			public void onQuestConfirmed(Run run) {
				activate(run.slayer());
				book(run.slayer()).session.onQuestStarted(run);
			}

			@Override
			public void onBossSpawned(Run run) {
				if (run.slayer() != null && book(run.slayer()).resume.onBossSpawned(BlazeUtils.now())) resume(run.slayer());
			}

			@Override
			public void onRunFinished(Run run) {
				log(run, run.outcome() + (run.endReason().isEmpty() ? "" : " (" + run.endReason() + ")"));
				book(run.slayer()).session.onRunFinished(run);
				if (ended(run)) PENDING.add(new Pending(run, BlazeUtils.now() + WAIT_MS));
			}

			@Override
			public void onRunUpdated(Run run) {
				var r = book(run.slayer()).late(run, Slayers::price, tax(), BlazeUtils.halfPrice(), BlazeUtils.config().includeDerelict);
				if (r == null) return;
				int before = lateCounted;
				lateCounted = run.drops().size();
				if (profitOn() && perTier(run)) tier(run).profit += r.profit();
				for (AllTime a : counters(run.slayer())) {
					if (profitOn()) a.profit += r.profit();
					a.drops += lateCounted - before;
					loot(a, r.drops(), run.drops().subList(before, lateCounted));
				}
			}
		});
	}

	/** So viele Drops des zuletzt ausgewerteten Runs stehen schon in den Zählern. */
	private static int lateCounted;

	private static void log(Run run, String what) {
		BlazeUtils.SIGNALS.add(BlazeUtils.now(), "Run", run.slayer().label + " T" + run.tierNumber() + " " + what);
	}

	private static boolean ended(Run run) {
		return run.outcome() == Run.Outcome.KILLED || run.outcome() == Run.Outcome.FAILED;
	}

	private static void resume(Slayer s) {
		Session session = book(s).session;
		if (!session.stopped() || !BlazeUtils.config().sessionAutoResume) return;
		session.resume(true, BlazeUtils.now());
		Messages.info("Session continues.");
	}

	public static void onChat(ChatParser.ChatEvent e, long now) {
		if (!on()) return;
		TRACKER.onChat(e, now);
		Run run = quest();
		if (e.type() == ChatParser.Type.MINIBOSS_SPAWNED && run != null) {
			for (AllTime a : counters(run.slayer())) a.recordMiniboss(e.name());
			if (BlazeUtils.config().feature("E5")) {
				BlazeUtils.alert("MINIBOSS", 0xFFFBBF24, 1_500);
				if (!e.name().isBlank()) BlazeUtils.flash(e.name(), 2_500);
			}
		}
		var cfg = BlazeUtils.config();
		if (e.type() == ChatParser.Type.DROP && profitOn() && cfg.dropValueLine && !cfg.hideProfit && TRACKER.blazeContext(now) && !session().stopped()) {
			double v = price(e.name()).orElse(0) * Math.max(1, e.number()) * (1 - tax() / 100);
			if (v >= Math.max(BlazeUtils.DROP_VALUE_MIN, cfg.chat.dropMinCoins)) Messages.info((e.number() > 1 ? e.number() + "x " : "") + e.name()
					+ " +" + Fmt.shortNumber(v, cfg.germanNumbers) + " (added to session profit)");
		}
	}

	static void onSidebar(SidebarParser.SidebarInfo info, long now) {
		if (!on()) return;
		TRACKER.onSidebar(info, now);
		Run run = quest();
		if (run == null || TRACKER.state() != SlayerTracker.State.SPAWNING || info.state() != SidebarParser.QuestState.SPAWNING) return;
		if (book(run.slayer()).resume.onProgress(run, info.xpCurrent(), now)) resume(run.slayer());
		if (BlazeUtils.config().feature("H13") && info.progress() >= 0.9 && soonShown != run) {
			soonShown = run;
			BlazeUtils.flash("Boss spawning soon", 3_000);
			Sounds.play("info");
		}
	}

	static void tick() {
		long now = BlazeUtils.now();
		for (SlayerBook b : BOOKS.values()) b.resume.track(b.session.stopped(), now);
		evaluate(now);
	}

	/** Beendete Runs eintragen, deren Wartezeit bis {@code until} vorbei ist. */
	static void evaluate(long until) {
		while (!PENDING.isEmpty() && until >= PENDING.peek().at()) finish(PENDING.poll().run());
	}

	private static void finish(Run run) {
		var r = book(run.slayer()).finish(run, Slayers::price, tax(), BlazeUtils.halfPrice(), BlazeUtils.config().includeDerelict);
		lateCounted = run.drops().size();
		boolean killed = run.outcome() == Run.Outcome.KILLED;
		double profit = profitOn() ? r.profit() : Double.NaN;
		log(run, "evaluated drops=" + run.drops().size() + " cost=" + r.cost());
		boolean pb = false;
		for (AllTime a : counters(run.slayer())) {
			a.record(run.tierNumber() < 0 ? "?" : Integer.toString(run.tierNumber()), killed, run.totalMs(), run.spawnAt() < 0 ? 0 : run.endAt() - run.spawnAt(),
					profit, (int) Math.round(run.slayerXp() * BlazeUtils.slayerXpMultiplier()), run.drops().size(), run.deaths(), 0, 0, 0, System.currentTimeMillis());
			a.recordTimes(run.partial ? -1 : run.spawnMs(), run.killMs(), 0);
			if (a.offerBest(run, BlazeUtils.config().ignoreLagRunsForPb) && a == BlazeUtils.records().other(run.slayer())) pb = true;
			a.questCosts += r.cost();
			if (run.cocooned()) a.cocoons++;
			loot(a, r.drops(), run.drops());
		}
		if (perTier(run)) {
			tier(run).record(killed, run.totalMs(), profit, (int) Math.round(run.slayerXp() * BlazeUtils.slayerXpMultiplier()));
		}
		BlazeUtils.records().save();
		if (BlazeUtils.config().killSummary) Messages.runSummary(run, pb, profit, Double.NaN);
		if (killed) RngMeters.line(run.slayer());
	}

	/** C41: nur ganz gesehene Quests mit bekannter Stufe zählen je Stufe. */
	private static boolean perTier(Run run) {
		return !run.partial && run.tierNumber() > 0;
	}

	private static TierStats tier(Run run) {
		return BlazeUtils.records().other(run.slayer()).tier(Integer.toString(run.tierNumber()));
	}

	/** Stückzahlen und Wert zum Drop-Zeitpunkt, dazu Magic Find und wertvollster Drop. */
	private static void loot(AllTime a, List<ProfitCalc.Item> items, List<Run.Drop> drops) {
		double factor = 1 - tax() / 100;
		for (ProfitCalc.Item i : items) {
			a.recordDrop(i.name(), i.amount());
			price(i.name()).ifPresent(p -> a.recordDropValue(i.name(), p * i.amount() * factor));
		}
		for (Run.Drop d : drops) {
			a.recordMagicFind(d.magicFind());
			a.offerBestDrop(SlayerBook.label(d), price(d.item()).orElse(0) * Math.max(1, d.amount()), System.currentTimeMillis());
		}
	}

	static void leave(String reason) {
		TRACKER.onLeave(BlazeUtils.now(), reason);
	}

	// ------------------------------------------------------------------ Anzeige

	/** Runs, deren Drops noch in keinem Zähler stehen. */
	private static List<Run> live() {
		List<Run> out = new ArrayList<>();
		Run cur = quest();
		if (cur != null && cur.slayer() == active) out.add(cur);
		for (Pending p : PENDING) if (p.run().slayer() == active) out.add(p.run());
		return out;
	}

	static long timeMs(PanelStats.View view) {
		Session s = session();
		long now = BlazeUtils.now();
		return switch (view) {
			case SESSION -> s.activeMs(now);
			case TODAY -> today(active).activeMillis + s.activeMs(now) - s.activeMs();
			case TOTAL -> {
				AllTime a = BlazeUtils.records().other(active);
				yield Math.max(0, a.questMillis + a.importedMillis);
			}
		};
	}

	static PanelStats stats(PanelStats.View view) {
		SlayerBook b = book(active);
		boolean session = view == PanelStats.View.SESSION;
		double factor = 1 - tax() / 100;
		PanelStats s;
		if (session) {
			s = b.stats(Slayers::price, tax(), BlazeUtils.now());
			s.slayerXp = Math.round(s.slayerXp * BlazeUtils.slayerXpMultiplier());
			s.goal = BlazeUtils.config().sessionGoal;
			s.goalKills = s.kills;
			s.goalEtaMs = dev.blazeutils.core.goals.SessionGoal.etaMs(s.goalKills, s.goal, s.killsPerHour);
		} else {
			AllTime a = view == PanelStats.View.TOTAL ? BlazeUtils.records().other(active) : today(active);
			s = PanelStats.of(a, timeMs(view));
			s.slayer = active;
			// heute steht nie ein Import drin
			s.kills = (int) Math.max(0, s.kills + a.importedKills);
			s.profit += a.importedProfit;
			for (Pending p : PENDING) {
				if (p.run().slayer() != active) continue;
				if (p.run().outcome() == Run.Outcome.KILLED) s.kills++;
				else s.fails++;
				s.add(p.run(), false);
			}
			s.killsPerHour = s.timeMs < 60_000 ? 0 : s.kills * 3_600_000.0 / s.timeMs;
		}
		boolean counting = !session || !b.session.stopped();
		if (counting) for (Run r : live()) for (Run.Drop d : r.drops()) s.profit += price(d.item()).orElse(0) * Math.max(1, d.amount()) * factor;
		if (!profitOn()) s.profit = Double.NaN;
		s.profitPerHour = SessionProfit.perHour(s.profit, session ? b.session.activeMs() : s.timeMs);
		if (counting && quest() != null) s.addCounts(quest(), session);
		Run last = TRACKER.lastFinished();
		s.lastRunMs = last != null && last.slayer() == active && last.outcome() == Run.Outcome.KILLED ? last.totalMs() : -1;
		AllTime total = BlazeUtils.records().other(active);
		int tier = quest() != null && quest().slayer() == active && quest().tierNumber() > 0 ? quest().tierNumber()
				: last != null && last.slayer() == active && last.tierNumber() > 0 ? last.tierNumber() : total.highestBestTier();
		s.best(tier, session ? b.best(tier, BlazeUtils.config().ignoreLagRunsForPb)
				: (view == PanelStats.View.TOTAL ? total : today(active)).tierOrEmpty(tier), total.tierOrEmpty(tier));
		RngMeters.fill(s, active);
		return s;
	}

	static List<TopDrops.Entry> topDrops(PanelStats.View view, int n) {
		SlayerBook b = book(active);
		Map<String, Long> amounts = new LinkedHashMap<>();
		Map<String, Double> values = null;
		if (view == PanelStats.View.SESSION) {
			for (var k : b.profit.kills()) for (var i : k.drops()) amounts.merge(i.name(), i.amount(), Long::sum);
			if (b.session.stopped()) return TopDrops.top(amounts, null, Slayers::price, tax(), n);
		} else {
			AllTime a = view == PanelStats.View.TOTAL ? BlazeUtils.records().other(active) : today(active);
			amounts.putAll(a.dropAmounts);
			values = new LinkedHashMap<>(a.dropValues);
		}
		for (Run r : live()) for (Run.Drop d : r.drops()) {
			long count = Math.max(1, d.amount());
			amounts.merge(d.item(), count, Long::sum);
			if (values != null) values.computeIfPresent(d.item(), (k, v) -> v + price(k).orElse(0) * count * (1 - tax() / 100));
		}
		if (view == PanelStats.View.TOTAL) TopDrops.addImport(BlazeUtils.records().other(active), amounts, values, Slayers::price, tax());
		return TopDrops.top(amounts, values, Slayers::price, tax(), n);
	}

	/** F9: Session des angezeigten Slayers zurücksetzen. @return macht es rückgängig */
	static Runnable reset() {
		SlayerBook b = book(active);
		Runnable undo = b.backup();
		b.reset();
		return undo;
	}

	/** C42: Rekorde aller Stufen löschen, Zähler bleiben. */
	public static void resetBest(Slayer s) {
		List<Runnable> undo = counters(s).stream().map(AllTime::clearBest).toList();
		BlazeUtils.records().save();
		BlazeUtils.offerUndo(s.label + " PBs", () -> {
			undo.forEach(Runnable::run);
			BlazeUtils.records().save();
		});
	}

	// ------------------------------------------------------------------ Dump

	public static void dump(StringBuilder b) {
		RngMeters.dump(b);
		b.append("\n== Other slayers ==\n");
		b.append("on=").append(on()).append(" panel=").append(active()).append(" state=").append(TRACKER.state())
				.append(" run=").append(TRACKER.current()).append(" waiting=").append(PENDING.size()).append('\n');
		for (Slayer s : Slayer.values()) {
			AllTime a = s == Slayer.BLAZE ? BlazeUtils.records().allTime : BlazeUtils.records().otherAllTime.get(s.name());
			if (a != null && a.importedAt > 0) b.append("SkyHanni import ").append(s.label).append(": own kills=").append(a.totalKills())
					.append(" imported kills=").append(a.importedKills).append(" profit=").append(Math.round(a.importedProfit)).append('\n');
		}
		for (SlayerBook book : BOOKS.values()) {
			b.append(book.slayer.label).append(": kills=").append(book.session.kills()).append(" fails=").append(book.session.fails())
					.append(" stopped=").append(book.session.stopped()).append(" profit=")
					.append(Math.round(book.profit.total(Slayers::price, tax(), false))).append('\n');
			var runs = book.session.runs();
			for (Run r : runs.subList(Math.max(0, runs.size() - 20), runs.size())) {
				b.append("  ").append(r.outcome()).append(" T").append(r.tierNumber()).append(' ').append(r.endReason())
						.append(" total=").append(r.totalMs()).append(" kill=").append(r.killMs()).append(" bank=").append(r.questCost())
						.append(" purse=").append(r.purseCharge()).append(" counted=").append(book.cost(r, BlazeUtils.halfPrice())).append('\n');
				for (Run.Drop d : r.drops()) b.append("     ").append(d.amount()).append("x '").append(d.item()).append("' -> ")
						.append(price(d.item()).isPresent() ? Math.round(price(d.item()).getAsDouble()) : "NO PRICE").append('\n');
			}
			BlazeUtils.records().other(book.slayer).tiers.forEach((t, x) -> b.append("  best T").append(t).append(" spawn=").append(x.bestSpawnMs)
					.append(" kill=").append(x.bestKillMs).append(" total=").append(x.bestTotalMs).append('\n'));
			b.append("  ").append(book.slayer.guaranteed).append(" (estimated) -> ")
					.append(price(book.slayer.guaranteed).isPresent() ? price(book.slayer.guaranteed).getAsDouble() : "NO PRICE").append('\n');
		}
	}
}
