package dev.blazeutils.core.state;

import java.util.ArrayDeque;
import java.util.List;

/** Jede Änderung der Purse mit Zeitpunkt, für den Dump (A1): zeigt z. B., was eine Quest nach einem Kokon wirklich kostet. */
public final class PurseLog {
	static final int SIZE = 400;

	/** @param delta Unterschied zum Stand davor */
	public record Change(long at, long purse, long delta) {
	}

	private final ArrayDeque<Change> changes = new ArrayDeque<>();
	private long last = -1;

	/** Stand aus der Sidebar; der erste Stand ist nur der Ausgangswert. */
	public void add(long purse, long now) {
		if (purse < 0 || purse == last) return;
		if (last >= 0) changes.addLast(new Change(now, purse, purse - last));
		last = purse;
		if (changes.size() > SIZE) changes.removeFirst();
	}

	/** Änderungen in diesem Zeitraum, älteste zuerst. */
	public List<Change> between(long from, long to) {
		return changes.stream().filter(c -> c.at >= from && c.at <= to).toList();
	}
}
