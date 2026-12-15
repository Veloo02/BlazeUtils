package dev.blazeutils.core.stats;

/**
 * B38 (neu): Kill-Prognose (B15) passt nicht mehr ins sichtbare Zeitlimit (Timer-Tag am Boss, S8).
 * Erst nach {@link #HOLD_MS} am Stück melden, damit kurze Ausreißer der Prognose nichts auslösen;
 * danach erst wieder, wenn die Prognose zwischendurch ins Limit gepasst hat.
 */
public final class TimeLimitGuard {
	public static final long HOLD_MS = 3_000;
	private long overSince = -1;
	private boolean warned;

	/** true = jetzt warnen. etaMs/timerLeftMs &lt; 0 = unbekannt. */
	public boolean observe(long now, long etaMs, long timerLeftMs) {
		if (etaMs < 0 || timerLeftMs < 0) {
			overSince = -1;
			return false;
		}
		if (etaMs <= timerLeftMs) {
			overSince = -1;
			warned = false;
			return false;
		}
		if (overSince < 0) overSince = now;
		if (!warned && now - overSince >= HOLD_MS) {
			warned = true;
			return true;
		}
		return false;
	}

	/** Nötige DPS, um die Rest-HP in der Restzeit (minus kommende Dämonenphasen) zu schaffen; -1 = unmöglich/unbekannt. */
	public static double requiredDps(long hpLeft, long timerLeftMs, long pendingDemonMs) {
		long usable = timerLeftMs - Math.max(0, pendingDemonMs);
		if (hpLeft <= 0 || usable <= 0) return -1;
		return hpLeft / (usable / 1000.0);
	}

	public void reset() {
		overSince = -1;
		warned = false;
	}
}
