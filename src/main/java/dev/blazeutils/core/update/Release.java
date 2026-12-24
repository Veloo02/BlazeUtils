package dev.blazeutils.core.update;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.util.List;
import java.util.regex.Pattern;

/**
 * F5: Beschreibung der neuesten Version aus {@code download/version.json} (schreibt {@code tools/release.py}).
 *
 * @param minecraft für welche Minecraft-Versionen sie gilt, Schreibweise wie in {@code fabric.mod.json}
 * @param sha256    Prüfsumme der Jar, klein geschrieben
 * @param size      Größe der Jar in Bytes
 */
public record Release(String version, String minecraft, String sha256, long size, List<String> changes) {
	/** Mehr lädt der Updater nie herunter. */
	public static final long MAX_SIZE = 20_000_000;
	private static final Pattern VERSION = Pattern.compile("\\d{1,4}(\\.\\d{1,4}){1,3}");
	private static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");

	/** @throws IllegalArgumentException wenn etwas fehlt oder nicht stimmen kann */
	public static Release parse(String json) {
		Release r;
		try {
			JsonObject o = new Gson().fromJson(json, JsonObject.class);
			r = new Release(o.get("version").getAsString(), o.get("minecraft").getAsString(), o.get("sha256").getAsString(), o.get("size").getAsLong(),
					o.has("changes") ? o.getAsJsonArray("changes").asList().stream().map(e -> e.getAsString()).toList() : List.of());
		} catch (JsonParseException | IllegalStateException | NullPointerException | UnsupportedOperationException | NumberFormatException e) {
			throw new IllegalArgumentException("version.json is not readable", e);
		}
		// Die Version wird Teil eines Dateinamens – nur Ziffern und Punkte durchlassen
		if (!VERSION.matcher(r.version).matches()) throw new IllegalArgumentException("odd version");
		if (!SHA256.matcher(r.sha256).matches()) throw new IllegalArgumentException("odd checksum");
		if (r.size <= 0 || r.size > MAX_SIZE) throw new IllegalArgumentException("odd size");
		return r;
	}

	public boolean newerThan(String installed) {
		return compare(version, installed) > 0;
	}

	/** Vergleicht „0.3.9“ und „0.3.10“ Zahl für Zahl; alles ab dem ersten anderen Zeichen („-beta“) zählt nicht. */
	public static int compare(String a, String b) {
		int[] x = numbers(a), y = numbers(b);
		for (int i = 0; i < Math.max(x.length, y.length); i++) {
			int c = Integer.compare(i < x.length ? x[i] : 0, i < y.length ? y[i] : 0);
			if (c != 0) return c;
		}
		return 0;
	}

	private static int[] numbers(String version) {
		String head = version.split("[^0-9.]", 2)[0];
		return java.util.Arrays.stream(head.split("\\.")).filter(s -> !s.isEmpty() && s.length() < 10).mapToInt(Integer::parseInt).toArray();
	}
}
