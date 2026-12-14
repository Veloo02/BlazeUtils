package dev.blazeutils.core.loot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** K4: lokaler Preisverlauf (höchstens ein Wert je 30 min, 14 Tage) und Trend gegen „vor 24 h“. Gson-tauglich. */
public final class PriceHistory {
	public static final long STEP_MS = 30 * 60_000L;
	public static final long KEEP_MS = 14 * 24 * 3_600_000L;
	public static final long DAY_MS = 24 * 3_600_000L;

	/** Item → Liste [Zeit, Preis]. */
	public Map<String, List<double[]>> items = new LinkedHashMap<>();

	/** @return true, wenn ein Wert gespeichert wurde */
	public boolean record(String item, double price, long nowMillis) {
		if (price <= 0 || item == null) return false;
		List<double[]> l = items.computeIfAbsent(item, k -> new ArrayList<>());
		if (!l.isEmpty() && nowMillis - (long) l.get(l.size() - 1)[0] < STEP_MS) return false;
		l.add(new double[]{nowMillis, price});
		l.removeIf(p -> nowMillis - (long) p[0] > KEEP_MS);
		return true;
	}

	/** Prozentänderung gegen den Wert, der am nächsten an „vor 24 h“ liegt (mind. 12 h alt), NaN ohne Daten. */
	public double changePercent(String item, double current, long nowMillis) {
		List<double[]> l = items.get(item);
		if (l == null || l.isEmpty() || current <= 0) return Double.NaN;
		double[] best = null;
		for (double[] p : l) {
			long age = nowMillis - (long) p[0];
			if (age < DAY_MS / 2) continue;
			if (best == null || Math.abs(age - DAY_MS) < Math.abs(nowMillis - (long) best[0] - DAY_MS)) best = p;
		}
		if (best == null || best[1] <= 0) return Double.NaN;
		return (current - best[1]) / best[1] * 100.0;
	}

	/** Preise (älteste zuerst) für ein Mini-Diagramm. */
	public List<Double> values(String item) {
		List<Double> out = new ArrayList<>();
		List<double[]> l = items.get(item);
		if (l != null) for (double[] p : l) out.add(p[1]);
		return out;
	}

	/** „▲ 4 %“ / „▼ 12 %“ / „= 0 %“, leer ohne Daten. */
	public static String arrow(double change) {
		if (Double.isNaN(change)) return "";
		long r = Math.round(change);
		return (Math.abs(change) < 0.5 ? "= " : change > 0 ? "▲ " : "▼ ") + Math.abs(r) + " %";
	}
}
