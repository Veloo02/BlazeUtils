package dev.blazeutils.core.state;

import dev.blazeutils.core.parse.ChatParser.ChatEvent;
import dev.blazeutils.core.parse.SidebarParser.SidebarInfo;

import java.util.Locale;

/**
 * G17: Macht der Spieler gerade einen anderen Slayer (Zombie, Spinne, Wolf, Enderman, Vampir)? Nur für den Drop-Filter,
 * gezählt wird weiter ausschließlich Blaze ({@link SlayerTracker}).
 *
 * <p>Eine offene Quest allein reicht nicht: Sie steht auch in der Sidebar, während man im Garten farmt. Es zählt, ob der
 * Fortschritt steigt oder der Boss da ist.
 */
public final class OtherSlayer {
	/** So lange nach dem Ende kommen noch Drop-Zeilen (wie {@link SlayerTracker#blazeContext}). */
	static final long AFTER_MS = 15_000;
	/** So lange nach dem letzten Quest-Fortschritt gilt: Der Spieler ist noch dabei. */
	static final long PROGRESS_MS = 60_000;
	/** Zeigt die Sidebar keinen Slayer-Abschnitt (Event), zählen nur die Chatzeilen – Spawn und Boss brauchen nie länger. */
	static final long CHAT_MS = 10 * 60_000;

	private long until = Long.MIN_VALUE / 2;
	private long progress = -1;

	public boolean active(long now) {
		return now < until;
	}

	public void clear() {
		until = Long.MIN_VALUE / 2;
		progress = -1;
	}

	public void onSidebar(SidebarInfo info, long now) {
		if (info.bossName().isEmpty()) return;
		if (info.isBlazeQuest()) {
			clear();
			return;
		}
		switch (info.state()) {
			case BOSS -> until = now + AFTER_MS;
			case SLAIN -> until = Math.min(until, now + AFTER_MS);
			case SPAWNING -> {
				if (progress >= 0 && info.xpCurrent() != progress) until = now + PROGRESS_MS;
				else until = Math.min(until, now + PROGRESS_MS);
				progress = info.xpCurrent();
			}
			default -> {
			}
		}
	}

	public void onChat(ChatEvent e, long now) {
		switch (e.type()) {
			// „» Slay 10,000 Combat XP worth of Wolves.“
			case QUEST_GOAL -> slayer(e.name(), now, CHAT_MS);
			case BOSS_SPAWNED -> {
				if (e.text().contains("Inferno Demonlord")) clear();
				else until = now + CHAT_MS;
			}
			// Auto-Slayer nach dem Kill: dieselbe Sorte, bis eine andere Zeile etwas anderes sagt
			case QUEST_STARTED -> {
				if (active(now)) until = now + CHAT_MS;
			}
			case QUEST_COMPLETE, QUEST_FAILED, QUEST_CANCELLED -> {
				if (active(now)) until = now + AFTER_MS;
			}
			// „Wolf:7“, „Wolf“ und „… to claim your Wolf Slayer XP!“ kommen nach dem Kill
			case SLAYER_LEVEL, LEVEL_UP -> slayer(e.name(), now, AFTER_MS);
			case MADDOX_TALK, RNG_RESELECT -> slayer(e.text(), now, AFTER_MS);
			case WRONG_ATTUNEMENT, HELLION_REDUCED -> clear();
			default -> {
			}
		}
	}

	private void slayer(String text, long now, long ms) {
		if (text.toLowerCase(Locale.ROOT).contains("blaze")) clear();
		else until = Math.max(until, now + ms);
	}
}
