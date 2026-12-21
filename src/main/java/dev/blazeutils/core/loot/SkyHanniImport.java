package dev.blazeutils.core.loot;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;

/**
 * Import aus dem SkyHanni Slayer Profit Tracker (Nutzerwunsch 0.3.29), nur lesend:
 * {@code config/skyhanni/storage.json} → players.*.profiles.*.slayerProfitData["Inferno Demonlord …"].
 * Je Tracker: items {NEU-ID: {timesGained, totalAmount, hidden}}, slayerSpawnCost (negativ),
 * slayerCompletedCount, sessionUptime (Stoppuhr-Werte in ms). Mob-Kill-Coins = Item SKYBLOCK_COIN.
 */
public final class SkyHanniImport {
	public static final String COINS = "SKYBLOCK_COIN";

	/** Summe aller Blaze-Tracker aller Profile. */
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

	public static Result parse(JsonObject storage) {
		Result r = new Result();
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
					if (!t.getKey().startsWith("Inferno Demonlord") || !t.getValue().isJsonObject()) continue;
					add(r, t.getValue().getAsJsonObject());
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
