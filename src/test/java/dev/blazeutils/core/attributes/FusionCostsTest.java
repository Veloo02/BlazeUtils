package dev.blazeutils.core.attributes;

import dev.blazeutils.core.attributes.FusionBook.Shard;
import dev.blazeutils.core.attributes.FusionCosts.Limit;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** U3: billigster Weg, Einkaufsliste und Schritte. */
class FusionCostsTest {
	/** Kleine Welt: jeder Shard heißt wie seine ID, eine Fusion braucht von jeder Zutat fünf. */
	private static FusionBook book(String... recipes) {
		List<String> lines = new ArrayList<>();
		for (int i = 1; i <= 9; i++) lines.add("C" + i + " 5 SHARD_" + i + " C" + i);
		lines.addAll(List.of(recipes));
		return FusionBook.parseText(lines);
	}

	private static FusionCosts costs(FusionBook book, Map<String, Integer> prices) {
		return new FusionCosts(book, (s, n) -> (double) n * prices.getOrDefault(s.name(), 0), 0, Limit.NONE);
	}

	private static FusionPlan plan(FusionBook book, Map<String, Integer> prices, String shard, int need) {
		return costs(book, prices).plan(book.shard(shard), need);
	}

	private static List<String> buy(FusionPlan p) {
		return p.buy().stream().map(b -> b.amount() + " " + b.shard().name()).toList();
	}

	private static List<String> steps(FusionPlan p) {
		return p.steps().stream().map(s -> s.crafts() + "x " + s.recipe().first().name() + "+" + s.recipe().second().name() + " = " + s.made() + " "
				+ s.result().name()).toList();
	}

	private static List<String> tree(FusionPlan p) {
		return p.tree().stream().map(l -> "  ".repeat(l.depth()) + l.amount() + " " + l.shard().name()
				+ (l.below() ? " below" : l.step() == null ? "" : " = " + l.step().crafts() + "x")).toList();
	}

	/** Beispiel des Nutzers mit echtem Rezept: 5 Jormung + 5 Etherdrake geben 2 Molthorn, Etherdrake ist selbst gemacht billiger. */
	@Test
	void molthorn() {
		FusionBook book = FusionBookTest.bundled();
		Map<String, Integer> prices = Map.of("Molthorn", 5_333_000, "Jormung", 430_000, "Etherdrake", 900_000, "Kraken", 128_000, "Apex Dragon", 96_000);
		FusionPlan p = plan(book, prices, "L42", 24);
		assertEquals(List.of("60 Jormung", "150 Kraken", "150 Apex Dragon"), buy(p));
		assertEquals(2, p.steps().size());
		assertTrue(steps(p).getFirst().startsWith("30x ") && steps(p).getFirst().endsWith(" = 60 Etherdrake"), steps(p).getFirst());
		assertEquals("12x Jormung+Etherdrake = 24 Molthorn", steps(p).getLast());
		assertEquals(59_400_000, p.cost(), 1);
		assertEquals(33_600_000, p.steps().getFirst().cost(), 1);
		assertEquals(59_400_000, p.steps().getLast().cost(), 1);
		assertEquals(List.of(25_800_000L, 19_200_000L, 14_400_000L), p.buy().stream().map(b -> Math.round(b.cost())).toList(), "Einkauf ergibt die Gesamtkosten");
		assertEquals(List.of("24 Molthorn = 12x", "  60 Jormung", "  60 Etherdrake = 30x", "    150 Kraken", "    150 Apex Dragon"),
				tree(p).stream().sorted(java.util.Comparator.comparing("    150 Apex Dragon"::equals)).toList());
	}

	@Test
	void buysTheIngredientWhenThatIsCheaper() {
		var book = book("C1 2 C2 + C3", "C3 2 C4 + C5");
		assertEquals(List.of("10 C3", "10 C2"), buy(plan(book, Map.of("C2", 1, "C3", 2, "C4", 1, "C5", 1), "C1", 4)));
		assertEquals(List.of("25 C4", "25 C5", "10 C2"), buy(plan(book, Map.of("C2", 1, "C3", 9, "C4", 1, "C5", 1), "C1", 4)));
	}

	@Test
	void picksTheCheapestRecipe() {
		var book = book("C1 1 C2 + C3", "C1 2 C2 + C4", "C1 2 C5 + C6");
		FusionPlan p = plan(book, Map.of("C2", 10, "C3", 1, "C4", 2, "C6", 1), "C1", 10);
		assertEquals(List.of("5x C2+C4 = 10 C1"), steps(p));
		assertEquals(5 * (50 + 10), p.cost());
	}

