package dev.blazeutils.config;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.export.CsvExport;
import dev.blazeutils.core.model.Tier;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** C7/Q2: schreibt die Run-Historie als CSV, eine Datei pro Tier (weil die Abschnitte je Tier verschieden sind). */
public final class Exporter {
	private Exporter() {
	}

	/** @return Anzahl geschriebener Dateien */
	public static int exportCsv(boolean germanExcel) {
		int files = 0;
		try {
			Path dir = ConfigManager.dataDir().resolve("export");
			Files.createDirectories(dir);
			for (Tier t : Tier.values()) {
				List<CsvExport.Row> rows = new ArrayList<>();
				for (RecordStore.RunEntry e : BlazeUtils.records().history) {
					if (!t.name().equals(e.tier)) continue;
					rows.add(new CsvExport.Row(e.dateMillis, e.tier, e.outcome, e.segmentEnds, e.wrongHits, e.lag, e.drops));
				}
				if (rows.isEmpty()) continue;
				// UTF-8 mit BOM, damit Excel Umlaute richtig anzeigt
				String csv = "﻿" + CsvExport.runs(rows, t.segmentNames(), germanExcel);
				Files.writeString(dir.resolve("runs-T" + t.number + "-" + LocalDate.now() + ".csv"), csv, StandardCharsets.UTF_8);
				files++;
			}
			// Q2: eigene Datei für Drops
			List<CsvExport.DropRow> drops = new ArrayList<>();
			for (RecordStore.RunEntry e : BlazeUtils.records().history) {
				for (String d : e.drops) drops.add(new CsvExport.DropRow(e.dateMillis, e.tier, e.outcome, d));
			}
			if (!drops.isEmpty()) {
				Files.writeString(dir.resolve("drops-" + LocalDate.now() + ".csv"), "\uFEFF" + CsvExport.drops(drops, germanExcel), StandardCharsets.UTF_8);
				files++;
			}
		} catch (Exception e) {
			BlazeUtils.LOG.warn("CSV-Export fehlgeschlagen", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "CSV-Export fehlgeschlagen", e);
		}
		return files;
	}

	/** Q8: PB-Splits je Tier als LiveSplit-Datei. @return Anzahl Dateien */
	public static int exportLiveSplit() {
		int files = 0;
		try {
			Path dir = ConfigManager.dataDir().resolve("export");
			Files.createDirectories(dir);
			for (Tier t : Tier.values()) {
				var rec = BlazeUtils.records().records.get(t.name());
				if (rec == null || rec.pbTotal() <= 0) continue;
				String lss = dev.blazeutils.core.export.LiveSplitExport.lss("Inferno Demonlord T" + t.number, t.segmentNames(), rec.pbEnds, rec.bestSegments);
				Files.writeString(dir.resolve("blazeutils-T" + t.number + ".lss"), lss, StandardCharsets.UTF_8);
				files++;
			}
		} catch (Exception e) {
			BlazeUtils.LOG.warn("LiveSplit-Export fehlgeschlagen", e);
			BlazeUtils.ERRORS.add(System.currentTimeMillis(), "LiveSplit-Export", e);
		}
		return files;
	}

	/** Q3: HTML-Bericht in export/blazeutils-bericht-&lt;Datum&gt;.html. @return Datei oder null */
	public static Path exportReport() {
		try {
			Path dir = ConfigManager.dataDir().resolve("export");
			Files.createDirectories(dir);
			var today = java.time.LocalDate.now();
			String html = dev.blazeutils.core.export.HtmlReport.build(BlazeUtils.records().facts(), "IV", java.time.ZoneId.systemDefault(), today);
			Path file = dir.resolve("blazeutils-bericht-" + today + ".html");
			Files.writeString(file, html, StandardCharsets.UTF_8);
			return file;
		} catch (Exception e) {
			BlazeUtils.LOG.warn("HTML-Bericht fehlgeschlagen", e);
			BlazeUtils.ERRORS.add(System.currentTimeMillis(), "HTML-Bericht", e);
			return null;
		}
	}

	/** Q3: Bericht schreiben und im Chat einen Knopf zum Öffnen zeigen (Öffnen nur per eigenem Klick). */
	public static void reportWithButton() {
		Path f = exportReport();
		if (f == null) {
			dev.blazeutils.Messages.info("Bericht konnte nicht erstellt werden (siehe /blazeutils diag)");
			return;
		}
		dev.blazeutils.Messages.infoWith("Bericht gespeichert: " + f.getFileName(),
				dev.blazeutils.Messages.button("[Öffnen]", "Im Browser öffnen", new net.minecraft.network.chat.ClickEvent.OpenFile(f)));
	}

	/** Q1: alles in export/blazeutils-backup-&lt;Zeit&gt;.json. @return Datei oder null */
	public static Path exportAll(String prefix) {
		try {
			Path dir = ConfigManager.dataDir().resolve("export");
			Files.createDirectories(dir);
			FullBackup b = new FullBackup();
			b.created = java.time.LocalDateTime.now().withNano(0).toString();
			b.config = BlazeUtils.config();
			b.records = BlazeUtils.records();
			b.carry = BlazeUtils.CARRY;
			Path file = dir.resolve(prefix + "-" + b.created.replace(':', '-') + ".json");
			ConfigManager.save(file, b);
			return file;
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Komplett-Export fehlgeschlagen", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Komplett-Export fehlgeschlagen", e);
			return null;
		}
	}

	/** Q1: neueste export/blazeutils-backup-*.json lesen (vorher wird der aktuelle Stand gesichert). @return Fehlertext oder "" */
	public static String importLatest() {
		try {
			Path dir = ConfigManager.dataDir().resolve("export");
			if (!Files.isDirectory(dir)) return "Keine Sicherung in config/blazeutils/export/ gefunden";
			Path newest = null;
			try (var files = Files.list(dir)) {
				for (Path p : (Iterable<Path>) files::iterator) {
					String n = p.getFileName().toString();
					if (!n.startsWith("blazeutils-backup-") || !n.endsWith(".json")) continue;
					if (newest == null || Files.getLastModifiedTime(p).compareTo(Files.getLastModifiedTime(newest)) > 0) newest = p;
				}
			}
			if (newest == null) return "Keine blazeutils-backup-*.json in config/blazeutils/export/ gefunden";
			FullBackup b = ConfigManager.read(newest, FullBackup.class);
			if (b == null || !b.valid()) return "Datei " + newest.getFileName() + " ist unvollständig oder aus einer neueren Version";
			exportAll("vor-import");
			BlazeUtils.replaceData(b.config, b.records, b.carry);
			return "";
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Import fehlgeschlagen", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Import fehlgeschlagen", e);
			return "Import fehlgeschlagen (siehe Log)";
		}
	}
}
