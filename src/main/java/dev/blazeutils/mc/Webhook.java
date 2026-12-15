package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.share.DiscordWebhook;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Q6: Nachricht an den eigenen Discord-Webhook – asynchron, höchstens alle 5 s, nie an Hypixel. */
public final class Webhook {
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
	private static long lastSent;
	private static volatile String lastStatus = "";

	private Webhook() {
	}

	/** Sendet nur, wenn Q6 an ist und die Adresse gültig ist. {@code force} = Testknopf (ohne Q6-Prüfung). */
	public static void send(String text, boolean force) {
		var cfg = BlazeUtils.config();
		if (cfg == null || (!force && !cfg.feature("Q6"))) return;
		if (Simulation.active() && !force) return; // simulierte Kämpfe nie posten
		String url = cfg.discordWebhook == null ? "" : cfg.discordWebhook.strip();
		if (!DiscordWebhook.validUrl(url)) {
			lastStatus = "Adresse ungültig";
			return;
		}
		long now = System.currentTimeMillis();
		if (now - lastSent < 5_000) return;
		lastSent = now;
		try {
			HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
					.header("Content-Type", "application/json")
					.POST(HttpRequest.BodyPublishers.ofString(DiscordWebhook.payload(text), StandardCharsets.UTF_8)).build();
			HTTP.sendAsync(req, HttpResponse.BodyHandlers.discarding()).whenComplete((r, e) -> {
				if (e != null) {
					lastStatus = "nicht erreichbar";
					BlazeUtils.LOG.info("Discord-Webhook fehlgeschlagen: {}", e.toString());
				} else {
					lastStatus = r.statusCode() / 100 == 2 ? "gesendet" : "Fehler " + r.statusCode();
				}
			});
		} catch (RuntimeException e) {
			lastStatus = "Fehler";
		}
	}

	public static String status() {
		return lastStatus;
	}
}