	/** Der beste Weg zum Selbermachen wird auch gezeigt, wenn Kaufen billiger ist. */
	@Test
	void plansEvenIfBuyingIsCheaper() {
		var book = book("C1 2 C2 + C3");
		FusionPlan p = plan(book, Map.of("C1", 1, "C2", 10, "C3", 10), "C1", 1);
		assertEquals(List.of("1x C2+C3 = 2 C1"), steps(p));
		assertEquals(100, p.cost());
	}

	@Test
	void noPlan() {
		var book = book("C1 2 C2 + C3");
		assertNull(plan(book, Map.of("C1", 1, "C2", 1), "C1", 5), "Zutat ohne Preis");
		assertNull(plan(book, Map.of("C1", 1, "C2", 1, "C3", 1), "C2", 5), "kein Rezept");
		assertNull(plan(book, Map.of("C1", 1, "C2", 1, "C3", 1), "C1", 0), "nichts zu tun");
		assertNull(costs(book, Map.of("C2", -1, "C3", 1)).plan(book.shard("C1"), 1), "negativer Preis");
		assertNull(new FusionCosts(book, (s, n) -> Double.NaN, 0, Limit.NONE).plan(book.shard("C1"), 1), "NaN");
	}

	/** Ein halbes Ergebnis gibt es nicht: lieber einen dazukaufen als eine ganze Fusion mehr. */
	@Test
	void oddAmounts() {
		var book = book("C1 2 C2 + C3");
		FusionPlan rest = plan(book, Map.of("C1", 7, "C2", 1, "C3", 1), "C1", 3);
		assertEquals(List.of("5 C2", "5 C3", "1 C1"), buy(rest).stream().sorted(java.util.Comparator.comparing(s -> s.endsWith("C1"))).toList());
		assertEquals(17, rest.cost());
		assertEquals(List.of("3 C1 = 1x", "  5 C2", "  5 C3", "  1 C1"), tree(rest));
		FusionPlan oneMore = plan(book, Map.of("C1", 12, "C2", 1, "C3", 1), "C1", 3);
		assertEquals(List.of("2x C2+C3 = 4 C1"), steps(oneMore));
		assertEquals(List.of("4 C1 = 2x", "  10 C2", "  10 C3"), tree(oneMore), "oben steht, was man danach hat");
		assertEquals(20, oneMore.cost());
	}

	/** C4 steckt in beiden Zweigen: ein gemeinsamer Schritt und ein Posten in der Einkaufsliste. */
	@Test
	void sameShardInTwoBranches() {
		var book = book("C1 1 C2 + C3", "C2 1 C4 + C5", "C3 1 C4 + C6", "C4 1 C7 + C8");
		FusionPlan p = plan(book, Map.of("C5", 1, "C6", 1, "C7", 1, "C8", 1), "C1", 1);
		assertEquals(List.of("50x C7+C8 = 50 C4", "5x C4+C5 = 5 C2", "5x C4+C6 = 5 C3", "1x C2+C3 = 1 C1"), steps(p));
		assertEquals(List.of("250 C7", "250 C8", "25 C5", "25 C6"), buy(p));
		assertEquals(550, p.cost(), 1e-9);
		assertEquals(List.of("1 C1 = 1x", "  5 C2 = 5x", "    25 C5", "    25 C4 below", "  5 C3 = 5x", "    25 C6", "    50 C4 = 50x", "      250 C7",
				"      250 C8"), tree(p), "C4 steht unten mit der Menge für beide");
	}

	@Test
	void sameShardTwice() {
		var book = book("C1 2 C2 + C2");
		FusionPlan p = plan(book, Map.of("C2", 3), "C1", 4);
		assertEquals(List.of("20 C2"), buy(p));
		assertEquals(60, p.cost());
		assertEquals(List.of("4 C1 = 2x", "  20 C2"), tree(p));
	}

	@Test
	void cycles() {
		var book = book("C1 2 C2 + C3", "C2 2 C1 + C3");
		assertNull(plan(book, Map.of("C3", 1), "C1", 5), "braucht sich selbst");
		assertEquals(List.of("10 C1", "10 C3"), buy(plan(book, Map.of("C1", 10, "C3", 1), "C2", 4)));
		assertNull(plan(book, Map.of("C1", 10, "C3", 1), "C1", 4), "C1 kaufen, um C1 zu machen");
		// Gibt es C2 auch im Bazaar, führt der Weg darüber
		assertEquals(List.of("10 C2", "10 C3"), buy(plan(book, Map.of("C1", 10, "C2", 900, "C3", 1), "C1", 4)));
	}

