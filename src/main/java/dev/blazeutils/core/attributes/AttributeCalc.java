package dev.blazeutils.core.attributes;

import dev.blazeutils.core.attributes.FusionBook.Shard;
import dev.blazeutils.core.text.Fmt;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * U2/U3: was bis Level 10 fehlt und was es kostet – gekauft oder selbst fusioniert.
 *
 * @param rows     alle offenen Attribute, das Teuerste zuerst
 * @param total    billigster Weg für alles, was einen Preis hat
 * @param saved    Ersparnis gegenüber „alles kaufen“
 * @param shards   so viele Shards fehlen zusammen
 * @param unpriced so viele Attribute kann man weder kaufen noch fusionieren
 */
public record AttributeCalc(List<Row> rows, double total, double saved, int shards, int unpriced) {
	/**
	 * @param shard null = Shard ist neuer als unsere Daten
	 * @param need  fehlende Shards ohne die in der Hunting Box
	 * @param buy   Kosten, wenn man alle kauft, unendlich = kein Bazaar-Preis
	 * @param fuse  beste Anleitung zum Selbermachen, null = geht nicht
	 */
	public record Row(Attribute attribute, Shard shard, int need, double buy, FusionPlan fuse) {
		public double fuseCost() {
			return fuse == null ? Double.POSITIVE_INFINITY : fuse.cost();
		}

		public double cheapest() {
			return Math.min(buy, fuseCost());
		}

		public boolean fuseWins() {
			return fuseCost() < buy;
		}

		/** Ersparnis gegenüber Kaufen, 0 = Kaufen ist billiger oder geht gar nicht. */
		public double saved() {
			return buy == Double.POSITIVE_INFINITY ? 0 : buy - cheapest();
		}
	}

	public enum Sort {
		COST("Cost", Comparator.comparingDouble(r -> r.cheapest() == Double.POSITIVE_INFINITY ? 1 : -r.cheapest())),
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
			double buy = need == 0 ? 0 : s == null ? Double.POSITIVE_INFINITY : need * costs.price(s);
			rows.add(new Row(a, s, need, buy, s == null ? null : costs.plan(s, need)));
		}
		return sum(Sort.COST.apply(rows));
	}

	private static AttributeCalc sum(List<Row> rows) {
		double total = 0, saved = 0;
		int shards = 0, unpriced = 0;
		for (Row r : rows) {
			shards += r.need();
			saved += r.saved();
			if (r.cheapest() == Double.POSITIVE_INFINITY) unpriced++;
			else total += r.cheapest();
		}
		return new AttributeCalc(rows, total, saved, shards, unpriced);
	}

	/**
	 * Ausschnitt mit eigenen Summen.
	 *
	 * @param rarity nur diese Seltenheit, null = alle
	 */
	public AttributeCalc only(Show show, ShardRarity rarity) {
		return sum(rows.stream().filter(r -> show == Show.ALL || r.attribute().locked() == (show == Show.LOCKED))
				.filter(r -> rarity == null || r.attribute().rarity() == rarity).toList());
	}

	/** Ergebnis in Worten. */
	public List<String> summary(boolean germanNumbers) {
		if (rows.isEmpty()) return List.of();
		List<String> out = new ArrayList<>();
		if (unpriced < rows.size()) out.add("Cheapest way to max them: " + Fmt.shortNumber(total, germanNumbers) + " coins"
				+ (saved > 0 ? "  ·  fusing saves " + Fmt.shortNumber(saved, germanNumbers) : ""));
		if (unpriced > 0) out.add(unpriced + " of them can't be bought or fused right now.");
		return out;
	}
}
