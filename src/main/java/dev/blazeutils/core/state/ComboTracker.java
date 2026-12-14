package dev.blazeutils.core.state;

/** H11: Kill-Combo aus dem Chat (S48). Ohne bekannte Dauer: Anzeige verschwindet bei „expired“ oder nach 30 s ohne neue Meldung. */
public final class ComboTracker {
	public static final long STALE_MS = 30_000;
	private long combo;
	private long at = -1;
	private long best;

	public void onCombo(long n, long now) {
		combo = n;
		at = now;
		best = Math.max(best, n);
	}

	/** @param reached Combo laut „You reached a N Kill Combo!“ */
	public void onExpired(long reached) {
		best = Math.max(best, reached);
		combo = 0;
		at = -1;
	}

	/** Aktuelle Combo oder 0. */
	public long current(long now) {
		return at >= 0 && now - at <= STALE_MS ? combo : 0;
	}

	public long best() {
		return best;
	}
}
