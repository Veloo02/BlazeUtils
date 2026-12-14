package dev.blazeutils.core.state;

import java.util.ArrayList;
import java.util.List;

/**
 * B24: verfolgt die Fire Pillar eines Kampfes aus dem Namensschild (S13 „5s 8 hits“).
 * Verschwindet die Säule mit noch ≥ 2 s Restzeit, gilt sie als zerstört; bei ≤ 1 s als explodiert.
 */
public final class PillarTracker {
	/** Ergebnis einer Säule: Dauer in ms (vom ersten Sehen bis zum Verschwinden) und ob sie explodiert ist. */
	public record Pillar(long durationMs, boolean exploded) {
	}

	private final List<Pillar> done = new ArrayList<>();
	private long seenAt = -1;
	private int lastSeconds = -1;

	/** Pro Scan: Sekunden laut Namensschild oder -1, wenn keine Säule sichtbar ist. */
	public void observe(long now, int seconds) {
		if (seconds >= 0) {
			if (seenAt < 0) seenAt = now;
			lastSeconds = seconds;
			return;
		}
		if (seenAt < 0) return;
		done.add(new Pillar(now - seenAt, lastSeconds <= 1));
		seenAt = -1;
		lastSeconds = -1;
	}

	/** Kampf vorbei: eine noch sichtbare Säule zählt nicht. */
	public void reset() {
		done.clear();
		seenAt = -1;
		lastSeconds = -1;
	}

	public List<Pillar> pillars() {
		return List.copyOf(done);
	}

	public int destroyed() {
		int n = 0;
		for (Pillar p : done) if (!p.exploded()) n++;
		return n;
	}

	public int exploded() {
		return done.size() - destroyed();
	}

	/** Dauern der zerstörten Säulen in ms. */
	public long[] destroyTimes() {
		long[] out = new long[destroyed()];
		int i = 0;
		for (Pillar p : done) if (!p.exploded()) out[i++] = p.durationMs();
		return out;
	}
}
