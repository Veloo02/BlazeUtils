package dev.blazeutils.mc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.attributes.ShardOffers;
import dev.blazeutils.core.text.Text;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Preise für Profit (D2/K11). Lädt alle 15 s (auf SkyBlock, sonst alle 5 min) im Hintergrund – nie im Render-/Tick-Thread (P9):
 * <ul>
 *   <li>Bazaar: {@code https://api.hypixel.net/v2/skyblock/bazaar} (öffentlich, ohne Key) → Sell-Offer-Preis (niedrigstes Verkaufsangebot)</li>
 *   <li>Item-Namen → IDs: {@code https://api.hypixel.net/v2/resources/skyblock/items}</li>
 *   <li>Lowest BIN: moulberry.codes, sonst hysky.de oder lb.tricked.pro ({@link #LOWEST_BIN_SOURCES})</li>
 * </ul>
 * Vorbild: BlazeOverlay {@code PriceService} (MIT). Normale Webabrufe – keine Minecraft-Server-Kommunikation.
 * P9: Verbindungs-Timeout 5 s, letzter Stand liegt in {@code config/blazeutils/prices.json} (Offline-Start),
 * ein Fehler wird nur einmal geloggt, bis es wieder klappt.
 */
public final class PriceService {
	private static final String BAZAAR = "https://api.hypixel.net/v2/skyblock/bazaar";
	private static final String ITEMS = "https://api.hypixel.net/v2/resources/skyblock/items";
	/** K6: Mayor und Minister (öffentlich, ohne Key). */
	private static final String ELECTION = "https://api.hypixel.net/v2/resources/skyblock/election";
	/**
	 * Lowest-BIN-Quellen in dieser Reihenfolge; die zuletzt funktionierende wird zuerst gefragt.
	 * Nutzer-Dump 16.12.: moulberry.codes bei ihm nicht erreichbar → Auktionshaus-Items ohne/mit alten Preisen.
	 * Alle liefern {@code {"ITEM_ID": Preis, …}}.
	 */
	static final List<String> LOWEST_BIN_SOURCES = List.of(
			"https://moulberry.codes/lowestbin.json",
			"https://hysky.de/api/auctions/lowestbins",
			"https://lb.tricked.pro/lowestbins");
	private volatile int binSource = 0;
	private volatile String binSourceUsed = "";
	/** Letzte erfolgreiche Lowest-BIN-Liste – bleibt bei einem Fehler erhalten, statt die AH-Preise zu verlieren. */
	private volatile Map<String, Double> lastBins = Map.of();
	private volatile long lastBinsAt = -1;

	public String binSourceUsed() {
		return binSourceUsed;
	}

	public long lastBinsMillis() {
		return lastBinsAt;
	}

	/** Lowest BIN laden: Quellen der Reihe nach, bis eine eine brauchbare Liste liefert. */
	private Map<String, Double> fetchBins(StringBuilder errors) {
		for (int k = 0; k < LOWEST_BIN_SOURCES.size(); k++) {
			int idx = (binSource + k) % LOWEST_BIN_SOURCES.size();
			String url = LOWEST_BIN_SOURCES.get(idx);
			try {
				JsonObject o = JsonParser.parseString(get(url).get(15, TimeUnit.SECONDS)).getAsJsonObject();
				Map<String, Double> m = new HashMap<>();
				for (Map.Entry<String, JsonElement> e : o.entrySet()) {
					if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber()) m.put(e.getKey(), e.getValue().getAsDouble());
				}
				if (m.size() < 100) throw new IllegalStateException("only " + m.size() + " entries");
				binSource = idx;
				binSourceUsed = URI.create(url).getHost();
				return m;
			} catch (Exception e) {
				Throwable c = e.getCause() != null ? e.getCause() : e;
				if (!errors.isEmpty()) errors.append("; ");
				errors.append(URI.create(url).getHost()).append(": ").append(c.getClass().getSimpleName())
						.append(c.getMessage() == null ? "" : " " + c.getMessage());
			}
		}
		return null;
	}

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
	/** Preise nach SkyBlock-ID (für Bücher/Runen, deren Anzeigename die Items-API nicht kennt). */
	private volatile Map<String, Double> byId = Map.of();
	/** K3: Verkaufsarten je Item (Anzeigename klein). */
	private volatile Map<String, dev.blazeutils.core.loot.SellAdvice.Quote> quotes = Map.of();
	/** U2: Bazaar-Angebote der Attribut-Shards. */
	private volatile Map<String, ShardOffers> shards = Map.of();
	private volatile long shardsAt;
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
			Thread t = new Thread(r, "BlazeUtils prices");
			t.setDaemon(true);
			return t;
		});
		// Alle 15 s (einstellbar): Bazaar + Lowest BIN. Außerhalb von SkyBlock nur alle 5 Minuten.
		scheduler.schedule(this::loop, 0, TimeUnit.SECONDS);
	}

	private volatile dev.blazeutils.core.loot.Mayor mayor = dev.blazeutils.core.loot.Mayor.UNKNOWN;
	private volatile long mayorTriedAt = -1;

	/** K6: aktueller Mayor, {@code UNKNOWN} solange noch nichts geladen ist. */
	public dev.blazeutils.core.loot.Mayor mayor() {
		return mayor;
	}

	/** K6: Mayor laden, wenn fällig. Wartet nicht und hat eigene Fehlerbehandlung – die Preise merken davon nichts. */
	private void refreshMayor() {
		long now = System.currentTimeMillis();
		if (!mayor.due(now, mayorTriedAt)) return;
		mayorTriedAt = now;
		get(ELECTION).thenAccept(body -> mayor = dev.blazeutils.core.loot.Mayor.parse(body)).exceptionally(e -> {
			BlazeUtils.LOG.debug("Mayor nicht ladbar: {}", e.toString());
			return null;
		});
	}

	/** Sieht alle 5 s nach, ob wieder Preise fällig sind. Wer SkyBlock betritt, wartet so nicht erst die lange Pause von draußen ab. */
	private void loop() {
		try {
			if (lastAttempt < 0 || Math.abs(System.currentTimeMillis() - lastAttempt) >= pauseSeconds() * 1000L) {
				refreshMayor();
				refreshNow();
			}
		} finally {
			if (scheduler != null) scheduler.schedule(this::loop, 5, TimeUnit.SECONDS);
		}
	}

	/** Pause zwischen zwei Abrufen: auf SkyBlock wie eingestellt, sonst 5 Minuten. Solange wir gar keine Preise haben, nur 30 s. */
	private int pauseSeconds() {
		var cfg = BlazeUtils.config();
		if (cfg != null && onSkyBlock) return Math.max(10, cfg.priceRefreshSeconds);
		return byName.isEmpty() ? 30 : 300;
	}

	/** Preis pro Stück für einen Anzeigenamen (z. B. „Kelvin Inverter“). */
	public OptionalDouble price(String displayName) {
		OptionalDouble fixed = dev.blazeutils.core.loot.FixedPrices.of(Text.clean(displayName));
		if (fixed.isPresent()) return fixed;
		Double p = byName.get(normalize(displayName));
		if (p == null) p = byName.get(normalize(dev.blazeutils.core.loot.ItemIds.canonical(displayName)));
		// Bücher/Runen: ID aus dem Namen ableiten („Enchanted Book (Fire Aspect III)“ → ENCHANTMENT_FIRE_ASPECT_3)
		if (p == null) p = dev.blazeutils.core.loot.ItemIds.guessId(Text.clean(displayName)).map(byId::get).orElse(null);
		return p == null ? OptionalDouble.empty() : OptionalDouble.of(p);
	}

	/**
	 * G17: Marktpreis pro Stück. Anders als {@link #price} ohne feste Preise – dort zählt jede Rune 1 Coin, eine Enchant Rune kostet
	 * aber Millionen.
	 */
	public OptionalDouble market(String displayName) {
		String name = Text.clean(displayName);
		Double p = byName.get(normalize(name));
		for (String id : dev.blazeutils.core.loot.ItemIds.priceIds(name)) if (p == null) p = byId.get(id);
		return p == null ? OptionalDouble.empty() : OptionalDouble.of(p);
	}

	/** Höchstes Gebot, das ins Auktionshaus passt: So stellen Spieler Dinge ein, die keiner kaufen soll (Sangria Dye 2.147.483.647). */
	private static final double NOT_FOR_SALE = 2_000_000_000;

	/** D12: Marktpreis pro Stück nach Bazaar-/Auktionshaus-ID. Runen heißen je nach Quelle „SNAKE_RUNE_1“ oder „SNAKE_RUNE;1“. */
	public OptionalDouble marketById(String id) {
		Double p = byId.get(id);
		if (p == null && id.endsWith("_RUNE_1")) p = byId.get(id.replace("_RUNE_1", "_RUNE;1"));
		return p == null || p >= NOT_FOR_SALE ? OptionalDouble.empty() : OptionalDouble.of(p);
	}

	/** U2: alle Attribut-Shards, die im Bazaar stehen, nach ID („SHARD_MOLTHORN“). */
	public Map<String, ShardOffers> shards() {
		return shards;
	}

	/** Von wann {@link #shards()} ist (ms), 0 = noch keine Preise. */
	public long shardsAt() {
		return shardsAt;
	}

	/** 0.3.29: Preis für eine NEU-/SkyHanni-ID („HIGH_CLASS_ARCHFIEND_DICE“, „ULTIMATE_REITERATE;1“, „LAVATEARS_RUNE;1“). */
	public OptionalDouble priceById(String id) {
		if (id == null || id.isEmpty()) return OptionalDouble.empty();
		if (id.contains("_RUNE;")) return OptionalDouble.of(1); // feste Preise wie FixedPrices: Runen 1 Coin
		Double p = byId.get(id);
		int semi = id.indexOf(';');
		if (p == null && semi > 0) p = byId.get("ENCHANTMENT_" + id.substring(0, semi) + "_" + id.substring(semi + 1));
		if (p != null) return OptionalDouble.of(p);
		String name = idNames.get(id);
		return name == null ? OptionalDouble.empty() : price(name);
	}

	/** Wie {@link #priceById}, aber Runen zum Marktpreis statt 1 Coin – für alle Slayer außer Blaze (siehe {@link #market}). */
	public OptionalDouble marketByNeuId(String id) {
		if (id == null || !id.contains("_RUNE;")) return priceById(id);
		Double p = byId.get(id);
		if (p == null) p = byId.get(id.replace(';', '_'));
		return p == null ? OptionalDouble.empty() : OptionalDouble.of(p);
	}

	/** Preise nach ID schon abgerufen? {@link #known} zählt auch den gespeicherten Stand, der nur Namen kennt. */
	public boolean idsLoaded() {
		return !byId.isEmpty();
	}

	/** 0.3.29: Anzeigename zu einer NEU-ID, sonst aus der ID geraten („HIGH_CLASS_ARCHFIEND_DICE“ → „High Class Archfiend Dice“). */
	public String nameForId(String id) {
		String d = idDisplay.get(id);
		if (d != null && !d.isEmpty()) return d;
		String base = id.contains(";") ? id.substring(0, id.indexOf(';')) : id;
		StringBuilder sb = new StringBuilder();
		for (String w : base.toLowerCase(java.util.Locale.ROOT).split("_")) {
			if (w.isEmpty()) continue;
			if (sb.length() > 0) sb.append(' ');
			sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
		}
		if (id.contains(";")) sb.append(' ').append(id.substring(id.indexOf(';') + 1));
		return sb.toString();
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

	/** Item-ID → Anzeigename klein und NPC-Preis; selten neu geladen (große Datei). */
	private volatile Map<String, String> idNames = Map.of();
	/** 0.3.29: Item-ID → Anzeigename wie im Spiel (für den SkyHanni-Import). */
	private volatile Map<String, String> idDisplay = Map.of();
	private volatile Map<String, Double> idNpc = Map.of();
	private volatile long itemsLoadedAt = -1;
	private static final long ITEMS_EVERY_MS = 60 * 60_000L;

	/** Zeitpunkt des letzten Abrufversuchs (ms), -1 = noch keiner. */
	private volatile long lastAttempt = -1;

	public long lastAttemptMillis() {
		return lastAttempt;
	}

	public void refreshNow() {
		lastAttempt = System.currentTimeMillis();
		try {
			boolean needItems = idNames.isEmpty() || System.currentTimeMillis() - itemsLoadedAt > ITEMS_EVERY_MS;
			CompletableFuture<String> bz = get(BAZAAR), items = needItems ? get(ITEMS) : null;
			Map<String, Double> idPrice = new HashMap<>();
			Map<String, double[]> idQuote = new HashMap<>(); // [sofort, Angebot, Woche, BIN, NPC]
			StringBuilder binErrors = new StringBuilder();
			Map<String, Double> fresh = fetchBins(binErrors);
			boolean binFailed = fresh == null;
			if (fresh != null) {
				lastBins = fresh;
				lastBinsAt = System.currentTimeMillis();
			}
			for (Map.Entry<String, Double> e : lastBins.entrySet()) {
				double v = e.getValue();
				idPrice.put(e.getKey(), v); // Auktionshaus: Lowest BIN (bei Fehler der letzte bekannte Stand)
				idQuote.put(e.getKey(), new double[]{Double.NaN, Double.NaN, Double.NaN, v, Double.NaN});
			}
			Map<String, ShardOffers> shardOffers = new HashMap<>();
			JsonObject products = JsonParser.parseString(bz.get(15, TimeUnit.SECONDS)).getAsJsonObject().getAsJsonObject("products");
			for (Map.Entry<String, JsonElement> e : products.entrySet()) {
				if (e.getKey().startsWith("SHARD_")) shardOffers.put(e.getKey(), ShardOffers.parse(e.getValue().getAsJsonObject()));
				JsonObject qs = e.getValue().getAsJsonObject().getAsJsonObject("quick_status");
				if (qs == null || !qs.has("sellPrice")) continue;
				double instant = qs.get("sellPrice").getAsDouble();
				// Hypixel nennt den niedrigsten Verkaufsangebots-Preis „buyPrice“ (dafür kauft man sofort)
				double offer = qs.has("buyPrice") ? qs.get("buyPrice").getAsDouble() : Double.NaN;
				double used = dev.blazeutils.core.loot.PricePick.bazaar(instant, offer);
				if (Double.isNaN(used)) continue;
				idPrice.put(e.getKey(), used); // Bazaar gewinnt, und zwar mit dem Sell-Offer-Preis
				idQuote.put(e.getKey(), new double[]{instant, offer,
						qs.has("sellMovingWeek") ? qs.get("sellMovingWeek").getAsDouble() : Double.NaN, Double.NaN, Double.NaN});
			}
			shardsAt = System.currentTimeMillis();
			shards = shardOffers;
			if (items != null) {
				Map<String, String> names = new HashMap<>();
				Map<String, String> display = new HashMap<>();
				Map<String, Double> npcs = new HashMap<>();
				for (JsonElement el : JsonParser.parseString(items.get(15, TimeUnit.SECONDS)).getAsJsonObject().getAsJsonArray("items")) {
					JsonObject o = el.getAsJsonObject();
					if (!o.has("name") || !o.has("id")) continue;
					String id = o.get("id").getAsString();
					names.put(id, normalize(o.get("name").getAsString()));
					display.put(id, Text.clean(o.get("name").getAsString()).strip());
					if (o.has("npc_sell_price")) npcs.put(id, o.get("npc_sell_price").getAsDouble());
				}
				idNames = names;
				idDisplay = display;
				idNpc = npcs;
				itemsLoadedAt = System.currentTimeMillis();
			}
			Map<String, Double> names = new HashMap<>();
			Map<String, double[]> nameQuotes = new HashMap<>();
			for (Map.Entry<String, String> e : idNames.entrySet()) {
				String id = e.getKey(), n = e.getValue();
				Double p = idPrice.get(id);
				if (p != null) names.put(n, p);
				double npc = idNpc.getOrDefault(id, Double.NaN);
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
			if (names.isEmpty()) throw new IllegalStateException("no prices");
			byName = names;
			byId = Map.copyOf(idPrice);
			quotes = fromArrays(nameQuotes);
			lastUpdate = System.currentTimeMillis();
			errorLogged = false;
			// Platte nur jede Minute beschreiben, nicht alle 15 s
			if (lastUpdate - lastSaved >= 60_000) {
				lastSaved = lastUpdate;
				Cache c = new Cache();
				c.savedAt = lastUpdate;
				c.prices = names;
				c.quotes = nameQuotes;
				dev.blazeutils.config.ConfigManager.save(cacheFile(), c);
			}
			lastError = binFailed ? "Lowest BIN unreachable (" + binErrors + ")" + (lastBins.isEmpty() ? "" : " – using older BIN prices") : "";
			// K4/K5 + D2-Neuberechnung im Haupt-Thread (RecordStore wird dort gespeichert)
			net.minecraft.client.Minecraft.getInstance().execute(BlazeUtils::onPricesUpdated);
		} catch (Exception e) {
			lastError = byName.isEmpty() ? "Prices unreachable" : "offline – using last known prices";
			if (!errorLogged) {
				errorLogged = true;
				BlazeUtils.LOG.warn("Preis-Update fehlgeschlagen (weitere Fehler werden nicht geloggt): {}", e.toString());
				BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Price update", e);
			}
		}
	}

	private volatile long lastSaved = -1;
	/** Vom Tick gesetzt: auf SkyBlock schneller abrufen. */
	public static volatile boolean onSkyBlock;

	CompletableFuture<String> get(String url) {
		HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
				.header("User-Agent", "BlazeUtils (Minecraft mod)").GET().build();
		return http.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
			if (r.statusCode() != 200) throw new IllegalStateException("HTTP " + r.statusCode());
			return r.body();
		});
	}

	static String normalize(String name) {
		return Text.clean(name).replace("◆", "").strip().toLowerCase(java.util.Locale.ROOT);
	}
}
