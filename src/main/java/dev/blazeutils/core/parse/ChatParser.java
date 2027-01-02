package dev.blazeutils.core.parse;

import dev.blazeutils.core.model.Attunement;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.text.Numbers;
import dev.blazeutils.core.text.Text;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ordnet bereinigte Chatzeilen (System-Nachrichten, keine Actionbar) einem {@link ChatEvent} zu.
 * Vergleiche immer mit equals/startsWith auf dem getrimmten Text, damit Spielerchat nichts auslöst.
 * Signale: S1, S1b, S5a, S5b, S6a, S6b, S16, S17, S20, S23–S29, S38, S41, S42, S48.
 */
public final class ChatParser {
	private static final Pattern QUEST_GOAL = Pattern.compile("^» Slay ([0-9][0-9,.]*[kKmM]?) Combat XP worth of (.+?)\\.?$");
	private static final Pattern WRONG_ATT = Pattern.compile("^Strike using the (\\w+) attunement on your dagger!$");
	private static final Pattern LEVEL = Pattern.compile("^(\\w+) Slayer LVL (\\d+) - (?:Next LVL in ([0-9,]+) XP!|LVL MAXED OUT!)$");
	private static final Pattern LEVEL_UP = Pattern.compile("^LVL UP! ➜ (\\w+) Slayer LVL (\\d+)");
	private static final Pattern RNG = Pattern.compile("^RNG Meter - ([0-9,]+) Stored XP");
	private static final Pattern RNG_RESELECT = Pattern.compile("^RNG METER! Reselected the (.+?) for (.+?)!");
	private static final Pattern RNG_SET = Pattern.compile("^You set your (.+?) RNG Meter to drop (.+?)!$");
	private static final Pattern RNG_RESET = Pattern.compile("^You reset your selected drop for your (.+?) RNG Meter!$");
	private static final Pattern CLAIM = Pattern.compile("^» Talk to Maddox to claim your (\\w+ Slayer) XP");
	private static final Pattern AUTO_COST = Pattern.compile("^Took (.+) coins from your bank for auto-slayer\\.\\.\\.$");
	private static final Pattern MINIBOSS_NEW = Pattern.compile("^MINIBOSS! (?:The|A|An) (.+) spawned!");
	private static final Pattern MOB_COCOONED = Pattern.compile("^(?:CAUGHT! )?You cocooned an? .+!$");
	private static final Pattern LOADOUT = Pattern.compile("^You equipped Loadout \\d+!$");
	private static final Pattern EVENT_EXP = Pattern.compile("^You earned [0-9][0-9,.]* Event EXP from playing SkyBlock!$");
	private static final Pattern BOSS_SPAWNED = Pattern.compile("^SLAYER BOSS! The .* spawned!");
	private static final Pattern DROP = Pattern.compile(
			"^(PRAY TO RNGESUS|INSANE|CRAZY RARE|VERY RARE|UNCOMMON|SLAYER RARE|RARE) DROP!\\s*(.+)$");
	private static final Pattern MAGIC_FIND = Pattern.compile("\\(\\+\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)%?\\s*[^\\sA-Za-z0-9()]{0,2}\\s*Magic Find\\)\\s*$");
	private static final Pattern AMOUNT_PREFIX = Pattern.compile("^(\\d+)x\\s+(.+)$");
	private static final Pattern COMBO = Pattern.compile("^\\+(\\d+) Kill Combo");
	private static final Pattern COMBO_END = Pattern.compile("^Your Kill Combo has expired! You reached a (\\d+) Kill Combo!");

	private ChatParser() {
	}

	public enum Type {
		QUEST_STARTED, QUEST_GOAL, QUEST_COMPLETE, BOSS_SLAIN, BOSS_SPAWNED, QUEST_FAILED, QUEST_CANCELLED, COCOONED,
		MINIBOSS_SPAWNED, MINIBOSS_CREDIT, WRONG_ATTUNEMENT, HELLION_REDUCED, SLAYER_LEVEL, LEVEL_UP, RNG_METER, RNG_SET,
		MADDOX_TALK, MADDOX_RING, AUTO_SLAYER_COST, DROP, GUMMY_EATEN, KILL_COMBO, COMBO_EXPIRED, SACKS, DEATH, SLAYER_HEAL, AUTOPET, HOLIDAY_REMINDER, RADIO, IMMUNE_MAGIC, EVENT_EXP, MOB_COCOONED, LOADOUT, RNG_RESELECT, FLARE, HOPPITY, SEPARATOR, OTHER
	}

