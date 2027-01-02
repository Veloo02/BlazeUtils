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
		green("B14", "calculates damage per second from the visible boss HP");
		green("B15", "estimate from visible HP and your own past runs");
		green("B17", "only colors the crosshair using info the game already shows");
		green("B30", "reads your own hearts, which you see anyway");
		green("B31", "banner from the visible boss HP");
		green("B16", "shows the visible attunement as a ring – display only");
		green("B18", "derives hits from the visible ♨ counter and the chat message");
		green("B21", "calculates with the visible demon HP");
		green("B32", "only notices that the boss nametag is missing");
		green("I11", "local sound from the visible countdown");
		green("D8", "own stats from saved drops");
		green("E14", "ticked off by hand, no action in game");
		green("H14", "different look for the spawn display");
		green("D15", "own stats from drop messages");
		green("R8", "only measures this mod");
		green("C14", "own goal, local only");
		green("O5", "local sound from the visible attunement");
		green("I6", "visual effect from visible values");
		green("E13", "reads the visible purse in the sidebar");
		green("K13", "own stats, local only");
		green("E10", "own reminder list, nothing gets equipped");
		green("K15", "suggestion from public prices, the player sells");
		green("K18", "shows public Bazaar/AH prices");
		green("B40", "only highlights a slot, the player switches");
		green("K16", "calculation from the RNG chat line and public prices");
		green("B39", "own PB against visible boss HP, display only");
		green("B38", "compares own estimate with the visible timer, hint only");
		green("B41", "calculation from visible boss HP and own DPS");
		green("K19", "own inventory + public prices, the player sells");
		green("K21", "own stats + public prices");
		green("E6", "reads names and lore of your own items, checklist only");
		green("F3", "own setting, display only");
		green("G7", "only locally replaces your drop line with a shorter one, original on hover");
		green("G8", "only merges repeated lines in your own chat");
		green("G9", "only locally marks lines with keywords");
		green("G12", "only hides chat lines locally, like the rest of the chat filter");
		green("G14", "only shows other chat lines later, in your own chat window");
		green("G16", "only hides chat lines locally, like the rest of the chat filter");
		green("E7", "reads item names in your own inventory");
		green("E8", "reads pet messages in chat, hint only");
		green("D16", "local screenshot like F2, no input to the game");
		green("D13", "only colors in your own lists");
		green("D4", "reads the RNG Meter chat line and Slayer menus you open, calculates progress, display only");
		green("D12", "suggestion from prices + XP goals, the player chooses");
		green("B19", "vanilla crosshair target + its visible nametag, display only");
		green("B9", "time left of the visible poison symbol on the boss nametag");
		green("B42", "own clock from the visible flare and chat messages, display only");
		green("E18", "reads the loadout message in chat, display only");
		green("E19", "reads pet messages in chat and the tab list, display only");
		green("U2", "only reads the menu you opened yourself, clicks nothing");
		green("U4", "one click sends one /bz command, as if you typed it – never by itself");
		green("U5", "own notes beside the menu, puts nothing in and fuses nothing");
		green("E4", "reads the visible area in the sidebar");
		green("E11", "reads your own inventory");
		green("E12", "reads your own inventory");
		green("K4", "stores public prices locally");
		green("K5", "local message, doesn't trade");
		green("K9", "own calculation, local only");
		// Splits & Session
		green("C1", "own stopwatch from chat and sidebar, changes nothing in the game");
		green("C3", "own stats from chat and sidebar");
		green("C13", "compares visible boss HP with your own PB progression");
		green("C16", "only measures how fast world time arrives from the server");
		green("C17", "own PBs, local only");
		green("H4", "wiki rule + sidebar progress, only shows a possibility");
		green("F12", "own values in one line");
		green("E3", "local hint, starts nothing itself");
		green("E17", "reacts to the Maddox line in chat, clicks nothing");
		green("C15", "own PB, local sound");
		green("O6", "text for your own local sounds");
		green("D11", "reads Magic Find from the drop message in chat");
		green("F7", "buttons in your own chat lines: only open the menu or copy to clipboard – you click yourself");
		green("B13", "shows boss nametag values compactly in one line");
		green("L3", "own goals from own stats, local only");
		green("C20", "only reads your own movement to pause the session clock – sends nothing");
		green("L1", "reads the level line from chat");
		green("I8", "only flashes your own window in the taskbar");
		// Loot & Profit
		green("D2", "prices come from the public Hypixel API, not the game server");
		green("D3", "reacts to the drop message in chat");
		green("D14", "only checks your own inventory");
		green("K1", "adds price and chance to the tooltip – visual only");
		green("K6", "only calculates your own profit stats differently");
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
		green("F5", "only talks to GitHub, never to the game server – you choose if it installs");
		green("F11", "extra button in your own Esc menu");
		green("G0", "hides chat lines only for you – the server notices nothing");
		green("I1", "big display of events the game reports");
		green("I1b", "small hints from events the game reports");
		green("R1", "only shows what the mod itself detected – for debugging");
		// 🟡 – nicht gebaut, aber falls doch: standardmäßig aus
		yellow("B11", "changes what you see – grey area, at your own risk");
		yellow("B12", "colors entities – grey area, at your own risk");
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
