package dev.blazeutils.core.loot;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.stats.AllTime;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Function;

/**
 * Import aus dem SkyHanni Slayer Profit Tracker (Nutzerwunsch 0.3.29), nur lesend:
 * {@code config/skyhanni/storage.json} → players.*.profiles.*.slayerProfitData["Inferno Demonlord IV"], ["Sven Packmaster III"] …
 * Je Tracker: items {NEU-ID: {timesGained, totalAmount, hidden}}, slayerSpawnCost (negativ),
 * slayerCompletedCount, sessionUptime (Stoppuhr-Werte in ms). Mob-Kill-Coins = Item SKYBLOCK_COIN.
 */
public final class SkyHanniImport {
	public static final String COINS = "SKYBLOCK_COIN";

	/** Summe aller Tracker eines Slayers über alle Stufen und Profile. */
	public static final class Result {
		public long kills;
		public long spawnCost; // ≤ 0
		public long uptimeMs;
		public int trackers;
		public final Map<String, Long> items = new LinkedHashMap<>();
		public final Map<String, Long> times = new LinkedHashMap<>();
	}

	private SkyHanniImport() {
	}

	/** Nur Blaze. */
	public static Result parse(JsonObject storage) {
		return parseAll(storage).getOrDefault(Slayer.BLAZE, new Result());
	}

	/** Alle Slayer, für die SkyHanni einen Tracker hat. */
	public static Map<Slayer, Result> parseAll(JsonObject storage) {
		Map<Slayer, Result> r = new EnumMap<>(Slayer.class);
		JsonObject players = obj(storage, "players");
		if (players == null) return r;
		for (var p : players.entrySet()) {
			JsonObject profiles = p.getValue().isJsonObject() ? obj(p.getValue().getAsJsonObject(), "profiles") : null;
			if (profiles == null) continue;
			for (var pr : profiles.entrySet()) {
				if (!pr.getValue().isJsonObject()) continue;
				JsonObject slayer = obj(pr.getValue().getAsJsonObject(), "slayerProfitData");
				if (slayer == null) continue;
				for (var t : slayer.entrySet()) {
					Optional<Slayer> s = Slayer.fromBoss(t.getKey());
					if (s.isEmpty() || !t.getValue().isJsonObject()) continue;
					add(r.computeIfAbsent(s.get(), k -> new Result()), t.getValue().getAsJsonObject());
				}
			}
		}
		return r;
	}

	private static void add(Result r, JsonObject d) {
		r.trackers++;
		r.kills += lng(d.get("slayerCompletedCount"));
		r.spawnCost += Math.min(0, lng(d.get("slayerSpawnCost")));
		JsonObject items = obj(d, "items");
		if (items != null) {
			for (var e : items.entrySet()) {
				if (!e.getValue().isJsonObject()) continue;
				JsonObject it = e.getValue().getAsJsonObject();
				if (it.has("hidden") && it.get("hidden").isJsonPrimitive() && it.get("hidden").getAsBoolean()) continue;
				long amount = lng(it.get("totalAmount"));
				if (amount <= 0) continue;
				r.items.merge(e.getKey(), amount, Long::sum);
				r.times.merge(e.getKey(), Math.max(0, lng(it.get("timesGained"))), Long::sum);
			}
		}
		// complexMapKeySerialization: [[{type, session}, "ms"], …] – zur Sicherheit auch als Objekt
		JsonElement up = d.get("sessionUptime");
		if (up != null && up.isJsonArray()) {
			for (JsonElement pair : up.getAsJsonArray()) {
				if (pair.isJsonArray() && pair.getAsJsonArray().size() == 2) r.uptimeMs += Math.max(0, lng(pair.getAsJsonArray().get(1)));
			}
		} else if (up != null && up.isJsonObject()) {
			for (var e : up.getAsJsonObject().entrySet()) r.uptimeMs += Math.max(0, lng(e.getValue()));
		}
	}

