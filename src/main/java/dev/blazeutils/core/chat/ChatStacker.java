package dev.blazeutils.core.chat;

import dev.blazeutils.core.text.Text;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.regex.Pattern;

/**
 * G8: zählt, wie oft eine Chatzeile schon kam – egal wie lange es her ist und was dazwischen stand (Nutzerwunsch 0.3.33:
 * „bis ins unendliche“). Leer- und Trennzeilen zählen nicht, sonst fielen die Rahmen von Meldungen auseinander.
 */
public final class ChatStacker {
	/** So viele verschiedene Zeilen bleiben im Gedächtnis (einige MB); vergessen wird die, die am längsten nicht kam. */
	public static final int MAX_LINES = 20_000;
	/** Uhrzeit, die andere Mods vor die Zeile setzen – sonst wäre jede Minute eine neue Zeile. */
	private static final Pattern TIMESTAMP = Pattern.compile("^[\\[(<]\\d{1,2}:\\d{2}(?::\\d{2})?(?: ?[AaPp][Mm])?[\\])>] ?");

	private final Map<String, Integer> counts = new LinkedHashMap<>(256, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
			return size() > MAX_LINES;
		}
	};

	/** Woran gleiche Zeilen erkannt werden: Text ohne Farben und Uhrzeit; leer = wird nie gestapelt. */
	public static String key(String raw) {
		String s = Text.clean(raw);
		if (Text.isSeparator(s)) return "";
		String t = TIMESTAMP.matcher(s).replaceFirst("");
		return t.isEmpty() ? s : t;
	}

	/** @return wie oft diese Zeile jetzt da war (1 = zum ersten Mal), 0 = nicht stapelbar */
	public int count(String key) {
		return key.isEmpty() ? 0 : counts.merge(key, 1, Integer::sum);
	}

	/** Zähler hinter der Zeile, ohne „×“ (Nutzerwunsch 0.3.48). */
	public static String suffix(int count) {
		return " (" + count + ")";
	}

	/**
	 * Rahmen aufräumen: Fehlt die letzte Zeile zwischen zwei gleichen Trennlinien, sind die Linien übrig.
	 *
	 * @param text Zeile i des Chats (0 = neueste), die entfernte Zeile fehlt schon
	 * @param size Anzahl der Zeilen
	 * @param at   Index, an dem jetzt die nächstältere Zeile steht
	 * @return {erster, letzter Index}, die weg können, oder null
	 */
	public static int[] emptyFrame(IntFunction<String> text, int size, int at) {
		int newer = at - 1, older = at;
		while (newer >= 0 && Text.clean(text.apply(newer)).isEmpty()) newer--;
		while (older < size && Text.clean(text.apply(older)).isEmpty()) older++;
		if (newer >= 0 && older < size) {
			String line = Text.clean(text.apply(newer));
			if (Text.isSeparator(line) && line.equals(Text.clean(text.apply(older)))) return new int[]{newer, older};
		}
		// Leerzeile darüber und darunter: eine reicht
		return newer < at - 1 && older > at ? new int[]{at, at} : null;
	}
}
