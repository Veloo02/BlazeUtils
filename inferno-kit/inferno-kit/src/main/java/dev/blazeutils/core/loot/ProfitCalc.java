package dev.blazeutils.core.loot;

import dev.blazeutils.core.model.Tier;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;

/**
 * Profit pro Run (D2, K8, K9): Wert der Drops (nach Gebühr) + geschätzte Derelict Ashe − Questkosten.
 * Preise kommen von außen (Anzeigename → Coins), damit die Rechnung ohne Netzwerk testbar ist.
 */
public final class ProfitCalc {
	/** Ø Derelict Ashe pro Boss (Wiki-Spannen: T1 8–16, T2 16–32, T3 32–64, T4 64–96). */
	public static final Map<Tier, Double> DERELICT_AVG = Map.of(Tier.I, 12.0, Tier.II, 24.0, Tier.III, 48.0, Tier.IV, 80.0);

	public record Item(String name, long amount) {
	}

	public record Result(double dropValue, double derelictValue, double cost, int unpriced) {
		public double profit() {
			return dropValue + derelictValue - cost;
		}
	}

	private ProfitCalc() {
	}

	/**
	 * @param price          Anzeigename → Preis pro Stück (leer = unbekannt)
	 * @param taxPercent     Verkaufsgebühr in Prozent (z. B. 1.25)
	 * @param questCost      tatsächliche Kosten (Auto-Slayer-Abbuchung) oder -1 → Tier-Standard
	 * @param magicFind      Ø Magic Find in Prozent (für garantierte Drops seit SkyBlock 0.27.3), -1 = unbekannt
	 */
	public static Result run(Tier tier, List<Item> drops, Function<String, OptionalDouble> price, double taxPercent,
							 long questCost, double magicFind, boolean includeDerelict) {
		double factor = 1 - Math.max(0, taxPercent) / 100.0;
		double value = 0;
		int unpriced = 0;
		for (Item it : drops) {
			OptionalDouble p = price.apply(it.name());
			if (p.isPresent()) value += p.getAsDouble() * Math.max(1, it.amount()) * factor;
			else unpriced++;
		}
		double derelict = 0;
		if (includeDerelict && tier != null) {
			OptionalDouble p = price.apply("Derelict Ashe");
			if (p.isPresent()) {
				double mf = magicFind > 0 ? 1 + magicFind / 100.0 : 1;
				derelict = DERELICT_AVG.getOrDefault(tier, 0.0) * mf * p.getAsDouble() * factor;
			}
		}
		double cost = questCost >= 0 ? questCost : tier == null ? 0 : tier.questCost;
		return new Result(value, derelict, cost, unpriced);
	}
}
