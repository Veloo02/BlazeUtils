package dev.blazeutils.core.stats;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * L11: Zähler seit Installation. Anders als die Run-Historie (max. 500 Einträge) wird hier nie etwas gelöscht.
 * Wird mit Gson gespeichert – deshalb nur öffentliche Felder mit Standardwerten.
 */
public final class AllTime {
	public long sinceMillis;
	public Map<String, Integer> kills = new LinkedHashMap<>();
	public Map<String, Integer> fails = new LinkedHashMap<>();
	/** Zeit vom Boss-Spawn bis zum Ende, summiert. */
	public long fightMillis;
	/** Zeit vom Quest-Start bis zum Ende, summiert. */
	public long questMillis;
	public double profit;
	public long slayerXp;
	public int drops;
	public int deaths;
	public int pillarsDestroyed;
	public int pillarsExploded;
	public int wrongHits;
	/** L3: wie oft welches Item gedroppt ist (für „HCAD droppen“). */
	public Map<String, Integer> dropItems = new LinkedHashMap<>();

	public void recordDrop(String item) {
		if (item == null || item.isBlank()) return;
		if (dropItems == null) dropItems = new LinkedHashMap<>();
		dropItems.merge(item.strip(), 1, Integer::sum);
	}

	public void record(String tier, boolean killed, long questMs, long fightMs, double profit, int slayerXp,
			int drops, int deaths, int pillarsDestroyed, int pillarsExploded, int wrongHits, long now) {
		if (sinceMillis <= 0) sinceMillis = now;
		String t = tier == null ? "?" : tier;
		if (killed) kills.merge(t, 1, Integer::sum);
		else fails.merge(t, 1, Integer::sum);
		questMillis += Math.max(0, questMs);
		fightMillis += Math.max(0, fightMs);
		if (!Double.isNaN(profit)) this.profit += profit;
		if (killed) this.slayerXp += Math.max(0, slayerXp);
		this.drops += Math.max(0, drops);
		this.deaths += Math.max(0, deaths);
		this.pillarsDestroyed += Math.max(0, pillarsDestroyed);
		this.pillarsExploded += Math.max(0, pillarsExploded);
		this.wrongHits += Math.max(0, wrongHits);
	}

	public int totalKills() {
		int n = 0;
		for (int v : kills.values()) n += v;
		return n;
	}

	public int totalFails() {
		int n = 0;
		for (int v : fails.values()) n += v;
		return n;
	}

	/** Anteil getöteter Bosse 0..1, NaN ohne Runs. */
	public double killRate() {
		int all = totalKills() + totalFails();
		return all == 0 ? Double.NaN : totalKills() / (double) all;
	}
}
