package dev.infernokit.core.stats;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Lag-Erkennung (C16): vergleicht den Fortschritt der Weltzeit (vom Server gesetzt, nur gelesen) mit der Uhr.
 * 20 Ticks pro Sekunde = kein Lag. Schätzung über ein gleitendes Fenster.
 */
public final class LagMeter {
	public static final long WINDOW_MS = 5_000;
	public static final double LAG_TPS = 17.0;

	private record Sample(long at, long gameTime) {
	}

	private final Deque<Sample> samples = new ArrayDeque<>();

	public void reset() {
		samples.clear();
	}

	/** Etwa einmal pro Sekunde aufrufen. */
	public void sample(long now, long gameTime) {
		if (!samples.isEmpty() && gameTime < samples.peekLast().gameTime - 200) reset(); // Weltwechsel
		samples.addLast(new Sample(now, gameTime));
		while (samples.size() > 2 && now - samples.peekFirst().at > WINDOW_MS) samples.removeFirst();
	}

	/** Geschätzte Server-TPS (0–20), oder 20 wenn zu wenig Daten. */
	public double tps() {
		if (samples.size() < 2) return 20;
		Sample a = samples.peekFirst(), b = samples.peekLast();
		long dt = b.at - a.at;
		if (dt < 2_000) return 20;
		return Math.max(0, Math.min(20, (b.gameTime - a.gameTime) * 1000.0 / dt));
	}

	public boolean lagging() {
		return tps() < LAG_TPS;
	}
}
