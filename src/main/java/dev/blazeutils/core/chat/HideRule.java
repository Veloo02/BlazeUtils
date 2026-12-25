package dev.blazeutils.core.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * G16: eine Chatzeile, die der Spieler im eigenen Chatfenster ausgeblendet hat. Zahlen dürfen immer abweichen („+24 items“
 * trifft auch „+371 items“); Wörter wie Spielernamen kann er zusätzlich freigeben. Reines Datenobjekt für Gson.
 */
public final class HideRule {
	/** Zahl mit Trennzeichen und Kürzel: „1,500“, „3.5“, „1.2M“, „950k“. */
	private static final Pattern NUMBER = Pattern.compile("\\d[\\d.,]*(?:[kKmMbB](?![A-Za-z]))?");

	private static final Pattern RANK = Pattern.compile("\\[(?:VIP|MVP|YOUTUBE|ADMIN|GM|MOD|HELPER)\\+{0,2}]");

	/** Zeile, aus der die Regel entstand – siehe {@link ChatStacker#key}. */
	public String text = "";
	/** Nummern der freigegebenen Wörter: Dort darf beliebiger Text stehen, mindestens ein Wort. */
	public TreeSet<Integer> any = new TreeSet<>();
	/** So viele Zeilen hat die Regel schon ausgeblendet. */
	public long hidden;

	/** Wörter mit „#“ statt Zahlen, null = freigegeben (mehrere hintereinander zählen als eins). */
	private transient String[] pattern;

	public static HideRule of(String line) {
		HideRule r = new HideRule();
		r.text = line;
		return r;
	}

	/** Zeile ohne ihre Zahlen – daran erkennt man, dass nur die Werte andere sind. */
	public static String withoutNumbers(String line) {
		return NUMBER.matcher(line).replaceAll("#");
	}

	/** Wort in Text und Zahlen zerlegen, abwechselnd und mit Text zuerst: „[119]“ → „[“, „119“, „]“. */
	public static List<String> parts(String word) {
		List<String> out = new ArrayList<>();
		Matcher m = NUMBER.matcher(word);
		int from = 0;
		while (m.find()) {
			out.add(word.substring(from, m.start()));
			out.add(m.group());
			from = m.end();
		}
		out.add(word.substring(from));
		return out;
	}

	private static String[] split(String s) {
		return s.strip().split("\\s+");
	}

	/** Wörter der Zeile, wie sie dastand (für die Anzeige). */
	public String[] words() {
		return split(text == null ? "" : text);
	}

	public boolean isAny(int word) {
		return any != null && any.contains(word);
	}

	/**
	 * Wort freigeben oder wieder festlegen. Bei einem Spielernamen geht der Rang davor mit, der wechselt ja genauso.
	 *
	 * @return false, wenn kein festes Wort übrig bliebe – sonst träfe die Regel jede Zeile
	 */
	public boolean toggle(int word) {
		String[] words = words();
		TreeSet<Integer> next = any == null ? new TreeSet<>() : new TreeSet<>(any);
		boolean free = next.add(word);
		if (!free) next.remove(word);
		if (word > 0 && RANK.matcher(words[word - 1]).matches()) {
			if (free) next.add(word - 1);
			else next.remove(word - 1);
		}
		if (next.size() >= words.length) return false;
		any = next;
		pattern = null;
		return true;
	}

	/** Trifft die Regel diese Zeile? */
	public boolean matches(String line) {
		return !line.isBlank() && matches(split(withoutNumbers(line)));
	}

	/** Erste passende Regel oder null. */
	public static HideRule find(List<HideRule> rules, String line) {
		if (rules == null || rules.isEmpty() || line.isBlank()) return null;
		String[] words = split(withoutNumbers(line));
		for (HideRule r : rules) if (r != null && r.matches(words)) return r;
		return null;
	}

	private String[] pattern() {
		if (pattern == null) {
			String[] words = split(withoutNumbers(text == null ? "" : text));
			List<String> p = new ArrayList<>();
			boolean fixed = false;
			for (int i = 0; i < words.length; i++) {
				if (!isAny(i)) {
					p.add(words[i]);
					fixed |= !words[i].isEmpty();
				} else if (p.isEmpty() || p.getLast() != null) p.add(null);
			}
			pattern = fixed ? p.toArray(new String[0]) : new String[0]; // ohne festes Wort (Config von Hand geändert) trifft sie nichts
		}
		return pattern;
	}

	private boolean matches(String[] line) {
		String[] p = pattern();
		if (p.length == 0) return false;
		int i = 0, at = 0; // Stelle in der Regel, in der Zeile
		int gap = -1, gapEnd = 0; // letztes freigegebenes Wort und bis wohin es gerade reicht
		while (at < line.length) {
			if (i < p.length && p[i] == null) {
				gap = i++;
				gapEnd = ++at;
			} else if (i < p.length && p[i].equals(line[at])) {
				i++;
				at++;
			} else if (gap >= 0) { // freigegebene Stelle um ein Wort verlängern
				i = gap + 1;
				at = ++gapEnd;
			} else return false;
		}
		return i == p.length;
	}
}
