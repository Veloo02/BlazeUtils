package dev.blazeutils.core.share;

import java.util.regex.Pattern;

/** Q6: Prüfung der Webhook-Adresse und JSON-Nachricht für Discord (geht nur an Discord, nie an Hypixel). */
public final class DiscordWebhook {
	private static final Pattern URL = Pattern.compile("^https://(?:(?:ptb|canary)\\.)?discord(?:app)?\\.com/api/webhooks/\\d+/[A-Za-z0-9_.-]+$");
	/** Discord erlaubt 2000 Zeichen pro Nachricht. */
	public static final int MAX_LEN = 2000;

	private DiscordWebhook() {
	}

	public static boolean validUrl(String url) {
		return url != null && URL.matcher(url.strip()).matches();
	}

	/** {"content": "…", "username": "BlazeUtils"} mit JSON-Escaping; @everyone/@here werden entschärft. */
	public static String payload(String text) {
		String t = text == null ? "" : text.replace("@everyone", "@\u200Beveryone").replace("@here", "@\u200Bhere");
		if (t.length() > MAX_LEN) t = t.substring(0, MAX_LEN - 1) + "…";
		return "{\"content\":\"" + escape(t) + "\",\"username\":\"BlazeUtils\",\"allowed_mentions\":{\"parse\":[]}}";
	}

	static String escape(String s) {
		StringBuilder b = new StringBuilder(s.length() + 8);
		for (char c : s.toCharArray()) {
			switch (c) {
				case '"' -> b.append("\\\"");
				case '\\' -> b.append("\\\\");
				case '\n' -> b.append("\\n");
				case '\r' -> b.append("\\r");
				case '\t' -> b.append("\\t");
				default -> {
					if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
					else b.append(c);
				}
			}
		}
		return b.toString();
	}
}
