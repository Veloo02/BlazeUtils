package dev.blazeutils.core.model;

/** B29: Immolate-Aura, True Damage pro Sekunde je Tier und Phase (Stand Juli 2026, BLAZE-MECHANIKEN). */
public final class Aura {
	/** [Tier-1][Phase-1] bei 100 % / 66 % / 33 % HP. */
	private static final int[][] DPS = {{45, 65, 115}, {65, 130, 190}, {80, 160, 320}, {385, 575, 955}};

	private Aura() {
	}

	/** True DMG/s, −1 unbekannt. Phase 1..3 (bei T1/T2 gibt es nur 2 Boss-Phasen, die HP-Schwellen gelten trotzdem). */
	public static int dps(int tier, double hpFraction) {
		if (tier < 1 || tier > 4 || hpFraction < 0) return -1;
		int idx = hpFraction > 2.0 / 3.0 ? 0 : hpFraction > 1.0 / 3.0 ? 1 : 2;
		return DPS[tier - 1][idx];
	}
}
