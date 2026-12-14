package dev.blazeutils.core.state;

/** Einfacher Countdown, z. B. für den Smoldering-/Gummy-Timer (E2): 1 h ab „You ate a Re-heated Gummy Polar Bear“. */
public final class Countdown {
	private long endsAt = -1;

	/** Startet bzw. verlängert (Gummys stapeln ihre Dauer). */
	public void add(long now, long durationMs) {
		endsAt = Math.max(endsAt, now) + durationMs;
	}

	public void set(long now, long remainingMs) {
		endsAt = now + remainingMs;
	}

	public void clear() {
		endsAt = -1;
	}

	/** Restzeit in ms, 0 wenn abgelaufen, -1 wenn nie gestartet. */
	public long remaining(long now) {
		if (endsAt < 0) return -1;
		return Math.max(0, endsAt - now);
	}

	public boolean active(long now) {
		return remaining(now) > 0;
	}
}
