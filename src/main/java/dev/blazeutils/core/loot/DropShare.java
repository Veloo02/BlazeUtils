package dev.blazeutils.core.loot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;

/**
 * K21: Welcher Drop bringt wie viel? Anteil jedes Items am Gesamtwert aller Drops (aktuelle Preise, ohne Gebühr).
 * Eingabe sind die Drop-Texte der Historie („2x Archfiend Dice“).
 */
public final class DropShare {
	/** item, Menge, Wert (Coins), Anteil in Prozent. */
	public record Row(String item, long amount, double value, double percent) {
	}

	private DropShare() {
	}

	/** Zeilen nach Wert absteigend; Items ohne Preis fallen weg. Höchstens {@code limit} Zeilen. */
	public static List<Row> of(Iterable<String> drops, Function<String, OptionalDouble> price, int limit) {
		Map<String, Long> amounts = new LinkedHashMap<>();
		for (String d : drops) {
			long amount = 1;
			String name = d.trim();
			int i = name.indexOf("x ");
			if (i > 0 && name.substring(0, i).chars().allMatch(Character::isDigit)) {
				amount = Long.parseLong(name.substring(0, i));
				name = name.substring(i + 2).trim();
			}
			if (!name.isEmpty()) amounts.merge(name, amount, Long::sum);
		}
		List<Row> rows = new ArrayList<>();
		double total = 0;
		for (var e : amounts.entrySet()) {
			OptionalDouble p = price.apply(e.getKey());
			if (p.isEmpty() || p.getAsDouble() <= 0) continue;
			double v = p.getAsDouble() * e.getValue();
			total += v;
			rows.add(new Row(e.getKey(), e.getValue(), v, 0));
		}
		final double sum = total;
		return rows.stream()
				.sorted((a, b) -> Double.compare(b.value(), a.value()))
				.limit(Math.max(0, limit))
				.map(r -> new Row(r.item(), r.amount(), r.value(), sum > 0 ? r.value() * 100 / sum : 0))
				.toList();
	}

	/** Balken aus █ für den Anteil (10 Zeichen = 100 %), mindestens ein ▏ bei > 0. */
	public static String bar(double percent) {
		int n = (int) Math.round(Math.max(0, Math.min(100, percent)) / 10);
		return n == 0 && percent > 0 ? "▏" : "█".repeat(n);
	}
}
