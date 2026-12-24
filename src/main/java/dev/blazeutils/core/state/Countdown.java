package dev.blazeutils.core.state;

/** Einfacher Countdown, z. B. für den Smoldering-/Gummy-Timer (E2): 1 h ab „You ate a Re-heated Gummy Polar Bear“. */
public final class Countdown {
	private long endsAt = -1;
	/** Lief schon einmal und ist abgelaufen – im Unterschied zu „nie gesehen“. */
	private boolean expired;

	/** Startet bzw. verlängert (Gummys stapeln ihre Dauer). */
	public void add(long now, long durationMs) {
		endsAt = Math.max(endsAt, now) + durationMs;
		expired = false;
	}

	public void set(long now, long remainingMs) {
		endsAt = now + remainingMs;
		expired = false;
	}

	/** Stoppen und vergessen (von Hand gestoppt): danach gilt der Stand wieder als unbekannt. */
	public void clear() {
		endsAt = -1;
		expired = false;
	}

	/** Abgelaufen: Uhr aus, aber wir wissen sicher, dass der Effekt weg ist (E15). */
	public void expire() {
		endsAt = -1;
		expired = true;
	}

	/** E15: true nur, wenn der Effekt sicher weg ist. „Nie gesehen“ (z. B. Gummy vor der Installation gegessen) zählt nicht. */
	public boolean knownExpired(long now) {
		return expired || remaining(now) == 0;
	}

	/** Fürs Speichern: Restzeit in ms, 0 = sicher abgelaufen, -1 = unbekannt. */
	public long save(long now) {
		return expired ? 0 : remaining(now);
	}

	/** Gegenstück zu {@link #save}. */
	public void restore(long now, long saved) {
		if (saved > 0) set(now, saved);
		else if (saved == 0) expire();
		else clear();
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
