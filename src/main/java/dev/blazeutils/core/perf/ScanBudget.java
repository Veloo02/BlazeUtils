package dev.blazeutils.core.perf;

/**
 * P1 Scan-Budget: Wie oft der Entity-Scanner laufen darf. Startet bei 3 Ticks, misst die Dauer jedes Scans
 * und passt das Intervall zwischen {@link #MIN_INTERVAL} und {@link #MAX_INTERVAL} an:
 * über {@link #SLOW_MICROS} → seltener scannen, länger schnell → wieder häufiger.
 */
public final class ScanBudget {
	public static final int MIN_INTERVAL = 2;
	public static final int MAX_INTERVAL = 5;
	public static final int START_INTERVAL = 3;
	public static final long SLOW_MICROS = 1_000;
	public static final long FAST_MICROS = 300;
	/** So viele schnelle Scans hintereinander, bevor das Intervall wieder kleiner wird. */
	public static final int FAST_STREAK = 20;

	private int interval = START_INTERVAL;
	private int sinceLast;
	private int fastStreak;
	private long lastMicros = -1;

	/** Einmal pro Tick fragen: true = jetzt scannen. */
	public boolean due() {
		if (++sinceLast < interval) return false;
		sinceLast = 0;
		return true;
	}

	/** Dauer des gerade gelaufenen Scans melden. */
	public void record(long micros) {
		lastMicros = micros;
		if (micros > SLOW_MICROS) {
			fastStreak = 0;
			if (interval < MAX_INTERVAL) interval++;
		} else if (micros < FAST_MICROS) {
			if (++fastStreak >= FAST_STREAK && interval > MIN_INTERVAL) {
				interval--;
				fastStreak = 0;
			}
		} else {
			fastStreak = 0;
		}
	}

	public int interval() {
		return interval;
	}

	public long lastMicros() {
		return lastMicros;
	}

	public void reset() {
		interval = START_INTERVAL;
		sinceLast = 0;
		fastStreak = 0;
	}
}
