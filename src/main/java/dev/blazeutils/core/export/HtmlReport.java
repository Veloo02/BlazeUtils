package dev.blazeutils.core.export;

import dev.blazeutils.core.stats.DropChronicle;
import dev.blazeutils.core.stats.RunFacts;
import dev.blazeutils.core.stats.YearReview;
import dev.blazeutils.core.text.Fmt;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Q3: eigenständige HTML-Datei (ohne Internet, ohne Skripte) mit SVG-Diagrammen:
 * T4-Kill-Zeiten mit Bestzeit-Linie, Bosse pro Tag, Wochentag × Uhrzeit, Drop-Chronik, Jahresrückblick.
 */
public final class HtmlReport {
	private static final String[] DAYS = {"Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"};

	private HtmlReport() {
	}

	public static String build(List<RunFacts> runs, String tierName, ZoneId zone, LocalDate today) {
		StringBuilder h = new StringBuilder();
		h.append("<!DOCTYPE html><html lang=\"de\"><head><meta charset=\"utf-8\"><title>BlazeUtils-Bericht</title><style>")
				.append("body{background:#0f1115;color:#e4e4e7;font:14px/1.5 system-ui,sans-serif;margin:0;padding:32px;max-width:960px}")
				.append("h1{font-size:22px;margin:0 0 4px}h2{font-size:15px;color:#a1a1aa;font-weight:600;margin:32px 0 8px;text-transform:uppercase;letter-spacing:.06em}")
				.append(".muted{color:#71717a}.card{background:#17191f;border:1px solid #26282f;border-radius:8px;padding:16px}")
				.append("table{border-collapse:collapse;width:100%}td{padding:4px 8px;border-bottom:1px solid #26282f}svg text{fill:#a1a1aa;font-size:10px}")
				.append("</style></head><body>");
		int kills = 0;
		for (RunFacts r : runs) if (r.killed()) kills++;
		h.append("<h1>BlazeUtils-Bericht</h1><div class=\"muted\">Stand ").append(today).append(" · ").append(runs.size())
				.append(" gespeicherte Runs · ").append(kills).append(" Kills</div>");

		// Jahresrückblick
		List<String> year = YearReview.of(runs, today.getYear(), zone).lines();
		if (!year.isEmpty()) {
			h.append("<h2>Jahresrückblick</h2><div class=\"card\">");
			for (String l : year) h.append(esc(l)).append("<br>");
			h.append("</div>");
		}

		// Kill-Zeiten + Bestzeit-Linie
		List<Long> times = new ArrayList<>();
		for (RunFacts r : runs) if (r.killed() && r.totalMs() > 0 && tierName.equals(r.tier())) times.add(r.totalMs());
		if (times.size() >= 2) {
			h.append("<h2>Kill-Zeiten ").append(esc(tierName)).append("</h2><div class=\"card\">").append(timeChart(times)).append("</div>");
		}

		// Bosse pro Tag (letzte 30 Tage)
		Map<LocalDate, Integer> perDay = new TreeMap<>();
		for (int i = 29; i >= 0; i--) perDay.put(today.minusDays(i), 0);
		for (RunFacts r : runs) {
			if (!r.killed()) continue;
			LocalDate d = Instant.ofEpochMilli(r.dateMillis()).atZone(zone).toLocalDate();
			if (perDay.containsKey(d)) perDay.merge(d, 1, Integer::sum);
		}
		h.append("<h2>Bosse pro Tag (30 Tage)</h2><div class=\"card\">").append(dayChart(perDay)).append("</div>");

		// Wochentag × Uhrzeit
		int[][] grid = new int[7][24];
		int gmax = 0;
		for (RunFacts r : runs) {
			if (!r.killed()) continue;
			LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(r.dateMillis()), zone);
			int v = ++grid[t.getDayOfWeek().getValue() - 1][t.getHour()];
			gmax = Math.max(gmax, v);
		}
		if (gmax > 0) h.append("<h2>Wann du spielst</h2><div class=\"card\">").append(heatmap(grid, gmax)).append("</div>");

