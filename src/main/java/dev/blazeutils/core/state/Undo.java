package dev.blazeutils.core.state;

/**
 * F9: Ein Reset (Session, PB, Drops) lässt sich {@link #WINDOW_MS} lang rückgängig machen. Nur der letzte Reset zählt.
 */
public final class Undo {
	public static final long WINDOW_MS = 30_000;

	private String label;
	private Runnable restore;
	private long at;

	public synchronized void offer(String label, Runnable restore, long now) {
		this.label = label;
		this.restore = restore;
		this.at = now;
	}

	/** Bezeichnung des rückgängig machbaren Resets oder null. */
	public synchronized String pending(long now) {
		return restore != null && now - at <= WINDOW_MS ? label : null;
	}

	/** Sekunden, die noch bleiben (0 = nichts offen). */
	public synchronized int secondsLeft(long now) {
		if (pending(now) == null) return 0;
		return (int) Math.ceil((WINDOW_MS - (now - at)) / 1000.0);
	}

	/** @return Bezeichnung des zurückgeholten Resets oder null, wenn nichts (mehr) offen ist */
	public synchronized String undo(long now) {
		String l = pending(now);
		if (l == null) {
			restore = null;
			return null;
		}
		Runnable r = restore;
		restore = null;
		r.run();
		return l;
	}
}