	/**
	 * Ein erkanntes Chat-Ereignis. Felder, die für den Typ keine Rolle spielen, sind leer bzw. -1.
	 *
	 * @param text bereinigter Text
	 * @param name Itemname, Miniboss-Name, Slayer-Typ, Mob-Typ …
	 * @param number Menge, Level, XP, Coins …
	 * @param rarity Drop-Präfix (z. B. „VERY RARE“)
	 * @param magicFind Magic Find aus der Drop-Zeile oder -1
	 */
	public record ChatEvent(Type type, String text, String name, long number, String rarity, double magicFind,
							Optional<Attunement> attunement) {
		static ChatEvent of(Type type, String text) {
			return new ChatEvent(type, text, "", -1, "", -1, Optional.empty());
		}

		static ChatEvent of(Type type, String text, String name, long number) {
			return new ChatEvent(type, text, name, number, "", -1, Optional.empty());
		}
	}

	/** Zu welchem Slayer eine {@code RNG_SET}-, {@code RNG_RESELECT}- oder „… to claim your Wolf Slayer XP!“-Zeile gehört. */
	public static Optional<Slayer> rngSlayer(String text) {
		for (Pattern p : List.of(RNG_SET, RNG_RESET)) {
			Matcher m = p.matcher(text);
			if (m.find()) return Slayer.fromName(m.group(1));
		}
		Matcher m = RNG_RESELECT.matcher(text);
		if (m.find()) return Slayer.fromName(m.group(2));
		m = CLAIM.matcher(text);
		return m.find() ? Slayer.fromName(m.group(1)) : Optional.empty();
	}

