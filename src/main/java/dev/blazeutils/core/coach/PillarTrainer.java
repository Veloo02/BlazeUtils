package dev.blazeutils.core.coach;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * M2: Offline-Minispiel „Säule“: 8 Treffer auf ein leicht wanderndes Ziel in 7 Sekunden, 5 Runden.
 * Läuft nur im eigenen Bildschirm. Koordinaten sind Anteile (0..1) der Spielfläche.
 */
public final class PillarTrainer {
	public static final int ROUNDS = 5;
	public static final int HITS = 8;
	public static final long TIME_MS = 7_000;
	public static final long PAUSE_MS = 1_200;
	/** Zielradius als Anteil der Spielflächen-Höhe. */
	public static final double RADIUS = 0.07;

	public enum Click { HIT, MISS, IGNORED }

	private final Random random;
	private int round;
	private int hits;
	private int misses;
	private long roundStart;
	private double cx, cy, phase;
	private final List<Long> times = new ArrayList<>();
	private int failed;
	private boolean active;

	public PillarTrainer(long seed, long now) {
		random = new Random(seed);
		roundStart = now + PAUSE_MS;
		place();
	}

	private void place() {
		cx = 0.25 + random.nextDouble() * 0.5;
		cy = 0.3 + random.nextDouble() * 0.4;
		phase = random.nextDouble() * Math.PI * 2;
		hits = 0;
	}

	/** Jeden Frame: Runde starten bzw. bei Zeitablauf als „explodiert“ werten. */
	public void tick(long now) {
		if (finished()) return;
		if (!active && now >= roundStart) active = true;
		if (active && now - roundStart > TIME_MS) {
			failed++;
			nextRound(now);
		}
	}

	private void nextRound(long now) {
		round++;
		active = false;
		roundStart = now + PAUSE_MS;
		if (!finished()) place();
	}

	/** Zielposition (x, y als Anteil), wandert langsam auf einer Ellipse. */
	public double[] target(long now) {
		double t = (now - roundStart) / 1000.0;
		return new double[]{cx + 0.06 * Math.sin(t * 1.3 + phase), cy + 0.04 * Math.cos(t * 1.1 + phase)};
	}

	/** Klick bei (x, y) als Anteil der Fläche; {@code aspect} = Breite/Höhe für einen runden Trefferbereich. */
	public Click click(long now, double x, double y, double aspect) {
		if (!active || finished()) return Click.IGNORED;
		double[] t = target(now);
		double dx = (x - t[0]) * aspect, dy = y - t[1];
		if (dx * dx + dy * dy <= RADIUS * RADIUS) {
			hits++;
			if (hits >= HITS) {
				times.add(now - roundStart);
				nextRound(now);
			}
			return Click.HIT;
		}
		misses++;
		return Click.MISS;
	}

	public boolean finished() {
		return round >= ROUNDS;
	}

	public boolean active() {
		return active;
	}

	public int round() {
		return round;
	}

	public int hitsLeft() {
		return HITS - hits;
	}

	public long remainingMs(long now) {
		return active ? Math.max(0, TIME_MS - (now - roundStart)) : TIME_MS;
	}

	public int misses() {
		return misses;
	}

	public int failed() {
		return failed;
	}

	/** Ø Zeit bis „zerstört“ der geschafften Runden, −1 ohne. */
	public long averageMs() {
		if (times.isEmpty()) return -1;
		long s = 0;
		for (long t : times) s += t;
		return s / times.size();
	}

	/** Punkte (kleiner = besser): Ø Zeit + 7 s je explodierte Säule + 100 ms je Fehlklick. */
	public long score() {
		if (!finished()) return -1;
		long avg = averageMs() < 0 ? TIME_MS : averageMs();
		return avg + failed * TIME_MS + misses * 100L;
	}
}
