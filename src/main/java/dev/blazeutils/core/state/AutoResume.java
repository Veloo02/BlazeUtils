package dev.blazeutils.core.state;

/**
 * C39 (Nutzerwunsch): Eine angehaltene Session läuft von selbst weiter, sobald du wieder Bosse machst.
 * Zählt nur, was der Spieler tut: Quest-Fortschritt steigt oder ein Boss erscheint. „Quest started“ allein reicht nicht,
 * das macht der Auto-Slayer auch ohne ihn. Der Kampf, in dem auf „Stop“ gedrückt wurde, weckt die Session nicht.
 */
public final class AutoResume {
	/** So lange nach „Stop“ passiert nichts, damit der Rest vom letzten Treffer den Knopf nicht sofort aufhebt. */
	public static final long GRACE_MS = 10_000;

	private long stoppedAt = -1;
	private Run run;
	private long seen;

	/** Jeden Tick: merkt sich den Moment des Anhaltens, egal über welchen Knopf angehalten wurde. */
	public void track(boolean stopped, long now) {
		if (!stopped) clear();
		else if (stoppedAt < 0) stoppedAt = now;
	}

	private void clear() {
		stoppedAt = -1;
		run = null;
		seen = 0;
	}

	/**
	 * Quest-Fortschritt aus der Sidebar.
	 *
	 * @param xp Combat-XP der laufenden Quest, -1 = gerade nicht lesbar
	 * @return true, wenn die Session jetzt weiterlaufen soll
	 */
	public boolean onProgress(Run current, long xp, long now) {
		if (stoppedAt < 0 || current == null || xp < 0) return false;
		boolean grace = now - stoppedAt < GRACE_MS;
		if (current != run) {
			// Neue Quest nach der Schonzeit fängt bei 0 an, eine laufende bei ihrem jetzigen Stand
			seen = grace || current.acceptedAt < stoppedAt + GRACE_MS ? xp : 0;
			run = current;
		} else if (grace) {
			seen = xp;
		}
		if (grace || xp <= seen) return false;
		clear();
		return true;
	}

	/** @return true, wenn die Session jetzt weiterlaufen soll */
	public boolean onBossSpawned(long now) {
		if (stoppedAt < 0 || now - stoppedAt < GRACE_MS) return false;
		clear();
		return true;
	}
}
