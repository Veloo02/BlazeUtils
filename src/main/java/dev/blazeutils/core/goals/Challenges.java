package dev.blazeutils.core.goals;

import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.util.ArrayList;
import java.util.List;

/**
 * L9: wöchentliche Herausforderungen aus der eigenen Statistik (rein lokal). Neue Woche → neue Aufgaben,
 * Ziele werden einmal zu Wochenbeginn aus den Werten davor festgelegt. Gson-tauglich.
 */
public final class Challenges {
	public enum Kind { FAST_RUNS, CLEAN_RUNS, BOSSES }

	public static final class Challenge {
		public Kind kind = Kind.BOSSES;
		/** Grenzwert: ms (FAST_RUNS) bzw. falsche Treffer (CLEAN_RUNS). */
		public long threshold;
		public int target;
		public int progress;
		public boolean done;

		public Challenge() {
		}

		Challenge(Kind kind, long threshold, int target) {
			this.kind = kind;
			this.threshold = threshold;
			this.target = target;
		}

		public String title(java.util.function.LongFunction<String> time) {
			return switch (kind) {
				case FAST_RUNS -> target + " T4-Runs unter " + time.apply(threshold) + " (dein Ø)";
				case CLEAN_RUNS -> target + " T4-Kills mit höchstens " + threshold + " falschen Treffern";
				case BOSSES -> target + " Blaze-Bosse diese Woche";
			};
		}
	}

	/** Ein Run für die Auswertung. */
	public record Run(String tier, boolean killed, long totalMs, int wrongHits) {
	}

	public String week = "";
	public List<Challenge> list = new ArrayList<>();

	public static String weekKey(LocalDate d) {
		return d.get(IsoFields.WEEK_BASED_YEAR) + "-W" + d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
	}

	/**
	 * Bei neuer Woche neue Aufgaben aus den bisherigen T4-Werten bauen.
	 *
	 * @param meanT4Ms     Ø T4-Kill-Zeit bisher (≤ 0 = unbekannt)
	 * @param meanWrong    Ø falsche Treffer je T4-Kill (NaN = unbekannt)
	 * @param lastWeekKills Bosse der letzten Woche
	 * @return true, wenn neu erzeugt
	 */
	public boolean ensureWeek(LocalDate today, long meanT4Ms, double meanWrong, int lastWeekKills) {
		String key = weekKey(today);
		if (key.equals(week)) return false;
		week = key;
		list.clear();
		list.add(new Challenge(Kind.BOSSES, 0, Math.max(25, (int) Math.ceil(lastWeekKills * 1.1 / 5.0) * 5)));
		if (meanT4Ms > 0) list.add(new Challenge(Kind.FAST_RUNS, meanT4Ms, 5));
		if (!Double.isNaN(meanWrong)) list.add(new Challenge(Kind.CLEAN_RUNS, Math.max(0, (long) Math.floor(meanWrong) - 1), 10));
		return true;
	}

	/** Einen fertigen Run einrechnen. @return gerade erledigte Aufgaben */
	public List<Challenge> onRun(Run r) {
		List<Challenge> doneNow = new ArrayList<>();
		if (!r.killed()) return doneNow;
		for (Challenge c : list) {
			if (c.done) continue;
			boolean counts = switch (c.kind) {
				case BOSSES -> true;
				case FAST_RUNS -> "IV".equals(r.tier()) && r.totalMs() > 0 && r.totalMs() < c.threshold;
				case CLEAN_RUNS -> "IV".equals(r.tier()) && r.wrongHits() <= c.threshold;
			};
			if (!counts) continue;
			c.progress++;
			if (c.progress >= c.target) {
				c.done = true;
				doneNow.add(c);
			}
		}
		return doneNow;
	}
}
