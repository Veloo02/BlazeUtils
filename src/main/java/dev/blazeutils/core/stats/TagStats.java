package dev.blazeutils.core.stats;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** C22: Ø Kill-Zeit je Setup-Tag für ein Tier → „mit Phoenix 6 s schneller“. */
public final class TagStats {
	public static final int MIN_RUNS = 3;

	public record Row(String tag, int runs, long meanMs, long deltaMs) {
	}

	private TagStats() {
	}

	/** Zeilen je Tag (inkl. „ohne Tag“), delta gegen den Ø aller Kills dieses Tiers. Nur Tags mit ≥ MIN_RUNS. */
	public static List<Row> of(List<RunFacts> runs, String tier) {
		Map<String, long[]> acc = new LinkedHashMap<>();
		long sum = 0;
		int n = 0;
		for (RunFacts r : runs) {
			if (!r.killed() || r.totalMs() <= 0 || !tier.equals(r.tier())) continue;
			long[] a = acc.computeIfAbsent(r.tag().isBlank() ? "ohne Tag" : r.tag(), k -> new long[2]);
			a[0] += r.totalMs();
			a[1]++;
			sum += r.totalMs();
			n++;
		}
		List<Row> out = new ArrayList<>();
		if (n == 0) return out;
		long mean = sum / n;
		acc.forEach((tag, a) -> {
			if (a[1] >= MIN_RUNS) out.add(new Row(tag, (int) a[1], a[0] / a[1], a[0] / a[1] - mean));
		});
		out.sort(java.util.Comparator.comparingLong(Row::meanMs));
		return out;
	}

	/** Tags normalisieren: trimmen, max. 20 Zeichen, „-“/„aus“ = kein Tag. */
	public static String clean(String raw) {
		if (raw == null) return "";
		String t = raw.trim();
		if (t.equals("-") || t.equalsIgnoreCase("aus") || t.equalsIgnoreCase("off")) return "";
		return t.length() > 20 ? t.substring(0, 20) : t;
	}
}
