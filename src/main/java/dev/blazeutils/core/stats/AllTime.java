package dev.blazeutils.core.stats;

import dev.blazeutils.core.state.Run;

import java.util.LinkedHashMap;
import java.util.List;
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

	/** H6: Minibosses je Typ (Spawn-Meldungen) und gemessene Kampfzeiten. */
	public Map<String, Integer> minibosses = new LinkedHashMap<>();
	public Map<String, Long> minibossMs = new LinkedHashMap<>();
	public Map<String, Integer> minibossTimed = new LinkedHashMap<>();

	/** C41: dieselben Zähler je Stufe, Schlüssel wie in {@link #kills}. Gibt es erst seit 0.3.43, ältere Bosse fehlen hier. Nur in „gesamt“ gefüllt. */
	public Map<String, TierStats> tiers = new LinkedHashMap<>();
	/** Stufen schon einmal aus der Blaze-Historie gefüllt. */
	public boolean tiersSeeded;

	public TierStats tier(String key) {
		if (tiers == null) tiers = new LinkedHashMap<>();
		return tiers.computeIfAbsent(key, k -> new TierStats());
	}

	/** C42: Rekorde eines beendeten Runs bei seiner Stufe eintragen; ohne genaue Zeiten entsteht keine leere Stufe. @return true bei neuer bester Gesamtzeit */
	public boolean offerBest(Run run, boolean ignoreLag) {
		if (!run.killTimeExact() || (ignoreLag && run.lag())) return false;
		return tier(Integer.toString(run.tierNumber())).offer(run, ignoreLag);
	}

	/** C42: Werte der Stufe oder leere, ohne sie anzulegen. */
	public TierStats tierOrEmpty(int tier) {
		TierStats t = tiers == null ? null : tiers.get(Integer.toString(tier));
		return t == null ? new TierStats() : t;
	}

	/** C42: höchste Stufe mit einem Rekord, 0 = keine. */
	public int highestBestTier() {
		for (int t = 5; t > 0; t--) if (tierOrEmpty(t).hasBest()) return t;
		return 0;
	}

	/** C42: Rekorde aller Stufen löschen, die Zähler bleiben. @return macht es rückgängig */
	public Runnable clearBest() {
		if (tiers == null) return () -> {
		};
		List<Runnable> undo = tiers.values().stream().map(TierStats::clearBest).toList();
		return () -> undo.forEach(Runnable::run);
	}

	public void recordMiniboss(String name) {
		if (name == null || name.isBlank()) return;
		if (minibosses == null) minibosses = new LinkedHashMap<>();
		minibosses.merge(name.strip(), 1, Integer::sum);
	}

	public void recordMinibossTime(String name, long ms) {
		if (name == null || name.isBlank() || ms <= 0) return;
		if (minibossMs == null) minibossMs = new LinkedHashMap<>();
		if (minibossTimed == null) minibossTimed = new LinkedHashMap<>();
		minibossMs.merge(name.strip(), ms, Long::sum);
		minibossTimed.merge(name.strip(), 1, Integer::sum);
	}

	/** Ø Zeit eines Minibosses, -1 ohne Messung. */
	public long minibossMean(String name) {
		if (minibossTimed == null || minibossMs == null) return -1;
		int n = minibossTimed.getOrDefault(name, 0);
		return n == 0 ? -1 : minibossMs.getOrDefault(name, 0L) / n;
	}

	/** Minibosse über alle Typen. */
	public int totalMinibosses() {
		int n = 0;
		if (minibosses != null) for (int v : minibosses.values()) n += v;
		return n;
	}

	// C37/C38 (0.3.33): Werte für die wählbaren Zeilen des Session-Panels
	/** Aktive Zeit wie in der Session (nur der Tageszähler; Total rechnet weiter mit {@link #questMillis}). */
	public long activeMillis;
	public int cocoons;
	public int newPbs;
	public long reducedHits;
	public long questCosts;
	/** Boss-Spawn bis Kill, nur getötete Bosse mit bekanntem Spawn. */
	public long killMillis;
	public int killSamples;
	public long bestKillMs = -1;
	/** Quest-Start bis Boss-Spawn. */
	public long spawnMillis;
	public int spawnSamples;
	/** Kill bis zur nächsten Quest. */
	public long idleMillis;
	public int idleSamples;
	public double magicFindSum;
	public int magicFindSamples;
	/** Zusatzwerte schon einmal aus der Historie gefüllt (alte runs.json). */
	public boolean extrasSeeded;

	/**
	 * C37: Zusatzwerte eines ausgewerteten Runs.
	 *
	 * @param spawnMs Quest-Start bis Spawn, -1 = unbekannt
	 * @param killMs  Spawn bis Kill, -1 = unbekannt oder nicht getötet
	 */
	public void recordTimes(long spawnMs, long killMs, int reducedHits) {
		if (spawnMs >= 0) {
			spawnMillis += spawnMs;
			spawnSamples++;
		}
		if (killMs > 0) {
			killMillis += killMs;
			killSamples++;
			if (bestKillMs < 0 || killMs < bestKillMs) bestKillMs = killMs;
		}
		this.reducedHits += Math.max(0, reducedHits);
	}

	public void recordIdle(long ms) {
		if (ms < 0) return;
		idleMillis += ms;
		idleSamples++;
	}

	public void recordMagicFind(double mf) {
		if (!(mf > 0)) return;
		magicFindSum += mf;
		magicFindSamples++;
	}

	/** K14: wertvollster Drop aller Zeiten (Wert zum Zeitpunkt des Drops). */
	public String bestDrop = "";
	public double bestDropValue;
	public long bestDropAt;

	/** @return true bei neuem wertvollstem Drop */
	public boolean offerBestDrop(String label, double value, long when) {
		if (value <= 0 || value <= bestDropValue) return false;
		bestDrop = label;
		bestDropValue = value;
		bestDropAt = when;
		return true;
	}

	/** K22: Stückzahl je Item über alle Runs (für die Gesamt-Loot-Anzeige). */
	public Map<String, Long> dropAmounts = new LinkedHashMap<>();

	/** 0.3.4: alte Einträge mit Magic-Find-Endung im Namen zusammenführen. */
	public void cleanDropNames() {
		if (dropItems != null) {
			Map<String, Integer> m = new LinkedHashMap<>();
			dropItems.forEach((k, v) -> m.merge(dev.blazeutils.core.parse.ChatParser.cleanItem(k), v, Integer::sum));
			dropItems = m;
		}
		if (dropAmounts != null) {
			Map<String, Long> m = new LinkedHashMap<>();
			dropAmounts.forEach((k, v) -> m.merge(dev.blazeutils.core.parse.ChatParser.cleanItem(k), v, Long::sum));
			dropAmounts = m;
		}
	}

	/**
	 * 0.3.29: SkyHanni-Import, getrennt gespeichert (erneuter Import überschreibt, „Remove“ setzt 0).
	 * Wird zu Total addiert. Kann negativ sein, wenn SkyHanni Kills enthält, die BlazeUtils auch gezählt hat.
	 */
	public long importedKills;
	public double importedProfit;
	public long importedMillis;
	public long importedAt;
	/** Stückzahlen aus dem Import (NEU-ID → Menge) für die Top-Liste. */
	public Map<String, Long> importedItems = new LinkedHashMap<>();
	public Map<String, Double> importedItemValues = new LinkedHashMap<>();

	/** Kills über alle Stufen. */
	public int killsTotal() {
		int n = 0;
		if (kills != null) for (int v : kills.values()) n += v;
		return n;
	}

	/** 0.3.29: Wert je Item zum Drop-Zeitpunkt (nach Steuer), wird nie neu bewertet. */
	public Map<String, Double> dropValues = new LinkedHashMap<>();

	public void recordDropValue(String item, double value) {
		if (item == null || item.isBlank() || Double.isNaN(value) || value <= 0) return;
		item = dev.blazeutils.core.parse.ChatParser.cleanItem(item);
		if (item.isEmpty()) return;
		if (dropValues == null) dropValues = new LinkedHashMap<>();
		dropValues.merge(item.strip(), value, Double::sum);
	}

	public void recordDrop(String item) {
		recordDrop(item, 1);
	}

	public void recordDrop(String item, long amount) {
		if (item == null || item.isBlank()) return;
		item = dev.blazeutils.core.parse.ChatParser.cleanItem(item);
		if (item.isEmpty()) return;
		if (dropItems == null) dropItems = new LinkedHashMap<>();
		if (dropAmounts == null) dropAmounts = new LinkedHashMap<>();
		dropItems.merge(item.strip(), 1, Integer::sum);
		dropAmounts.merge(item.strip(), Math.max(1, amount), Long::sum);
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
