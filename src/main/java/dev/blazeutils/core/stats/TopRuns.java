package dev.blazeutils.core.stats;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** L10: die schnellsten Runs je Tier. */
public final class TopRuns {
	public record Entry(long totalMs, long dateMillis, boolean lag) {
	}

	private TopRuns() {
	}

	/** Schnellste zuerst, höchstens {@code n}; Zeiten ≤ 0 zählen nicht. */
	public static List<Entry> top(List<Entry> all, int n) {
		List<Entry> l = new ArrayList<>();
		for (Entry e : all) if (e.totalMs() > 0) l.add(e);
		l.sort(Comparator.comparingLong(Entry::totalMs).thenComparingLong(Entry::dateMillis));
		return l.size() > n ? new ArrayList<>(l.subList(0, n)) : l;
	}
}
