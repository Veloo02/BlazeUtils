package dev.blazeutils.core.state;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Spawn-Fortschritt & ETA (C4/H1): schätzt aus den Sidebar-Werten der letzten {@link #WINDOW_MS},
 * wann der Boss spawnt. Geglättet, springt nicht.
 */
public final class SpawnEta {
	public static final long WINDOW_MS = 20_000;

	private record Sample(long at, long xp) {
	}

	private final Deque<Sample> samples = new ArrayDeque<>();
	private long max = -1;
	private long current = -1;
	private long smoothedEta = -1;

	public void reset() {
		samples.clear();
		max = -1;
		current = -1;
		smoothedEta = -1;
	}

	/** Neuer Sidebar-Wert. Sinkt der Fortschritt (neue Quest), wird zurückgesetzt. */
	public void add(long now, long xp, long xpMax) {
		if (xp < 0 || xpMax <= 0) return;
		if (xp < current || xpMax != max) reset();
		max = xpMax;
		current = xp;
		samples.addLast(new Sample(now, xp));
		while (!samples.isEmpty() && now - samples.peekFirst().at > WINDOW_MS) samples.removeFirst();
		long raw = rawEta();
		if (raw >= 0) smoothedEta = smoothedEta < 0 ? raw : Math.round(smoothedEta * 0.7 + raw * 0.3);
	}

	/** XP pro Sekunde im Fenster, 0 wenn zu wenig Daten. */
	public double xpPerSecond() {
		if (samples.size() < 2) return 0;
		Sample a = samples.peekFirst(), b = samples.peekLast();
		long dt = b.at - a.at;
		return dt <= 0 ? 0 : (b.xp - a.xp) * 1000.0 / dt;
	}

	private long rawEta() {
		double rate = xpPerSecond();
		if (rate <= 0 || current < 0) return -1;
		return Math.round((max - current) / rate * 1000);
	}

	/** Geschätzte Zeit bis zum Boss in ms, -1 wenn unbekannt. */
	public long etaMs() {
		return smoothedEta;
	}

	/** Fortschritt 0..1 oder -1. */
	public double progress() {
		return max > 0 && current >= 0 ? Math.min(1, (double) current / max) : -1;
	}
}
