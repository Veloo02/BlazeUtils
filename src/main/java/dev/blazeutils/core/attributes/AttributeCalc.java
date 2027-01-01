package dev.blazeutils.core.attributes;

import dev.blazeutils.core.attributes.FusionBook.Shard;
import dev.blazeutils.core.attributes.FusionPlan.Buy;
import dev.blazeutils.core.text.Fmt;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * U2/U3: was bis Level 10 fehlt und was es kostet – gekauft oder selbst fusioniert.
 *
 * @param rows      alle offenen Attribute, das Teuerste zuerst
 * @param materials Einkaufsliste für alle zusammen, jeder Shard einmal, der teuerste Posten zuerst
 * @param total     was diese Liste kostet, soweit es Preise gibt
 * @param saved     Ersparnis gegenüber „alles fertig kaufen“
 * @param shards    so viele Shards fehlen zusammen
 * @param unpriced  so viele Attribute kann man weder kaufen noch fusionieren
 */
public record AttributeCalc(List<Row> rows, List<Material> materials, double total, double saved, int shards, int unpriced, FusionCosts costs) {
	/** Preise schwanken immer ein bisschen. Erst ab so viel Unterschied lohnt es sich, den Einkauf noch einmal zu überdenken. */
	private static final double MUCH_BETTER = 1.1;

	/**
	 * @param shard  null = Shard ist neuer als unsere Daten
	 * @param need   fehlende Shards ohne die in der Hunting Box
	 * @param buy    Kosten, wenn man alle kauft, unendlich = kein Bazaar-Preis
	 * @param fuse   Anleitung zum Selbermachen, null = geht nicht
	 * @param effort mehr als das muss Fusionieren sparen, sonst ist es die Mühe nicht wert ({@link FusionCosts.Limit})
	 * @param kept   dafür kauft der Spieler schon ein, deshalb bleibt es dabei: true = fusionieren, false = kaufen. Null = was sich lohnt.
	 * @param old    er kauft für ein Rezept ein, aber inzwischen gibt es einen viel besseren Weg
	 */
	public record Row(Attribute attribute, Shard shard, int need, double buy, FusionPlan fuse, double effort, Boolean kept, boolean old) {
		public double fuseCost() {
			return fuse == null ? Double.POSITIVE_INFINITY : fuse.cost();
		}

		/** Lohnt sich Fusionieren? Billiger allein reicht nicht, es muss auch genug sparen. */
		public boolean fuseWins() {
			return buy - fuseCost() > effort;
		}

		/** Fusionieren wäre billiger, spart aber zu wenig. */
		public boolean tooLittle() {
			return fuseCost() < buy && !fuseWins();
		}

		/** Fusionieren (true) oder kaufen? */
		public boolean fuses() {
			return kept == null ? fuseWins() : kept;
		}

		public double cost() {
			return fuses() ? fuseCost() : buy;
		}

		public boolean priced() {
			return cost() < Double.POSITIVE_INFINITY;
		}

		/** Ersparnis gegenüber Kaufen, 0 = Kaufen ist billiger oder geht gar nicht. */
		public double saved() {
			return buy == Double.POSITIVE_INFINITY ? 0 : Math.max(0, buy - cost());
		}

		/** Was man auf diesem Weg kauft, jeder Shard einmal. */
		public List<Buy> shopping(boolean fuse) {
			return fuse ? this.fuse.buy() : shard == null || need == 0 ? List.of() : List.of(new Buy(shard, need, buy));
		}
	}

	/** Posten der gemeinsamen Einkaufsliste und wofür man ihn braucht. */
	public record Material(Buy buy, List<Use> uses) {
	}

	/** So viele davon braucht man für dieses Attribut. */
	public record Use(Attribute attribute, int amount) {
	}

	public enum Sort {
		COST("Cost", Comparator.comparingDouble(r -> r.priced() ? -r.cost() : 1)),
		SAVED("Saved", Comparator.comparingDouble(r -> -r.saved())),
		NAME("Name", Comparator.comparing(r -> r.attribute().name()));

		public final String label;
		private final Comparator<Row> order;

		Sort(String label, Comparator<Row> order) {
			this.label = label;
			this.order = order;
		}

		public List<Row> apply(List<Row> rows) {
			return rows.stream().sorted(order).toList();
		}
	}

