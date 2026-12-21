package dev.blazeutils.mc;

import com.google.gson.JsonParser;
import dev.blazeutils.BlazeUtils;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.core.loot.SkyHanniImport;
import dev.blazeutils.core.stats.AllTime;
import dev.blazeutils.core.text.Fmt;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;

/**
 * 0.3.29: SkyHanni Slayer Profit Tracker (Blaze) einmalig in „Total“ übernehmen. Liest nur die Datei.
 * Lief SkyHanni schon während BlazeUtils (SkyHanni hat mindestens so viele Kills), wird nur der Unterschied
 * addiert – Total zeigt dann den SkyHanni-Stand und zählt ab jetzt mit BlazeUtils weiter. Sonst wird alles addiert.
 * Preise: SkyHanni speichert keine Drop-Preise → Bewertung einmal mit den Preisen von jetzt, danach fest.
 */
public final class SkyHanniImporter {
	private SkyHanniImporter() {
	}

	public static Path file() {
		return ConfigManager.configDir().resolve("skyhanni").resolve("storage.json");
	}

	/** @return Meldung für den Spieler */
	public static String run() {
		var prev = BlazeUtils.records().allTime;
		if (prev != null && prev.importedAt > 0) {
			// nur einmal importieren (Nutzerwunsch) – für einen neuen Stand erst „Remove SkyHanni import“
			return "Already imported on " + java.time.LocalDate.ofInstant(java.time.Instant.ofEpochMilli(prev.importedAt), java.time.ZoneId.systemDefault())
					+ ". Use \"Remove SkyHanni import\" first to import again.";
		}
		Path f = file();
		if (!Files.isRegularFile(f)) return "SkyHanni data not found (config/skyhanni/storage.json).";
		if (BlazeUtils.PRICES.known() == 0) return "Prices aren't loaded yet – join SkyBlock and try again in a moment.";
		SkyHanniImport.Result r;
		try {
			r = SkyHanniImport.parse(JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject());
		} catch (Exception e) {
			return "Couldn't read SkyHanni data: " + e.getClass().getSimpleName();
		}
		if (r.trackers == 0 || r.kills == 0) return "No Blaze Slayer data found in SkyHanni.";
		var cfg = BlazeUtils.config();
		int[] unpriced = {0};
		double shProfit = SkyHanniImport.profit(r, BlazeUtils.PRICES::priceById, cfg.sellTaxPercent, unpriced);
		var records = BlazeUtils.records();
		if (records.allTime == null) records.allTime = new AllTime();
		AllTime at = records.allTime;
		long buKills = at.totalKills();
		boolean overlap = r.kills >= buKills;
		at.importedKills = overlap ? r.kills - buKills : r.kills;
		at.importedMillis = overlap ? Math.max(0, r.uptimeMs - at.questMillis) : r.uptimeMs;
		at.importedProfit = overlap ? shProfit - at.profit : shProfit;
		at.importedItems = new LinkedHashMap<>();
		at.importedItemValues = new LinkedHashMap<>();
		double factor = 1 - Math.max(0, cfg.sellTaxPercent) / 100.0;
		for (var e : r.items.entrySet()) {
			if (e.getKey().equals(SkyHanniImport.COINS)) continue;
			String name = BlazeUtils.PRICES.nameForId(e.getKey());
			long bu = 0;
			if (overlap && at.dropAmounts != null) {
				for (var d : at.dropAmounts.entrySet()) if (d.getKey().equalsIgnoreCase(name)) bu += d.getValue();
			}
			long extra = Math.max(0, e.getValue() - bu);
			if (extra == 0) continue;
			at.importedItems.merge(name, extra, Long::sum);
			var p = BlazeUtils.PRICES.priceById(e.getKey());
			if (p.isPresent()) at.importedItemValues.merge(name, p.getAsDouble() * extra * factor, Double::sum);
		}
		at.importedAt = System.currentTimeMillis();
		records.save();
		boolean de = cfg.germanNumbers;
		return "Imported from SkyHanni: " + r.kills + " bosses, " + Fmt.shortNumber(shProfit, de) + " profit, "
				+ Fmt.timeShort(r.uptimeMs) + (unpriced[0] > 0 ? " (" + unpriced[0] + " items without price)" : "")
				+ (overlap ? ". Total now matches SkyHanni." : ".");
	}

	public static String remove() {
		AllTime at = BlazeUtils.records().allTime;
		if (at == null || at.importedAt == 0) return "Nothing imported.";
		at.importedKills = 0;
		at.importedMillis = 0;
		at.importedProfit = 0;
		at.importedAt = 0;
		at.importedItems = new LinkedHashMap<>();
		at.importedItemValues = new LinkedHashMap<>();
		BlazeUtils.records().save();
		return "SkyHanni import removed.";
	}
}
