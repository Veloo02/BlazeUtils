package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.core.attributes.AttributeCalc;
import dev.blazeutils.core.attributes.AttributeState;
import dev.blazeutils.core.attributes.FusionBook;
import dev.blazeutils.core.attributes.FusionCosts;
import dev.blazeutils.core.attributes.ShardOffers;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * U2/U3: rechnet im Hintergrund aus, was bis Level 10 fehlt und was der beste Weg kostet. Gerechnet wird nur, solange jemand das
 * Ergebnis ansieht: wenn sich der Stand oder eine Einstellung geändert hat, und mit neuen Preisen höchstens alle 5 Minuten, damit
 * die Zahlen nicht flackern.
 */
public final class AttributeCosts {
	private static final long NEW_PRICES_MS = 5 * 60_000, NEW_RECIPES_MS = 24 * 3_600_000;
	/** Immer der neueste Stand von SkyShards (MIT). Hypixel ändert Rezepte, dann soll nicht erst ein Mod-Update nötig sein. */
	private static final String RECIPES = "https://raw.githubusercontent.com/Campionnn/SkyShards/master/public/fusion-data.json";
	private static final ShardOffers NOT_LISTED = new ShardOffers(0, List.of(), -1);

	/** Was der Spieler eingestellt hat. */
	private record Setup(boolean orders, FusionCosts.Limit limit) {
	}

	/** Preise und Wartezeiten aus der Bazaar-Liste. */
	private record Bazaar(Map<String, ShardOffers> offers, boolean orders) implements FusionCosts.Market {
		@Override
		public double cost(FusionBook.Shard s, int amount) {
			return offers.getOrDefault(s.bazaarId(), NOT_LISTED).cost(amount, orders);
		}

		@Override
		public double days(FusionBook.Shard s, int amount) {
			return offers.getOrDefault(s.bazaarId(), NOT_LISTED).days(amount, orders);
		}
	}

	private static CompletableFuture<AttributeCalc> running;
	private static AttributeCalc result;
	private static int version = -1;
	private static Setup setup;
	private static Map<String, ShardOffers> prices = Map.of();
	/** Von wann diese Preise sind. */
	private static long pricesAt;
	/** Alle Rezepte. Erst geladen, wenn sie jemand braucht. */
	private static volatile FusionBook book;
	private static CompletableFuture<FusionBook> download;
	/** Von wann die Rezepte sind oder wann wir zuletzt neue holen wollten, 0 = nur die aus der Jar. */
	private static volatile long recipesAt;

	private AttributeCosts() {
	}

	/** Neuestes Ergebnis, null = noch keins (nichts gelesen, keine Preise oder die erste Rechnung läuft noch). Im Spiel-Thread aufrufen. */
	public static AttributeCalc get() {
		if (running != null && running.isDone()) {
			if (!running.isCompletedExceptionally()) result = running.join();
			running = null;
		}
		refreshRecipes();
		BlazeUtils.PRICES.start();
		Map<String, ShardOffers> fresh = BlazeUtils.PRICES.shards();
		boolean newPrices = fresh != prices && (prices.isEmpty() || System.currentTimeMillis() - pricesAt >= NEW_PRICES_MS);
		BlazeConfig cfg = BlazeUtils.config();
		Setup wanted = new Setup(cfg.shardBuyOrders, new FusionCosts.Limit(cfg.shardMinPerFusion, cfg.shardMinPerDay));
		AttributeReader.limit(wanted.limit);
		if (running != null || fresh.isEmpty() || version == AttributeReader.version() && !newPrices && wanted.equals(setup)) return result;
		version = AttributeReader.version();
		setup = wanted;
		if (newPrices) {
			prices = fresh;
			pricesAt = BlazeUtils.PRICES.shardsAt();
		}
		AttributeState state = AttributeReader.state().copy();
		Bazaar bazaar = new Bazaar(prices, wanted.orders);
		running = CompletableFuture.supplyAsync(() -> {
			FusionBook b = book();
			return AttributeCalc.of(state, b, new FusionCosts(b, bazaar, 0, wanted.limit));
		});
		running.exceptionally(e -> {
			BlazeUtils.LOG.warn("Attribute costs failed", e);
			BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Attribute costs", e);
			return null;
		});
		return result;
	}

	/** Von wann die Preise sind, mit denen gerechnet wurde (ms). */
	public static long pricesAt() {
		return pricesAt;
	}

	/** Einmal am Tag neue Rezepte holen. Klappt es nicht, rechnen wir mit den alten weiter. */
	private static void refreshRecipes() {
		if (download != null && download.isDone()) {
			if (!download.isCompletedExceptionally()) {
				book = download.join();
				version = -1;
			}
			download = null;
		}
		FusionBook old = book;
		if (old == null || download != null || System.currentTimeMillis() - recipesAt < NEW_RECIPES_MS) return;
		recipesAt = System.currentTimeMillis();
		download = BlazeUtils.PRICES.get(RECIPES).thenApplyAsync(json -> {
			FusionBook b = FusionBook.parseJson(json);
			if (!b.canReplace(old)) throw new IllegalArgumentException("only " + b.shards().size() + " shards and " + b.recipeCount() + " recipes");
			ConfigManager.write(recipeFile(), json);
			return b;
		});
		download.exceptionally(e -> {
			BlazeUtils.LOG.info("No new fusion recipes: {}", e.toString());
			return null;
		});
	}

	private static Path recipeFile() {
		return ConfigManager.dataDir().resolve("fusion-recipes.json");
	}

	private static FusionBook book() {
		if (book == null) {
			FusionBook bundled;
			try (var in = new BufferedReader(new InputStreamReader(Objects.requireNonNull(
					AttributeCosts.class.getResourceAsStream("/assets/blazeutils/fusions.txt")), StandardCharsets.UTF_8))) {
				bundled = FusionBook.parseText(in.lines().toList());
			} catch (IOException e) {
				throw new java.io.UncheckedIOException(e);
			}
			book = Objects.requireNonNullElse(saved(bundled), bundled);
		}
		return book;
	}

	/** Zuletzt heruntergeladene Rezepte, null = keine oder unbrauchbar. */
	private static FusionBook saved(FusionBook bundled) {
		try {
			if (!Files.exists(recipeFile())) return null;
			FusionBook b = FusionBook.parseJson(Files.readString(recipeFile()));
			if (!b.canReplace(bundled)) return null;
			recipesAt = Files.getLastModifiedTime(recipeFile()).toMillis();
			return b;
		} catch (IOException | IllegalArgumentException e) {
			BlazeUtils.LOG.warn("Saved fusion recipes are not readable", e);
			return null;
		}
	}
}
