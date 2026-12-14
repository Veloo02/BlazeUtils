package dev.blazeutils.mc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.text.Text;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Preise für Profit (D2/K11). Lädt alle 5 Minuten im Hintergrund – nie im Render-/Tick-Thread (P9):
 * <ul>
 *   <li>Bazaar: {@code https://api.hypixel.net/v2/skyblock/bazaar} (öffentlich, ohne Key) → Instant-Sell</li>
 *   <li>Item-Namen → IDs: {@code https://api.hypixel.net/v2/resources/skyblock/items}</li>
 *   <li>Lowest BIN: {@code https://moulberry.codes/lowestbin.json} (Fallback für Nicht-Bazaar-Items)</li>
 * </ul>
 * Vorbild: BlazeOverlay {@code PriceService} (MIT). Normale Webabrufe – keine Minecraft-Server-Kommunikation.
 * P9: Verbindungs-Timeout 5 s, letzter Stand liegt in {@code config/blazeutils/prices.json} (Offline-Start),
 * ein Fehler wird nur einmal geloggt, bis es wieder klappt.
 */
public final class PriceService {
	private static final String BAZAAR = "https://api.hypixel.net/v2/skyblock/bazaar";
	private static final String ITEMS = "https://api.hypixel.net/v2/resources/skyblock/items";
	private static final String LOWEST_BIN = "https://moulberry.codes/lowestbin.json";

	/**
	 * Anzeigenamen, die sich nicht über die Items-API auflösen lassen (Bücher, Runen). ❓ IDs per Test prüfen
	 * (z. B. Preis im Menü anzeigen lassen) – in der Config überschreibbar.
	 */
	public static final Map<String, String> ID_OVERRIDES = Map.of(
			"Enchanted Book (Duplex I)", "ENCHANTMENT_ULTIMATE_REITERATE_1",
			"Enchanted Book (Sharpness VII)", "ENCHANTMENT_SHARPNESS_7",
			"Enchanted Book (Smoldering VI)", "ENCHANTMENT_SMOLDERING_6",
			"Lavatears Rune", "LAVATEARS_RUNE;1",
			"Fiery Burst Rune", "FIERY_BURST_RUNE;1");

	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
	private ScheduledExecutorService scheduler;
	private volatile Map<String, Double> byName = Map.of();
	/** K3: Verkaufsarten je Item (Anzeigename klein). */
	private volatile Map<String, dev.blazeutils.core.loot.SellAdvice.Quote> quotes = Map.of();
	private volatile long lastUpdate = -1;
	private volatile String lastError = "";
	/** P9: Fehler nur einmal loggen, bis wieder ein Abruf klappt. */
	private volatile boolean errorLogged;

	/** Auf Platte gespeicherter Stand (Gson). */
	static final class Cache {
		long savedAt;
		Map<String, Double> prices = new HashMap<>();
		/** K3: [sofort, Angebot, Woche, LowestBIN, NPC] (NaN = unbekannt). */
		Map<String, double[]> quotes = new HashMap<>();
	}

	private static java.nio.file.Path cacheFile() {
		return dev.blazeutils.config.ConfigManager.dataDir().resolve("prices.json");
	}

	public synchronized void start() {
		if (scheduler != null) return;
		try {
			Cache c = dev.blazeutils.config.ConfigManager.read(cacheFile(), Cache.class);
			if (c != null && c.prices != null && !c.prices.isEmpty() && byName.isEmpty()) {
				byName = Map.copyOf(c.prices);
				lastUpdate = c.savedAt;
				if (c.quotes != null) quotes = fromArrays(c.quotes);
			}
		} catch (Exception e) {
			BlazeUtils.LOG.debug("Preis-Cache nicht lesbar: {}", e.toString());
		}
		scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "BlazeUtils-Preise");
			t.setDaemon(true);
			return t;
		});
		scheduler.scheduleWithFixedDelay(this::refreshNow, 0, 5, TimeUnit.MINUTES);
	}

	/** Preis pro Stück für einen Anzeigenamen (z. B. „Kelvin Inverter“). */
	public OptionalDouble price(String displayName) {
		Double p = byName.get(normalize(displayName));
		return p == null ? OptionalDouble.empty() : OptionalDouble.of(p);
	}

	/** K3: Preise je Verkaufsart oder null. */
	public dev.blazeutils.core.loot.SellAdvice.Quote quote(String displayName) {
		return quotes.get(normalize(displayName));
	}

	private static Map<String, dev.blazeutils.core.loot.SellAdvice.Quote> fromArrays(Map<String, double[]> m) {
		Map<String, dev.blazeutils.core.loot.SellAdvice.Quote> out = new HashMap<>();
		for (var e : m.entrySet()) {
			double[] a = e.getValue();
			if (a == null || a.length < 5) continue;
			out.put(e.getKey(), new dev.blazeutils.core.loot.SellAdvice.Quote(a[0], a[1], a[2], a[3], a[4]));
		}
		return out;
	}

	public long lastUpdateMillis() {
		return lastUpdate;
	}

	public String lastError() {
		return lastError;
	}

	public int known() {
		return byName.size();
	}

	public void refreshNow() {
		try {
			CompletableFuture<String> bz = get(BAZAAR), items = get(ITEMS), bin = get(LOWEST_BIN);
			Map<String, Double> idPrice = new HashMap<>();
			Map<String, double[]> idQuote = new HashMap<>(); // [sofort, Angebot, Woche, BIN, NPC]
			boolean binFailed = false;
			try {
				JsonObject bins = JsonParser.parseString(bin.get(15, TimeUnit.SECONDS)).getAsJsonObject();
				for (Map.Entry<String, JsonElement> e : bins.entrySet()) {
					double v = e.getValue().getAsDouble();
					idPrice.put(e.getKey(), v);
					idQuote.put(e.getKey(), new double[]{Double.NaN, Double.NaN, Double.NaN, v, Double.NaN});
				}
			} catch (Exception e) {
				binFailed = true;
			}
			JsonObject products = JsonParser.parseString(bz.get(15, TimeUnit.SECONDS)).getAsJsonObject().getAsJsonObject("products");
			for (Map.Entry<String, JsonElement> e : products.entrySet()) {
				JsonObject qs = e.getValue().getAsJsonObject().getAsJsonObject("quick_status");
				if (qs != null && qs.has("sellPrice")) {
					idPrice.put(e.getKey(), qs.get("sellPrice").getAsDouble()); // Bazaar gewinnt
					idQuote.put(e.getKey(), new double[]{qs.get("sellPrice").getAsDouble(),
							qs.has("buyPrice") ? qs.get("buyPrice").getAsDouble() : Double.NaN,
							qs.has("sellMovingWeek") ? qs.get("sellMovingWeek").getAsDouble() : Double.NaN, Double.NaN, Double.NaN});
				}
			}
			Map<String, Double> names = new HashMap<>();
			Map<String, double[]> nameQuotes = new HashMap<>();
			for (JsonElement el : JsonParser.parseString(items.get(15, TimeUnit.SECONDS)).getAsJsonObject().getAsJsonArray("items")) {
				JsonObject o = el.getAsJsonObject();
				String id = o.get("id").getAsString();
				if (!o.has("name")) continue;
				String n = normalize(o.get("name").getAsString());
				Double p = idPrice.get(id);
				if (p != null) names.put(n, p);
				double npc = o.has("npc_sell_price") ? o.get("npc_sell_price").getAsDouble() : Double.NaN;
				double[] q = idQuote.get(id);
				if (q != null || !Double.isNaN(npc)) {
					double[] a = q != null ? q.clone() : new double[]{Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN};
					a[4] = npc;
					nameQuotes.put(n, a);
				}
			}
			for (Map.Entry<String, String> e : ID_OVERRIDES.entrySet()) {
				Double p = idPrice.get(e.getValue());
				if (p != null) names.put(normalize(e.getKey()), p);
				double[] q = idQuote.get(e.getValue());
				if (q != null) nameQuotes.put(normalize(e.getKey()), q);
			}
			byName = names;
			quotes = fromArrays(nameQuotes);
			lastUpdate = System.currentTimeMillis();
			errorLogged = false;
			Cache c = new Cache();
			c.savedAt = lastUpdate;
			c.prices = names;
			c.quotes = nameQuotes;
			dev.blazeutils.config.ConfigManager.save(cacheFile(), c);
			lastError = binFailed ? "Lowest BIN nicht erreichbar" : "";
			// K4/K5: Verlauf und Alarme im Haupt-Thread (RecordStore wird dort gespeichert)
			net.minecraft.client.Minecraft.getInstance().execute(BlazeUtils::onPricesUpdated);
		} catch (Exception e) {
			lastError = byName.isEmpty() ? "Preise nicht erreichbar" : "offline – letzter Stand wird genutzt";
			if (!errorLogged) {
				errorLogged = true;
				BlazeUtils.LOG.warn("Preis-Update fehlgeschlagen (weitere Fehler werden nicht geloggt): {}", e.toString());
				BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Preis-Update", e);
			}
		}
	}

	private CompletableFuture<String> get(String url) {
		HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
				.header("User-Agent", "BlazeUtils (Minecraft mod)").GET().build();
		return http.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenApply(HttpResponse::body);
	}

	static String normalize(String name) {
		return Text.clean(name).replace("◆", "").strip().toLowerCase(java.util.Locale.ROOT);
	}
}
