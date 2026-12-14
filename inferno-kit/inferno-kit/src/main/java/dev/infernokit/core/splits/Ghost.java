package dev.infernokit.core.splits;

import java.util.Arrays;

/**
 * Ghost-Vergleich (C13): HP-Verlauf eines Kampfes (Zeit seit Spawn → HP-Anteil), z. B. von der PB.
 * Live lässt sich damit sagen, ob man gerade vor oder hinter der Bestzeit liegt – auch innerhalb einer Phase.
 * Reines Datenobjekt (Gson-tauglich).
 */
public final class Ghost {
	/** Millisekunden seit Spawn, aufsteigend. */
	public long[] at = new long[0];
	/** HP-Anteil 0..1 zum jeweiligen Zeitpunkt. */
	public float[] hp = new float[0];
	private transient int size;

	/** Neuen Messpunkt anhängen (nur aufsteigende Zeiten, höchstens einer pro Sekunde sinnvoll). */
	public void add(long msSinceSpawn, double hpFraction) {
		if (size > 0 && msSinceSpawn <= at[size - 1]) return;
		if (size == at.length) {
			at = Arrays.copyOf(at, Math.max(16, size * 2));
			hp = Arrays.copyOf(hp, Math.max(16, size * 2));
		}
		at[size] = msSinceSpawn;
		hp[size] = (float) Math.max(0, Math.min(1, hpFraction));
		size++;
	}

	/** Gekürzte Kopie zum Speichern. */
	public Ghost compact() {
		Ghost g = new Ghost();
		int n = length();
		g.at = Arrays.copyOf(at, n);
		g.hp = Arrays.copyOf(hp, n);
		g.size = n;
		return g;
	}

	public int length() {
		return size > 0 ? size : Math.min(at.length, hp.length);
	}

	/** HP-Anteil des Ghosts zur Zeit t (linear interpoliert), NaN ohne Daten. */
	public double hpAt(long msSinceSpawn) {
		int n = length();
		if (n == 0) return Double.NaN;
		if (msSinceSpawn <= at[0]) return hp[0];
		if (msSinceSpawn >= at[n - 1]) return hp[n - 1];
		int lo = 0, hi = n - 1;
		while (hi - lo > 1) {
			int mid = (lo + hi) >>> 1;
			if (at[mid] <= msSinceSpawn) lo = mid;
			else hi = mid;
		}
		double f = (double) (msSinceSpawn - at[lo]) / (at[hi] - at[lo]);
		return hp[lo] + (hp[hi] - hp[lo]) * f;
	}

	/**
	 * Vorsprung gegenüber dem Ghost in Prozentpunkten HP (positiv = du bist weiter als der Ghost).
	 * NaN ohne Ghost-Daten.
	 */
	public double leadPercent(long msSinceSpawn, double currentHpFraction) {
		double ghost = hpAt(msSinceSpawn);
		return Double.isNaN(ghost) ? Double.NaN : (ghost - currentHpFraction) * 100.0;
	}
}
