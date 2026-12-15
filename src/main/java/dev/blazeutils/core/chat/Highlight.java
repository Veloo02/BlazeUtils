package dev.blazeutils.core.chat;

import java.util.List;
import java.util.Locale;

/** G9: Chatzeilen mit Schlüsselwörtern (eigener Name, „Inferno“, Carry-Kunden …) erkennen. */
public final class Highlight {
	private Highlight() {
	}

	/** @return erstes passendes Wort (Groß-/Kleinschreibung egal, ganze Wörter) oder null */
	public static String match(String clean, List<String> words) {
		if (clean == null || words == null) return null;
		String s = clean.toLowerCase(Locale.ROOT);
		for (String w : words) {
			if (w == null || w.isBlank()) continue;
			String k = w.strip().toLowerCase(Locale.ROOT);
			int i = s.indexOf(k);
			while (i >= 0) {
				boolean left = i == 0 || !Character.isLetterOrDigit(s.charAt(i - 1)) && s.charAt(i - 1) != '_';
				int e = i + k.length();
				boolean right = e >= s.length() || !Character.isLetterOrDigit(s.charAt(e)) && s.charAt(e) != '_';
				if (left && right) return w.strip();
				i = s.indexOf(k, i + 1);
			}
		}
		return null;
	}
}
