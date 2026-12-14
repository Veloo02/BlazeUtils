package dev.blazeutils.core.stats;

import java.util.ArrayDeque;

/**
 * B14: Live-DPS aus den HP-Änderungen des eigenen Bosses.
 * Gleitendes Fenster (Standard 3 s). HP-Anstiege (Heilung, Phasenwechsel) werden nicht als Schaden gezählt.
 * Während Dämonenphasen einfach keine Samples liefern – dann läuft das Fenster leer und {@link #dps(long)} liefert 0.
 */
public final class DpsMeter {
	private record Hit(long at, long damage) {
	}

	private final long windowMs;
	private final ArrayDeque<Hit> hits = new ArrayDeque<>();
	private long lastHp = -1;
	private long totalDamage;
	private long activeMs;
	private long lastSampleAt = -1;

	public DpsMeter(long windowMs) {
		this.windowMs = windowMs;
	}

	public DpsMeter() {
		this(3_000);
	}

	/** Neue Boss-HP melden (z. B. jeden Tick). */
	public void sample(long now, long hp) {
		if (lastHp >= 0 && hp < lastHp) {
			long dmg = lastHp - hp;
			hits.addLast(new Hit(now, dmg));
			totalDamage += dmg;
		}
		if (lastSampleAt >= 0 && now - lastSampleAt < 1_000) activeMs += now - lastSampleAt;
		lastHp = hp;
		lastSampleAt = now;
		trim(now);
	}

	/** Pause (Dämonenphase, Boss weg): nächster Wert startet neu, ohne Sprung. */
	public void pause() {
		lastHp = -1;
		lastSampleAt = -1;
	}

	public double dps(long now) {
		trim(now);
		if (hits.isEmpty()) return 0;
		long sum = 0;
		for (Hit h : hits) sum += h.damage;
		return sum * 1000.0 / windowMs;
	}

	/** Ø-DPS über die aktive Kampfzeit. */
	public double averageDps() {
		return activeMs <= 0 ? 0 : totalDamage * 1000.0 / activeMs;
	}

	public void reset() {
		hits.clear();
		lastHp = -1;
		lastSampleAt = -1;
		totalDamage = 0;
		activeMs = 0;
	}

	private void trim(long now) {
		while (!hits.isEmpty() && now - hits.peekFirst().at > windowMs) hits.removeFirst();
	}
}
