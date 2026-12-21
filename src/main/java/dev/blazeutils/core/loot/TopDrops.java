package dev.blazeutils.core.loot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;

/** 0.3.29: Top-Items nach Wert für den Hover über „Profit“ im Session-Panel. */
public final class TopDrops {
	public record Entry(String name, long amount, double value) {
	}

	private TopDrops() {
	}

	/**
	 * @param amounts Item → Stückzahl
	 * @param fixedValues Item → Wert zum Drop-Zeitpunkt (fehlt ein Eintrag, wird mit {@code price} geschätzt)
	 */
	public static List<Entry> top(Map<String, Long> amounts, Map<String, Double> fixedValues,
			Function<String, OptionalDouble> price, double taxPercent, int n) {
		double factor = 1 - Math.max(0, taxPercent) / 100.0;
		List<Entry> out = new ArrayList<>();
		for (var e : amounts.entrySet()) {
			if (e.getValue() <= 0) continue;
			Double v = fixedValues == null ? null : fixedValues.get(e.getKey());
			if (v == null) {
				OptionalDouble p = price.apply(e.getKey());
				v = p.isPresent() ? p.getAsDouble() * e.getValue() * factor : 0;
			}
			out.add(new Entry(e.getKey(), e.getValue(), v));
		}
		out.sort(Comparator.comparingDouble(Entry::value).reversed().thenComparing(Entry::name));
		return out.size() > n ? List.copyOf(out.subList(0, n)) : out;
	}
}
