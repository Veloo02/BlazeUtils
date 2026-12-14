package dev.infernokit.config;

import dev.infernokit.InfernoKit;
import dev.infernokit.core.export.CsvExport;
import dev.infernokit.core.model.Tier;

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
				for (RecordStore.RunEntry e : InfernoKit.records().history) {
					if (!t.name().equals(e.tier)) continue;
					rows.add(new CsvExport.Row(e.dateMillis, e.tier, e.outcome, e.segmentEnds, e.wrongHits, e.lag, e.drops));
				}
				if (rows.isEmpty()) continue;
				// UTF-8 mit BOM, damit Excel Umlaute richtig anzeigt
				String csv = "﻿" + CsvExport.runs(rows, t.segmentNames(), germanExcel);
				Files.writeString(dir.resolve("runs-T" + t.number + "-" + LocalDate.now() + ".csv"), csv, StandardCharsets.UTF_8);
				files++;
			}
		} catch (Exception e) {
			InfernoKit.LOG.warn("CSV-Export fehlgeschlagen", e);
		}
		return files;
	}
}
