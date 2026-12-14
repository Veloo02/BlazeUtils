package dev.blazeutils.core.stats;

import dev.blazeutils.core.loot.DropTable;
import dev.blazeutils.core.text.Fmt;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** L12: „Inferno Wrapped“ – Rückblick auf ein Jahr aus der gespeicherten Historie. */
public final class YearReview {
	public int year;
	public int kills;
	public int fails;
	public int days;
	public long bestT4Ms = -1;
	public String bestT4Date = "";
	/** Stunde mit den meisten Kills, −1 ohne Daten. */
	public int favouriteHour = -1;
	public String busiestDay = "";
	public int busiestDayKills;
	public String rarestDrop = "";
	public double rarestChance = Double.NaN;
	public int rareDrops;

	public static YearReview of(List<RunFacts> runs, int year, ZoneId zone) {
		YearReview y = new YearReview();
		y.year = year;
		int[] hours = new int[24];
		java.util.Map<java.time.LocalDate, Integer> perDay = new java.util.HashMap<>();
		Set<java.time.LocalDate> daysSet = new HashSet<>();
		for (RunFacts r : runs) {
			LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(r.dateMillis()), zone);
			if (t.getYear() != year) continue;
			daysSet.add(t.toLocalDate());
			if (!r.killed()) {
				y.fails++;
				continue;
			}
			y.kills++;
			hours[t.getHour()]++;
			perDay.merge(t.toLocalDate(), 1, Integer::sum);
			if ("IV".equals(r.tier()) && r.totalMs() > 0 && (y.bestT4Ms < 0 || r.totalMs() < y.bestT4Ms)) {
				y.bestT4Ms = r.totalMs();
				y.bestT4Date = String.format("%02d.%02d.", t.getDayOfMonth(), t.getMonthValue());
			}
			for (String d : r.drops()) {
				var drop = DropTable.find(RunFacts.itemName(d));
				if (drop.isEmpty() || drop.get().chancePercentT4() <= 0) continue;
				double c = drop.get().chancePercentT4();
				if (c <= DropChronicle.RARE_AT_OR_BELOW) y.rareDrops++;
				if (Double.isNaN(y.rarestChance) || c < y.rarestChance) {
					y.rarestChance = c;
					y.rarestDrop = drop.get().name();
				}
			}
		}
		y.days = daysSet.size();
		int best = 0;
		for (int h = 0; h < 24; h++) if (hours[h] > best) {
			best = hours[h];
			y.favouriteHour = h;
		}
		for (var e : perDay.entrySet()) {
			if (e.getValue() > y.busiestDayKills) {
				y.busiestDayKills = e.getValue();
				y.busiestDay = String.format("%02d.%02d.", e.getKey().getDayOfMonth(), e.getKey().getMonthValue());
			}
		}
		return y;
	}

	/** Anzeigezeilen (leer, wenn das Jahr keine Runs hat). */
	public List<String> lines() {
		List<String> l = new ArrayList<>();
		if (kills + fails == 0) return l;
		l.add("Inferno Wrapped " + year + ": " + kills + " Bosse an " + days + " Tagen" + (fails > 0 ? " · " + fails + " Fails" : ""));
		if (bestT4Ms > 0) l.add("Beste T4: " + Fmt.time(bestT4Ms) + " am " + bestT4Date);
		if (favouriteHour >= 0) l.add("Lieblingszeit: " + favouriteHour + "–" + (favouriteHour + 1) + " Uhr");
		if (busiestDayKills > 0) l.add("Stärkster Tag: " + busiestDay + " mit " + busiestDayKills + " Bossen");
		if (!rarestDrop.isEmpty()) l.add("Seltenster Drop: " + rarestDrop + " (" + Fmt.percent(rarestChance) + " %)" + (rareDrops > 1 ? " · " + rareDrops + " seltene insgesamt" : ""));
		return l;
	}
}