	@Test
	void depthLimit() {
		var chain = book("C1 2 C2 + C9", "C2 2 C3 + C9", "C3 2 C4 + C9", "C4 2 C5 + C9", "C5 2 C6 + C9");
		assertEquals(4, plan(chain, Map.of("C9", 1, "C5", 1), "C1", 100).steps().size());
		assertNull(plan(chain, Map.of("C9", 1, "C6", 1), "C1", 100), "fünf Fusionen hintereinander");
	}

	@Test
	void fee() {
		var book = book("C1 2 C2 + C3");
		FusionPlan p = new FusionCosts(book, (s, n) -> s.name().equals("C1") ? 0 : n, 100, Limit.NONE).plan(book.shard("C1"), 4);
		assertEquals(2 * (10 + 100), p.cost());
	}

	/** Alle echten Rezepte mit erfundenen Preisen. Die drei Kosten sind das Minimum aus einer zweiten, unabhängigen Rechnung in Python. */
	@Test
	void allRecipes() {
		FusionBook book = FusionBookTest.bundled();
		FusionCosts costs = new FusionCosts(book, (s, n) -> n * samplePrice(s), 0, Limit.NONE);
		for (Shard s : book.shards()) {
			int need = s.rarity().toMax(0);
			FusionPlan p = costs.plan(s, need);
			if (p == null) {
				assertEquals(List.of(), book.recipes(s), s.name());
				continue;
			}
			assertEquals(p.cost(), p.buy().stream().mapToDouble(FusionPlan.Buy::cost).sum(), p.cost() * 1e-9, s.name());
			assertEquals(s, p.steps().getLast().result());
			consistent(p);
			treeMatches(p);
		}
		assertEquals(4_093_440, costs.plan(book.shard("L11"), 24).cost(), 1, "Naga, sechs Schritte");
		assertEquals(1_355_520, costs.plan(book.shard("R58"), 48).cost(), 1, "Falcon");
		assertEquals(1_582_080, costs.plan(book.shard("C26"), 96).cost(), 1, "Lotusfish");
	}

	/** Wer schon einkauft, behält Rezepte und Mengen, auch wenn mit neuen Preisen ein anderer Weg billiger wäre. */
	@Test
	void keptWay() {
		FusionBook book = FusionBookTest.bundled();
		FusionCosts costs = new FusionCosts(book, (s, n) -> n * samplePrice(s), 0, Limit.NONE), later = new FusionCosts(book, (s, n) -> (double) n * s.name().length(), 0, Limit.NONE);
		int changed = 0;
		for (Shard s : book.shards()) {
			FusionPlan p = costs.plan(s, 47);
			if (p == null) continue;
			assertEquals(p, costs.plan(p.way(), 47), s.name());
			FusionPlan then = later.plan(p.way(), 47), cheapest = later.plan(s, 47);
			assertEquals(steps(p), steps(then), s.name());
			assertEquals(java.util.Set.copyOf(buy(p)), java.util.Set.copyOf(buy(then)), s.name());
			assertTrue(then.cost() >= cheapest.cost() * (1 - 1e-9), s.name());
			if (!cheapest.way().equals(p.way())) changed++;
		}
		assertTrue(changed > 100, "sonst prüft der Test nichts: " + changed);
	}

	/** Derselbe Weg mit anderer Menge: Sind schon Shards eingesetzt, braucht man von allem weniger. */
	@Test
	void keptWayShrinks() {
		var book = book("C1 2 C2 + C3", "C3 2 C4 + C5");
		FusionCosts costs = costs(book, Map.of("C2", 1, "C3", 9, "C4", 1, "C5", 1));
		FusionWay way = costs.plan(book.shard("C1"), 8).way();
		assertEquals(List.of("10x C4+C5 = 20 C3", "4x C2+C3 = 8 C1"), steps(costs.plan(way, 8)));
		assertEquals(List.of("3x C4+C5 = 6 C3", "1x C2+C3 = 2 C1"), steps(costs.plan(way, 2)));
		assertNull(costs.plan(way, 0));
	}

