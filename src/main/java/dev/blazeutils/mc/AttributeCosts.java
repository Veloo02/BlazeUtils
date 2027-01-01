package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.attributes.AttributeCalc;
import dev.blazeutils.core.attributes.AttributeState;
import dev.blazeutils.core.attributes.FusionBook;
import dev.blazeutils.core.attributes.FusionCosts;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * U2/U3: rechnet im Hintergrund aus, was bis Level 10 fehlt und was der billigste Weg kostet. Gerechnet wird nur, solange jemand das
 * Ergebnis ansieht: wenn sich der Stand geändert hat, und mit neuen Preisen höchstens alle 5 Minuten, damit die Zahlen nicht flackern.
 */
public final class AttributeCosts {
	private static final long NEW_PRICES_MS = 5 * 60_000;
	private static final double[] NO_OFFER = {0, 0};

	private static CompletableFuture<AttributeCalc> running;
	private static AttributeCalc result;
	private static int version = -1;
	private static Map<String, double[]> prices = Map.of();
	private static long pricesAt;
	/** Alle Rezepte. Erst geladen, wenn sie jemand braucht. */
	private static volatile FusionBook book;

	private AttributeCosts() {
	}

	/** Neuestes Ergebnis, null = noch keins (nichts gelesen, keine Preise oder die erste Rechnung läuft noch). Im Spiel-Thread aufrufen. */
	public static AttributeCalc get() {
		if (running != null && running.isDone()) {
			if (!running.isCompletedExceptionally()) result = running.join();
			running = null;
		}
		BlazeUtils.PRICES.start();
		Map<String, double[]> fresh = BlazeUtils.PRICES.shards();
		boolean newPrices = fresh != prices && (prices.isEmpty() || System.currentTimeMillis() - pricesAt >= NEW_PRICES_MS);
		if (running != null || fresh.isEmpty() || version == AttributeReader.version() && !newPrices) return result;
		version = AttributeReader.version();
		if (newPrices) {
			prices = fresh;
			pricesAt = System.currentTimeMillis();
		}
		AttributeState state = AttributeReader.state().copy();
		Map<String, double[]> now = prices;
		running = CompletableFuture.supplyAsync(() -> {
			FusionBook b = book();
			return AttributeCalc.of(state, b, new FusionCosts(b, s -> now.getOrDefault(s.bazaarId(), NO_OFFER)[0], 0));
		});
		running.exceptionally(e -> {
			BlazeUtils.LOG.warn("Attribute costs failed", e);
			BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Attribute costs", e);
			return null;
		});
		return result;
	}

	private static FusionBook book() {
		if (book == null) {
			try (var in = new BufferedReader(new InputStreamReader(Objects.requireNonNull(
					AttributeCosts.class.getResourceAsStream("/assets/blazeutils/fusions.txt")), StandardCharsets.UTF_8))) {
				book = FusionBook.parseText(in.lines().toList());
			} catch (IOException e) {
				throw new java.io.UncheckedIOException(e);
			}
		}
		return book;
	}
}
