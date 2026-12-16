package dev.blazeutils.core.goals;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Erfolge (L4) – rein lokal, ohne Hypixel-Bezug. Jeder Erfolg prüft eine einfache Bedingung auf {@link Facts}.
 */
public final class Achievements {
	/** Zustand, aus dem Erfolge berechnet werden. */
	public record Facts(int totalKills, int t4Kills, int lastRunWrongHits, boolean lastRunKilled, long lastRunTotalMs,
						int lastRunTier, int noFailStreak, boolean rareDropEver, double bestKillsPerHour) {
	}

	public record Achievement(String id, String title, String description) {
	}

	public static final List<Achievement> ALL = List.of(
			new Achievement("first_kill", "First kill", "Killed an Inferno Demonlord"),
			new Achievement("first_t4", "Lord of Hell", "Killed your first T4 boss"),
			new Achievement("kills_100", "Hundred", "Killed 100 Blaze bosses"),
			new Achievement("kills_500", "Five hundred", "Killed 500 Blaze bosses"),
			new Achievement("kills_1000", "Thousand", "Killed 1,000 Blaze bosses"),
			new Achievement("clean_run", "Clean blade", "Finished a T3/T4 run without a wrong hit"),
			new Achievement("t4_under_3", "Fast as fire", "Killed T4 in under 3:00"),
			new Achievement("t4_under_2", "Inferno sprinter", "Killed T4 in under 2:00"),
			new Achievement("streak_10", "Non-stop", "10 runs in a row without a fail"),
			new Achievement("streak_50", "Unstoppable", "50 runs in a row without a fail"),
			new Achievement("rare_drop", "RNGesus", "Got a drop with ≤ 0.25 % chance"),
			new Achievement("pace_20", "Assembly line", "20 bosses per hour in one session"));

	private Achievements() {
	}

	/** Neu freigeschaltete Erfolge (noch nicht in {@code unlocked}). */
	public static List<Achievement> check(Facts f, Set<String> unlocked) {
		Set<String> now = new LinkedHashSet<>();
		if (f.totalKills() >= 1) now.add("first_kill");
		if (f.t4Kills() >= 1) now.add("first_t4");
		if (f.totalKills() >= 100) now.add("kills_100");
		if (f.totalKills() >= 500) now.add("kills_500");
		if (f.totalKills() >= 1000) now.add("kills_1000");
		if (f.lastRunKilled() && f.lastRunTier() >= 3 && f.lastRunWrongHits() == 0) now.add("clean_run");
		if (f.lastRunKilled() && f.lastRunTier() == 4 && f.lastRunTotalMs() > 0 && f.lastRunTotalMs() < 180_000) now.add("t4_under_3");
		if (f.lastRunKilled() && f.lastRunTier() == 4 && f.lastRunTotalMs() > 0 && f.lastRunTotalMs() < 120_000) now.add("t4_under_2");
		if (f.noFailStreak() >= 10) now.add("streak_10");
		if (f.noFailStreak() >= 50) now.add("streak_50");
		if (f.rareDropEver()) now.add("rare_drop");
		if (f.bestKillsPerHour() >= 20) now.add("pace_20");
		List<Achievement> fresh = new ArrayList<>();
		for (Achievement a : ALL) {
			if (now.contains(a.id()) && !unlocked.contains(a.id())) fresh.add(a);
		}
		return fresh;
	}
}