	/** Wer sofort kauft, leert die billigen Angebote. Für viele Stück lohnt sich deshalb ein anderes Rezept. */
	@Test
	void largeAmountsNeedOtherOffers() {
		var book = book("C1 1 C2 + C3", "C1 1 C4 + C5");
		FusionCosts costs = new FusionCosts(book, (s, n) -> switch (s.name()) {
			case "C2", "C3" -> n <= 100 ? n : 100 + (n - 100) * 50.0; // nur 100 Stück billig
			case "C4", "C5" -> n * 10.0;
			default -> 0;
		}, 0, Limit.NONE);
		assertEquals(List.of("10x C2+C3 = 10 C1"), steps(costs.plan(book.shard("C1"), 10)));
		assertEquals(List.of("500x C4+C5 = 500 C1"), steps(costs.plan(book.shard("C1"), 500)));
		assertEquals(2 * 25_000, costs.plan(book.shard("C1"), 500).cost());
	}

	/** Preis und Wartezeit je Stück, für jeden Shard extra. */
	private static FusionCosts costs(FusionBook book, Map<String, Integer> prices, Map<String, Integer> perDay, Limit limit) {
		return new FusionCosts(book, new FusionCosts.Market() {
			@Override
			public double cost(Shard s, int amount) {
				return (double) amount * prices.getOrDefault(s.name(), 0);
			}

			@Override
			public double days(Shard s, int amount) {
				return perDay.containsKey(s.name()) ? (double) amount / perDay.get(s.name()) : 0;
			}
		}, 0, limit);
	}

	/** 15 Fusionen mehr sparen hier 3.000 Coins, also 200 je Fusion. Gezeigt wird immer, was es wirklich kostet. */
	@Test
	void limitPerFusion() {
		var book = book("C1 1 C2 + C3", "C1 4 C4 + C5");
		Map<String, Integer> prices = Map.of("C2", 10, "C3", 10, "C4", 100, "C5", 100);
		FusionPlan many = costs(book, prices, Map.of(), new Limit(199, 0)).plan(book.shard("C1"), 20);
		assertEquals(List.of("20x C2+C3 = 20 C1"), steps(many));
		assertEquals(2_000, many.cost());
		FusionPlan few = costs(book, prices, Map.of(), new Limit(201, 0)).plan(book.shard("C1"), 20);
		assertEquals(List.of("5x C4+C5 = 20 C1"), steps(few));
		assertEquals(5_000, few.cost());
		assertEquals(5_000, few.steps().getLast().cost());
		assertEquals(5, few.fusions());
	}

	/** Auch eine Zutat selbst zu machen muss sich lohnen: 20 Fusionen für 2.000 Coins Ersparnis. */
	@Test
	void limitForIngredients() {
		var book = book("C1 1 C2 + C3", "C3 5 C4 + C5");
		Map<String, Integer> prices = Map.of("C2", 1, "C3", 30, "C4", 10, "C5", 10);
		assertEquals(List.of("20x C4+C5 = 100 C3", "20x C2+C3 = 20 C1"), steps(costs(book, prices, Map.of(), new Limit(49, 0)).plan(book.shard("C1"), 20)));
		FusionPlan bought = costs(book, prices, Map.of(), new Limit(51, 0)).plan(book.shard("C1"), 20);
		assertEquals(List.of("100 C3", "100 C2"), buy(bought));
		assertEquals(3_100, bought.cost());
	}

	/** Auf 100 Stück C3 wartet man zwei Tage und spart damit 200 Coins. */
	@Test
	void limitPerDay() {
		var book = book("C1 1 C2 + C3", "C1 1 C2 + C4");
		Map<String, Integer> prices = Map.of("C2", 10, "C3", 1, "C4", 3), perDay = Map.of("C3", 50);
		FusionCosts patient = costs(book, prices, perDay, new Limit(0, 99)), hurry = costs(book, prices, perDay, new Limit(0, 101));
		assertEquals(List.of("100 C2", "100 C3"), buy(patient.plan(book.shard("C1"), 20)));
		FusionPlan p = hurry.plan(book.shard("C1"), 20);
		assertEquals(List.of("100 C2", "100 C4"), buy(p));
		assertEquals(1_300, p.cost());
		assertEquals(2, hurry.days(book.shard("C3"), 100));
		assertEquals(0, hurry.days(book.shard("C4"), 100));
		assertEquals(0, hurry.days(book.shard("C3"), 0));
	}

