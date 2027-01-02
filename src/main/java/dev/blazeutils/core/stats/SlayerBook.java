package dev.blazeutils.core.stats;

import dev.blazeutils.core.loot.ProfitCalc;
import dev.blazeutils.core.loot.QuestPrice;
import dev.blazeutils.core.loot.SessionProfit;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.state.AutoResume;
import dev.blazeutils.core.state.Run;
import dev.blazeutils.core.state.Session;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;

/** Session eines Slayers außer Blaze: eigene Uhr, eigene Kills, eigener Profit. Blaze behält seine Zähler in {@code BlazeUtils}. */
public final class SlayerBook {
	public final Slayer slayer;
	public final Session session = new Session();
	public final SessionProfit profit = new SessionProfit();
	public final AutoResume resume = new AutoResume();

	private double mfSum;
	private int mfCount;
	/** Zuletzt gesehenes Magic Find – für Kills ohne Drop-Zeile. */
	private double lastMf = -1;
	private String bestDrop = "";
	private double bestDropValue;

	private Run lastRun;
	private SessionProfit.Kill lastKill;
	private int lastIndex = -1;

	/** Was ein Run den Zählern bringt. {@code drops}: gemeldete Drops und der geschätzte garantierte. */
	public record Result(double profit, long cost, List<ProfitCalc.Item> drops) {
	}

	public SlayerBook(Slayer slayer) {
		this.slayer = slayer;
	}

	/** Ausgewerteten Run (Kill oder Fail) eintragen. Angehaltene Session: nur heute und gesamt zählen weiter. */
	public Result finish(Run run, Function<String, OptionalDouble> price, double tax, boolean half, boolean estimate) {
		SessionProfit.Kill k = kill(run, half, estimate);
		lastRun = run;
		lastKill = k;
		lastIndex = -1;
		if (!session.stopped()) {
			profit.add(k);
			lastIndex = profit.size() - 1;
			noteDrops(run.drops(), price, tax);
		}
		return new Result(SessionProfit.profit(k, price, tax, false), k.questCost(), k.drops());
	}

	/** Drop-Zeile kam erst nach der Auswertung. @return was dazukommt, oder null, wenn der Run nicht der letzte ist */
	public Result late(Run run, Function<String, OptionalDouble> price, double tax, boolean half, boolean estimate) {
		if (run != lastRun || lastKill == null) return null;
		SessionProfit.Kill before = lastKill, after = kill(run, half, estimate);
		lastKill = after;
		if (lastIndex >= 0) {
			profit.set(lastIndex, after);
			noteDrops(run.drops().subList(Math.min(count(before), run.drops().size()), run.drops().size()), price, tax);
		}
		Map<String, Long> more = new LinkedHashMap<>();
		for (var i : after.drops()) more.merge(i.name(), i.amount(), Long::sum);
		for (var i : before.drops()) more.merge(i.name(), -i.amount(), Long::sum);
		List<ProfitCalc.Item> items = new ArrayList<>();
		more.forEach((name, n) -> {
			if (n > 0) items.add(new ProfitCalc.Item(name, n));
		});
		return new Result(SessionProfit.profit(after, price, tax, false) - SessionProfit.profit(before, price, tax, false), 0, items);
	}

	private int count(SessionProfit.Kill k) {
		int n = 0;
		for (var i : k.drops()) if (!i.name().equals(slayer.guaranteed)) n++;
		return n;
	}

	private SessionProfit.Kill kill(Run run, boolean half, boolean estimate) {
		List<ProfitCalc.Item> items = new ArrayList<>();
		for (Run.Drop d : run.drops()) items.add(new ProfitCalc.Item(d.item(), Math.max(1, d.amount())));
		double mf = run.drops().stream().mapToDouble(Run.Drop::magicFind).filter(x -> x > 0).average().orElse(lastMf);
		if (mf > 0) lastMf = mf;
		boolean killed = run.outcome() == Run.Outcome.KILLED;
		if (killed && estimate && items.stream().noneMatch(i -> i.name().equals(slayer.guaranteed))) {
			slayer.guaranteedDrop(run.tierNumber(), mf).ifPresent(items::add);
		}
		return new SessionProfit.Kill(null, List.copyOf(items), cost(run, half), mf, false, !killed);
	}

	/** Questkosten: gesehene Abbuchung, sonst der Preis der Stufe. */
	public long cost(Run run, boolean half) {
		return QuestPrice.of(slayer.questCost(run.tierNumber()), run.questCost(), run.purseCharge(), half);
	}

	private void noteDrops(List<Run.Drop> drops, Function<String, OptionalDouble> price, double tax) {
		for (Run.Drop d : drops) {
			if (d.magicFind() > 0) {
				mfSum += d.magicFind();
				mfCount++;
			}
			double v = price.apply(d.item()).orElse(0) * Math.max(1, d.amount()) * (1 - Math.max(0, tax) / 100);
			if (v > bestDropValue) {
				bestDrop = label(d);
				bestDropValue = v;
			}
		}
	}

	public static String label(Run.Drop d) {
		return (d.amount() > 1 ? d.amount() + "x " : "") + d.item();
	}

	/** Alles auf null; späte Drops des letzten Bosses gehören weiter zu heute und gesamt. */
	public void reset() {
		session.reset();
		clearLoot();
	}

	/** Nur Profit und Drops – die Uhr setzt die Session selbst zurück, wenn sie nach einer langen Pause neu beginnt. */
	public void clearLoot() {
		profit.clear();
		lastIndex = -1;
		mfSum = 0;
		mfCount = 0;
		bestDrop = "";
		bestDropValue = 0;
	}

	/** F9: Stand merken. @return stellt ihn wieder her */
	public Runnable backup() {
		Session s = session.snapshot();
		var kills = profit.kills();
		double sum = mfSum, bestValue = bestDropValue;
		int n = mfCount;
		String best = bestDrop;
		return () -> {
			session.copyFrom(s);
			profit.restore(kills);
			lastIndex = -1;
			mfSum = sum;
			mfCount = n;
			bestDrop = best;
			bestDropValue = bestValue;
		};
	}

	/** C42: schnellste Zeiten einer Stufe in dieser Session. */
	public TierStats best(int tier, boolean ignoreLag) {
		TierStats t = new TierStats();
		for (Run r : session.runs()) if (r.tierNumber() == tier) t.offer(r, ignoreLag);
		return t;
	}

	/** Zahlen der Session; Profit ohne Drops, die noch nicht ausgewertet sind. */
	public PanelStats stats(Function<String, OptionalDouble> price, double tax, long now) {
		PanelStats p = PanelStats.of(session, now);
		p.slayer = slayer;
		p.profit = profit.total(price, tax, false);
		for (var k : profit.kills()) p.questCosts += Math.max(0, k.questCost());
		p.magicFind = mfCount == 0 ? Double.NaN : mfSum / mfCount;
		p.bestDrop = bestDrop;
		p.bestDropValue = bestDropValue;
		return p;
	}
}
