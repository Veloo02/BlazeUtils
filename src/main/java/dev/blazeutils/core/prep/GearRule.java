package dev.blazeutils.core.prep;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * E6: Ausrüstungs-Regel als Checklisten-Eintrag „Name | Lore“, z. B. „Pyrochaos | Smoldering“.
 * Ohne „|“ ist es ein einfacher E1-Eintrag (Item muss in der Hotbar sein), das prüft weiter {@code hud.Checklist}.
 */
public record GearRule(String name, String lore) {
	/** Ein Item: bereinigter Name und Lore-Zeilen. */
	public record Item(String name, List<String> lore) {
	}

	/** Leer, wenn der Eintrag keine Lore-Regel ist (kein „|“ oder ein Teil leer). */
	public static Optional<GearRule> parse(String entry) {
		if (entry == null) return Optional.empty();
		int i = entry.indexOf('|');
		if (i < 0) return Optional.empty();
		String n = entry.substring(0, i).strip(), l = entry.substring(i + 1).strip();
		return n.isEmpty() || l.isEmpty() ? Optional.empty() : Optional.of(new GearRule(n, l));
	}

	/**
	 * Prüft alle passenden Items (Name enthält {@link #name}, ohne Groß/Klein). Erfüllt, sobald eines davon {@link #lore} in
	 * einer Lore-Zeile hat. @return null wenn erfüllt, sonst der Checklisten-Text.
	 */
	public String problem(List<Item> items) {
		String n = name.toLowerCase(Locale.ROOT), l = lore.toLowerCase(Locale.ROOT);
		boolean found = false;
		for (Item it : items) {
			if (it == null || it.name() == null || !it.name().toLowerCase(Locale.ROOT).contains(n)) continue;
			found = true;
			if (it.lore() != null) for (String line : it.lore()) if (line != null && line.toLowerCase(Locale.ROOT).contains(l)) return null;
		}
		return found ? name + " without \"" + lore + "\"" : name + " missing";
	}
}
