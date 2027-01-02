package dev.blazeutils.core.stats;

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
