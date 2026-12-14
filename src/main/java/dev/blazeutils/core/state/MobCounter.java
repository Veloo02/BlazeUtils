package dev.blazeutils.core.state;

/** H2: Jeder Anstieg der Sidebar-XP in der Spawnphase = ein Kill → Kills pro Quest, Ø XP pro Kill, Rest-Kills bis zum Boss. */
public final class MobCounter {
	private long lastXp = -1;
	private int kills;
	private long gained;

	public void reset() {
		lastXp = -1;
		kills = 0;
		gained = 0;
	}

	public void observe(long xpCurrent) {
		if (xpCurrent < 0) return;
		if (lastXp >= 0 && xpCurrent > lastXp) {
			kills++;
			gained += xpCurrent - lastXp;
		}
		lastXp = xpCurrent;
	}

	public int kills() {
		return kills;
	}

	/** Ø XP pro Kill, NaN ohne Kills. */
	public double xpPerKill() {
		return kills > 0 ? gained / (double) kills : Double.NaN;
	}

	/** Geschätzte Kills bis zum Boss, −1 ohne Daten. */
	public int killsLeft(long xpMax) {
		double per = xpPerKill();
		if (Double.isNaN(per) || per <= 0 || lastXp < 0 || xpMax <= 0) return -1;
		return (int) Math.ceil(Math.max(0, xpMax - lastXp) / per);
	}
}
