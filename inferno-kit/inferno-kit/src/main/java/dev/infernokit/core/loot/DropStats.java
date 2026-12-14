package dev.infernokit.core.loot;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Drop-Log-Auswertung (D1): pro Item Anzahl und „Bosse seit dem letzten Drop“ (Trockenphase).
 * Eingabe: Bosse in zeitlicher Reihenfolge, je Boss die Namen der gedroppten Items.
 */
public final class DropStats {
	public record ItemStat(String item, int count, int bossesSinceLast, double expectedInterval) {
		/** Wie viel länger als erwartet ist die Trockenphase (1 = genau erwartet)? NaN ohne Erwartung. */
		public double dryRatio() {
			return Double.isInfinite(expectedInterval) || expectedInterval <= 0 ? Double.NaN : bossesSinceLast / expectedInterval;
		}
	}

	private DropStats() {
	}

	/**
	 * Glücks-Index (D7) für seltene Drops (Chance ≤ {@code maxChancePercent}): tatsächliche / erwartete Anzahl.
	 * Nur sinnvoll mit T4-Bossen, weil die Tabelle T4-Chancen enthält. NaN, wenn nichts zu erwarten war.
	 */
	public static double luckIndex(Map<String, ItemStat> stats, int bosses, double maxChancePercent) {
		double expected = 0;
		long actual = 0;
		for (DropTable.BlazeDrop d : DropTable.DROPS) {
			if (d.spawnPhase() || d.chancePercentT4() <= 0 || d.chancePercentT4() > maxChancePercent) continue;
			expected += LuckMath.expected(d.chancePercentT4() / 100.0, bosses);
			ItemStat st = stats.get(d.name());
			if (st != null) actual += st.count();
		}
		return LuckMath.luckIndex(actual, expected);
	}

	/**
	 * @param dropsPerBoss älteste zuerst; jeder Eintrag = Itemnamen eines getöteten Bosses
	 * @return Statistik für alle Items der Drop-Tabelle (auch nie gedroppte) plus unbekannte gesehene Items
	 */
	public static Map<String, ItemStat> compute(List<List<String>> dropsPerBoss) {
		Map<String, int[]> raw = new LinkedHashMap<>(); // name → {count, lastIndex}
		for (DropTable.BlazeDrop d : DropTable.DROPS) {
			if (d.chancePercentT4() < 100) raw.put(d.name(), new int[]{0, -1});
		}
		for (int i = 0; i < dropsPerBoss.size(); i++) {
			for (String item : dropsPerBoss.get(i)) {
				String key = DropTable.find(item).map(DropTable.BlazeDrop::name).orElse(item);
				int[] v = raw.computeIfAbsent(key, k -> new int[]{0, -1});
				v[0]++;
				v[1] = i;
			}
		}
		int n = dropsPerBoss.size();
		Map<String, ItemStat> out = new LinkedHashMap<>();
		raw.forEach((name, v) -> {
			double interval = DropTable.find(name).map(DropTable.BlazeDrop::expectedInterval).orElse(Double.POSITIVE_INFINITY);
			int since = v[1] < 0 ? n : n - 1 - v[1];
			out.put(name, new ItemStat(name, v[0], since, interval));
		});
		return out;
	}
}
