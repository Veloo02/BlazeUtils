package dev.blazeutils.core.text;

import java.util.Locale;

/** Anzeigeformate (N11): Zeiten, Differenzen, Kurzzahlen – Hypixel-Stil oder deutsch. */
public final class Fmt {
	private Fmt() {
	}

	/** 121900 → „2:01.9“. Negative Werte → „–“. */
	public static String time(long ms) {
		if (ms < 0) return "–";
		long tenths = (ms + 50) / 100;
		long minutes = tenths / 600;
		long seconds = (tenths / 10) % 60;
		long t = tenths % 10;
		return minutes + ":" + two(seconds) + "." + t;
	}

	/** Kurze Dauer mit zwei Nachkommastellen: 720 → „0,72 s“. */
	public static String seconds(long ms) {
		if (ms < 0) return "–";
		return String.format(java.util.Locale.ROOT, "%.2f s", ms / 1000.0);
	}

	/** 178_000 → „2:58“. */
	public static String timeShort(long ms) {
		if (ms < 0) return "–";
		long s = (ms + 500) / 1000;
		long h = s / 3600;
		long m = (s / 60) % 60;
		return h > 0 ? h + ":" + two(m) + ":" + two(s % 60) : m + ":" + two(s % 60);
	}

	/** Differenz mit Vorzeichen in Sekunden: −2100 → „-2.1“, 800 → „+0.8“. */
	public static String delta(long ms) {
		long tenths = Math.round(Math.abs(ms) / 100.0);
		String body = (tenths / 10) + "." + (tenths % 10);
		if (tenths >= 600) body = time(Math.abs(ms));
		return (ms < 0 ? "-" : "+") + body;
	}

	/** Lange Dauer: „45 min“, „3 h 05 min“, „2 d 4 h“. */
	public static String duration(long ms) {
		long min = Math.max(0, ms) / 60_000;
		if (min < 60) return min + " min";
		long h = min / 60;
		if (h < 48) return h + " h " + String.format(java.util.Locale.ROOT, "%02d", min % 60) + " min";
		return (h / 24) + " d " + (h % 24) + " h";
	}

	/** Wartezeit, die es mindestens dauert: „<1 hour“, „5+ hours“, „19+ days“. */
	public static String atLeast(double days) {
		return days * 24 < 1 ? "<1 hour" : days < 2 ? (int) (days * 24) + "+ hours" : (int) days + "+ days";
	}

	/** So lange her: „just now“, „5 min ago“. */
	public static String ago(long ms) {
		return ms < 60_000 ? "just now" : duration(ms) + " ago";
	}

	/** Prozentwert ohne überflüssige Nullen, deutsches Komma: 0.25 → „0,25“, 2.0 → „2“. */
	public static String percent(double v) {
		return new java.math.BigDecimal(Double.toString(v)).stripTrailingZeros().toPlainString();
	}

	/** 61_200_000 → „61.2M“ (Hypixel-Stil) bzw. „61,2 Mio.“ (deutsch). */
	public static String shortNumber(double v, boolean german) {
		double a = Math.abs(v);
		String suffix;
		double n;
		if (a >= 1e9) {
			n = v / 1e9;
			suffix = german ? " Mrd." : "B";
		} else if (a >= 1e6) {
			n = v / 1e6;
			suffix = german ? " Mio." : "M";
		} else if (a >= 1e3) {
			n = v / 1e3;
			suffix = german ? " Tsd." : "k";
		} else {
			return german ? String.format(Locale.GERMANY, "%.0f", v) : String.format(Locale.ROOT, "%.0f", v);
		}
		String num = Math.abs(n) >= 100 ? String.format(Locale.ROOT, "%.0f", n) : String.format(Locale.ROOT, "%.1f", n);
		if (num.endsWith(".0")) num = num.substring(0, num.length() - 2);
		if (german) num = num.replace('.', ',');
		return num + suffix;
	}

	/** Für schmale Plätze, höchstens vier Zeichen: 61_200_000 → „61M“, 7_800_000 → „7.8M“ (deutsch „7,8M“). */
	public static String tiny(double v, boolean german) {
		String unit = "";
		for (String u : new String[]{"k", "M", "B"}) {
			if (v < 999.5) break;
			v /= 1000;
			unit = u;
		}
		String num = String.format(Locale.ROOT, unit.isEmpty() || v >= 9.95 ? "%.0f" : "%.1f", v);
		if (num.endsWith(".0")) num = num.substring(0, num.length() - 2);
		return (german ? num.replace('.', ',') : num) + unit;
	}

	/** Ganze Zahl mit Tausenderpunkten (deutsch) bzw. Kommas (Hypixel). */
	public static String grouped(long v, boolean german) {
		String s = String.format(Locale.ROOT, "%,d", v);
		return german ? s.replace(',', '.') : s;
	}

	/** Genauer Stückpreis, wie ihn der Bazaar zeigt: 21329.2 → „21,329.2“ (deutsch „21.329,2“), 90.0 → „90“. */
	public static String price(double v, boolean german) {
		String s = String.format(german ? Locale.GERMANY : Locale.ROOT, "%,.1f", v);
		return s.endsWith("0") ? s.substring(0, s.length() - 2) : s;
	}

	private static String two(long v) {
		return v < 10 ? "0" + v : Long.toString(v);
	}
}