		// Drop-Chronik
		var chron = DropChronicle.of(runs);
		if (!chron.isEmpty()) {
			h.append("<h2>Seltene Drops</h2><div class=\"card\"><table>");
			java.time.format.DateTimeFormatter f = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
			for (var c : chron) {
				h.append("<tr><td>").append(Instant.ofEpochMilli(c.dateMillis()).atZone(zone).format(f)).append("</td><td>")
						.append(esc(c.item())).append("</td><td class=\"muted\">").append(esc(c.tier())).append(" · Boss #").append(c.bossNumber())
						.append(" · ").append(c.bossesSincePrevious()).append(" seit dem letzten</td></tr>");
			}
			h.append("</table></div>");
		}
		h.append("<p class=\"muted\">Erstellt von BlazeUtils – nur lokale Daten, nichts wurde hochgeladen.</p></body></html>");
		return h.toString();
	}

	static String timeChart(List<Long> times) {
		int w = 880, ht = 200, pad = 30;
		long min = Long.MAX_VALUE, max = 0;
		for (long t : times) {
			min = Math.min(min, t);
			max = Math.max(max, t);
		}
		if (max == min) max = min + 1;
		StringBuilder s = new StringBuilder("<svg viewBox=\"0 0 " + w + " " + ht + "\" width=\"100%\">");
		StringBuilder best = new StringBuilder();
		long b = Long.MAX_VALUE;
		for (int i = 0; i < times.size(); i++) {
			double x = pad + (w - 2.0 * pad) * i / (times.size() - 1);
			double y = ht - pad - (ht - 2.0 * pad) * (times.get(i) - min) / (double) (max - min);
			s.append(String.format(Locale.ROOT, "<circle cx=\"%.1f\" cy=\"%.1f\" r=\"2\" fill=\"#60a5fa\" opacity=\".6\"/>", x, y));
			b = Math.min(b, times.get(i));
			double by = ht - pad - (ht - 2.0 * pad) * (b - min) / (double) (max - min);
			best.append(i == 0 ? "M" : "L").append(String.format(Locale.ROOT, "%.1f %.1f", x, by));
		}
		s.append("<path d=\"").append(best).append("\" stroke=\"#facc15\" stroke-width=\"2\" fill=\"none\"/>");
		s.append("<text x=\"2\" y=\"").append(pad).append("\">").append(Fmt.time(max)).append("</text>");
		s.append("<text x=\"2\" y=\"").append(ht - pad).append("\">").append(Fmt.time(min)).append("</text>");
		s.append("</svg><div class=\"muted\">Punkte = Kills, gelb = Bestzeit bis dahin</div>");
		return s.toString();
	}

	static String dayChart(Map<LocalDate, Integer> perDay) {
		int w = 880, ht = 140, pad = 20, n = perDay.size(), max = 1;
		for (int v : perDay.values()) max = Math.max(max, v);
		StringBuilder s = new StringBuilder("<svg viewBox=\"0 0 " + w + " " + ht + "\" width=\"100%\">");
		double bw = (w - 2.0 * pad) / n;
		int i = 0;
		for (var e : perDay.entrySet()) {
			double bh = (ht - 2.0 * pad) * e.getValue() / max;
			s.append(String.format(Locale.ROOT, "<rect x=\"%.1f\" y=\"%.1f\" width=\"%.1f\" height=\"%.1f\" fill=\"#f97316\" rx=\"2\"><title>%s: %d</title></rect>",
					pad + i * bw + 1, ht - pad - bh, bw - 2, bh, e.getKey(), e.getValue()));
			i++;
		}
		s.append("<text x=\"2\" y=\"12\">max ").append(max).append("</text></svg>");
		return s.toString();
	}

	static String heatmap(int[][] grid, int max) {
		int cell = 30, left = 28, top = 14;
		StringBuilder s = new StringBuilder("<svg viewBox=\"0 0 " + (left + 24 * cell) + " " + (top + 7 * 18) + "\" width=\"100%\">");
		for (int hr = 0; hr < 24; hr += 3) s.append("<text x=\"").append(left + hr * cell).append("\" y=\"10\">").append(hr).append("</text>");
		for (int d = 0; d < 7; d++) {
			s.append("<text x=\"0\" y=\"").append(top + d * 18 + 12).append("\">").append(DAYS[d]).append("</text>");
			for (int hr = 0; hr < 24; hr++) {
				double a = grid[d][hr] == 0 ? 0.05 : 0.15 + 0.85 * grid[d][hr] / max;
				s.append(String.format(Locale.ROOT, "<rect x=\"%d\" y=\"%d\" width=\"%d\" height=\"16\" fill=\"#4ade80\" opacity=\"%.2f\"><title>%s %d Uhr: %d</title></rect>",
						left + hr * cell, top + d * 18, cell - 2, a, DAYS[d], hr, grid[d][hr]));
			}
		}
		return s.append("</svg>").toString();
	}

	public static String esc(String s) {
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
	}
}