	/** Profit mit Preisen von jetzt: Items × (1 − Steuer) + Mob-Coins + Questkosten. */
	public static double profit(Result r, Function<String, OptionalDouble> priceById, double taxPercent, int[] unpriced) {
		double factor = 1 - Math.max(0, taxPercent) / 100.0, sum = r.spawnCost;
		for (var e : r.items.entrySet()) {
			if (e.getKey().equals(COINS)) {
				sum += e.getValue();
				continue;
			}
			OptionalDouble p = priceById.apply(e.getKey());
			if (p.isPresent()) sum += p.getAsDouble() * e.getValue() * factor;
			else if (unpriced != null && unpriced.length > 0) unpriced[0]++;
		}
		return sum;
	}

	/** @param overlap SkyHanni hatte dieselben Bosse schon mitgezählt, es kam nur der Unterschied dazu */
	public record Done(double profit, int unpriced, boolean overlap) {
	}

	/**
	 * In „Total“ eines Slayers übernehmen, getrennt von den eigenen Zahlen. Lief SkyHanni schon neben BlazeUtils (mindestens so viele
	 * Kills), kommt nur der Unterschied dazu: Total = SkyHanni-Stand. Sonst kommt alles dazu.
	 */
	public static Done into(AllTime at, Result r, Function<String, OptionalDouble> priceById, Function<String, String> nameForId,
			double taxPercent, long now) {
		int[] unpriced = {0};
		double profit = profit(r, priceById, taxPercent, unpriced), factor = 1 - Math.max(0, taxPercent) / 100.0;
		long own = at.totalKills();
		boolean overlap = r.kills >= own;
		at.importedKills = overlap ? r.kills - own : r.kills;
		at.importedMillis = overlap ? Math.max(0, r.uptimeMs - at.questMillis) : r.uptimeMs;
		at.importedProfit = overlap ? profit - at.profit : profit;
		at.importedItems = new LinkedHashMap<>();
		at.importedItemValues = new LinkedHashMap<>();
		for (var e : r.items.entrySet()) {
			if (e.getKey().equals(COINS)) continue;
			String name = nameForId.apply(e.getKey());
			long had = 0;
			if (at.dropAmounts != null) {
				for (var d : at.dropAmounts.entrySet()) {
					if (!same(d.getKey(), e.getKey(), name)) continue;
					name = d.getKey(); // sonst stünde dasselbe Buch zweimal in der Liste („Smite VII“ und „Smite 7“)
					had = d.getValue();
					break;
				}
			}
			long extra = overlap ? Math.max(0, e.getValue() - had) : e.getValue();
			if (extra == 0) continue;
			at.importedItems.merge(name, extra, Long::sum);
			OptionalDouble p = priceById.apply(e.getKey());
			if (p.isPresent()) at.importedItemValues.merge(name, p.getAsDouble() * extra * factor, Double::sum);
		}
		at.importedAt = now;
		return new Done(profit, unpriced[0], overlap);
	}

	/** Gehört der gezählte Drop {@code drop} („Smite VII“) zur SkyHanni-ID („SMITE;7“)? */
	private static boolean same(String drop, String id, String name) {
		return drop.equalsIgnoreCase(name) || id.contains(";")
				&& (ItemIds.priceIds(drop).contains(id) || ItemIds.priceIds(drop).contains("ENCHANTMENT_" + id.replace(';', '_')));
	}

	/** Import wieder herausnehmen; die eigenen Zahlen bleiben. @return false, wenn nichts importiert war */
	public static boolean clear(AllTime at) {
		if (at == null || at.importedAt == 0) return false;
		at.importedKills = 0;
		at.importedMillis = 0;
		at.importedProfit = 0;
		at.importedAt = 0;
		at.importedItems = new LinkedHashMap<>();
		at.importedItemValues = new LinkedHashMap<>();
		return true;
	}

	private static JsonObject obj(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
	}

	private static long lng(JsonElement e) {
		try {
			return e == null || !e.isJsonPrimitive() ? 0 : Math.round(Double.parseDouble(e.getAsString()));
		} catch (NumberFormatException ex) {
			return 0;
		}
	}
}
