package dev.blazeutils.core.export;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * CSV-Export (C7/Q2). Für deutsches Excel: Semikolon als Trenner und Komma als Dezimalzeichen.
 * Reines Java – die Minecraft-Schicht schreibt nur die Datei.
 */
public final class CsvExport {
	/** Eine Zeile = ein Run. Zeiten in Sekunden, -1 → leer. */
	public record Row(long dateMillis, String tier, String outcome, long[] segmentEnds, int wrongHits, boolean lag, List<String> drops) {
	}

	private CsvExport() {
	}

	public static String runs(List<Row> rows, List<String> segmentNames, boolean germanExcel) {
		char sep = germanExcel ? ';' : ',';
		StringBuilder b = new StringBuilder();
		b.append("Datum").append(sep).append("Tier").append(sep).append("Ergebnis").append(sep).append("Gesamt (s)");
		for (String n : segmentNames) b.append(sep).append(escape(n + " (s)", sep));
		b.append(sep).append("Falsche Treffer").append(sep).append("Lag").append(sep).append("Drops").append('\n');
		DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
		for (Row r : rows) {
			long[] e = r.segmentEnds() == null ? new long[0] : r.segmentEnds();
			long total = e.length == 0 ? -1 : e[e.length - 1];
			b.append(f.format(Instant.ofEpochMilli(r.dateMillis()))).append(sep)
					.append(r.tier()).append(sep)
					.append(r.outcome()).append(sep)
					.append(seconds(total, germanExcel));
			for (int i = 0; i < segmentNames.size(); i++) {
				b.append(sep).append(i < e.length ? seconds(e[i], germanExcel) : "");
			}
			b.append(sep).append(r.wrongHits())
					.append(sep).append(r.lag() ? "ja" : "nein")
					.append(sep).append(escape(String.join(", ", r.drops()), sep))
					.append('\n');
		}
		return b.toString();
	}

	/** Q2: eine Zeile pro Drop (Datum, Tier, Ergebnis des Runs, Menge, Item). */
	public record DropRow(long dateMillis, String tier, String outcome, String drop) {
	}

	public static String drops(List<DropRow> rows, boolean germanExcel) {
		char sep = germanExcel ? ';' : ',';
		StringBuilder b = new StringBuilder();
		b.append("Datum").append(sep).append("Tier").append(sep).append("Ergebnis").append(sep).append("Menge").append(sep).append("Item").append('\n');
		DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());
		for (DropRow r : rows) {
			String d = r.drop() == null ? "" : r.drop().strip();
			String amount = "1";
			String item = d;
			int x = d.indexOf("x ");
			if (x > 0 && d.substring(0, x).chars().allMatch(Character::isDigit)) {
				amount = d.substring(0, x);
				item = d.substring(x + 2);
			}
			b.append(f.format(Instant.ofEpochMilli(r.dateMillis()))).append(sep)
					.append(r.tier()).append(sep).append(r.outcome()).append(sep)
					.append(amount).append(sep).append(escape(item, sep)).append('\n');
		}
		return b.toString();
	}

	static String seconds(long ms, boolean german) {
		if (ms < 0) return "";
		String s = String.format(Locale.ROOT, "%.1f", ms / 1000.0);
		return german ? s.replace('.', ',') : s;
	}

	static String escape(String v, char sep) {
		if (v.indexOf(sep) >= 0 || v.indexOf('"') >= 0 || v.indexOf('\n') >= 0) {
			return '"' + v.replace("\"", "\"\"") + '"';
		}
		return v;
	}
}
