package dev.blazeutils.core.goals;

/** C14: Wunschzeit pro Tier, Abstand dazu und Vorschlag für das nächste Ziel (PB − 3 %, auf ganze Sekunden abgerundet). */
public final class TargetTime {
	private TargetTime() {
	}

	/** ms bis zum Ziel (positiv = noch zu langsam), −1… wenn kein Ziel/keine PB: Long.MIN_VALUE. */
	public static long gap(long pbMs, long targetMs) {
		if (pbMs <= 0 || targetMs <= 0) return Long.MIN_VALUE;
		return pbMs - targetMs;
	}

	public static boolean reached(long runMs, long targetMs) {
		return runMs > 0 && targetMs > 0 && runMs <= targetMs;
	}

	/** Neues Ziel: 3 % schneller als die PB, ganze Sekunden. */
	public static long suggest(long pbMs) {
		if (pbMs <= 0) return -1;
		return Math.max(1_000, (long) Math.floor(pbMs * 0.97 / 1000.0) * 1000);
	}
}
