package dev.blazeutils.core.loot;

/**
 * K19: meldet einmal, wenn der Blaze-Loot im Inventar eine Schwelle überschreitet.
 * Erst wenn der Wert wieder unter die Hälfte fällt (verkauft/eingelagert), kann es erneut melden.
 */
public final class SellReminder {
	private boolean armed = true;

	/** @return true genau beim Überschreiten von {@code threshold} (≤ 0 = aus). */
	public boolean observe(double worth, double threshold) {
		if (threshold <= 0 || Double.isNaN(worth)) return false;
		if (worth < threshold / 2) armed = true;
		if (armed && worth >= threshold) {
			armed = false;
			return true;
		}
		return false;
	}

	public void reset() {
		armed = true;
	}
}
