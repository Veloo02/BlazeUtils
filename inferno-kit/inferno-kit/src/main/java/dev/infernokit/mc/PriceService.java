package dev.infernokit.mc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.infernokit.InfernoKit;
import dev.infernokit.core.text.Text;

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
	private volatile long lastUpdate = -1;
	private volatile String lastError = "";

	public synchronized void start() {
		if (scheduler != null) return;
		scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "InfernoKit-Preise");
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
			try {
				JsonObject bins = JsonParser.parseString(bin.get(15, TimeUnit.SECONDS)).getAsJsonObject();
				for (Map.Entry<String, JsonElement> e : bins.entrySet()) idPrice.put(e.getKey(), e.getValue().getAsDouble());
			} catch (Exception e) {
				lastError = "Lowest BIN nicht erreichbar";
			}
			JsonObject products = JsonParser.parseString(bz.get(15, TimeUnit.SECONDS)).getAsJsonObject().getAsJsonObject("products");
			for (Map.Entry<String, JsonElement> e : products.entrySet()) {
				JsonObject qs = e.getValue().getAsJsonObject().getAsJsonObject("quick_status");
				if (qs != null && qs.has("sellPrice")) idPrice.put(e.getKey(), qs.get("sellPrice").getAsDouble()); // Bazaar gewinnt
			}
			Map<String, Double> names = new HashMap<>();
			for (JsonElement el : JsonParser.parseString(items.get(15, TimeUnit.SECONDS)).getAsJsonObject().getAsJsonArray("items")) {
				JsonObject o = el.getAsJsonObject();
				String id = o.get("id").getAsString();
				Double p = idPrice.get(id);
				if (p != null && o.has("name")) names.put(normalize(o.get("name").getAsString()), p);
			}
			for (Map.Entry<String, String> e : ID_OVERRIDES.entrySet()) {
				Double p = idPrice.get(e.getValue());
				if (p != null) names.put(normalize(e.getKey()), p);
			}
			byName = names;
			lastUpdate = System.currentTimeMillis();
			if (lastError.equals("Lowest BIN nicht erreichbar")) return;
			lastError = "";
		} catch (Exception e) {
			lastError = "Preise nicht erreichbar";
			InfernoKit.LOG.warn("Preis-Update fehlgeschlagen: {}", e.toString());
		}
	}

	private CompletableFuture<String> get(String url) {
		HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
				.header("User-Agent", "InfernoKit (Minecraft mod)").GET().build();
		return http.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenApply(HttpResponse::body);
	}

	static String normalize(String name) {
		return Text.clean(name).replace("◆", "").strip().toLowerCase(java.util.Locale.ROOT);
	}
}
