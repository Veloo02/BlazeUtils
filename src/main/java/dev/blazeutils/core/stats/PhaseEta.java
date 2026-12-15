package dev.blazeutils.core.stats;

/** B41: Sekunden bis zur nächsten Dämonen-Schwelle bei aktuellen DPS. */
public final class PhaseEta {
	/** Längere Prognosen sind zu ungenau und werden nicht gezeigt. */
	public static final int MAX_SECONDS = 99;

	private PhaseEta() {
	}

	/** Ganze Sekunden (aufgerundet) bis {@code nextHp} erreicht ist; −1 ohne Schwelle, ohne DPS oder über {@link #MAX_SECONDS}. */
	public static int seconds(long hp, long nextHp, double dps) {
		if (nextHp <= 0 || hp <= nextHp || dps <= 0 || Double.isNaN(dps)) return -1;
		double s = Math.ceil((hp - nextHp) / dps);
		return s > MAX_SECONDS ? -1 : (int) Math.max(1, s);
	}
}
