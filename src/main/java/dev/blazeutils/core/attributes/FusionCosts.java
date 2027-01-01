package dev.blazeutils.core.attributes;

import dev.blazeutils.core.attributes.FusionBook.Recipe;
import dev.blazeutils.core.attributes.FusionBook.Shard;
import dev.blazeutils.core.attributes.FusionWay.Fusion;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * U3: billigster Weg zu jedem Shard – kaufen oder aus anderen Shards fusionieren:
 * {@code Kosten(s) = min(Preis(s), min über alle Rezepte ((Menge × Kosten(Zutat 1) + Menge × Kosten(Zutat 2) + Gebühr) / Ergebnismenge))}.
 * Gerechnet wird in Runden, jede greift nur auf die Kosten der vorigen zu. So gibt es keine Endlosschleife.
 */
public final class FusionCosts {
	/**
	 * In so vielen Runden sucht die Rechnung, jede kann eine Fusion mehr davorsetzen. Länger wird ein Weg nur, wenn eine Zutat dabei noch ein
	 * billigeres Rezept bekommen hat.
	 */
	public static final int DEPTH = 4;
	/**
	 * Wer sofort kauft, zahlt mit jedem Stück mehr. Gesucht wird deshalb mit den Stückpreisen für mehrere Mengen, und der beste Weg zählt.
	 * Was er kostet, ist trotzdem genau: Dafür nehmen wir die wirkliche Menge.
	 */
	private static final int[] AMOUNTS = {1, 60, 300, 1_500, 10_000};
	private static final double NEVER = Double.POSITIVE_INFINITY;

	public interface Market {
		/** Was so viele Stück im Bazaar kosten. Alles außer einer positiven Zahl = nicht zu kaufen. */
		double cost(Shard shard, int amount);

		/** So viele Tage dauert es, bis man sie hat. */
		default double days(Shard shard, int amount) {
			return 0;
		}
	}

	/**
	 * Ab wann sich Mühe lohnt: Wer 1.728-mal fusionieren oder drei Wochen auf eine Buy Order warten soll, will dafür auch etwas sparen.
	 * Gesucht wird der Weg, bei dem Coins und Mühe zusammen am kleinsten sind. Angezeigt werden immer nur die wirklichen Coins.
	 *
	 * @param perFusion so viele Coins muss jede Fusion mindestens sparen, 0 = egal
	 * @param perDay    so viele Coins muss jeder Tag sparen, den man auf eine Buy Order wartet, 0 = egal
	 */
	public record Limit(double perFusion, double perDay) {
		public static final Limit NONE = new Limit(0, 0);
	}

	private final FusionBook book;
	private final Market market;
	/** Coins je Fusion. */
	private final double fee;
	private final Limit limit;
	private final List<Table> tables = new ArrayList<>();

	public FusionCosts(FusionBook book, Market market, double fee, Limit limit) {
		this.book = book;
		this.market = market;
		this.fee = fee;
		this.limit = limit;
		for (int amount : AMOUNTS) {
			double[] price = book.shards().stream().mapToDouble(s -> (cost(s, amount) + effort(s, amount)) / amount).toArray();
			if (tables.isEmpty() || !same(price, tables.getLast().price)) tables.add(new Table(price, null));
		}
	}

	private static boolean same(double[] a, double[] b) {
		return IntStream.range(0, a.length).allMatch(i -> a[i] == b[i] || Math.abs(a[i] - b[i]) < a[i] * 1e-9);
	}

	/** Was so viele Stück im Bazaar kosten, unendlich = nicht zu kaufen. */
	public double cost(Shard s, int amount) {
		if (amount == 0) return 0;
		double c = market.cost(s, amount);
		return c > 0 ? c : NEVER;
	}

	/** So viele Tage wartet man auf so viele Stück, 0 = sofort da. */
	public double days(Shard s, int amount) {
		return amount == 0 ? 0 : market.days(s, amount);
	}

	/** So viele Tage dauert der langsamste Posten. Bestellt wird alles gleichzeitig. */
	public double days(List<FusionPlan.Buy> buys) {
		return buys.stream().mapToDouble(b -> days(b.shard(), b.amount())).max().orElse(0);
	}

	/** Was die Fusionen selbst kosten, ohne Zutaten. */
	double fees(FusionPlan plan) {
		return fee * plan.fusions();
	}

