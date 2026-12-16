package dev.blazeutils.core.loot;

import dev.blazeutils.core.state.Run;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;

/** D17: Alle Drops einer Session zusammengefasst – Menge, Anzahl Drops, Wert. */
public final class SessionLoot {
	public enum Sort { VALUE, COUNT, RARITY }

	public record Row(String item, long amount, int drops, double value, double chancePercent) {
	}

	private SessionLoot() {
	}

	public static List<Row> table(List<Run> runs, Function<String, OptionalDouble> price, Sort sort) {
		Map<String, long[]> agg = new LinkedHashMap<>();   // [amount, drops]
		for (Run r : runs) {
			for (Run.Drop d : r.drops()) {
				long[] a = agg.computeIfAbsent(d.item(), k -> new long[2]);
				a[0] += Math.max(1, d.amount());
				a[1]++;
			}
		}
		List<Row> rows = new ArrayList<>();
		agg.forEach((item, a) -> {
			OptionalDouble p = price.apply(item);
			double chance = DropTable.find(item).map(DropTable.BlazeDrop::chancePercentT4).orElse(0.0);
			rows.add(new Row(item, a[0], (int) a[1], p.isPresent() ? p.getAsDouble() * a[0] : 0, chance));
		});
		Comparator<Row> c = switch (sort) {
			case VALUE -> Comparator.comparingDouble(Row::value).reversed();
			case COUNT -> Comparator.comparingLong(Row::amount).reversed();
			// seltenste zuerst; Drops ohne bekannte Chance (0) ans Ende
			case RARITY -> Comparator.comparingDouble((Row r) -> r.chancePercent() <= 0 ? Double.MAX_VALUE : r.chancePercent());
		};
		rows.sort(c.thenComparing(Row::item));
		return rows;
	}

	/** K22: Tabelle aus Stückzahlen je Item (z. B. alle Runs), nach Wert sortiert. */
	public static List<Row> fromAmounts(Map<String, Long> amounts, Function<String, OptionalDouble> price) {
		List<Row> rows = new ArrayList<>();
		if (amounts == null) return rows;
		amounts.forEach((item, n) -> {
			OptionalDouble p = price.apply(item);
			double chance = DropTable.find(item).map(DropTable.BlazeDrop::chancePercentT4).orElse(0.0);
			rows.add(new Row(item, n, 0, p.isPresent() ? p.getAsDouble() * n : 0, chance));
		});
		rows.sort(Comparator.comparingDouble(Row::value).reversed().thenComparing(Row::item));
		return rows;
	}

	public static double total(List<Row> rows) {
		double s = 0;
		for (Row r : rows) s += r.value();
		return s;
	}
}
