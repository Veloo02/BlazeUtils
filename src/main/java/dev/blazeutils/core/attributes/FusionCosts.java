package dev.blazeutils.core.attributes;

import dev.blazeutils.core.attributes.FusionBook.Recipe;
import dev.blazeutils.core.attributes.FusionBook.Shard;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * U3: billigster Weg zu jedem Shard – kaufen oder aus anderen Shards fusionieren:
 * {@code Kosten(s) = min(Preis(s), min über alle Rezepte ((Menge × Kosten(Zutat 1) + Menge × Kosten(Zutat 2) + Gebühr) / Ergebnismenge))}.
 * Gerechnet wird in Stufen: Stufe 0 ist kaufen, Stufe k darf höchstens k Fusionen hintereinander und greift nur auf Stufe k − 1 zu.
 * So gibt es keine Endlosschleife, und kein Weg ist länger als {@link #DEPTH} Fusionen.
 */
public final class FusionCosts {
	/** Mit echten Rezepten ändert sich ab drei Stufen kaum noch etwas. */
	public static final int DEPTH = 4;
	private static final double NEVER = Double.POSITIVE_INFINITY;

	private final FusionBook book;
	/** Coins je Fusion. */
	private final double fee;
	private final double[] price;
	/** Stufe → Shard → billigster Stückpreis. */
	private final double[][] cost;
	/** Stufe → Shard → bestes Rezept, null = kaufen. */
	private final Recipe[][] best;

	/** @param price Kaufpreis pro Stück, alles außer einer positiven Zahl = nicht zu kaufen */
	public FusionCosts(FusionBook book, ToDoubleFunction<Shard> price, double fee) {
		this(book, book.shards().stream().mapToDouble(s -> {
			double p = price.applyAsDouble(s);
			return p > 0 ? p : NEVER;
		}).toArray(), fee);
	}

	private FusionCosts(FusionBook book, double[] price, double fee) {
		this.book = book;
		this.fee = fee;
		this.price = price;
		int n = price.length;
		cost = new double[DEPTH][n];
		best = new Recipe[DEPTH][n];
		cost[0] = price;
		for (int k = 1; k < DEPTH; k++) {
			cost[k] = price.clone();
			for (Shard s : book.shards()) {
				for (Recipe r : book.recipes(s)) {
					double c = ingredients(r, k - 1) / r.amount();
					if (c < cost[k][s.index()]) {
						cost[k][s.index()] = c;
						best[k][s.index()] = r;
					}
				}
			}
		}
	}

	/** Zutaten und Gebühr für eine Fusion. */
	private double ingredients(Recipe r, int level) {
		return r.first().fuseAmount() * cost[level][r.first().index()] + r.second().fuseAmount() * cost[level][r.second().index()] + fee;
	}

	/** Kaufpreis pro Stück, unendlich = nicht zu kaufen. */
	public double price(Shard s) {
		return price[s.index()];
	}

	/** Beste Anleitung, um so viele Stück selbst zu machen – auch wenn Kaufen billiger wäre. Null = geht nicht. */
	public FusionPlan plan(Shard target, int need) {
		if (need <= 0) return null;
		Recipe recipe = null;
		double cheapest = NEVER;
		for (Recipe r : book.recipes(target)) {
			double one = ingredients(r, DEPTH - 1);
			int crafts = Math.max(1, crafts(need, r, one, price(target)));
			int rest = need - crafts * r.amount();
			double c = crafts * one + (rest > 0 ? rest * price(target) : 0);
			if (c < cheapest) {
				cheapest = c;
				recipe = r;
			}
		}
		if (recipe == null) return null;
		FusionPlan plan = expand(target, need, recipe);
		// „Kaufe X, mach daraus Y, mach daraus wieder X“ hilft niemandem: dann ohne X im Einkauf rechnen
		if (price(target) < NEVER && plan.steps().stream().anyMatch(s -> s.recipe().first() == target || s.recipe().second() == target)) {
			double[] without = price.clone();
			without[target.index()] = NEVER;
			return new FusionCosts(book, without, fee).plan(target, need);
		}
		return plan;
	}

	/** Fusioniert wird in ganzen Schritten. Der Rest kommt vom Bazaar, wenn das billiger ist als eine Fusion mehr. */
	private static int crafts(int need, Recipe r, double one, double price) {
		int full = need / r.amount(), rest = need % r.amount();
		return rest > 0 && one < rest * price ? full + 1 : full;
	}

	/** Kleinste Stufe mit denselben Kosten: So landet derselbe Shard aus mehreren Zweigen in einem gemeinsamen Schritt. */
	private int lowest(Shard s, int level) {
		while (level > 0 && cost[level - 1][s.index()] == cost[level][s.index()]) level--;
		return level;
	}

	private FusionPlan expand(Shard target, int need, Recipe recipe) {
		int n = price.length;
		int[][] amount = new int[DEPTH + 1][n], crafts = new int[DEPTH + 1][n];
		amount[DEPTH][target.index()] = need;
		for (int k = DEPTH; k > 0; k--) {
			for (Shard s : book.shards()) {
				int i = s.index();
				if (amount[k][i] == 0) continue;
				Recipe r = k == DEPTH ? recipe : best[k][i];
				crafts[k][i] = crafts(amount[k][i], r, ingredients(r, k - 1), price[i]);
				if (k == DEPTH) crafts[k][i] = Math.max(1, crafts[k][i]);
				for (Shard in : List.of(r.first(), r.second())) amount[lowest(in, k - 1)][in.index()] += crafts[k][i] * in.fuseAmount();
			}
		}
		// Jetzt stehen die Mengen fest: von unten nach oben zusammenrechnen, was sie wirklich kosten
		double[][] each = new double[DEPTH + 1][n];
		int[] bought = amount[0].clone();
		List<FusionPlan.Step> steps = new ArrayList<>();
		FusionPlan.Step[][] made = new FusionPlan.Step[DEPTH + 1][n];
		each[0] = price;
		for (int k = 1; k <= DEPTH; k++) {
			for (Shard s : book.shards()) {
				int i = s.index();
				if (amount[k][i] == 0) continue;
				Recipe r = k == DEPTH ? recipe : best[k][i];
				double used = crafts[k][i] * fee;
				for (Shard in : List.of(r.first(), r.second())) used += crafts[k][i] * in.fuseAmount() * each[lowest(in, k - 1)][in.index()];
				int rest = Math.max(0, amount[k][i] - crafts[k][i] * r.amount());
				bought[i] += rest;
				each[k][i] = (used + (rest > 0 ? rest * price[i] : 0)) / amount[k][i];
				if (crafts[k][i] > 0) steps.add(made[k][i] = new FusionPlan.Step(s, r, crafts[k][i], used));
			}
		}
		List<FusionPlan.Buy> buy = new ArrayList<>();
		for (Shard s : book.shards()) if (bought[s.index()] > 0) buy.add(new FusionPlan.Buy(s, bought[s.index()], bought[s.index()] * price(s)));
		buy.sort(Comparator.comparingDouble(FusionPlan.Buy::cost).reversed());
		Tree tree = new Tree(this, amount, made, each, new ArrayList<>());
		tree.add(0, target, DEPTH, need);
		return new FusionPlan(target, need, buy, steps, tree.lines.reversed(), each[DEPTH][target.index()] * need);
	}

	/**
	 * Baut den Rezeptbaum von unten nach oben auf. Eine Fusion, die man an mehreren Stellen braucht, steht so ganz an der untersten,
	 * also unter allem, wofür man sie braucht.
	 *
	 * @param amount Stufe → Shard → benötigte Menge
	 * @param made   Stufe → Shard → Fusion, null = wird gekauft
	 * @param each   Stufe → Shard → Stückpreis
	 */
	private record Tree(FusionCosts costs, int[][] amount, FusionPlan.Step[][] made, double[][] each, List<FusionPlan.Line> lines) {
		void add(int depth, Shard s, int level, int need) {
			FusionPlan.Step step = made[level][s.index()];
			boolean below = step != null && lines.stream().anyMatch(l -> l.step() == step);
			if (step != null && !below) {
				need = amount[level][s.index()];
				Recipe r = step.recipe();
				boolean twice = r.first() == r.second();
				// Im fertigen Baum oben, was man kauft, darunter die nächsten Fusionen
				for (boolean bought : new boolean[]{false, true}) {
					int rest = need - step.made();
					if (bought && rest > 0) lines.add(new FusionPlan.Line(depth + 1, s, rest, rest * costs.price(s), null, false));
					for (Shard in : twice ? List.of(r.first()) : List.of(r.second(), r.first())) {
						int from = costs.lowest(in, level - 1);
						if ((made[from][in.index()] == null) == bought) add(depth + 1, in, from, step.crafts() * in.fuseAmount() * (twice ? 2 : 1));
					}
				}
			}
			lines.add(new FusionPlan.Line(depth, s, need, need * each[level][s.index()], step, below));
		}
	}
}
