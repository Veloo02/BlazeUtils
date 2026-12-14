package dev.blazeutils.core.perf;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * R4: die letzten Fehler des Mods für den Diagnose-Bericht. Gleiche Fehler werden zusammengefasst („×3“).
 * Speichert nur Ort + Fehlerklasse + Meldung, keine Spielerdaten.
 */
public final class ErrorLog {
	public static final int SIZE = 10;

	public record Entry(String where, String error, int count, long lastAt) {
		public String line() {
			return where + ": " + error + (count > 1 ? " ×" + count : "");
		}
	}

	private final Deque<Entry> entries = new ArrayDeque<>();

	public synchronized void add(long now, String where, Throwable t) {
		String err = t == null ? "?" : t.getClass().getSimpleName() + (t.getMessage() == null ? "" : ": " + shorten(t.getMessage()));
		add(now, where, err);
	}

	public synchronized void add(long now, String where, String error) {
		for (Entry e : entries) {
			if (e.where().equals(where) && e.error().equals(error)) {
				entries.remove(e);
				entries.addLast(new Entry(where, error, e.count() + 1, now));
				return;
			}
		}
		entries.addLast(new Entry(where, error, 1, now));
		while (entries.size() > SIZE) entries.removeFirst();
	}

	public synchronized List<Entry> entries() {
		return new ArrayList<>(entries);
	}

	public synchronized int size() {
		return entries.size();
	}

	static String shorten(String s) {
		String one = s.replace('\n', ' ').strip();
		return one.length() > 120 ? one.substring(0, 117) + "..." : one;
	}
}
