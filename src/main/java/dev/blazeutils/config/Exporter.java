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
			BlazeUtils.LOG.warn("CSV export failed", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "CSV export failed", e);
		}
		return files;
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
			Path file = dir.resolve(prefix + "-" + b.created.replace(':', '-') + ".json");
			ConfigManager.save(file, b);
			return file;
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Full export failed", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Full export failed", e);
			return null;
		}
	}

	/** Q1: neueste export/blazeutils-backup-*.json lesen (vorher wird der aktuelle Stand gesichert). @return Fehlertext oder "" */
	public static String importLatest() {
		try {
			Path dir = ConfigManager.dataDir().resolve("export");
			if (!Files.isDirectory(dir)) return "No backup found in config/blazeutils/export/";
			Path newest = null;
			try (var files = Files.list(dir)) {
				for (Path p : (Iterable<Path>) files::iterator) {
					String n = p.getFileName().toString();
					if (!n.startsWith("blazeutils-backup-") || !n.endsWith(".json")) continue;
					if (newest == null || Files.getLastModifiedTime(p).compareTo(Files.getLastModifiedTime(newest)) > 0) newest = p;
				}
			}
			if (newest == null) return "No blazeutils-backup-*.json found in config/blazeutils/export/";
			FullBackup b = ConfigManager.read(newest, FullBackup.class);
			if (b == null || !b.valid()) return "File " + newest.getFileName() + " is incomplete or from a newer version";
			exportAll("vor-import");
			BlazeUtils.replaceData(b.config, b.records);
			return "";
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Import failed", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Import failed", e);
			return "Import failed (see log)";
		}
	}
}
