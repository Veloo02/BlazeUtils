package dev.blazeutils.core.loot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;

/**
 * K22: Profit-Tracker (Session oder gesamt) im Stil der bekannten Slayer-Tracker:
 * Items mit Menge und Wert, Spawnkosten, Bosse, Profit. Reines Java, Preise von außen.
 */
public final class ProfitTracker {
	public record Line(String item, long amount, double value) {
	}

	/** @param unpriced Anzahl Items ohne Preis */
	public record View(List<Line> lines, double dropValue, double spawnCost, int kills, int unpriced) {
		public double profit() {
			return dropValue - spawnCost;
		}

		/** Profit pro Stunde, NaN unter einer Minute Laufzeit. */
		public double perHour(long uptimeMs) {
			return uptimeMs < 60_000 ? Double.NaN : profit() * 3_600_000.0 / uptimeMs;
		}
	}

	private ProfitTracker() {
	}

	public static View build(Map<String, Long> amounts, int kills, double spawnCost, Function<String, OptionalDouble> price, double taxPercent) {
		double factor = 1 - Math.max(0, taxPercent) / 100.0;
		List<Line> lines = new ArrayList<>();
		double total = 0;
		int unpriced = 0;
		if (amounts != null) {
			for (var e : amounts.entrySet()) {
				long n = Math.max(1, e.getValue());
				OptionalDouble p = price.apply(e.getKey());
				double v = p.isPresent() ? p.getAsDouble() * n * factor : 0;
				if (p.isEmpty()) unpriced++;
				total += v;
				lines.add(new Line(e.getKey(), n, v));
			}
		}
		lines.sort(Comparator.comparingDouble(Line::value).reversed().thenComparing(Comparator.comparingLong(Line::amount).reversed()));
		return new View(lines, total, Math.max(0, spawnCost), kills, unpriced);
	}
}
