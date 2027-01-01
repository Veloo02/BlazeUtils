package dev.blazeutils.core.parse;

import dev.blazeutils.core.chat.ChatFilter;
import dev.blazeutils.core.chat.ChatFilterSettings;
import dev.blazeutils.core.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * R2 Muster-Tester: Welches Signal und welche Filterregel greift bei einer Zeile? Für {@code /blazeutils regex}
 * und das Testfeld im Menü. Prüft Chat- und Namensschild-Muster; nur Anzeige, ändert nichts.
 */
public final class PatternTester {
	private PatternTester() {
	}

	/**
	 * @param line Zeile wie im Chat oder auf dem Namensschild (§-Codes erlaubt)
	 * @return lesbare Ergebniszeilen, mindestens eine
	 */
	public static List<String> test(String line, ChatFilterSettings settings) {
		return test(line, settings, new ChatFilter());
	}

	public static List<String> test(String line, ChatFilterSettings settings, ChatFilter filter) {
		List<String> out = new ArrayList<>();
		String clean = Text.clean(line).strip();
		out.add("Cleaned: \"" + clean + "\"");

		ChatParser.ChatEvent e = ChatParser.parse(line);
		if (e.type() != ChatParser.Type.OTHER) {
			StringBuilder b = new StringBuilder("Chat: " + e.type());
			if (!e.name().isEmpty()) b.append(" · name \"").append(e.name()).append("\"");
			if (e.number() >= 0) b.append(" · number ").append(e.number());
			if (!e.rarity().isEmpty()) b.append(" · ").append(e.rarity());
			if (e.magicFind() >= 0) b.append(" · Magic Find ").append(e.magicFind()).append(" %");
			e.attunement().ifPresent(a -> b.append(" · Attunement ").append(a));
			out.add(b.toString());
			// Filter so prüfen, als liefe gerade eine Blaze-Quest
			ChatFilter.Decision d = filter.decide(e, settings, true, 0);
			out.add(d.hide() ? "Filter: hidden (rule " + d.reason() + ")" : "Filter: shown");
			if (e.type() == ChatParser.Type.DROP) {
				ChatFilter.Decision o = filter.decide(e, settings, false, true, 0);
				out.add(o.hide() ? "Filter at other slayers: hidden (rule " + o.reason() + ")" : "Filter at other slayers: shown");
			}
		}

		NameplateParser.boss(clean).ifPresent(t -> out.add("Nametag: boss · HP " + t.hp() + (t.dead() ? " (dead)" : "")));
		NameplateParser.attunement(clean).ifPresent(a -> out.add("Nametag: attunement " + a.attunement()
				+ (a.hitsLeft() >= 0 ? " · " + a.hitsLeft() + " hits" : "")));
		NameplateParser.owner(clean).ifPresent(o -> out.add("Nametag: boss of \"" + o + "\""));
		if (NameplateParser.isDemon(clean)) out.add("Nametag: demon " + (NameplateParser.isQuazii(clean) ? "Quazii" : "Typhoeus"));
		NameplateParser.timerSeconds(clean).ifPresent(sec -> out.add("Nametag: time limit " + sec + " s"));

		if (out.size() == 1) out.add("No pattern matched.");
		return out;
	}

	/** G10: typische Zeilen für die Filter-Vorschau (Beispiele aus docs/HYPIXEL-SIGNALS.md). */
	public static final List<String> PREVIEW_LINES = List.of(
			"SLAYER QUEST STARTED!",
			"» Slay 28,000 Combat XP worth of Blazes.",
			"NICE! SLAYER BOSS SLAIN!",
			"SLAYER QUEST COMPLETE!",
			"Blaze Slayer LVL 7 - Next LVL in 123,456 XP!",
			"RNG Meter - 1,234,567 Stored XP",
			"» Talk to Maddox to claim your Blaze Slayer XP!",
			"RARE DROP! (Enchanted Blaze Powder) (+250% ✯ Magic Find)",
			"VERY RARE DROP! (Kelvin Inverter) (+250% ✯ Magic Find)",
			"PRAY TO RNGESUS DROP! (High Class Archfiend Dice) (+250% ✯ Magic Find)",
			"SLAYER QUEST FAILED!",
			"This enemy is currently immune to magic damage!",
			"VERY RARE DROP! (Undead Catalyst) (+250% ✯ Magic Find)",
			"INSANE DROP! (Judgement Core) (+250% ✯ Magic Find)");

	/** G17: Diese Vorschauzeilen kommen von anderen Slayern. */
	private static final Set<String> OTHER_SLAYER_ITEMS = Set.of("Undead Catalyst", "Judgement Core");

	/** Eine Vorschauzeile: Text und ob sie bei den aktuellen Einstellungen angezeigt wird. */
	public record Preview(String line, boolean shown) {
	}

	/** G10: zeigt sofort, was der Filter mit {@link #PREVIEW_LINES} macht (als liefe die passende Quest). */
	public static List<Preview> preview(ChatFilterSettings settings) {
		return preview(settings, new ChatFilter());
	}

	public static List<Preview> preview(ChatFilterSettings settings, ChatFilter filter) {
		List<Preview> out = new ArrayList<>();
		for (String line : PREVIEW_LINES) {
			ChatParser.ChatEvent e = ChatParser.parse(line);
			boolean other = OTHER_SLAYER_ITEMS.contains(e.name());
			boolean hide = e.type() != ChatParser.Type.OTHER && filter.decide(e, settings, !other, other, 0).hide();
			out.add(new Preview(line, !hide));
		}
		return out;
	}
}
