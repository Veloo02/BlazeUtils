package dev.blazeutils.core.loot;

import dev.blazeutils.core.model.Tier;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.function.Function;

/**
 * D2: Profit der Session, bei jedem Preis-Update mit den aktuellen Preisen neu gerechnet
 * (Bazaar Sell Offer bzw. Lowest BIN). Merkt sich dafür die Drops jedes Kills.
 */
public final class SessionProfit {
	/**
	 * Ein Kill: Drops, Tier, Questkosten (-1 = Standard), Ø Magic Find (-1 = unbekannt), seltener Drop dabei.
	 * {@code failed} = Quest gescheitert (Tod/Zeit): Questkosten + Drops vor dem Tod zählen, keine Derelict-Schätzung
	 * (Nutzerwunsch 0.3.24 – Boss nicht besiegt, also keine Boss-Drops).
	 */
	public record Kill(Tier tier, List<ProfitCalc.Item> drops, long questCost, double magicFind, boolean rare, boolean failed) {
		public Kill(Tier tier, List<ProfitCalc.Item> drops, long questCost, double magicFind, boolean rare) {
			this(tier, drops, questCost, magicFind, rare, false);
		}
	}

	private final List<Kill> kills = new ArrayList<>();

	public void add(Kill k) {
		kills.add(k);
	}

	/** Kill nachträglich ersetzen (Drop-Zeile kam erst nach der Auswertung). */
	public void set(int index, Kill k) {
		if (index >= 0 && index < kills.size()) kills.set(index, k);
	}

	public void clear() {
		kills.clear();
	}

	public List<Kill> kills() {
		return List.copyOf(kills);
	}

	public void restore(List<Kill> copy) {
		kills.clear();
		kills.addAll(copy);
	}

	public int size() {
		return kills.size();
	}

	/** Profit eines Kills mit den übergebenen Preisen. */
	public static double profit(Kill k, Function<String, OptionalDouble> price, double taxPercent, boolean derelict) {
		return ProfitCalc.run(k.tier(), k.drops(), price, taxPercent, k.questCost(), k.magicFind(), derelict && !k.failed()).profit();
	}

	/** Kumulierter Profit nach jedem Kill (letzter Wert = Session-Profit). */
	public List<Double> curve(Function<String, OptionalDouble> price, double taxPercent, boolean derelict) {
		List<Double> out = new ArrayList<>(kills.size());
		double sum = 0;
		for (Kill k : kills) {
			sum += profit(k, price, taxPercent, derelict);
			out.add(sum);
		}
		return out;
	}

	public double total(Function<String, OptionalDouble> price, double taxPercent, boolean derelict) {
		List<Double> c = curve(price, taxPercent, derelict);
		return c.isEmpty() ? 0 : c.get(c.size() - 1);
	}

	/** Profit pro Stunde aktiver Zeit, NaN unter 1 Minute. */
	public static double perHour(double profit, long activeMs) {
		return activeMs < 60_000 ? Double.NaN : profit * 3_600_000.0 / activeMs;
	}
}
