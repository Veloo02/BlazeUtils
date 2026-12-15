package dev.blazeutils.core.state;

/**
 * B9: Twilight-Arrow-Poison am Boss. Das Symbol ᛤ (S39) steht ca. 20 s im Nametag-Stapel.
 * Gemessen wird ab dem ersten Scan, in dem es auftaucht; verschwindet es, ist der Timer aus.
 */
public final class PoisonTimer {
	public static final long DURATION_MS = 20_000;
	private long since = -1;
	private int applications;
	private boolean warned;

	/** Mit jedem Scan aufrufen. */
	public void observe(boolean visible, long now) {
		if (visible && since < 0) {
			since = now;
			applications++;
			warned = false;
		} else if (!visible) {
			since = -1;
		}
	}

	public boolean active() {
		return since >= 0;
	}

	/** Restsekunden (aufgerundet), 0 wenn das Symbol länger als erwartet steht, -1 wenn kein Poison. */
	public int secondsLeft(long now) {
		if (since < 0) return -1;
		long left = DURATION_MS - (now - since);
		return left <= 0 ? 0 : (int) ((left + 999) / 1000);
	}

	/** B9: genau einmal je Auftragen {@code true}, sobald nur noch ≤ {@code atSeconds} übrig sind (Erinnerung zum Erneuern). */
	public boolean warnDue(long now, int atSeconds) {
		int left = secondsLeft(now);
		if (warned || left <= 0 || left > atSeconds) return false;
		warned = true;
		return true;
	}

	/** Wie oft in diesem Kampf Poison aufgetragen wurde. */
	public int applications() {
		return applications;
	}

	public void reset() {
		since = -1;
		applications = 0;
	}
}