	/** Zeile klassifizieren. {@code raw} darf Formatcodes enthalten. */
	public static ChatEvent parse(String raw) {
		String t = Text.clean(raw);
		if (Text.isSeparator(t)) return ChatEvent.of(Type.SEPARATOR, t);

		switch (t) {
			case "SLAYER QUEST STARTED!" -> {
				return ChatEvent.of(Type.QUEST_STARTED, t);
			}
			case "SLAYER QUEST COMPLETE!" -> {
				return ChatEvent.of(Type.QUEST_COMPLETE, t);
			}
			case "NICE! SLAYER BOSS SLAIN!" -> {
				return ChatEvent.of(Type.BOSS_SLAIN, t);
			}
			case "SLAYER QUEST FAILED!" -> {
				return ChatEvent.of(Type.QUEST_FAILED, t);
			}
			case "Your Slayer Quest has been cancelled!" -> {
				return ChatEvent.of(Type.QUEST_CANCELLED, t);
			}
			case "YOU COCOONED YOUR SLAYER BOSS" -> {
				return ChatEvent.of(Type.COCOONED, t);
			}
			case "You received kill credit for assisting on a slayer miniboss!" -> {
				return ChatEvent.of(Type.MINIBOSS_CREDIT, t);
			}
			case "Your hit was reduced by Hellion Shield!" -> {
				return ChatEvent.of(Type.HELLION_REDUCED, t);
			}
			default -> {
			}
		}

		Matcher m;
		if ((m = QUEST_GOAL.matcher(t)).matches()) {
			return ChatEvent.of(Type.QUEST_GOAL, t, m.group(2), Numbers.parseShortLong(m.group(1), -1));
		}
		if ((m = WRONG_ATT.matcher(t)).matches()) {
			return new ChatEvent(Type.WRONG_ATTUNEMENT, t, m.group(1), -1, "", -1, Attunement.byName(m.group(1)));
		}
		if ((m = LEVEL.matcher(t)).matches()) {
			long toNext = m.group(3) == null ? 0 : Numbers.parseShortLong(m.group(3), -1);
			// number = XP bis zum nächsten Level (0 = maximal); Level steht im Namen „Blaze:7“
			return ChatEvent.of(Type.SLAYER_LEVEL, t, m.group(1) + ":" + m.group(2), toNext);
		}
		if ((m = LEVEL_UP.matcher(t)).find()) {
			return ChatEvent.of(Type.LEVEL_UP, t, m.group(1), Long.parseLong(m.group(2)));
		}
		// „RNG METER! Reselected the High Class Archfiend Dice for Blaze Slayer! CLICK HERE to select a new drop!“
		if ((m = RNG_RESELECT.matcher(t)).find()) {
			return ChatEvent.of(Type.RNG_RESELECT, t, m.group(1).strip(), -1);
		}
		// Die Zeile gibt es auch für Catacombs
		if (((m = RNG_SET.matcher(t)).find() || (m = RNG_RESET.matcher(t)).find()) && Slayer.fromName(m.group(1)).isPresent()) {
			return ChatEvent.of(Type.RNG_SET, t, m.groupCount() == 2 ? m.group(2).strip() : "", -1);
		}
		if ((m = RNG.matcher(t)).find()) {
			return ChatEvent.of(Type.RNG_METER, t, "", Numbers.parseShortLong(m.group(1), -1));
		}
		if (t.startsWith("» Talk to Maddox to claim your")) {
			return ChatEvent.of(Type.MADDOX_TALK, t);
		}
		if (t.startsWith("✆ RING...")) {
			return ChatEvent.of(Type.MADDOX_RING, t);
		}
		if ((m = AUTO_COST.matcher(t)).matches()) {
			return ChatEvent.of(Type.AUTO_SLAYER_COST, t, "", Numbers.parseShortLong(m.group(1).strip(), -1));
		}
		if ((m = MINIBOSS_NEW.matcher(t)).find()) {
			return ChatEvent.of(Type.MINIBOSS_SPAWNED, t, m.group(1), -1);
		}
		if (t.startsWith("SLAYER MINI-BOSS")) {
			return ChatEvent.of(Type.MINIBOSS_SPAWNED, t, t.substring("SLAYER MINI-BOSS".length()).strip(), -1);
		}
		if (BOSS_SPAWNED.matcher(t).find()) {
			return ChatEvent.of(Type.BOSS_SPAWNED, t);
		}
		if ((m = DROP.matcher(t)).matches()) {
			return parseDrop(t, m.group(1), m.group(2));
		}
		if (t.startsWith("You ate a Re-heated Gummy Polar Bear")) {
			return ChatEvent.of(Type.GUMMY_EATEN, t);
		}
		// C26: „☠ You were killed by Inferno Demonlord.“ / „☠ You burned to death.“ (❓ genaue Varianten per Dump prüfen)
		if (t.startsWith("☠ You ")) {
			return ChatEvent.of(Type.DEATH, t);
		}
		// „Your Slayer Kill gave you 160 HP healing for 10 seconds!“
		if (t.startsWith("Your Slayer Kill gave you ")) {
			return ChatEvent.of(Type.SLAYER_HEAL, t);
		}
		// „Autopet equipped your [Lvl 100] Subzero Wisp! VIEW RULE“
		if (t.startsWith("Autopet equipped your ")) {
			return ChatEvent.of(Type.AUTOPET, t);
		}
		// Event-Spam (Nutzerwunsch 0.3.17)
		if (t.equals("You haven't claimed your Holidays Rewards yet!") || t.equals("Talk to the Gingerbread Man in the Hub!")) {
			return ChatEvent.of(Type.HOLIDAY_REMINDER, t);
		}
		if (t.startsWith("Your radio ")) {
			return ChatEvent.of(Type.RADIO, t);
		}
		// Die zweite Zeile kommt vom Sven-Boss (Nutzer 01.01.2027)
		if (t.equals("This creature is immune to this kind of magic!") || t.equals("This enemy is currently immune to magic damage!")) {
			return ChatEvent.of(Type.IMMUNE_MAGIC, t);
		}
		// „CAUGHT! You cocooned a Smoldering Blaze!“ – egal welcher Mob; die Boss-Zeile (Großbuchstaben) bleibt COCOONED
		if (MOB_COCOONED.matcher(t).matches()) {
			return ChatEvent.of(Type.MOB_COCOONED, t);
		}
		// „HOPPITY'S HUNT A Chocolate Lunch Egg has appeared!“ – alle Hoppity-Zeilen
		if (t.regionMatches(true, 0, "Hoppity's Hunt", 0, 14)) {
			return ChatEvent.of(Type.HOPPITY, t);
		}
		// „Your previous SOS Flare was removed!“ (auch andere Flares)
		if (t.startsWith("Your previous ") && t.endsWith(" Flare was removed!")) {
			return ChatEvent.of(Type.FLARE, t);
		}
		if (LOADOUT.matcher(t).matches()) {
			return ChatEvent.of(Type.LOADOUT, t);
		}
		if (EVENT_EXP.matcher(t).matches()) {
			return ChatEvent.of(Type.EVENT_EXP, t);
		}
		if (t.startsWith("[Sacks] ")) {
			return ChatEvent.of(Type.SACKS, t);
		}
		if ((m = COMBO.matcher(t)).find()) {
			return ChatEvent.of(Type.KILL_COMBO, t, "", Long.parseLong(m.group(1)));
		}
		if ((m = COMBO_END.matcher(t)).find()) {
			return ChatEvent.of(Type.COMBO_EXPIRED, t, "", Long.parseLong(m.group(1)));
		}
		return ChatEvent.of(Type.OTHER, t);
	}

