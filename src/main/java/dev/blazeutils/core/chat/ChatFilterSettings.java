package dev.blazeutils.core.chat;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Einstellungen des Chat-Filters (G0–G4). Reines Datenobjekt für Gson.
 * {@code hide.get(key) == true} heißt: Meldung ausblenden.
 */
public final class ChatFilterSettings {
	/** Haupt-Schalter (G0). Aus = nichts wird ausgeblendet. */
	public boolean enabled = true;
	/** Quest-Meldungen nur ausblenden, wenn es um eine Blaze-Quest geht. */
	public boolean onlyDuringBlazeQuest = false;
	/** Drop-Filter nur im Blaze-Kontext (Quest läuft oder gerade beendet). */
	public boolean dropsOnlyInBlazeContext = true;
	/** Leer-/Trennzeilen direkt nach einer ausgeblendeten Meldung mit ausblenden. */
	public boolean hideAdjacentSeparators = true;
	/** G15: nur Drops ab diesem Wert (Preis × Menge) anzeigen, 0 = aus. Ohne bekannten Preis gilt {@link #showDrop}. */
	public long dropMinCoins = 0;
	/** G17: Drops der anderen Slayer ausblenden, außer das Item kostet pro Stück mindestens {@link #otherSlayerMinCoins}. */
	public boolean hideOtherSlayerDrops = true;
	public long otherSlayerMinCoins = 25_000_000;
	/** Unbekannte Drops (nicht in der Drop-Tabelle) anzeigen? */
	public boolean showUnknownDrops = true;
	/** Gruppen-Schalter, siehe {@link #defaults()}. */
	public Map<String, Boolean> hide = new LinkedHashMap<>();
	/** Pro Drop: true = anzeigen, false = ausblenden. Fehlt ein Eintrag, gilt der Standard der Drop-Tabelle. */
	public Map<String, Boolean> showDrop = new LinkedHashMap<>();
	/** G12: eigene Regeln (regulärer Ausdruck, Teiltreffer) – passende Zeilen werden ausgeblendet. */
	public java.util.List<String> customHide = new java.util.ArrayList<>();
	/** G16: Zeilen, die der Spieler im Chatfenster ausgeblendet hat. */
	public java.util.List<HideRule> hideLines = new java.util.ArrayList<>();
	/** G14: Party-, Gilden- und Co-op-Chat auch im Bosskampf sofort zeigen. */
	public boolean quietFriends = false;

	public static ChatFilterSettings defaults() {
		ChatFilterSettings s = new ChatFilterSettings();
		s.hide.put(Keys.QUEST_STARTED, true);
		s.hide.put(Keys.QUEST_GOAL, true);
		s.hide.put(Keys.BOSS_SLAIN, true);
		s.hide.put(Keys.QUEST_COMPLETE, true);
		s.hide.put(Keys.LEVEL_LINE, true);
		s.hide.put(Keys.MADDOX_TALK, true);
		s.hide.put(Keys.RNG_METER, true);
		s.hide.put(Keys.QUEST_FAILED, false);
		s.hide.put(Keys.LEVEL_UP, false);
		s.hide.put(Keys.HELLION_SPAM, true);
		s.hide.put(Keys.MINIBOSS_CREDIT, true);
		s.hide.put(Keys.MADDOX_RING, true);
		s.hide.put(Keys.AUTO_SLAYER_COST, false);
		s.hide.put(Keys.MINIBOSS_SPAWN, true);
		s.hide.put(Keys.BOSS_SPAWNED, true);
		s.hide.put(Keys.KILL_COMBO, false);
		s.hide.put(Keys.SACKS, false);
		s.hide.put(Keys.DROPS, true);
		s.hide.put(Keys.SLAYER_HEAL, true);
		s.hide.put(Keys.AUTOPET, true);
		s.hide.put(Keys.HOLIDAY_REMINDER, true);
		s.hide.put(Keys.RADIO, true);
		s.hide.put(Keys.IMMUNE_MAGIC, true);
		s.hide.put(Keys.EVENT_EXP, true);
		s.hide.put(Keys.MOB_COCOON, true);
		s.hide.put(Keys.LOADOUT, true);
		s.hide.put(Keys.RNG_RESELECT, true);
		s.hide.put(Keys.FLARE, true);
		s.hide.put(Keys.HOPPITY, true);
		return s;
	}

	/** Standard für alle Schalter; was der Spieler selbst angelegt hat (G12, G16), bleibt. */
	public ChatFilterSettings reset() {
		ChatFilterSettings s = defaults();
		s.customHide = customHide;
		s.hideLines = hideLines;
		return s;
	}

	/** G17: Gilt für Drops der anderen Slayer der eigene Mindestwert? */
	public boolean otherSlayers() {
		return hideOtherSlayerDrops && otherSlayerMinCoins > 0;
	}

	/** G15, G17: Braucht der Drop-Filter Preise? */
	public boolean needsPrices() {
		return enabled && isHidden(Keys.DROPS) && (dropMinCoins > 0 || otherSlayers());
	}

	public boolean isHidden(String key) {
		return hide.getOrDefault(key, false);
	}

	/** „Alle ausblenden“ / „Alle anzeigen“ für Gruppen und Drops (G0). */
	public void setAll(boolean hideAll) {
		hide.replaceAll((k, v) -> hideAll);
		showDrop.replaceAll((k, v) -> !hideAll);
	}

	/** Schalter-Schlüssel – auch für Sprachdateien und das Menü. */
	public static final class Keys {
		public static final String QUEST_STARTED = "questStarted";
		public static final String QUEST_GOAL = "questGoal";
		public static final String BOSS_SLAIN = "bossSlain";
		public static final String QUEST_COMPLETE = "questComplete";
		public static final String LEVEL_LINE = "levelLine";
		public static final String MADDOX_TALK = "maddoxTalk";
		public static final String RNG_METER = "rngMeter";
		public static final String QUEST_FAILED = "questFailed";
		public static final String LEVEL_UP = "levelUp";
		public static final String HELLION_SPAM = "hellionSpam";
		public static final String MINIBOSS_CREDIT = "minibossCredit";
		public static final String MADDOX_RING = "maddoxRing";
		public static final String AUTO_SLAYER_COST = "autoSlayerCost";
		public static final String MINIBOSS_SPAWN = "minibossSpawn";
		public static final String BOSS_SPAWNED = "bossSpawned";
		/** „+5 Kill Combo …“ und „Your Kill Combo has expired …“ */
		public static final String KILL_COMBO = "killCombo";
		/** „[Sacks] +12 items. (Last 30s.)“ – gilt überall, nicht nur bei Blaze. */
		public static final String SACKS = "sacks";
		/** Gruppen-Schalter für den Drop-Filter insgesamt (aus = alle Drops anzeigen). */
		public static final String DROPS = "drops";
		/** „Your Slayer Kill gave you 160 HP healing …“ */
		public static final String SLAYER_HEAL = "slayerHeal";
		/** „Autopet equipped your [Lvl 100] … VIEW RULE“ – überall. */
		public static final String AUTOPET = "autopet";
		public static final String HOLIDAY_REMINDER = "holidayReminder";
		public static final String RADIO = "radio";
		public static final String IMMUNE_MAGIC = "immuneMagic";
		public static final String EVENT_EXP = "eventExp";
		public static final String MOB_COCOON = "mobCocoon";
		public static final String LOADOUT = "loadout";
		public static final String RNG_RESELECT = "rngReselect";
		public static final String FLARE = "flare";
		public static final String HOPPITY = "hoppity";

		private Keys() {
		}
	}
}
