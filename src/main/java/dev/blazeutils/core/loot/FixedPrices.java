package dev.blazeutils.core.loot;

import java.util.Locale;
import java.util.OptionalDouble;
import java.util.regex.Pattern;

/**
 * Feste Preise für Items ohne brauchbaren Markt (Nutzerwunsch 0.3.24):
 * Wisp-Trank 10k, Runen 1 Coin, Inferno Demonlord Shard 50k. Gehen vor Bazaar/Lowest BIN.
 */
public final class FixedPrices {
	private static final Pattern RUNE = Pattern.compile("^(?:◆\\s*)?.+? Rune(?:\\s+([0-9]+|[IVX]+))?$");

	private FixedPrices() {
	}

	public static OptionalDouble of(String name) {
		if (name == null) return OptionalDouble.empty();
		String n = name.strip();
		String l = n.toLowerCase(Locale.ROOT);
		if (l.startsWith("wisp's ice-flavored water")) return OptionalDouble.of(10_000);
		if (l.equals("inferno demonlord shard")) return OptionalDouble.of(50_000);
		if (RUNE.matcher(n).matches()) return OptionalDouble.of(1);
		return OptionalDouble.empty();
	}
}
