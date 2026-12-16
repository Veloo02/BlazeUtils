package dev.blazeutils.core.stats;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** H3: Spawnzeiten je Gebiet (Smoldering Tomb, Stronghold, Wasteland …) vergleichen. */
public final class AreaCompare {
	/** Mindestanzahl Runs je Gebiet, damit es in den Vergleich kommt. */
	public static final int MIN_RUNS = 3;

	public record Row(String area, int runs, long avgSpawnMs) {
	}

	private AreaCompare() {
	}

	/** Eingabe: (Gebiet, Spawnzeit ms) je Run; leere Gebiete/negative Zeiten fallen raus. Schnellstes zuerst. */
	public static List<Row> rows(List<Map.Entry<String, Long>> spawns) {
		Map<String, long[]> acc = new LinkedHashMap<>();
		for (var e : spawns) {
			if (e.getKey() == null || e.getKey().isBlank() || e.getValue() == null || e.getValue() <= 0) continue;
			long[] a = acc.computeIfAbsent(e.getKey(), k -> new long[2]);
			a[0]++;
			a[1] += e.getValue();
		}
		List<Row> out = new ArrayList<>();
		acc.forEach((k, a) -> {
			if (a[0] >= MIN_RUNS) out.add(new Row(k, (int) a[0], a[1] / a[0]));
		});
		out.sort((x, y) -> Long.compare(x.avgSpawnMs(), y.avgSpawnMs()));
		return out;
	}

	/** „Im Stronghold 12 % schneller als im Smoldering Tomb“ – schnellstes gegen langsamstes; leer bei < 2 Gebieten. */
	public static String summary(List<Row> rows) {
		if (rows.size() < 2) return "";
		Row fast = rows.get(0), slow = rows.get(rows.size() - 1);
		long pct = Math.round((1 - (double) fast.avgSpawnMs() / slow.avgSpawnMs()) * 100);
		if (pct <= 0) return "";
		return "In the " + fast.area() + " " + pct + " % faster than in " + slow.area();
	}
}
