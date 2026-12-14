package dev.blazeutils.core.state;

/** Bedingung muss {@code holdMs} lang ununterbrochen gelten, dann genau ein Signal – bis sie wieder falsch war (E4 u. a.). */
public final class Debounce {
	private final long holdMs;
	private long since = -1;
	private boolean fired;

	public Debounce(long holdMs) {
		this.holdMs = holdMs;
	}

	public boolean observe(long now, boolean condition) {
		if (!condition) {
			since = -1;
			fired = false;
			return false;
		}
		if (since < 0) since = now;
		if (!fired && now - since >= holdMs) {
			fired = true;
			return true;
		}
		return false;
	}
}
