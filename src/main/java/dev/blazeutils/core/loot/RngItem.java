package dev.blazeutils.core.loot;

import dev.blazeutils.core.model.Slayer;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * D4/D12: Was man im RNG-Meter wählen kann. Ziel-XP aus dem NEU-Repo ({@code constants/rngscore.json}, Stand 02.01.2027). Ab welcher
 * Stufe, ab welchem Slayer-Level und wie viele Stück: Loot-Tabellen im Hypixel-SkyBlock-Wiki, abgeglichen mit den Daten von Tyche
 * (MIT, github.com/LokaaH/Tyche). Gegenprobe: Ziel-XP = 500 ÷ Chance (Vampir 225), passt bei allen.
 *
 * @param name    Name wie in den Drop-Zeilen, Runen ohne Stufe
 * @param priceId Bazaar-/Auktionshaus-ID, leer = kein Markt
 * @param minTier kleinste Boss-Stufe, die es droppt
 * @param level   nötiges Slayer-Level
 * @param amounts Stück je Drop ab T3, leer = immer 1
 */
public record RngItem(String name, String priceId, long xp, int minTier, int level, List<Double> amounts) {
	private static final Map<Slayer, List<RngItem>> ITEMS = new EnumMap<>(Slayer.class);

	static {
		ITEMS.put(Slayer.BLAZE, List.of(
				item("Enchanted Blaze Powder", "ENCHANTED_BLAZE_POWDER", 10_000, 2, 1, 8, 16),
				item("Bundle of Magma Arrows", "ARROW_BUNDLE_MAGMA", 10_000, 2, 1),
				item("Gabagool Distillate", "CRUDE_GABAGOOL_DISTILLATE", 10_000, 2, 3, 16, 32),
				item("Wisp's Ice-Flavored Water I Splash Potion", "", 20_000, 2, 1),
				item("Lavatears Rune", "LAVATEARS_RUNE_1", 20_000, 2, 2),
				item("Mana Disintegrator", "MANA_DISINTEGRATOR", 20_000, 2, 2),
				item("Kelvin Inverter", "KELVIN_INVERTER", 20_000, 2, 3),
				item("Scorched Power Crystal", "SCORCHED_POWER_CRYSTAL", 20_000, 3, 4),
				item("Fine Opal Gemstone", "FINE_OPAL_GEM", 20_000, 4, 5, 0, 1.5),
				item("Inferno Demonlord Shard", "SHARD_BURNINGSOUL", 25_000, 2, 3),
				item("Enchanted Book (Duplex I)", "ENCHANTMENT_ULTIMATE_REITERATE_1", 25_000, 4, 6),
				item("Scorched Books", "SCORCHED_BOOKS", 50_000, 2, 2),
				item("Archfiend Dice", "ARCHFIEND_DICE", 50_000, 3, 4),
				item("Enchanted Book (Smoldering VI)", "ENCHANTMENT_SMOLDERING_6", 200_000, 3, 4),
				item("Fiery Burst Rune", "FIERY_BURST_RUNE_1", 200_000, 4, 6),
				item("High Class Archfiend Dice", "HIGH_CLASS_ARCHFIEND_DICE", 200_000, 4, 7),
				item("Paragon Shard", "SHARD_PARAGON", 500_000, 4, 5),
				item("Wilson's Engineering Plans", "WILSON_ENGINEERING_PLANS", 500_000, 4, 7),
				item("Subzero Inverter", "SUBZERO_INVERTER", 500_000, 4, 7),
				item("Flame Dye", "DYE_FLAME", 25_000_000, 1, 0)));
		ITEMS.put(Slayer.ZOMBIE, List.of(
				item("Foul Flesh", "FOUL_FLESH", 5_000, 2, 0, 1, 2, 3),
				item("Revenant Viscera", "REVENANT_VISCERA", 5_000, 5, 7),
				item("Undead Catalyst", "UNDEAD_CATALYST", 50_000, 2, 3),
				item("Revenant Shard", "SHARD_REVENANT", 50_000, 3, 3),
				item("Revenant Catalyst", "REVENANT_CATALYST", 100_000, 2, 6),
				item("Pestilence Rune", "ZOMBIE_SLAYER_RUNE_1", 200_000, 2, 2),
				item("Enchanted Book (Smite VI)", "ENCHANTMENT_SMITE_6", 200_000, 3, 4),
				item("Paragon Shard", "SHARD_PARAGON", 250_000, 4, 5),
				item("Scythe Blade", "SCYTHE_BLADE", 250_000, 4, 7),
				item("Snake Rune", "SNAKE_RUNE_1", 333_333, 4, 6),
				item("Beheaded Horror", "BEHEADED_HORROR", 500_000, 3, 5),
				item("Festering Maggot", "FESTERING_MAGGOT", 500_000, 4, 6),
				item("Shredded Sinew", "SHARD_OF_THE_SHREDDED", 500_000, 5, 7),
				item("Severed Hand", "SEVERED_HAND", 666_666, 5, 7),
				item("Warden Heart", "WARDEN_HEART", 2_500_000, 5, 7),
				item("Matcha Dye", "DYE_MATCHA", 25_000_000, 1, 0)));
		ITEMS.put(Slayer.SPIDER, List.of(
				item("Toxic Arrow Poison", "TOXIC_ARROW_POISON", 10_000, 2, 1, 16, 32, 64),
				item("Tarantula Silk", "TARANTULA_SILK", 10_000, 5, 7),
				item("Spider Catalyst", "SPIDER_CATALYST", 50_000, 2, 2),
				item("Primordial Shard", "SHARD_PRIMORDIAL", 50_000, 5, 7),
				item("Tarantula Catalyst", "TARANTULA_CATALYST", 100_000, 3, 4),
				item("Bite Rune", "BITE_RUNE_1", 200_000, 2, 3),
				item("Enchanted Book (Bane of Arthropods VI)", "ENCHANTMENT_BANE_OF_ARTHROPODS_6", 200_000, 3, 4),
				item("Fly Swatter", "FLY_SWATTER", 200_000, 3, 5),
				item("Tarantula Talisman", "TARANTULA_TALISMAN", 200_000, 3, 6),
				item("Darkness Within Rune", "DARKNESS_WITHIN_RUNE_1", 200_000, 4, 6),
				item("Paragon Shard", "SHARD_PARAGON", 250_000, 4, 5),
				item("Shriveled Wasp", "SHRIVELED_WASP", 250_000, 5, 7),
				item("Vial of Venom", "VIAL_OF_VENOM", 500_000, 4, 6),
				item("Digested Mosquito", "DIGESTED_MOSQUITO", 500_000, 4, 7),
				item("Ensnared Snail", "ENSNARED_SNAIL", 666_666, 5, 7),
				item("Primordial Eye", "PRIMORDIAL_EYE", 2_500_000, 5, 7),
				item("Brick Red Dye", "DYE_BRICK_RED", 25_000_000, 1, 0)));
		ITEMS.put(Slayer.WOLF, List.of(
				item("Golden Tooth", "GOLDEN_TOOTH", 5_000, 5, 7),
				item("Hamster Wheel", "HAMSTER_WHEEL", 10_000, 2, 2, 2, 3, 4),
				item("Furball", "FURBALL", 50_000, 3, 3),
				item("Packmaster Shard", "SHARD_PACKMASTER", 50_000, 5, 7),
				item("Spirit Rune", "SPIRIT_RUNE_1", 200_000, 2, 2),
				item("Enchanted Book (Critical VI)", "ENCHANTMENT_CRITICAL_6", 200_000, 3, 4),
				item("Enchanted Book (Butcher VI)", "ENCHANTMENT_BUTCHER_6", 200_000, 3, 4),
				item("Red Claw Egg", "RED_CLAW_EGG", 250_000, 3, 5),
				item("Paragon Shard", "SHARD_PARAGON", 250_000, 4, 5),
				item("Slayen't Ring", "SLAYENT_RING", 333_333, 3, 6),
				item("Couture Rune", "COUTURE_RUNE_1", 333_333, 4, 6),
				item("Ever Regenerating Heart", "EVER_REGENERATING_HEART", 333_333, 5, 7),
				item("Overflux Capacitor", "OVERFLUX_CAPACITOR", 500_000, 4, 7),
				item("Bowl of Fresh Air", "BOWL_OF_FRESH_AIR", 500_000, 4, 6),
				item("Grizzly Salmon", "GRIZZLY_BAIT", 500_000, 4, 7),
				item("Nature Spirit", "NATURE_SPIRIT", 666_666, 5, 7),
				item("Pointy Eye", "POINTY_EYE", 666_666, 5, 7),
				item("Soul of the Omega", "SOUL_OF_THE_OMEGA", 1_666_666, 5, 7),
				item("Plasma Nucleus", "PLASMA_NUCLEUS", 2_500_000, 5, 8),
				item("Celeste Dye", "DYE_CELESTE", 25_000_000, 1, 0)));
		ITEMS.put(Slayer.ENDERMAN, List.of(
				item("Twilight Arrow Poison", "TWILIGHT_ARROW_POISON", 10_000, 2, 1, 32, 64),
				item("Null Atom", "NULL_ATOM", 10_000, 3, 4),
				item("Enchanted Book (Mana Steal I)", "ENCHANTMENT_MANA_STEAL_1", 20_000, 3, 2),
				item("Transmission Tuner", "TRANSMISSION_TUNER", 20_000, 3, 3),
				item("Enchanted Book (Smarty Pants I)", "ENCHANTMENT_SMARTY_PANTS_1", 25_000, 4, 5),
				item("Summoning Eye", "SUMMONING_EYE", 50_000, 2, 2),
				item("Hazmat Enderman", "HAZMAT_ENDERMAN", 50_000, 3, 4),
				item("Pocket Espresso Machine", "POCKET_ESPRESSO_MACHINE", 100_000, 4, 4),
				item("End Rune", "DRAGON_RUNE_1", 100_000, 4, 5),
				item("Etherwarp Merger", "ETHERWARP_MERGER", 100_000, 4, 7),
				item("Endersnake Rune", "ENDERSNAKE_RUNE_1", 200_000, 2, 2),
				item("Handy Blood Chalice", "HANDY_BLOOD_CHALICE", 200_000, 4, 5),
				item("Sinful Dice", "SINFUL_DICE", 200_000, 4, 6),
				item("Void Conqueror Enderman Skin", "PET_SKIN_ENDERMAN_SLAYER", 200_000, 4, 7),
				item("Paragon Shard", "SHARD_PARAGON", 500_000, 4, 5),
				item("Enchant Rune", "ENCHANT_RUNE_1", 666_666, 4, 7),
				item("End Stone Idol", "ENDSTONE_IDOL", 666_666, 4, 7),
				item("Judgement Core", "JUDGEMENT_CORE", 666_666, 4, 7),
				item("Exceedingly Rare Ender Artifact Upgrade", "EXCEEDINGLY_RARE_ENDER_ARTIFACT_UPGRADER", 1_000_000, 4, 6),
				item("Byzantium Dye", "DYE_BYZANTIUM", 25_000_000, 1, 0)));
		ITEMS.put(Slayer.VAMPIRE, List.of(
				item("Enchanted Book Bundle (Quantum III)", "ENCHANTED_BOOK_BUNDLE_QUANTUM", 2_250, 2, 2),
				item("Soultwist Rune", "SOULTWIST_RUNE_1", 2_250, 2, 2),
				item("Bubba Blister", "BUBBA_BLISTER", 3_000, 2, 3),
				item("Fang-tastic Chocolate Chip", "CHOCOLATE_CHIP", 3_000, 2, 3),
				item("Guardian Lucky Block", "GUARDIAN_LUCKY_BLOCK", 4_500, 3, 4),
				item("McGrubber's Burger", "MCGRUBBER_BURGER", 9_000, 4, 5),
				item("Enchanted Book Bundle (The One IV)", "ENCHANTED_BOOK_BUNDLE_THE_ONE", 12_857, 5, 5),
				item("Unfanged Vampire Part", "UNFANGED_VAMPIRE_PART", 22_500, 4, 5),
				item("Sangria Dye", "DYE_SANGRIA", 500_000, 1, 0)));
	}

