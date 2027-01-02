package dev.blazeutils.mc;

import com.google.gson.JsonParser;
import dev.blazeutils.BlazeUtils;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.core.loot.SkyHanniImport;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.stats.AllTime;
import dev.blazeutils.core.text.Fmt;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 0.3.29: SkyHanni Slayer Profit Tracker einmalig in „Total“ übernehmen, seit 0.3.46 für jeden Slayer. Liest nur die Datei.
 * Gerechnet wird in {@link SkyHanniImport#into}.
 * Preise: SkyHanni speichert keine Drop-Preise → Bewertung einmal mit den Preisen von jetzt, danach fest.
 */
public final class SkyHanniImporter {
	private SkyHanniImporter() {
	}

	public static Path file() {
		return ConfigManager.configDir().resolve("skyhanni").resolve("storage.json");
	}

	/** Zähler eines Slayers, null = noch keiner da. */
	private static AllTime counter(Slayer s) {
		var records = BlazeUtils.records();
		if (s == Slayer.BLAZE) return records.allTime;
		return records.otherAllTime == null ? null : records.otherAllTime.get(s.name());
	}

	private static AllTime counterOrNew(Slayer s) {
		var records = BlazeUtils.records();
		if (s != Slayer.BLAZE) return records.other(s);
		if (records.allTime == null) records.allTime = new AllTime();
		return records.allTime;
	}

	private static List<Slayer> chosen(Slayer only) {
		return only == null ? List.of(Slayer.values()) : List.of(only);
	}

	/**
	 * @param only nur dieser Slayer, null = alle, die noch nicht importiert sind
	 * @return Meldungen für den Spieler
	 */
	public static List<String> run(Slayer only) {
		List<Slayer> open = new ArrayList<>();
		List<String> out = new ArrayList<>();
		for (Slayer s : chosen(only)) {
			AllTime at = counter(s);
			// nur einmal importieren (Nutzerwunsch) – für einen neuen Stand erst „Remove SkyHanni import“
			if (at != null && at.importedAt > 0) out.add(s.label + ": already imported on "
					+ LocalDate.ofInstant(Instant.ofEpochMilli(at.importedAt), ZoneId.systemDefault())
					+ ". Use \"Remove SkyHanni import\" first to import again.");
			else open.add(s);
		}
		if (open.isEmpty()) return out;
		Path f = file();
		if (!Files.isRegularFile(f)) return List.of("SkyHanni data not found (config/skyhanni/storage.json).");
		if (!BlazeUtils.PRICES.idsLoaded()) return List.of("Prices aren't loaded yet – join SkyBlock and try again in a moment.");
		Map<Slayer, SkyHanniImport.Result> found;
		try {
			found = SkyHanniImport.parseAll(JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject());
		} catch (Exception e) {
			return List.of("Couldn't read SkyHanni data: " + e.getClass().getSimpleName());
		}
		var cfg = BlazeUtils.config();
		boolean any = false;
		for (Slayer s : open) {
			SkyHanniImport.Result r = found.get(s);
			if (r == null || r.kills == 0) continue;
			any = true;
			// Runen sind nur bei Blaze fest 1 Coin wert, sonst wie im Tracker der anderen Slayer zum Marktpreis
			var done = SkyHanniImport.into(counterOrNew(s), r, s == Slayer.BLAZE ? BlazeUtils.PRICES::priceById : BlazeUtils.PRICES::marketByNeuId,
					BlazeUtils.PRICES::nameForId, cfg.sellTaxPercent, System.currentTimeMillis());
			out.add(s.label + " imported from SkyHanni: " + r.kills + " bosses, " + Fmt.shortNumber(done.profit(), cfg.germanNumbers) + " profit, "
					+ Fmt.timeShort(r.uptimeMs) + (done.unpriced() > 0 ? " (" + done.unpriced() + (done.unpriced() == 1 ? " item" : " items") + " without price)" : "")
					+ (done.overlap() ? ". Total now matches SkyHanni." : ". Added on top, SkyHanni has fewer bosses than BlazeUtils."));
		}
		if (any) BlazeUtils.records().save();
		else out.add("No " + (only == null ? "new" : only.label) + " Slayer data found in SkyHanni.");
		return out;
	}

	/** @param only nur dieser Slayer, null = alle */
	public static List<String> remove(Slayer only) {
		List<String> gone = new ArrayList<>();
		for (Slayer s : chosen(only)) if (SkyHanniImport.clear(counter(s))) gone.add(s.label);
		if (gone.isEmpty()) return List.of("Nothing imported.");
		BlazeUtils.records().save();
		return List.of("SkyHanni import removed: " + String.join(", ", gone) + ".");
	}
}
