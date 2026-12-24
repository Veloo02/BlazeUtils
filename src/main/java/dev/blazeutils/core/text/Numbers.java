package dev.blazeutils.core.text;

import java.util.Locale;
import java.util.OptionalDouble;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Zahlen im Hypixel-Stil lesen: {@code 61.2M}, {@code 4.8k}, {@code 1,234}, {@code 2.5B}. */
public final class Numbers {
	private static final Pattern SHORT = Pattern.compile("^([0-9][0-9,]*(?:\\.[0-9]+)?)\\s*([kKmMbB]?)$");

	private Numbers() {
	}

	/** Liest eine Kurzzahl. Kommas sind Tausendertrenner (englisches Format wie bei Hypixel). */
	public static OptionalDouble parseShort(String text) {
		if (text == null) return OptionalDouble.empty();
		Matcher m = SHORT.matcher(text.strip());
		if (!m.matches()) return OptionalDouble.empty();
		double base;
		try {
			base = Double.parseDouble(m.group(1).replace(",", ""));
		} catch (NumberFormatException e) {
			return OptionalDouble.empty();
		}
		double factor = switch (m.group(2).toLowerCase(Locale.ROOT)) {
			case "k" -> 1_000d;
			case "m" -> 1_000_000d;
			case "b" -> 1_000_000_000d;
			default -> 1d;
		};
		return OptionalDouble.of(base * factor);
	}

	/** Wie {@link #parseShort(String)}, aber als long (gerundet) oder {@code fallback}. */
	public static long parseShortLong(String text, long fallback) {
		OptionalDouble d = parseShort(text);
		return d.isPresent() ? Math.round(d.getAsDouble()) : fallback;
	}

	/**
	 * Vom Spieler getippter Betrag: „250k“, „1.5M“, „1,5m“, „250.000“, „250,000“. Mit Buchstabe trennt Punkt oder Komma
	 * die Nachkommastellen, ohne Buchstabe die Tausender.
	 */
	public static OptionalDouble parseInput(String text) {
		if (text == null) return OptionalDouble.empty();
		String s = text.replace(" ", "");
		if (s.matches("\\d{1,3}(?:[.,]\\d{3})+")) return parseShort(s.replaceAll("[.,]", ""));
		return parseShort(s.matches("\\d+,\\d+[kKmMbB]") ? s.replace(',', '.') : s);
	}

	/** Betrag so kurz wie möglich, aber ohne zu runden: 1_500_000 → „1.5M“, 1_234_567 → „1234567“. Gegenstück zu {@link #parseInput}. */
	public static String exact(long v) {
		long[] unit = {1_000_000_000L, 1_000_000L, 1_000L};
		String[] name = {"B", "M", "k"};
		for (int i = 0; i < unit.length; i++) {
			if (v < unit[i] || v >= unit[i] * 1_000 || v % (unit[i] / 1_000) != 0) continue;
			long rest = v % unit[i] / (unit[i] / 1_000);
			return v / unit[i] + (rest == 0 ? "" : ("." + String.format(Locale.ROOT, "%03d", rest)).replaceAll("0+$", "")) + name[i];
		}
		return Long.toString(v);
	}

	/** Römische Zahl I–X → 1–10, sonst -1. */
	public static int roman(String text) {
		if (text == null) return -1;
		return switch (text.strip().toUpperCase(Locale.ROOT)) {
			case "I" -> 1;
			case "II" -> 2;
			case "III" -> 3;
			case "IV" -> 4;
			case "V" -> 5;
			case "VI" -> 6;
			case "VII" -> 7;
			case "VIII" -> 8;
			case "IX" -> 9;
			case "X" -> 10;
			default -> {
				try {
					yield Integer.parseInt(text.strip());
				} catch (NumberFormatException e) {
					yield -1;
				}
			}
		};
	}
}