	/** So viel muss es mindestens sparen, auf so viele Stück zu warten. */
	double effort(Shard s, int amount) {
		return limit.perDay() == 0 ? 0 : limit.perDay() * days(s, amount);
	}

	/** So viel müssen alle Fusionen und Buy Orders dieser Anleitung mindestens sparen. */
	double effort(FusionPlan plan) {
		return limit.perFusion() * plan.fusions() + plan.buy().stream().mapToDouble(b -> effort(b.shard(), b.amount())).sum();
	}

	/** Coins und Mühe zusammen. Danach wird entschieden, gezeigt werden nur die Coins. Null = geht nicht. */
	double total(FusionPlan plan) {
		return plan == null ? NEVER : plan.cost() + effort(plan);
	}

	/** Beste Anleitung, um so viele Stück selbst zu machen – auch wenn Kaufen billiger wäre. Null = geht nicht. */
	public FusionPlan plan(Shard target, int need) {
		if (need <= 0) return null;
		return tables.stream().map(t -> t.way(target, need)).filter(Objects::nonNull).distinct().map(w -> plan(w, need))
				.min(Comparator.comparingDouble(this::total)).orElse(null);
	}

	/** Anleitung für genau diesen Weg, mit den Preisen von jetzt. Null = nichts zu tun. */
	public FusionPlan plan(FusionWay way, int need) {
		if (need <= 0) return null;
		int n = book.shards().size(), target = way.target().index();
		int[] amount = new int[n], crafts = new int[n];
		amount[target] = need;
		for (Fusion f : way.fusions()) {
			int i = f.result().index();
			crafts[i] = Math.max(i == target ? 1 : 0, f.crafts(amount[i]));
			for (Shard in : List.of(f.recipe().first(), f.recipe().second())) amount[in.index()] += crafts[i] * in.fuseAmount();
		}
		int[] bought = amount.clone();
		for (Fusion f : way.fusions()) {
			int i = f.result().index();
			bought[i] = Math.max(0, amount[i] - crafts[i] * f.recipe().amount());
		}
		// Jetzt stehen die Mengen fest: von unten nach oben zusammenrechnen, was sie wirklich kosten
		double[] each = new double[n];
		List<FusionPlan.Buy> buy = new ArrayList<>();
		for (Shard s : book.shards()) {
			int i = s.index();
			if (bought[i] == 0) continue;
			buy.add(new FusionPlan.Buy(s, bought[i], cost(s, bought[i])));
			each[i] = buy.getLast().cost() / bought[i];
		}
		buy.sort(FusionPlan.Buy.DEAREST);
		List<FusionPlan.Step> steps = new ArrayList<>();
		FusionPlan.Step[] made = new FusionPlan.Step[n];
		for (Fusion f : way.fusions().reversed()) {
			int i = f.result().index();
			if (crafts[i] == 0) continue;
			double used = crafts[i] * fee;
			for (Shard in : List.of(f.recipe().first(), f.recipe().second())) used += crafts[i] * in.fuseAmount() * each[in.index()];
			each[i] = (used + (bought[i] > 0 ? bought[i] * each[i] : 0)) / amount[i];
			steps.add(made[i] = new FusionPlan.Step(f.result(), f.recipe(), crafts[i], used));
		}
		Tree tree = new Tree(made, bought, new ArrayList<>());
		tree.add(0, way.target(), need);
		return new FusionPlan(way.target(), need, buy, steps, tree.lines.reversed(), each[target] * need, way);
	}

	/** Billigster Weg zu jedem Shard bei festen Stückpreisen. In allen Zahlen hier steckt die Mühe schon mit drin ({@link Limit}). */
	private final class Table {
		final double[] price;
		/** Billigster Stückpreis, gekauft oder gemacht. */
		final double[] cost;
		/** Rezept dazu, null = kaufen. */
		final Recipe[] best;

		/** @param without diesen Shard gibt es nicht als Zutat, null = alle */
		Table(double[] price, Shard without) {
			this.price = price;
			cost = price.clone();
			best = new Recipe[price.length];
			if (without != null) cost[without.index()] = NEVER;
			for (int k = 1; k < DEPTH; k++) {
				double[] before = cost.clone();
				for (Shard s : book.shards()) {
					if (s == without) continue;
					for (Recipe r : book.recipes(s)) {
						double c = ingredients(r, before) / r.amount();
						if (c >= cost[s.index()]) continue;
						cost[s.index()] = c;
						best[s.index()] = r;
					}
				}
			}
		}

