package dev.blazeutils.core.state;

/**
 * E3/E17: dezente Erinnerungen, nie eine Aktion.
 * E3: nach dem Kill {@link #QUEST_AFTER_MS} lang keine neue Quest → „Neue Quest?“.
 * E17: „Talk to Maddox …“ gesehen und {@link #MADDOX_AFTER_MS} lang keine neue Quest → „XP bei Maddox abholen?“.
 * Jede Erinnerung höchstens einmal pro Anlass.
 */
public final class Reminders {
	public static final long QUEST_AFTER_MS = 20_000;
	public static final long MADDOX_AFTER_MS = 5 * 60_000;

	private long killAt = -1;
	private long maddoxAt = -1;

	public void onKill(long now) {
		killAt = now;
	}

	public void onMaddox(long now) {
		maddoxAt = now;
	}

	/** Neue Quest (auch durch Auto-Slayer) → alles erledigt. */
	public void onQuestStarted() {
		killAt = -1;
		maddoxAt = -1;
	}

	/** @return Hinweistext oder null; jeder Anlass meldet sich nur einmal */
	public String check(long now, boolean questReminder, boolean maddoxReminder) {
		if (maddoxAt >= 0 && now - maddoxAt >= MADDOX_AFTER_MS) {
			maddoxAt = -1;
			killAt = -1;
			if (maddoxReminder) return "Slayer-XP noch nicht bei Maddox abgeholt?";
		}
		if (killAt >= 0 && now - killAt >= QUEST_AFTER_MS) {
			killAt = -1;
			if (questReminder) return "Neue Quest?";
		}
		return null;
	}
}
