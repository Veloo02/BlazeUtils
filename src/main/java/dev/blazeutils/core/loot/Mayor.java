package dev.blazeutils.core.loot;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

/**
 * K6: aktueller Mayor und Minister aus der öffentlichen Hypixel-API ({@code /v2/resources/skyblock/election}, ohne Key).
 * Gebraucht wird nur, ob „SLASHED Pricing“ (Aatrox, Slayer-Quests zum halben Preis) gerade gilt.
 *
 * @param name     Mayor, leer = noch nicht geladen
 * @param minister Minister oder leer (bei Spezial-Mayors gibt es keinen)
 * @param perks    alle aktiven Perks: die des Mayors und der eine des Ministers
 */
public record Mayor(String name, String minister, List<String> perks) {
	public static final Mayor UNKNOWN = new Mayor("", "", List.of());
	/** Perk von Aatrox: Slayer-Quests kosten die Hälfte. */
	static final String HALF_PRICE_PERK = "SLASHED Pricing";

	/** SkyBlock-Kalender: 1 Jahr = 372 Tage zu 20 Minuten, neuer Mayor am 27. Late Spring (Tag 88 ab Jahresbeginn). */
	private static final long EPOCH_MS = 1_560_275_700_000L;
	private static final long YEAR_MS = 372 * 1_200_000L;
	private static final long CHANGE_MS = 88 * 1_200_000L;
	/** Nach einem Wechsel meldet die API kurz noch den alten Mayor → so lange öfter nachfragen. */
	private static final long FRESH_MS = 30 * 60_000L;

	public boolean known() {
		return !name.isEmpty();
	}

	/** True, wenn Slayer-Quests gerade die Hälfte kosten. */
	public boolean halfPrice() {
		return perks.stream().anyMatch(p -> p.strip().equalsIgnoreCase(HALF_PRICE_PERK));
	}

	/** Antwort der API lesen. Fehlt der Mayor darin, wird eine Ausnahme geworfen (der alte Stand bleibt dann gültig). */
	public static Mayor parse(String json) {
		JsonObject root = JsonParser.parseString(json).getAsJsonObject();
		if (!root.has("mayor") || !root.get("mayor").isJsonObject()) throw new IllegalArgumentException("no mayor in response");
		JsonObject mayor = root.getAsJsonObject("mayor");
		String name = text(mayor, "name");
		if (name.isEmpty()) throw new IllegalArgumentException("mayor without name");
		List<String> perks = new ArrayList<>();
		if (mayor.has("perks") && mayor.get("perks").isJsonArray()) {
			JsonArray list = mayor.getAsJsonArray("perks");
			for (JsonElement e : list) if (e.isJsonObject()) add(perks, text(e.getAsJsonObject(), "name"));
		}
		String minister = "";
		if (mayor.has("minister") && mayor.get("minister").isJsonObject()) {
			JsonObject m = mayor.getAsJsonObject("minister");
			minister = text(m, "name");
			if (m.has("perk") && m.get("perk").isJsonObject()) add(perks, text(m.getAsJsonObject("perk"), "name"));
		}
		return new Mayor(name, minister, List.copyOf(perks));
	}

	private static void add(List<String> perks, String perk) {
		if (!perk.isEmpty()) perks.add(perk);
	}

	private static String text(JsonObject o, String key) {
		return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : "";
	}

	/** Beginn der laufenden Amtszeit. */
	static long termStart(long now) {
		return now - Math.floorMod(now - EPOCH_MS - CHANGE_MS, YEAR_MS);
	}

	/** Soll jetzt neu geladen werden? Sonst alle 10 min, ohne Daten und in der ersten halben Stunde einer Amtszeit jede Minute. */
	public boolean due(long now, long lastTry) {
		if (lastTry <= 0 || lastTry < termStart(now)) return true;
		boolean often = !known() || now - termStart(now) < FRESH_MS;
		return now - lastTry >= (often ? 60_000L : 600_000L);
	}
}