		/** Zutaten, Gebühr und Mühe für eine Fusion. */
		double ingredients(Recipe r, double[] cost) {
			return r.first().fuseAmount() * cost[r.first().index()] + r.second().fuseAmount() * cost[r.second().index()] + fee + limit.perFusion();
		}

		/** Bester Weg, um so viele Stück zu machen. Null = geht nicht. */
		FusionWay way(Shard target, int need) {
			Recipe recipe = null;
			double cheapest = NEVER;
			for (Recipe r : book.recipes(target)) {
				double one = ingredients(r, cost);
				int crafts = Math.max(1, new Fusion(target, r, buyRest(target, need, r, one)).crafts(need)), rest = need - crafts * r.amount();
				double c = crafts * one + (rest > 0 ? rest * price[target.index()] : 0);
				if (c < cheapest) {
					cheapest = c;
					recipe = r;
				}
			}
			if (recipe == null) return null;
			LinkedList<Shard> order = new LinkedList<>();
			if (!collect(target, recipe, target, new HashSet<>(), order)) {
				// „Kaufe X, mach daraus Y, mach daraus wieder X“ hilft niemandem: dann ohne X als Zutat rechnen
				return cost[target.index()] == NEVER ? null : new Table(price, target).way(target, need);
			}
			int[] amount = new int[price.length];
			amount[target.index()] = need;
			List<Fusion> fusions = new ArrayList<>();
			for (Shard s : order) {
				Recipe r = s == target ? recipe : best[s.index()];
				Fusion f = new Fusion(s, r, buyRest(s, amount[s.index()], r, ingredients(r, cost)));
				int crafts = Math.max(s == target ? 1 : 0, f.crafts(amount[s.index()]));
				for (Shard in : List.of(r.first(), r.second())) amount[in.index()] += crafts * in.fuseAmount();
				fusions.add(f);
			}
			return new FusionWay(fusions);
		}

		/** Fusioniert wird in ganzen Schritten. Der Rest kommt vom Bazaar, wenn das billiger ist als eine Fusion mehr. */
		boolean buyRest(Shard s, int need, Recipe r, double one) {
			int rest = need % r.amount();
			return rest > 0 && rest * price[s.index()] <= one;
		}

		/**
		 * Sammelt alles, was man selbst macht: jeden Shard erst nach allem, wofür man ihn braucht.
		 *
		 * @return false = der Weg braucht sich selbst
		 */
		boolean collect(Shard s, Recipe r, Shard target, Set<Shard> open, LinkedList<Shard> order) {
			open.add(s);
			for (Shard in : List.of(r.first(), r.second())) {
				if (in == target || open.contains(in)) return false;
				if (best[in.index()] != null && !order.contains(in) && !collect(in, best[in.index()], target, open, order)) return false;
			}
			open.remove(s);
			order.addFirst(s);
			return true;
		}
	}

	/**
	 * Baut den Rezeptbaum von unten nach oben auf. Eine Fusion, die man an mehreren Stellen braucht, steht so ganz an der untersten,
	 * also unter allem, wofür man sie braucht.
	 *
	 * @param made   Fusion je Shard, null = wird gekauft
	 * @param bought so viele kauft man dazu
	 */
	private record Tree(FusionPlan.Step[] made, int[] bought, List<FusionPlan.Line> lines) {
		void add(int depth, Shard s, int need) {
			FusionPlan.Step step = made[s.index()];
			boolean below = step != null && lines.stream().anyMatch(l -> l.step() == step);
			if (step != null && !below) {
				int rest = bought[s.index()];
				need = step.made() + rest;
				Recipe r = step.recipe();
				boolean twice = r.first() == r.second();
				// Im fertigen Baum oben, was man kauft, darunter die nächsten Fusionen
				for (boolean buying : new boolean[]{false, true}) {
					if (buying && rest > 0) lines.add(new FusionPlan.Line(depth + 1, s, rest, null, false));
					for (Shard in : twice ? List.of(r.first()) : List.of(r.second(), r.first())) {
						if ((made[in.index()] == null) == buying) add(depth + 1, in, step.crafts() * in.fuseAmount() * (twice ? 2 : 1));
					}
				}
			}
			lines.add(new FusionPlan.Line(depth, s, need, step, below));
		}
	}
}
