package dev.blazeutils.core.stats;

import dev.blazeutils.core.state.Run;

/**
 * C41: Zähler einer Stufe eines Slayers, gespeichert in {@link AllTime#tiers}. Zählt nur Quests, die die Mod von Anfang an gesehen hat
 * (sonst fehlt Zeit und der Profit pro Stunde sähe zu gut aus). Wird mit Gson gespeichert – deshalb nur öffentliche Felder mit Standardwerten.
 */
public final class TierStats {
	public int kills;
	public int fails;
	/** Quest-Start bis Ende, Kills und Fails. */
	public long questMillis;
	public long slayerXp;
	public double profit;
	/** Zeit der Quests, deren Profit bekannt ist. */
	public long profitMillis;

	/** C42: schnellste Zeiten dieser Stufe, -1 = noch keine. Die Blaze-Rekorde stehen in {@code SplitRecords}. */
	public long bestSpawnMs = -1;
	public long bestKillMs = -1;
	public long bestTotalMs = -1;

	/** C42: Zeiten eines Runs einrechnen, soweit sie genau genug sind. @return true bei neuer bester Gesamtzeit */
	public boolean offer(Run run, boolean ignoreLag) {
		if (!run.killTimeExact() || (ignoreLag && run.lag())) return false;
		boolean all = run.questTimeExact();
		return offerTimes(all ? run.spawnMs() : -1, run.killMs(), all ? run.totalMs() : -1);
	}

	/** Werte ≤ 0 sind unbekannt und zählen nicht. @return true bei neuer bester Gesamtzeit */
	public boolean offerTimes(long spawnMs, long killMs, long totalMs) {
		long before = bestTotalMs;
		bestSpawnMs = faster(bestSpawnMs, spawnMs);
		bestKillMs = faster(bestKillMs, killMs);
		bestTotalMs = faster(bestTotalMs, totalMs);
		return bestTotalMs != before;
	}

	private static long faster(long best, long ms) {
		return ms > 0 && (best < 0 || ms < best) ? ms : best;
	}

	public boolean hasBest() {
		return bestSpawnMs > 0 || bestKillMs > 0 || bestTotalMs > 0;
	}

	/** @return stellt die Rekorde wieder her; inzwischen schnellere bleiben */
	Runnable clearBest() {
		long spawn = bestSpawnMs, kill = bestKillMs, total = bestTotalMs;
		bestSpawnMs = bestKillMs = bestTotalMs = -1;
		return () -> offerTimes(spawn, kill, total);
	}

	/** @param profit NaN = unbekannt (Preise fehlten oder Profit aus) */
	public void record(boolean killed, long questMs, double profit, int slayerXp) {
		long ms = Math.max(0, questMs);
		if (killed) {
			kills++;
			this.slayerXp += Math.max(0, slayerXp);
		} else {
			fails++;
		}
		questMillis += ms;
		if (!Double.isNaN(profit)) {
			this.profit += profit;
			profitMillis += ms;
		}
	}
}
