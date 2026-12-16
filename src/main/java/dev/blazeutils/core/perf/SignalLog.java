package dev.blazeutils.core.perf;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * R1 Signal-Monitor: die letzten erkannten Signale (Chat, Sidebar, Namensschilder, Zustand) mit Zeit.
 * Zeigt sofort, ob z. B. die Attunement-Erkennung greift. Gleiche Meldung direkt hintereinander wird zusammengefasst.
 */
public final class SignalLog {
	public static final int SIZE = 15;

	public record Entry(long at, String kind, String text, int repeats) {
	}

	private final Deque<Entry> entries = new ArrayDeque<>();
	private final int size;

	public SignalLog() {
		this(SIZE);
	}

	/** I5: eigener Verlauf mit anderer Länge (z. B. 30 Warnungen). */
	public SignalLog(int size) {
		this.size = Math.max(1, size);
	}

	public void add(long at, String kind, String text) {
		Entry last = entries.peekFirst();
		if (last != null && last.kind.equals(kind) && Objects.equals(last.text, text)) {
			entries.removeFirst();
			entries.addFirst(new Entry(at, kind, text, last.repeats + 1));
			return;
		}
		entries.addFirst(new Entry(at, kind, text, 1));
		while (entries.size() > size) entries.removeLast();
	}

	/** Neueste zuerst. */
	public List<Entry> entries() {
		return new ArrayList<>(entries);
	}

	public void clear() {
		entries.clear();
	}

	/**
	 * Meldet nur Änderungen eines Werts (z. B. Attunement), damit der Monitor nicht jeden Scan protokolliert.
	 */
	public static final class Change {
		private String last;

		/** @return true, wenn sich der Wert geändert hat (dann loggen) */
		public boolean changed(String value) {
			if (Objects.equals(value, last)) return false;
			last = value;
			return true;
		}
	}
}
