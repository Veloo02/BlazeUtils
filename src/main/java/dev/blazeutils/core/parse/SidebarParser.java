package dev.blazeutils.core.parse;

import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.text.Numbers;
import dev.blazeutils.core.text.Text;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Liest die Sidebar (bereits in Anzeigereihenfolge, oberste Zeile zuerst).
 * Signale: S3 (Quest-Block), S4/S5c (Zustand), S15 (Fortschritt), S18 (Purse), S30 (Gebiet), A8 (Server-ID).
 */
public final class SidebarParser {
	public static final String QUEST_HEADER = "Slayer Quest";
	private static final List<String> SLAYER_BOSSES = List.of(
			"Inferno Demonlord", "Revenant Horror", "Atoned Horror", "Tarantula Broodfather", "Conjoined Brood",
			"Sven Packmaster", "Packmaster Soul", "Voidgloom Seraph", "Riftstalker Bloodfiend", "Bloodfiend");
	private static final Pattern BOSS_LINE = Pattern.compile("^(.+?)\\s+(V|IV|III|II|I)$");
	private static final Pattern PROGRESS = Pattern.compile("\\(?\\s*([0-9][0-9.,]*[kKmM]?)\\s*/\\s*([0-9][0-9.,]*[kKmM]?)\\s*\\)?\\s*(?:Combat\\s*)?XP");
	private static final Pattern KILLS = Pattern.compile("\\(?([0-9][0-9.,]*)/([0-9][0-9.,]*)\\)?\\s*Kills");
	private static final Pattern PURSE = Pattern.compile("^(?:Purse|Piggy):\\s*([0-9][0-9,.]*)");
	private static final Pattern SERVER = Pattern.compile("^\\d{2}/\\d{2}/\\d{2}\\s+(\\S+)");
	/** SkyBlock-Uhrzeit „4:00pm“ – das Gebiet steht immer direkt darunter (alle Nutzer-Dumps). */
	private static final Pattern CLOCK = Pattern.compile("^\\d{1,2}:\\d{2}\\s?[ap]m\\b");

	private SidebarParser() {
	}

	public enum QuestState { NONE, SPAWNING, BOSS, SLAIN, UNKNOWN }

	/**
	 * Ergebnis einer Sidebar-Auswertung.
	 *
	 * @param bossName z. B. „Inferno Demonlord“ oder leer, wenn keine Quest
	 * @param tierNumber 1–5 oder -1
	 * @param xpCurrent/xpMax Fortschritt der Spawnphase oder -1
	 * @param purse Coins oder -1
	 */
	public record SidebarInfo(Optional<String> bossName, int tierNumber, QuestState state, long xpCurrent, long xpMax,
							  long purse, Optional<String> area, Optional<String> serverId) {
		public boolean isBlazeQuest() {
			return bossName.map(NameplateParser.BOSS_NAME::equals).orElse(false);
		}

		public Optional<Tier> tier() {
			return Tier.fromNumber(tierNumber);
		}

		/** Fortschritt 0..1 der Spawnphase, -1 wenn unbekannt. */
		public double progress() {
			return xpMax > 0 && xpCurrent >= 0 ? Math.min(1.0, (double) xpCurrent / xpMax) : -1;
		}
	}

