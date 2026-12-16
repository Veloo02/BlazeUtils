package dev.blazeutils.core.loot;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Blaze-Slayer-Drops (Wiki, Stand Dezember 2026; T4-Chancen in Prozent pro Roll).
 * Grundlage für Drop-Filter (G2), Drop-Log (D1), Trockenphasen und Erwartungswerte (D5–D7).
 * Die Config darf Einträge ergänzen oder überschreiben.
 */
public final class DropTable {
	/** Ab dieser Chance (in %) oder seltener wird ein Drop standardmäßig im Chat angezeigt. */
	public static final double DEFAULT_SHOW_AT_OR_BELOW_PERCENT = 0.25;
	/** Drops, deren Chatzeile standardmäßig sichtbar bleibt, auch wenn sie häufiger sind (Nutzerwunsch). */
	static final java.util.Set<String> ALWAYS_SHOWN = java.util.Set.of("Inferno Fragment", "Millennia-Old Blaze Ashes", "Enchanted Book (Fire Aspect III)");

	public record BlazeDrop(String name, double chancePercentT4, int minSlayerLevel, boolean spawnPhase) {
		public boolean defaultVisible() {
			if (ALWAYS_SHOWN.contains(name)) return true;
			return !spawnPhase && chancePercentT4 > 0 && chancePercentT4 <= DEFAULT_SHOW_AT_OR_BELOW_PERCENT;
		}

		/** Erwartete Bosse pro Drop (1 / Chance). */
		public double expectedInterval() {
			return chancePercentT4 > 0 ? 100.0 / chancePercentT4 : Double.POSITIVE_INFINITY;
		}
	}

	public static final List<BlazeDrop> DROPS = List.of(
			new BlazeDrop("Enchanted Blaze Powder", 5, 1, false),
			new BlazeDrop("Bundle of Magma Arrows", 5, 1, false),
			new BlazeDrop("Wisp's Ice-Flavored Water I Splash Potion", 2.5, 1, false),
			new BlazeDrop("Lavatears Rune", 2.5, 2, false),
			new BlazeDrop("Mana Disintegrator", 2.5, 2, false),
			new BlazeDrop("Scorched Books", 1, 2, false),
			new BlazeDrop("Gabagool Distillate", 5, 3, false),
			new BlazeDrop("Kelvin Inverter", 2.5, 3, false),
			new BlazeDrop("Inferno Demonlord Shard", 2, 3, false),
			new BlazeDrop("Scorched Power Crystal", 2.5, 4, false),
			new BlazeDrop("Archfiend Dice", 1, 4, false),
			new BlazeDrop("Enchanted Book (Smoldering VI)", 0.25, 4, false),
			new BlazeDrop("Fine Opal Gemstone", 2.5, 5, false),
			new BlazeDrop("Paragon Shard", 0.1, 5, false),
			new BlazeDrop("Enchanted Book (Duplex I)", 2, 6, false),
			new BlazeDrop("Fiery Burst Rune", 0.25, 6, false),
			new BlazeDrop("High Class Archfiend Dice", 0.25, 7, false),
			new BlazeDrop("Subzero Inverter", 0.1, 7, false),
			new BlazeDrop("Wilson's Engineering Plans", 0.1, 7, false),
			new BlazeDrop("Enchanted Book (Sharpness VII)", 0.05, 7, false),
			new BlazeDrop("Flame Dye", 0.0004, 0, false),
			// Spawnphase (normale Blazes)
			new BlazeDrop("Glowstone Distillate", 0, 0, true),
			new BlazeDrop("Blaze Rod Distillate", 0, 0, true),
			new BlazeDrop("Magma Cream Distillate", 0, 0, true),
			new BlazeDrop("Nether Wart Distillate", 0, 0, true),
			new BlazeDrop("Derelict Ashe", 100, 0, false),
			// Normale Blazes in der Spawnphase (Smoldering Tomb) – Nutzer-Screenshot 0.3.3, Chance unbekannt
			new BlazeDrop("Blaze Ashes", 0, 0, true),
			// „RARE DROP! Inferno Fragment (3.5% Chance)“ (Nutzer 16.12.) – zählt zum Profit, Chatzeile standardmäßig sichtbar
			new BlazeDrop("Inferno Fragment", 3.5, 1, false),
			// „RARE DROP! Millennia-Old Blaze Ashes (+175 Magic Find)“ (Nutzer 16.12.) – Spawnphase, Chatzeile standardmäßig sichtbar
			new BlazeDrop("Millennia-Old Blaze Ashes", 0, 0, true),
			// „VERY RARE DROP! (2x  Fine Opal Gemstone)“ (Nutzer 16.12.) – Chatzeile standardmäßig aus, zählt zum Profit
			new BlazeDrop("Fine Opal Gemstone", 0, 0, false),
			// „RARE DROP! Enchanted Book (Fire Aspect 3) (+175 Magic Find)“ (Nutzer 16.12.) – Chance unbekannt, Chatzeile sichtbar
			new BlazeDrop("Enchanted Book (Fire Aspect III)", 0, 0, false));

	private DropTable() {
	}

	/**
	 * Findet den Eintrag zu einem Itemnamen aus einer Drop-Meldung.
	 * Toleriert Rune-Symbole („◆ Lavatears Rune I“), Stufen am Ende und Groß-/Kleinschreibung.
	 * „Archfiend Dice“ und „High Class Archfiend Dice“ werden sauber unterschieden (längster Treffer gewinnt).
	 */
	public static Optional<BlazeDrop> find(String itemName) {
		if (itemName == null) return Optional.empty();
		String n = normalize(itemName);
		BlazeDrop best = null;
		for (BlazeDrop d : DROPS) {
			String dn = normalize(d.name());
			if (n.equals(dn) || n.startsWith(dn + " ") || n.equals(dn + "s")) {
				if (best == null || dn.length() > normalize(best.name()).length()) best = d;
			}
		}
		return Optional.ofNullable(best);
	}

	static String normalize(String s) {
		String t = s.replace("◆", " ").replace("✦", " ").strip().toLowerCase(Locale.ROOT);
		return t.replaceAll("\\s+", " ");
	}
}
