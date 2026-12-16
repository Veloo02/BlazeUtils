package dev.blazeutils.core.rules;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * N15 Ampel & „Warum erlaubt?“: Für jeden Schalter im Menü ein Satz, warum das Feature zu den Hypixel-Regeln passt
 * (CLAUDE.md → Hypixel-Regeln). 🟡-Features sind standardmäßig aus und tragen den Hinweis „auf eigenes Risiko“.
 */
public final class FeatureRules {
	public enum Light { GREEN, YELLOW }

	public record Rule(String id, Light light, String why) {
	}

	private static final Map<String, Rule> RULES = new LinkedHashMap<>();

	private static void green(String id, String why) {
		RULES.put(id, new Rule(id, Light.GREEN, why));
	}

	private static void yellow(String id, String why) {
		RULES.put(id, new Rule(id, Light.YELLOW, why));
	}

	static {
		// Kampf
		green("B1", "only reads the visible attunement nametag of your own boss and shows it bigger");
		green("B2", "compares the dagger in your hand with the visible attunement – you switch yourself");
		green("B3", "reads HP from the visible boss nametag and works out the phase");
		green("B4", "shows HP and attunement from the visible demon nametags");
		green("B6", "reads the visible pillar countdown; you hit it yourself");
		green("B7", "warning from the boss HP the nametag already shows");
		green("B14", "calculates damage per second from the visible boss HP");
		green("B15", "estimate from visible HP and your own past runs");
		green("B17", "only colors the crosshair using info the game already shows");
		green("B30", "reads your own hearts, which you see anyway");
		green("B31", "banner from the visible boss HP");
		green("B33", "counts visible hit counters and chat messages");
		green("B16", "shows the visible attunement as a ring – display only");
		green("B18", "derives hits from the visible ♨ counter and the chat message");
		green("B21", "calculates with the visible demon HP");
		green("B25", "compares the pillar's visible time and hits left");
		green("B32", "only notices that the boss nametag is missing");
		green("B34", "short text tips, no action");
		green("M5", "one-time text tips, no action");
		green("I11", "local sound from the visible countdown");
		green("H7", "own stats from saved spawn times");
		green("D8", "own stats from saved drops");
		green("C22", "own labels for your own stats");
		green("L12", "own stats, local only");
		green("J6", "own bookkeeping, local only");
		green("J7", "own notes, local only");
		green("J12", "calculator, sends nothing");
		green("J13", "own record, the player copies it themselves");
		green("E14", "ticked off by hand, no action in game");
		green("H2", "tracks the visible sidebar number");
		green("H14", "different look for the spawn display");
		green("D15", "own stats from drop messages");
		green("R8", "only measures this mod");
		green("C14", "own goal, local only");
		green("C27", "measures visible pillar hits");
		green("C28", "measures the visible ♨ counter");
		green("O5", "local sound from the visible attunement");
		green("B22", "different look for the visible hits left");
		green("I6", "visual effect from visible values");
		green("H11", "display from chat messages");
		green("E13", "reads the visible purse in the sidebar");
		green("C30", "own stats from visible boss HP");
		green("K13", "own stats, local only");
		green("B29", "fixed values from the wiki, display only");
		green("E10", "own reminder list, nothing gets equipped");
		green("E16", "reads names of your own gear, own stats");
		green("H3", "own stats from sidebar area and spawn times");
		green("K15", "suggestion from public prices, the player sells");
		green("K18", "shows public Bazaar/AH prices");
		green("K17", "own stats, local sound");
		green("B40", "only highlights a slot, the player switches");
		green("K16", "calculation from the RNG chat line and public prices");
		green("B39", "own PB against visible boss HP, display only");
		green("B38", "compares own estimate with the visible timer, hint only");
		green("C33", "own stats from run history");
		green("B41", "calculation from visible boss HP and own DPS");
		green("K19", "own inventory + public prices, the player sells");
		green("K21", "own stats + public prices");
		green("C34", "own stats from run history");
		green("C35", "own stats, chat hint only");
		green("E6", "reads names and lore of your own items, checklist only");
		green("F3", "own setting, display only");
		green("Q6", "goes to your own Discord, not to Hypixel; off by default");
		green("G7", "only locally replaces your drop line with a shorter one, original on hover");
		green("G8", "only merges repeated lines in your own chat");
		green("G9", "only locally marks lines with keywords");
		green("G12", "only hides chat lines locally, like the rest of the chat filter");
		green("E7", "reads item names in your own inventory");
		green("E8", "reads pet messages in chat, hint only");
		green("H10", "reads the action bar and sidebar, hint only");
		green("D16", "local screenshot like F2, no input to the game");
		green("D13", "only colors in your own lists");
		green("D4", "reads the RNG Meter chat line, calculates progress, display only");
		green("D12", "suggestion from prices + XP goals, the player chooses");
		green("B19", "vanilla crosshair target + its visible nametag, display only");
		green("B9", "time left of the visible poison symbol on the boss nametag");
		green("E4", "reads the visible area in the sidebar");
		green("E11", "reads your own inventory");
		green("E12", "reads your own inventory");
		green("M10", "extra explanations");
		green("K4", "stores public prices locally");
		green("K5", "local message, doesn't trade");
		green("K9", "own calculation, local only");
		green("B35", "only records what visibly happened in the fight");
		// Splits & Session
		green("C1", "own stopwatch from chat and sidebar, changes nothing in the game");
		green("C3", "own stats from chat and sidebar");
		green("C13", "compares visible boss HP with your own PB progression");
		green("C16", "only measures how fast world time arrives from the server");
		green("C17", "own PBs, local only");
		green("C19", "own stats, local only");
		green("H12", "progress from the sidebar, own PBs");
		green("H4", "wiki rule + sidebar progress, only shows a possibility");
		green("F12", "own values in one line");
		green("E3", "local hint, starts nothing itself");
		green("E17", "reacts to the Maddox line in chat, clicks nothing");
		green("L9", "challenges from own stats, local only");
		green("C15", "own PB, local sound");
		green("L6", "own stats, local only");
		green("O6", "text for your own local sounds");
		green("D11", "reads Magic Find from the drop message in chat");
		green("C8", "own session stats as a local chat line");
		green("F7", "buttons in your own chat lines: only open the menu or copy to clipboard – you click yourself");
		green("B13", "shows boss nametag values compactly in one line");
		green("L3", "own goals from own stats, local only");
		green("C20", "only reads your own movement to pause the session clock – sends nothing");
		green("C21", "own stats from the previous day, local only");
		green("L1", "reads the level line from chat");
		green("L4", "own milestones, local only");
		green("M6", "tips from your own times, after the kill");
		green("I8", "only flashes your own window in the taskbar");
		// Loot & Profit
		green("D2", "prices come from the public Hypixel API, not the game server");
		green("D3", "reacts to the drop message in chat");
		green("D14", "only checks your own inventory");
		green("K1", "adds price and chance to the tooltip – visual only");
		green("K6", "only calculates your own profit stats differently");
		green("K10", "only reads the purse from the sidebar");
		green("K2", "only adds up your own inventory with public Bazaar prices");
		green("K3", "tooltip hint on how best to sell – you sell yourself");
		// Vorbereitung
		green("E1", "only checks your own hotbar and shows what's missing");
		green("E2", "timer starts when chat reports eating");
		green("E5", "reacts to the miniboss message in chat");
		green("E15", "hint from sidebar area and your own Gummy timer");
		green("H1", "progress is in the sidebar anyway");
		green("H5", "reads HP from the visible miniboss nametag, start from the chat message");
		green("H13", "hint from sidebar progress");
		// Oberfläche, Chat, Carry
		green("F11", "extra button in your own Esc menu");
		green("G0", "hides chat lines only for you – the server notices nothing");
		green("I1", "big display of events the game reports");
		green("I1b", "small hints from events the game reports");
		green("J1", "counts kills via the visible nametag of the customer's boss");
		green("R1", "only shows what the mod itself detected – for debugging");
		green("J3", "own carry bookkeeping, local only");
		// 🟡 – nicht gebaut, aber falls doch: standardmäßig aus
		yellow("B11", "changes what you see – grey area, at your own risk");
		yellow("B12", "colors entities – grey area, at your own risk");
		yellow("B23", "direction arrow to the pillar – grey area, at your own risk");
	}

	private FeatureRules() {
	}

	public static Optional<Rule> of(String id) {
		return Optional.ofNullable(RULES.get(id));
	}

	public static Map<String, Rule> all() {
		return java.util.Collections.unmodifiableMap(RULES);
	}

	/** Kurztext für den Tooltip im Menü. */
	public static String tooltip(String id) {
		Rule r = RULES.get(id);
		if (r == null) return "";
		return (r.light() == Light.GREEN ? "Allowed: " : "At your own risk, off by default: ") + r.why();
	}
}
