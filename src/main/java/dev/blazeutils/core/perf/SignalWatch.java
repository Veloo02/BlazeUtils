package dev.blazeutils.core.perf;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * P8 Robust gegen Hypixel-Änderungen: zählt je Signal, wie viele getötete Bosse hintereinander es NICHT gesehen wurde.
 * Ab {@link #THRESHOLD} meldet es sich einmal: „Hypixel hat vermutlich etwas geändert – /blazeutils dump schicken“.
 * Gson-tauglich (öffentliche Felder), wird in runs.json mitgespeichert.
 */
public final class SignalWatch {
	public static final int THRESHOLD = 20;

	/** Signal → Runs in Folge ohne Treffer. */
	public Map<String, Integer> misses = new LinkedHashMap<>();

	/**
	 * Nach einem getöteten Boss aufrufen.
	 *
	 * @param expected Signale, die in diesem Run hätten auftauchen müssen
	 * @param seen     Signale, die tatsächlich erkannt wurden
	 * @return Signale, die genau jetzt die Schwelle erreichen (einmalige Warnung)
	 */
	public List<String> afterRun(Collection<String> expected, Collection<String> seen) {
		List<String> alert = new ArrayList<>();
		for (String s : expected) {
			if (seen.contains(s)) {
				misses.remove(s);
			} else {
				int n = misses.merge(s, 1, Integer::sum);
				if (n == THRESHOLD) alert.add(s);
			}
		}
		return alert;
	}

	public int misses(String signal) {
		return misses.getOrDefault(signal, 0);
	}
}