	/** „(5x Gabagool Distillate) (+123% ✯ Magic Find)“ → Item, Menge, MF. */
	/**
	 * Itemname säubern: Magic-Find-Endung (jedes Stern-Symbol), äußere Klammern, Mengen-Präfix bleibt.
	 * Repariert auch alte gespeicherte Namen wie „Blaze Ashes (+191★ Magic Find)“ oder „◆ Lavatears Rune I) (+180★ Magic Find“.
	 */
	public static String cleanItem(String name) {
		if (name == null) return "";
		// Symbol-Zeichen aus Ressourcenpaketen (Private Use Area, z. B. U+E027 vor „Fine Opal Gemstone“) entfernen
		String s = name.replaceAll("[\\uE000-\\uF8FF]", "").strip();
		// „RARE DROP! Inferno Fragment (3.5% Chance)“ – Chance-Endung statt Magic Find
		s = s.replaceAll("\\(\\s*[0-9][0-9,.]*\\s*%\\s*Chance\\)\\s*$", "").strip();
		s = s.replaceAll("\\)?\\s*\\(\\+\\s*[0-9][0-9,.]*%?\\s*[^\\sA-Za-z0-9()]{0,2}\\s*Magic Find\\)?\\s*$", "").strip();
		if (s.startsWith("(")) s = s.substring(1).strip();
		while (s.endsWith(")") && s.chars().filter(c -> c == ')').count() > s.chars().filter(c -> c == '(').count())
			s = s.substring(0, s.length() - 1).strip();
		return dev.blazeutils.core.loot.ItemIds.canonical(s); // „Fire Aspect 3“ → „Fire Aspect III“
	}

	static ChatEvent parseDrop(String text, String rarity, String rest) {
		double mf = -1;
		Matcher mfm = MAGIC_FIND.matcher(rest);
		if (mfm.find()) {
			mf = Double.parseDouble(mfm.group(1).replace(",", ""));
			rest = rest.substring(0, mfm.start()).strip();
		}
		String item = cleanItem(rest);
		long amount = 1;
		Matcher am = AMOUNT_PREFIX.matcher(item);
		if (am.matches()) {
			amount = Long.parseLong(am.group(1));
			item = cleanItem(am.group(2));
		}
		return new ChatEvent(Type.DROP, text, item, amount, rarity, mf, Optional.empty());
	}
}
