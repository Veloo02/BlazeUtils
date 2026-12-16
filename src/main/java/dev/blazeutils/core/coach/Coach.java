package dev.blazeutils.core.coach;

import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.splits.SplitRecords;

import java.util.ArrayList;
import java.util.List;

/**
 * Fehler-Coach (M6): bis zu zwei konkrete, regelbasierte Hinweise nach einem Run.
 * Jede Regel = Bedingung → Text. Neue Regeln einfach unten ergänzen.
 */
public final class Coach {
	/** Daten eines abgeschlossenen Runs, die der Coach braucht. */
	public record RunFacts(Tier tier, long[] segmentEnds, int wrongHits, int reducedHits, boolean lag, double averageWrongHits,
						   long[] bestSegments, long idleBeforeMs) {
	}

	private Coach() {
	}

	public static List<String> tips(RunFacts f) {
		List<String> tips = new ArrayList<>();
		if (f.tier() == null) return tips;
		long[] d = SplitRecords.durations(f.segmentEnds());
		List<String> names = f.tier().segmentNames();

		// Regel 1: viele falsche Treffer
		if (f.wrongHits() >= 5 && (Double.isNaN(f.averageWrongHits()) || f.wrongHits() > f.averageWrongHits() * 1.3)) {
			tips.add(f.wrongHits() + " wrong hits – switch your dagger when the preview \"then …\" lights up (≤ 2 hits).");
		}
		// Regel 2: Abschnitt deutlich langsamer als der Bestwert
		int worst = -1;
		double worstRatio = 1.25;
		for (int i = 1; i < d.length && i < names.size(); i++) {
			if (d[i] <= 0 || i >= f.bestSegments().length || f.bestSegments()[i] <= 0) continue;
			double ratio = (double) d[i] / f.bestSegments()[i];
			if (ratio > worstRatio) {
				worstRatio = ratio;
				worst = i;
			}
		}
		if (worst >= 0) {
			String name = names.get(worst);
			long lost = d[worst] - f.bestSegments()[worst];
			String hint = name.startsWith("Demons") ? "Quazii first, then Typhoeus – and watch for IMMUNE" : "keep an eye on the attunement and keep hitting";
			tips.add(name + " was " + Math.round(lost / 1000.0) + " s slower than your best – " + hint + ".");
		}
		// Regel 3: lange Spawnphase
		if (d.length > 0 && d[0] > 0 && f.bestSegments().length > 0 && f.bestSegments()[0] > 0 && d[0] > f.bestSegments()[0] * 1.5) {
			tips.add("Spawn phase took long – grind in the Stronghold or Smoldering Tomb with more Blazes.");
		}
		// Regel 4: viel Leerlauf vor dem Run
		if (f.idleBeforeMs() > 30_000) {
			tips.add(Math.round(f.idleBeforeMs() / 1000.0) + " s between kill and new quest – Auto-Slayer or restarting faster saves time.");
		}
		if (f.lag()) tips.add("The server lagged – this run doesn't count as a PB.");
		return tips.size() > 2 ? tips.subList(0, 2) : tips;
	}
}