	public static SidebarInfo parse(List<String> rawLines) {
		Optional<String> boss = Optional.empty();
		int tier = -1;
		QuestState state = QuestState.NONE;
		long cur = -1, max = -1, purse = -1;
		Optional<String> area = Optional.empty(), server = Optional.empty();

		for (int i = 0; i < rawLines.size(); i++) {
			String line = Text.clean(rawLines.get(i));
			Matcher pm = PURSE.matcher(line);
			if (pm.find()) purse = Numbers.parseShortLong(pm.group(1), -1);
			if (line.startsWith("⏣") || line.startsWith("ф")) {
				area = Optional.of(line.substring(1).strip());
			} else if (area.isEmpty() && CLOCK.matcher(line).find() && i + 1 < rawLines.size()) {
				// 0.3.33: Hypixel zeichnet das ⏣ jetzt mit eigener Schrift (Private Use Area), das filtert SidebarReader weg
				String next = Text.clean(rawLines.get(i + 1));
				if (!next.isEmpty() && !next.startsWith("⏣") && !next.startsWith("ф") && Character.isLetter(next.codePointAt(0))) area = Optional.of(next);
			}
			Matcher sm = SERVER.matcher(line);
			if (sm.find()) server = Optional.of(sm.group(1));

			if (line.startsWith(QUEST_HEADER) && boss.isEmpty()) {
				// Bossname steht direkt darunter; zur Sicherheit leere Zeilen überspringen.
				int j = i + 1;
				while (j < rawLines.size() && Text.clean(rawLines.get(j)).isEmpty()) j++;
				String bossLine = j < rawLines.size() ? Text.clean(rawLines.get(j)) : "";
				for (String b : SLAYER_BOSSES) {
					if (bossLine.startsWith(b)) {
						boss = Optional.of(b);
						Matcher bm = BOSS_LINE.matcher(bossLine);
						if (bm.matches()) tier = Numbers.roman(bm.group(2));
						break;
					}
				}
				if (boss.isPresent()) {
					state = QuestState.UNKNOWN;
					// Fortschritt: in den nächsten Zeilen suchen (meist direkt danach).
					for (int k = j + 1; k < Math.min(rawLines.size(), j + 4) && state == QuestState.UNKNOWN; k++) {
						String progress = Text.clean(rawLines.get(k));
						Matcher xm = PROGRESS.matcher(progress);
						Matcher km = KILLS.matcher(progress);
						if (progress.startsWith("Slay the boss")) {
							state = QuestState.BOSS;
						} else if (progress.startsWith("Boss slain")) {
							state = QuestState.SLAIN;
						} else if (xm.find()) {
							state = QuestState.SPAWNING;
							cur = Numbers.parseShortLong(xm.group(1), -1);
							max = Numbers.parseShortLong(xm.group(2), -1);
						} else if (km.find()) {
							state = QuestState.SPAWNING;
							cur = Numbers.parseShortLong(km.group(1), -1);
							max = Numbers.parseShortLong(km.group(2), -1);
						}
					}
				}
			}
		}
		return new SidebarInfo(boss, tier, state, cur, max, purse, area, server);
	}

	/** Die Höhle, in der die meisten ihre Blaze-Quest machen (B11). */
	public static final String SMOLDERING_TOMB = "Smoldering Tomb";

	/** Gebiete, in denen Blazes für die Quest zählen (S30). */
	public static boolean isBlazeArea(String area) {
		return area != null && (area.equals(SMOLDERING_TOMB) || area.equals("Stronghold") || area.equals("The Wasteland"));
	}

	/** Gebiete, in denen man Smoldering (Re-heated Gummy Polar Bear) braucht (S19) – im Stronghold nicht. */
	public static boolean needsSmoldering(String area) {
		return area != null && (area.equals(SMOLDERING_TOMB) || area.equals("The Wasteland"));
	}

	/** Übrige Gebiete der Crimson Isle: hier spawnen keine Blazes für die Quest. */
	private static final Set<String> CRIMSON_WITHOUT_BLAZES = Set.of("Crimson Isle", "Crimson Fields", "Burning Desert", "Blazing Volcano",
			"Mystic Marsh", "Magma Chamber", "Dragontail", "Scarleton", "Scarleton Plaza", "Barbarian Outpost", "Mage Outpost", "The Bastion",
			"Cathedral", "Courtyard", "Dojo", "Ruins of Ashfang", "Forgotten Skull", "Belly of the Beast", "Matriarch's Lair",
			"Plhlegblast Pool", "Odger's Hut", "Aura's Lab", "Igrupan's House", "Community Center", "Throne Room");

	/**
	 * E4: falsches Gebiet nur auf der Crimson Isle melden. Auf der eigenen Insel, im Hub oder im Garten läuft die Quest auch mal
	 * weiter – da ist der Hinweis nur Lärm.
	 */
	public static boolean isCrimsonWithoutBlazes(String area) {
		return area != null && CRIMSON_WITHOUT_BLAZES.contains(area);
	}
}
