package dev.blazeutils.core.prep;

import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** E18: aktives Loadout aus dem Chat (S52). Nur Anzeige, kein Hinweis auf ein „falsches“ (Nutzerwunsch). */
public final class Loadout {
	private static final Pattern LINE = Pattern.compile("^(?:You equipped Loadout (\\d+)!|Loadout (\\d+) is already equipped!)$");
	private static final Pattern NAME = Pattern.compile("^(\\d{1,2})\\s*[=:.\\- ]\\s*(\\S.*)$");

	private int active = -1;
	private long since = -1;

	/** Chatzeile ohne §-Codes; true, wenn sich das Loadout dadurch geändert hat. */
	public boolean onChat(String text, long now) {
		Matcher m = LINE.matcher(text);
		if (!m.matches()) return false;
		int n = Integer.parseInt(m.group(1) != null ? m.group(1) : m.group(2));
		if (n == active) return false;
		active = n;
		since = now;
		return true;
	}

	/** Letzten Stand nach einem Neustart übernehmen. */
	public void restore(int number) {
		if (active < 0 && number > 0) active = number;
	}

	/** Nummer des Loadouts, -1 = noch nie gesehen. */
	public int active() {
		return active;
	}

	/** Zeitpunkt des letzten Wechsels, -1 = seit dem Start noch keiner. */
	public long since() {
		return since;
	}

	/** Eigene Namen aus „1 Boss, 6 Mobs“ (auch „1=Boss; 6: Mobs“); Unverständliches fällt weg. */
	public static Map<Integer, String> names(String input) {
		Map<Integer, String> out = new TreeMap<>();
		if (input == null) return out;
		for (String part : input.split("[,;]")) {
			Matcher m = NAME.matcher(part.strip());
			if (m.matches()) out.put(Integer.parseInt(m.group(1)), m.group(2).strip());
		}
		return out;
	}
}