	private static RngItem item(String name, String priceId, long xp, int minTier, int level, double... amounts) {
		return new RngItem(name, priceId, xp, minTier, level, java.util.Arrays.stream(amounts).boxed().toList());
	}

	/** Alle Items eines Slayers, kleinstes Ziel zuerst. */
	public static List<RngItem> of(Slayer slayer) {
		return ITEMS.get(slayer);
	}

	public double amount(int tier) {
		if (amounts.isEmpty()) return 1;
		return Math.max(1, amounts.get(Math.max(0, Math.min(amounts.size() - 1, tier - 3))));
	}

	/** „Enchanted Book (Smite VI)“ → „Smite VI“. */
	public static String shortName(String name) {
		return name.replaceFirst("^Enchanted Book (?:Bundle )?\\((.+)\\)$", "$1");
	}

	/** Item zu einem Namen aus Chat oder Menü: „◆ Snake Rune I“, „Smite VI“, „Enchanted Book (Smite 6)“ … */
	public static Optional<RngItem> find(Slayer slayer, String name) {
		String n = key(name);
		if (n.isEmpty()) return Optional.empty();
		return of(slayer).stream().filter(i -> key(i.name).equals(n)).findFirst();
	}

	/** Aus einem Menü: Bücher heißen dort nur „Enchanted Book“, welches es ist, steht in der Lore. */
	public static Optional<RngItem> find(Slayer slayer, String name, List<String> lore) {
		Optional<RngItem> item = find(slayer, name);
		if (item.isPresent() || !name.contains("Enchanted Book")) return item;
		return lore.stream().flatMap(l -> find(slayer, l).stream()).filter(i -> i.name.startsWith("Enchanted Book")).findFirst();
	}

	private static String key(String name) {
		if (name == null) return "";
		String n = shortName(ItemIds.canonical(name.replace("◆", "").strip())).toLowerCase(Locale.ROOT);
		return n.endsWith(" rune i") || n.endsWith(" rune 1") ? n.substring(0, n.length() - 2) : n;
	}
}