	/** Reihenfolge der Einkaufsliste. */
	public enum Order {
		COST("Cost", Comparator.comparing(Material::buy, Buy.DEAREST)),
		AMOUNT("Amount", Comparator.comparingInt(m -> -m.buy().amount())),
		NAME("Name", Comparator.comparing(m -> m.buy().shard().name()));

		public final String label;
		private final Comparator<Material> order;

		Order(String label, Comparator<Material> order) {
			this.label = label;
			this.order = order;
		}

		public List<Material> apply(List<Material> list) {
			return list.stream().sorted(order).toList();
		}
	}

	/** Welche Zeilen man sehen will. */
	public enum Show {
		ALL("All"), LOCKED("Locked"), STARTED("Started");

		public final String label;

		Show(String label) {
			this.label = label;
		}
	}

	public static AttributeCalc of(AttributeState state, FusionBook book, FusionCosts costs) {
		List<Row> rows = new ArrayList<>();
		for (Attribute a : state.open()) {
			Shard s = book.shard(a.id());
			int need = state.need(a);
			if (s == null || need == 0) {
				rows.add(new Row(a, s, need, need == 0 ? 0 : Double.POSITIVE_INFINITY, null, 0, null, false));
				continue;
			}
			FusionWay way = state.shopping().way(a.id(), book);
			FusionPlan best = costs.plan(s, need), fuse = way == null ? best : costs.plan(way, need);
			// Auch auf fertige Shards wartet man. Was das Fusionieren nicht länger macht, zählt nicht dagegen.
			double effort = fuse == null ? 0 : Math.max(0, costs.effort(fuse) - costs.effort(s, need));
			boolean old = way != null && Math.min(costs.total(best), costs.cost(s, need) + costs.effort(s, need)) * MUCH_BETTER < costs.total(fuse);
			Boolean kept = way != null ? Boolean.TRUE : state.shopping().buys(a.id()) ? Boolean.FALSE : null;
			rows.add(new Row(a, s, need, costs.cost(s, need), fuse, effort, kept, old));
		}
		return sum(Sort.COST.apply(rows), costs);
	}

	private static AttributeCalc sum(List<Row> rows, FusionCosts costs) {
		Map<Shard, List<Use>> uses = new LinkedHashMap<>();
		double saved = 0, alone = 0, fees = 0;
		int shards = 0, unpriced = 0;
		for (Row r : rows) {
			shards += r.need();
			saved += r.saved();
			if (!r.priced()) unpriced++;
			if (r.fuses()) fees += costs.fees(r.fuse());
			for (Buy b : r.shopping(r.fuses())) {
				uses.computeIfAbsent(b.shard(), s -> new ArrayList<>()).add(new Use(r.attribute(), b.amount()));
				if (b.priced()) alone += b.cost();
			}
		}
		List<Material> materials = new ArrayList<>();
		uses.forEach((s, list) -> {
			int n = list.stream().mapToInt(Use::amount).sum();
			materials.add(new Material(new Buy(s, n, costs.cost(s, n)), list));
		});
		double total = materials.stream().map(Material::buy).filter(Buy::priced).mapToDouble(Buy::cost).sum();
		// Brauchen mehrere Attribute denselben Shard, sind die billigsten Angebote schneller weg. So viel bleibt von der Ersparnis nicht übrig.
		saved = Math.max(0, saved - (total - alone));
		return new AttributeCalc(rows, Order.COST.apply(materials), total + fees, saved, shards, unpriced, costs);
	}

	/**
	 * Ausschnitt mit eigenen Summen.
	 *
	 * @param rarity nur diese Seltenheit, null = alle
	 */
	public AttributeCalc only(Show show, ShardRarity rarity) {
		return sum(rows.stream().filter(r -> show == Show.ALL || r.attribute().locked() == (show == Show.LOCKED))
				.filter(r -> rarity == null || r.attribute().rarity() == rarity).toList(), costs);
	}

	/** Ergebnis in Worten. */
	public List<String> summary(boolean germanNumbers) {
		if (rows.isEmpty()) return List.of();
		List<String> out = new ArrayList<>();
		if (unpriced < rows.size()) out.add("Best way to max them: " + Fmt.shortNumber(total, germanNumbers) + " coins"
				+ (saved > 0 ? "  ·  fusing saves " + Fmt.shortNumber(saved, germanNumbers) : ""));
		if (unpriced > 0) out.add(unpriced + " of them can't be bought or fused right now.");
		return out;
	}
}
