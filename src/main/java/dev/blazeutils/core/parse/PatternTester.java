package dev.blazeutils.core.parse;

import dev.blazeutils.core.chat.ChatFilter;
import dev.blazeutils.core.chat.ChatFilterSettings;
import dev.blazeutils.core.text.Text;

import java.util.ArrayList;
import java.util.List;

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
		List<String> out = new ArrayList<>();
		String clean = Text.clean(line).strip();
		out.add("Bereinigt: „" + clean + "“");

		ChatParser.ChatEvent e = ChatParser.parse(line);
		if (e.type() != ChatParser.Type.OTHER) {
			StringBuilder b = new StringBuilder("Chat: " + e.type());
			if (!e.name().isEmpty()) b.append(" · Name „").append(e.name()).append("“");
			if (e.number() >= 0) b.append(" · Zahl ").append(e.number());
			if (!e.rarity().isEmpty()) b.append(" · ").append(e.rarity());
			if (e.magicFind() >= 0) b.append(" · Magic Find ").append(e.magicFind()).append(" %");
			e.attunement().ifPresent(a -> b.append(" · Attunement ").append(a));
			out.add(b.toString());
			// Filter so prüfen, als liefe gerade eine Blaze-Quest (frische Instanz, zählt nichts mit)
			ChatFilter.Decision d = new ChatFilter().decide(e, settings, true, 0);
			out.add(d.hide() ? "Filter: ausgeblendet (Regel " + d.reason() + ")" : "Filter: wird angezeigt");
		}

		NameplateParser.boss(clean).ifPresent(t -> out.add("Namensschild: Boss · HP " + t.hp() + (t.dead() ? " (tot)" : "")));
		NameplateParser.attunement(clean).ifPresent(a -> out.add("Namensschild: Attunement " + a.attunement()
				+ (a.hitsLeft() >= 0 ? " · noch " + a.hitsLeft() + " Treffer" : "")));
		NameplateParser.pillar(clean).ifPresent(p -> out.add("Namensschild: Fire Pillar " + p.seconds() + " s · " + p.hits() + " Treffer"));
		NameplateParser.owner(clean).ifPresent(o -> out.add("Namensschild: Boss von „" + o + "“"));
		if (NameplateParser.isDemon(clean)) out.add("Namensschild: Dämon " + (NameplateParser.isQuazii(clean) ? "Quazii" : "Typhoeus"));
		NameplateParser.timerSeconds(clean).ifPresent(sec -> out.add("Namensschild: Zeitlimit " + sec + " s"));

		if (out.size() == 1) out.add("Kein Muster erkannt.");
		return out;
	}
}
