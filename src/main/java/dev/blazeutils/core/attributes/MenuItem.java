package dev.blazeutils.core.attributes;

import dev.blazeutils.core.text.Text;

import java.util.List;

/** U1: ein Item aus einem Menü, schon ohne Farbcodes. Leerzeilen der Lore bleiben als leere Strings stehen. */
public record MenuItem(int slot, String name, int count, List<String> lore) {
	public static MenuItem of(int slot, String rawName, int count, List<String> rawLore) {
		return new MenuItem(slot, Text.stripFormatting(rawName).strip(), count,
				rawLore.stream().map(line -> Text.stripFormatting(line).stripTrailing()).toList());
	}

	/** Leere Glasscheibe zum Auffüllen: kein Name, keine Lore. */
	public boolean filler() {
		return name.isEmpty() && lore.stream().allMatch(String::isEmpty);
	}

	void write(StringBuilder b) {
		b.append("Slot ").append(slot).append(" | ").append(name.isEmpty() ? "(ohne Name)" : name).append(" | Anzahl ").append(count).append('\n');
		for (String line : lore) b.append(line.isEmpty() ? "" : "  " + line).append('\n');
		b.append('\n');
	}
}
