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

	/** So viele der letzten Kills fließen in {@link #hitRate} ein. */
	public static final int RECENT = 20;
	public static final int MIN_KILLS = 5;

	/**
	 * In wie viel Prozent der letzten {@link #RECENT} Kills (älteste zuerst übergeben) war man unter dem Ziel?
	 * −1 ohne Ziel oder mit weniger als {@link #MIN_KILLS} Kills.
	 */
	public static int hitRate(java.util.List<Long> killMs, long targetMs) {
		if (targetMs <= 0 || killMs == null) return -1;
		java.util.List<Long> v = killMs.stream().filter(x -> x != null && x > 0).toList();
		if (v.size() < MIN_KILLS) return -1;
		var recent = v.subList(Math.max(0, v.size() - RECENT), v.size());
		long hit = recent.stream().filter(x -> x <= targetMs).count();
		return Math.round(hit * 100f / recent.size());
	}
}
