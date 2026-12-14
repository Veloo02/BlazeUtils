package dev.blazeutils.core.goals;

import java.time.LocalDate;

/** C6/L8: „noch 163 T4-Bosse ≈ 9,4 h · bei 8,4 h/Woche etwa am 03.02.2027“. */
public final class LevelForecast {
	private LevelForecast() {
	}

	/** Spielstunden bis zum Ziel, NaN wenn das Tempo unbekannt ist. */
	public static double hours(int bosses, double bossesPerHour) {
		if (bosses < 0 || bossesPerHour <= 0 || Double.isNaN(bossesPerHour)) return Double.NaN;
		return bosses / bossesPerHour;
	}

	/** Datum bei {@code hoursPerWeek} Spielzeit, null wenn unbekannt. */
	public static LocalDate date(double hours, double hoursPerWeek, LocalDate today) {
		if (Double.isNaN(hours) || hoursPerWeek <= 0 || Double.isNaN(hoursPerWeek)) return null;
		long days = (long) Math.ceil(hours / hoursPerWeek * 7.0);
		return today.plusDays(Math.max(0, days));
	}

	/** Spielzeit pro Woche aus den aktiven Zeiten der letzten 28 Tage (ms-Werte mit Zeitpunkt). */
	public static double hoursPerWeek(long[] activeMs, long[] whenMillis, long nowMillis) {
		long sum = 0;
		long from = nowMillis - 28L * 24 * 3_600_000;
		for (int i = 0; i < activeMs.length && i < whenMillis.length; i++) if (whenMillis[i] >= from) sum += activeMs[i];
		return sum / 3_600_000.0 / 4.0;
	}
}
