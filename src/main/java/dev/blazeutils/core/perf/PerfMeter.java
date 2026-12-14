package dev.blazeutils.core.perf;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** R8: gleitender Mittelwert (µs) je Messpunkt, z. B. pro HUD-Element und Frame. */
public final class PerfMeter {
	public static final double ALPHA = 0.05;
	private final Map<String, double[]> avg = new LinkedHashMap<>();

	public void record(String key, long micros) {
		double[] a = avg.computeIfAbsent(key, k -> new double[]{micros, micros});
		a[0] += (micros - a[0]) * ALPHA;
		a[1] = Math.max(a[1] * 0.999, micros); // langsam abklingendes Maximum
	}

	public double mean(String key) {
		double[] a = avg.get(key);
		return a == null ? Double.NaN : a[0];
	}

	public double peak(String key) {
		double[] a = avg.get(key);
		return a == null ? Double.NaN : a[1];
	}

	/** Die teuersten Schlüssel (nach Mittelwert), ohne {@code exclude}. */
	public List<String> top(int n, String exclude) {
		List<String> keys = new ArrayList<>(avg.keySet());
		keys.remove(exclude);
		keys.sort((x, y) -> Double.compare(avg.get(y)[0], avg.get(x)[0]));
		return keys.subList(0, Math.min(n, keys.size()));
	}

	public void clear() {
		avg.clear();
	}
}