	/** Alle echten Rezepte: Mit Grenze ist es nie billiger als ohne, aber samt Mühe nie schlechter. */
	@Test
	void limitsWithAllRecipes() {
		FusionBook book = FusionBookTest.bundled();
		FusionCosts.Market market = new FusionCosts.Market() {
			@Override
			public double cost(Shard s, int amount) {
				return amount * samplePrice(s);
			}

			@Override
			public double days(Shard s, int amount) {
				return amount / (50.0 + s.index() * 997 % 4_000);
			}
		};
		FusionCosts all = new FusionCosts(book, market, 0, Limit.NONE), some = new FusionCosts(book, market, 0, new Limit(3_000, 1_000_000));
		int fewer = 0;
		for (Shard s : book.shards()) {
			FusionPlan cheapest = all.plan(s, s.rarity().toMax(0)), p = some.plan(s, s.rarity().toMax(0));
			if (p == null) continue;
			consistent(p);
			treeMatches(p);
			assertTrue(p.cost() >= cheapest.cost() * (1 - 1e-9), s.name());
			assertTrue(p.cost() + some.effort(p) <= (cheapest.cost() + some.effort(cheapest)) * (1 + 1e-9), s.name());
			if (p.fusions() < cheapest.fusions()) fewer++;
		}
		assertTrue(fewer > 20, "sonst prüft der Test nichts: " + fewer);
	}

	/** Jede Zutat ist vorher gekauft oder gemacht, und am Ende ist genug da. */
	private static void consistent(FusionPlan p) {
		Map<Shard, Integer> stock = new java.util.HashMap<>();
		p.buy().forEach(b -> stock.merge(b.shard(), b.amount(), Integer::sum));
		for (var step : p.steps()) {
			for (Shard in : List.of(step.recipe().first(), step.recipe().second())) stock.merge(in, -step.crafts() * in.fuseAmount(), Integer::sum);
			assertTrue(stock.values().stream().allMatch(n -> n >= 0), p.shard().name() + " braucht mehr, als da ist");
			stock.merge(step.result(), step.made(), Integer::sum);
		}
		assertTrue(stock.get(p.shard()) >= p.need(), p.shard().name());
		assertEquals(Stream.concat(p.buy().stream().map(FusionPlan.Buy::shard), Stream.of(p.shard())).distinct().count(),
				p.buy().size() + (p.buy().stream().anyMatch(b -> b.shard() == p.shard()) ? 0 : 1), "jeder Shard steht einmal im Einkauf");
	}

	/** Im Baum steht dasselbe wie in Einkauf und Schritten, und von unten nach oben gelesen ist immer alles schon da. */
	private static void treeMatches(FusionPlan p) {
		String name = p.shard().name();
		Map<Shard, Integer> bought = new java.util.HashMap<>(), stock = new java.util.HashMap<>();
		List<FusionPlan.Step> done = new ArrayList<>();
		for (var l : p.tree().reversed()) {
			if (l.step() == null) {
				bought.merge(l.shard(), l.amount(), Integer::sum);
				stock.merge(l.shard(), l.amount(), Integer::sum);
			} else if (l.below()) {
				assertTrue(done.contains(l.step()), name);
			} else {
				for (Shard in : List.of(l.step().recipe().first(), l.step().recipe().second())) stock.merge(in, -l.step().crafts() * in.fuseAmount(), Integer::sum);
				assertTrue(stock.values().stream().allMatch(n -> n >= 0), name);
				stock.merge(l.shard(), l.step().made(), Integer::sum);
				done.add(l.step());
			}
		}
		assertEquals(p.buy().stream().collect(java.util.stream.Collectors.toMap(FusionPlan.Buy::shard, FusionPlan.Buy::amount)), bought, name);
		assertEquals(java.util.Set.copyOf(p.steps()), java.util.Set.copyOf(done), name);
		assertEquals(p.steps().size(), done.size(), name);
		var top = p.tree().getFirst();
		assertEquals(List.of(p.shard(), stock.get(p.shard()), 0), List.of(top.shard(), top.amount(), top.depth()), "oben steht, was man danach hat");
		for (int i = 1; i < p.tree().size(); i++) assertTrue(p.tree().get(i).depth() >= 1 && p.tree().get(i).depth() <= p.tree().get(i - 1).depth() + 1, name);
	}

	/** Erfundene, aber feste Preise: je Seltenheit eine Größenordnung, dazu etwas Streuung aus der Nummer. */
	static double samplePrice(Shard s) {
		int number = Integer.parseInt(s.id().substring(1));
		return new double[]{2_000, 9_000, 40_000, 250_000, 1_500_000}[s.rarity().ordinal()] * (1 + number * 37 % 101 / 25.0);
	}
}
