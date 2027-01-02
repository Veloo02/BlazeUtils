package dev.blazeutils.core.loot;

import dev.blazeutils.core.attributes.MenuItem;
import dev.blazeutils.core.attributes.MenuTitle;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.text.Numbers;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * D4: liest gewähltes Item und gespeicherte XP aus Hypixels Slayer-Menüs (S17d): „Revenant Horror RNG Meter“ (alle Drops) sowie das
 * Item „RNG Meter“ in „Slayer“, „Slayer RNG Meters“ und im Menü eines Bosses. ❓ Aufbau aus SkyHanni, SkyBlockAPI und dem Wiki.
 */
public final class RngMenu {
	/** „Slayer XP: 1,500/200,000“ oder der Balken unter „Progress: 13.2%“ mit „3,301,000/25M“. */
	private static final Pattern FRACTION = Pattern.compile("(?:^|\\s)([0-9][0-9,.]*[kKmM]?)\\s*/\\s*([0-9][0-9,.]*[kKmM]?)$");
	private static final Pattern STORED = Pattern.compile("^Stored Slayer XP: ([0-9][0-9,]*)$");

	/**
	 * @param item   gewähltes Item, "" = keins gewählt, null = steht hier nicht
	 * @param stored gespeicherte XP, -1 = steht hier nicht
	 * @param target Ziel laut Menü, -1 = steht hier nicht
	 */
	public record Reading(Slayer slayer, String item, long stored, long target) {
	}

	private RngMenu() {
	}

	public static boolean wanted(String title) {
		String t = MenuTitle.parse(title).name();
		return t.equals("Slayer") || t.startsWith("Slayer RNG Meter") || boss(t).isPresent();
	}

	/** Slayer, wenn der Titel genau dessen Boss ist, mit oder ohne „RNG Meter“. */
	private static Optional<Slayer> boss(String title) {
		return Slayer.fromName(title.replaceFirst(" RNG Meter$", ""));
	}

	public static Optional<Reading> read(String title, MenuItem item) {
		String t = MenuTitle.parse(title).name();
		List<String> lore = item.lore().stream().map(String::strip).toList();
		Optional<Slayer> boss = boss(t);
		if (boss.isPresent() && t.endsWith(" RNG Meter") && lore.contains("SELECTED")) {
			String name = RngItem.find(boss.get(), item.name(), lore).map(RngItem::name).orElse(item.name());
			return Optional.of(progress(boss.get(), name, lore));
		}
		if (!item.name().endsWith("RNG Meter")) return Optional.empty();
		Slayer s = boss.or(() -> Slayer.fromName(item.name().replaceFirst(" ?RNG Meter$", "")))
				.or(() -> lore.stream().flatMap(l -> Slayer.fromName(l).stream()).findFirst())
				.orElse(null);
		if (s == null) return Optional.empty();
		String selected = null;
		for (int i = 0; i < lore.size(); i++) {
			if (lore.get(i).startsWith("You don't have an RNG drop")) selected = "";
			if (lore.get(i).equals("Selected Drop") && i + 1 < lore.size()) selected = lore.get(i + 1);
		}
		Reading r = progress(s, selected, lore);
		return r.item() == null && r.stored() < 0 ? Optional.empty() : Optional.of(r);
	}

	private static Reading progress(Slayer s, String item, List<String> lore) {
		boolean bar = false;
		for (String l : lore) {
			Matcher m = STORED.matcher(l);
			if (m.matches()) return new Reading(s, item, Numbers.parseShortLong(m.group(1), -1), -1);
			m = FRACTION.matcher(l);
			if ((bar || l.startsWith("Slayer XP:")) && m.find()) {
				return new Reading(s, item, Numbers.parseShortLong(m.group(1), -1), Numbers.parseShortLong(m.group(2), -1));
			}
			if (l.startsWith("Progress:")) bar = true;
		}
		return new Reading(s, item, -1, -1);
	}
}
