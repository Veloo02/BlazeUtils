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
			new Achievement("first_kill", "Erster Kill", "Einen Inferno Demonlord getötet"),
			new Achievement("first_t4", "Höllenfürst", "Ersten T4-Boss getötet"),
			new Achievement("kills_100", "Hundert", "100 Blaze-Bosse getötet"),
			new Achievement("kills_500", "Fünfhundert", "500 Blaze-Bosse getötet"),
			new Achievement("kills_1000", "Tausend", "1.000 Blaze-Bosse getötet"),
			new Achievement("clean_run", "Saubere Klinge", "Einen T3/T4-Run ohne falschen Treffer beendet"),
			new Achievement("t4_under_3", "Schnell wie Feuer", "T4 in unter 3:00 getötet"),
			new Achievement("t4_under_2", "Inferno-Sprinter", "T4 in unter 2:00 getötet"),
			new Achievement("streak_10", "Ohne Pause", "10 Runs in Folge ohne Fail"),
			new Achievement("streak_50", "Unaufhaltsam", "50 Runs in Folge ohne Fail"),
			new Achievement("rare_drop", "RNGesus", "Einen Drop mit ≤ 0,25 % Chance bekommen"),
			new Achievement("pace_20", "Fließband", "20 Bosse pro Stunde in einer Session"));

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
