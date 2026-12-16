package dev.blazeutils.core.stats;

import dev.blazeutils.core.loot.DropTable;
import dev.blazeutils.core.model.Tier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;

/** Auswertungen über die Run-Historie: C25 Fail-Analyse, C29 Dämonenphasen, K7 Tier-Vergleich, D6 Erwartungswert. */
public final class RunAnalytics {
	private RunAnalytics() {
	}

	/** Minimale Sicht auf einen gespeicherten Run (entkoppelt von der Config-Klasse). */
	public record Entry(String tier, String outcome, String reason, long[] segmentEnds, Double profit) {
	}

	// ------------------------------------------------------------ C25

	public static final List<String> FAIL_REASONS = List.of("Time limit", "Death", "Failed", "Cancelled", "Lobby change", "New quest", "Left", "Unknown");

	/** Gründe aus alten Versionen stehen noch auf Deutsch in runs.json – beide Sprachen erkennen. */
	private static boolean has(String r, String en, String de) {
		return r.contains(en) || r.contains(de);
	}

	public static String failReason(Entry e) {
		String r = e.reason() == null ? "" : e.reason();
		return switch (e.outcome()) {
			case "FAILED" -> has(r, "Time limit", "Zeitlimit") ? "Time limit" : has(r, "Death", "Tod") ? "Death" : "Failed";
			case "CANCELLED" -> "Cancelled";
			case "ABORTED" -> r.contains("Lobby") ? "Lobby change" : has(r, "new quest", "neue Quest") ? "New quest"
					: has(r, "left", "verlassen") ? "Left" : "Unknown";
			default -> null;
		};
	}

	/** Anzahl je Grund (feste Reihenfolge, nur Gründe > 0). */
	public static Map<String, Integer> failReasons(List<Entry> entries, String tierOrNull) {
		Map<String, Integer> out = new LinkedHashMap<>();
		for (String r : FAIL_REASONS) out.put(r, 0);
		for (Entry e : entries) {
			if (tierOrNull != null && !tierOrNull.equals(e.tier())) continue;
			String r = failReason(e);
			if (r != null) out.merge(r, 1, Integer::sum);
		}
		out.values().removeIf(v -> v == 0);
		return out;
	}

	public static double failRate(List<Entry> entries, String tier) {
		int all = 0, bad = 0;
		for (Entry e : entries) {
			if (!tier.equals(e.tier())) continue;
			all++;
			if (!"KILLED".equals(e.outcome())) bad++;
		}
		return all == 0 ? Double.NaN : bad / (double) all;
	}

	// ------------------------------------------------------------ C29

	public record PhaseStats(int n, long avgMs, long bestMs, long stdDevMs) {
	}

	/** Dauer des Abschnitts {@code idx} (z. B. 2 = Dämonen 1, 4 = Dämonen 2) über alle Runs eines Tiers. */
	public static PhaseStats segmentStats(List<Entry> entries, String tier, int idx) {
		List<Long> d = new ArrayList<>();
		for (Entry e : entries) {
			long[] s = e.segmentEnds();
			if (!tier.equals(e.tier()) || s == null || idx <= 0 || idx >= s.length || s[idx] < 0 || s[idx - 1] < 0) continue;
			long v = s[idx] - s[idx - 1];
			if (v > 0 && v <= 120_000) d.add(v);
		}
		if (d.isEmpty()) return new PhaseStats(0, -1, -1, -1);
		long sum = 0, best = Long.MAX_VALUE;
		for (long v : d) {
			sum += v;
			best = Math.min(best, v);
		}
		double avg = sum / (double) d.size();
		double var = 0;
		for (long v : d) var += (v - avg) * (v - avg);
		return new PhaseStats(d.size(), Math.round(avg), best, Math.round(Math.sqrt(var / d.size())));
	}

	// ------------------------------------------------------------ K7

	public record TierRates(Tier tier, int kills, long avgCycleMs, double xpPerHour, double profitPerHour, boolean hasProfit) {
	}

	/**
	 * Raten je Tier aus getöteten Bossen. Zyklus = Quest-Start → Kill (letztes Segment-Ende) + {@code overheadMs}
	 * (Quest neu holen, laufen). Profit/h nur aus Runs mit gespeichertem Profit.
	 */
	public static List<TierRates> tierRates(List<Entry> entries, long overheadMs) {
		List<TierRates> out = new ArrayList<>();
		for (Tier t : Tier.values()) {
			int n = 0, np = 0;
			long cycle = 0;
			double profit = 0;
			for (Entry e : entries) {
				if (!t.name().equals(e.tier()) || !"KILLED".equals(e.outcome())) continue;
				long[] s = e.segmentEnds();
				if (s == null || s.length == 0 || s[s.length - 1] <= 0) continue;
				n++;
				cycle += s[s.length - 1];
				if (e.profit() != null) {
					np++;
					profit += e.profit();
				}
			}
			if (n == 0) continue;
			long avg = cycle / n + Math.max(0, overheadMs);
			double perHour = 3_600_000.0 / avg;
			out.add(new TierRates(t, n, avg, t.slayerXp * perHour, np == 0 ? 0 : profit / np * perHour, np > 0));
		}
		return out;
	}

	// ------------------------------------------------------------ D6

	/**
	 * Erwartungswert seltener Drops pro T4-Boss: Σ Chance × Preis (Menge 1).
	 * Häufige Drops (Chance 0 = Menge variiert) bleiben außen vor – die stehen im echten Profit.
	 */
	public static double expectedRareValueT4(Function<String, OptionalDouble> price) {
		double sum = 0;
		for (DropTable.BlazeDrop d : DropTable.DROPS) {
			if (d.chancePercentT4() <= 0) continue;
			OptionalDouble p = price.apply(d.name());
			if (p.isPresent()) sum += d.chancePercentT4() / 100.0 * p.getAsDouble();
		}
		return sum;
	}
}
