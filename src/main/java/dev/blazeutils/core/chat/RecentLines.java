package dev.blazeutils.core.chat;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * G16: die letzten Chatzeilen für das eigene Chatfenster. Gleiche Zeilen stehen nur einmal da, auch wenn sich ihre Zahlen
 * unterscheiden – ein Klick auf [Hide] trifft sie ja auch alle.
 *
 * @param <T> die Zeile, wie sie im Chat steht (mit Farben)
 */
public final class RecentLines<T> {
	public static final int MAX = 200;

	/** @param text Zeile ohne Farben, siehe {@link ChatStacker#key} */
	public record Entry<T>(String text, T line, int count, long at) {
	}

	private final Map<String, Entry<T>> entries = new LinkedHashMap<>();
	private long added;

	public void add(String text, T line, long at) {
		String key = HideRule.withoutNumbers(text);
		Entry<T> old = entries.remove(key);
		entries.put(key, new Entry<>(text, line, old == null ? 1 : old.count + 1, at));
		if (entries.size() > MAX) entries.remove(entries.keySet().iterator().next());
		added++;
	}

	/** Älteste zuerst, wie im Chat. */
	public List<Entry<T>> list() {
		return new ArrayList<>(entries.values());
	}

	/** Zählt jede Zeile seit dem Start – daran sieht das Fenster, dass neue dazugekommen sind. */
	public long added() {
		return added;
	}
}
