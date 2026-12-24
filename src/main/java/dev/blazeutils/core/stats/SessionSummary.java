package dev.blazeutils.core.stats;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * C8/C32/F10: abgeschlossene Session für Archiv, Abschlusskarte und Vergleich. Gson-tauglich (nur einfache Felder).
 */
public final class SessionSummary {
	public long startMillis;
	public long endMillis;
	public String name = "";
	public int kills;
	public int fails;
	public long activeMs;
	public long bestKillMs = -1;
	public long avgKillMs = -1;
	public int wrongHits;
	public double profit = Double.NaN;
	public String bestDrop = "";
	public double bestDropValue;
	public int newPbs;
	/** D11: Ø Magic Find der Drops, NaN = unbekannt. */
	public double avgMagicFind = Double.NaN;
	public String mainTier = "";

	public double killsPerHour() {
		return Stats.perHour(kills, activeMs);
	}

	public double profitPerHour() {
		return Double.isNaN(profit) || activeMs < 60_000 ? Double.NaN : profit * 3_600_000.0 / activeMs;
	}

	public double wrongPerKill() {
		return kills == 0 ? Double.NaN : wrongHits / (double) kills;
	}

	/** F10: „Mo 14.12. 14:05–16:40“. */
	public static String autoName(long startMillis, long endMillis, ZoneId zone) {
		LocalDateTime a = LocalDateTime.ofInstant(Instant.ofEpochMilli(startMillis), zone);
		LocalDateTime b = LocalDateTime.ofInstant(Instant.ofEpochMilli(endMillis), zone);
		DateTimeFormatter hm = DateTimeFormatter.ofPattern("HH:mm");
		String end = a.toLocalDate().equals(b.toLocalDate()) ? hm.format(b) : day(b) + " " + hm.format(b);
		return day(a) + " " + hm.format(a) + "–" + end;
	}

	private static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

	private static String day(LocalDateTime t) {
		return DAYS[t.getDayOfWeek().getValue() - 1] + " " + String.format(Locale.ROOT, "%02d.%02d.", t.getDayOfMonth(), t.getMonthValue());
	}

	/** D11: üblicher Magic Find = Ø der letzten {@code limit} Sessions mit MF-Wert, NaN ohne Daten. */
	public static double usualMagicFind(List<SessionSummary> all, int limit) {
		double sum = 0;
		int n = 0;
		for (int i = all.size() - 1; i >= 0 && n < limit; i--) {
			double mf = all.get(i).avgMagicFind;
			if (Double.isNaN(mf) || mf <= 0) continue;
			sum += mf;
			n++;
		}
		return n == 0 ? Double.NaN : sum / n;
	}

	/** D11: deutlich weniger als sonst (unter 80 %)? */
	public static boolean lowMagicFind(double current, double usual) {
		return current > 0 && !Double.isNaN(usual) && usual > 0 && current < usual * 0.8;
	}

	/** C32: beste Session nach Bosse/h (mind. 30 min aktiv), null wenn keine. */
	public static SessionSummary best(List<SessionSummary> all) {
		SessionSummary best = null;
		for (SessionSummary s : all) {
			if (s.activeMs < 30 * 60_000L) continue;
			if (best == null || s.killsPerHour() > best.killsPerHour()) best = s;
		}
		return best;
	}

	/** C8: Abschlusskarte als Chatzeilen. */
	public List<String> card(boolean german) {
		List<String> l = new java.util.ArrayList<>();
		l.add("Session " + name + " · " + dev.blazeutils.core.text.Fmt.duration(activeMs) + " active");
		l.add(kills + " bosses" + (fails > 0 ? " (" + fails + " not killed)" : "") + " · "
				+ String.format(Locale.ROOT, "%.1f", killsPerHour()).replace('.', german ? ',' : '.') + "/h"
				+ (bestKillMs > 0 ? " · best " + dev.blazeutils.core.text.Fmt.time(bestKillMs) : "")
				+ (avgKillMs > 0 ? " · avg " + dev.blazeutils.core.text.Fmt.time(avgKillMs) : ""));
		StringBuilder b = new StringBuilder();
		if (!Double.isNaN(profit) && profit != 0) b.append("Profit ").append(dev.blazeutils.core.text.Fmt.shortNumber(profit, german));
		if (newPbs > 0) sep(b).append(newPbs == 1 ? "1 new PB" : newPbs + " new PBs");
		if (!bestDrop.isEmpty()) sep(b).append("best drop: ").append(bestDrop);
		if (kills > 0) sep(b).append("wrong hits avg ").append(String.format(Locale.ROOT, "%.1f", wrongPerKill()).replace('.', german ? ',' : '.'));
		if (b.length() > 0) l.add(b.toString());
		return l;
	}

	private static StringBuilder sep(StringBuilder b) {
		if (b.length() > 0) b.append(" · ");
		return b;
	}
}
