package dev.blazeutils.core.chat;

import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.state.Run;
import dev.blazeutils.core.text.Text;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * G14: ruhiger Chat im Bosskampf. Sofort zu sehen sind nur Boss-Zeilen, Warnungen und private Nachrichten, alles andere erscheint
 * nach dem Kampf. Was wichtig ist, steht hier; unbekannte Zeilen warten – verloren geht nichts.
 */
public final class QuietChat {
	/** So lange nach dem Schließen des Chats bleibt alles sichtbar: Dann kommt die Antwort auf das, was man getippt hat. */
	public static final long AFTER_CHAT_MS = 3_000;

	/** „From [MVP+] Steve: hi“, auch mit Level und Symbol davor, wie manche Mods es umbauen. */
	private static final Pattern PRIVATE = Pattern.compile("^(?:From|To) (?:\\S{1,16} ){0,4}?\\w{1,16}: ");
	/** „Party > [MVP+] Steve: hi“ – „Guild > Steve joined.“ zählt nicht. */
	private static final Pattern FRIENDS = Pattern.compile("^(?:Party|Guild|Officer|Co-op|[PGOC]) > .+?: ");
	private static final Pattern CANCELLED = Pattern.compile("^[\\w' ]+ was cancelled due to taking damage!$");
	private static final Pattern TRADE = Pattern.compile("^(?:\\[[^\\]]{2,12}\\] )?\\w{1,16} has sent you a trade request\\b.*");
	private static final Pattern LOADOUT = Pattern.compile("^Loadout \\d+ .*");
	/** Zeilen, die den Spieler gerade jetzt betreffen. „You …“ und „Your …“ gelten allgemein, siehe {@link #NOT_NOW}. */
	private static final String[] NOW = {"You ", "Your ", "This ability is on cooldown", "There are blocks in the way", "Not enough mana",
			"A Vanquisher is spawning nearby!", "[Important] ", "WARNING", "Evacuating ", "Warping", "Sending to server ", "SLAYEN'T!"};
	/** „You …“-Zeilen, die Zeit haben. */
	private static final String[] NOT_NOW = {"You earned ", "You were tipped ", "You are playing on profile"};

	private long chatOpenAt = Long.MIN_VALUE / 2;

	/**
	 * Werden Zeilen gerade zurückgehalten? Bei jedem Bild fragen, damit der offene Chat zählt.
	 *
	 * @param run laufender Run oder null
	 */
	public boolean holds(boolean on, Run run, boolean chatOpen, long now) {
		if (chatOpen) chatOpenAt = now;
		return on && run != null && run.fighting(now) && now - chatOpenAt >= AFTER_CHAT_MS;
	}

	/**
	 * @param raw     Zeile, wie sie ankam (Einrückung zählt, mehrere Zeilen in einer Nachricht sind erlaubt)
	 * @param friends Party-, Gilden- und Co-op-Chat auch zeigen
	 */
	public static boolean important(String raw, boolean friends) {
		for (String line : raw.split("\n")) if (importantLine(line, friends)) return true;
		return false;
	}

	/**
	 * Rahmen ohne Inhalt weglassen: War die Zeile zwischen zwei Trennlinien wichtig, stand sie schon im Kampf da und übrig
	 * bliebe nach dem Kampf nur ihr Rahmen.
	 */
	public static <T> List<T> withoutEmptyFrames(Collection<T> lines, Function<T, String> text) {
		List<T> out = new ArrayList<>();
		int open = -1; // letzte Trennlinie, seit der nur Leerzeilen kamen
		for (T line : lines) {
			String t = Text.clean(text.apply(line));
			if (!Text.isSeparator(t)) open = -1;
			else if (!t.isEmpty()) {
				if (open >= 0 && t.equals(Text.clean(text.apply(out.get(open))))) {
					out.subList(open, out.size()).clear();
					open = -1;
					continue;
				}
				open = out.size();
			}
			out.add(line);
		}
		return out;
	}

	private static boolean importantLine(String raw, boolean friends) {
		String t = Text.clean(raw);
		if (Text.isSeparator(t)) return false;
		if (t.startsWith("◆ ") || t.startsWith("[Dump] ") || t.startsWith("▌ ")) return true; // eigene Meldung, eigenes Schlüsselwort (G9)
		if (PRIVATE.matcher(t).find()) return true;
		if (FRIENDS.matcher(t).find()) return friends;
		switch (ChatParser.parse(raw).type()) {
			case SACKS, HOLIDAY_REMINDER, RADIO, EVENT_EXP, HOPPITY, KILL_COMBO, COMBO_EXPIRED, MOB_COCOONED -> {
				return false;
			}
			case OTHER -> {
			}
			default -> {
				return true; // Quest, Boss, Drops, Tod, Attunement, Loadout, Pet …
			}
		}
		for (String s : NOT_NOW) if (t.startsWith(s)) return false;
		if (t.startsWith("» You died!")) return true;
		// Eingerückte Zeilen gehören zu einem mittigen Block wie „LEVEL UP“
		if (Text.stripFormatting(raw).startsWith(" ")) return false;
		for (String s : NOW) if (t.startsWith(s)) return true;
		return CANCELLED.matcher(t).matches() || TRADE.matcher(t).matches() || LOADOUT.matcher(t).matches();
	}
}
