package dev.blazeutils.core.model;

import dev.blazeutils.core.loot.ProfitCalc;
import dev.blazeutils.core.text.Numbers;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Alle Slayer mit dem, was der Tracker braucht. Werte je Stufe (Index 0 = T1) aus dem Hypixel-SkyBlock-Wiki, Stand 01/2027.
 * Die Blaze-Werte stehen in {@link Tier}, hier nur die Namen zum Erkennen.
 */
public enum Slayer {
	BLAZE("Blaze", "blaze", List.of("Inferno Demonlord"), "", new double[0], new long[0], new int[0], new int[0]),
	ZOMBIE("Zombie", "zombie", List.of("Revenant Horror", "Atoned Horror"), "Revenant Flesh", new double[]{1.5, 6, 12, 24, 48},
			Costs.COINS, new int[]{5, 25, 100, 500, 1_500}, new int[]{100, 1_000, 2_500, 5_000, 10_000}),
	SPIDER("Spider", "spider", List.of("Tarantula Broodfather", "Conjoined Brood"), "Tarantula Web", new double[]{1.5, 6, 12, 24, 48},
			Costs.COINS, new int[]{5, 25, 100, 500, 1_500}, new int[]{250, 650, 1_500, 3_000, 10_000}),
	WOLF("Wolf", "wol", List.of("Sven Packmaster", "Packmaster Soul"), "Wolf Tooth", new double[]{1.5, 6, 12, 24, 48},
			Costs.COINS, new int[]{5, 25, 100, 500, 1_500}, new int[]{750, 2_000, 5_000, 10_000, 20_000}),
	ENDERMAN("Enderman", "enderm", List.of("Voidgloom Seraph"), "Null Sphere", new double[]{3, 12, 24, 48},
			Costs.COINS, new int[]{5, 25, 100, 500}, new int[]{2_750, 6_600, 11_000, 22_000}),
	/** Kostet Motes statt Coins, deshalb Questkosten 0. */
	VAMPIRE("Vampire", "vampire", List.of("Riftstalker Bloodfiend", "Bloodfiend"), "Coven Seal", new double[]{6, 12, 24, 48, 96},
			new long[]{0, 0, 0, 0, 0}, new int[]{10, 25, 60, 120, 150}, new int[]{360, 450, 600, 750, 900});

	private static final class Costs {
		static final long[] COINS = {2_000, 7_500, 20_000, 50_000, 100_000};
	}

	private static final Pattern GOAL_XP = Pattern.compile("Slay\\s+([0-9][0-9,.]*)\\s+Combat XP");

	public final String label;
	/** Anfang des Mob-Namens in der Quest-Zeile („Wolves“, „Zombies“, „Endermen“), klein geschrieben. */
	private final String mobs;
	private final List<String> bosses;
	/** Garantierter Drop: kommt nie als Chatzeile, Menge wird deshalb geschätzt (Mitte der Wiki-Spanne). */
	public final String guaranteed;
	private final double[] guaranteedAvg;
	private final long[] questCost;
	private final int[] slayerXp;
	private final int[] spawnXp;

	Slayer(String label, String mobs, List<String> bosses, String guaranteed, double[] guaranteedAvg, long[] questCost, int[] slayerXp, int[] spawnXp) {
		this.label = label;
		this.mobs = mobs;
		this.bosses = bosses;
		this.guaranteed = guaranteed;
		this.guaranteedAvg = guaranteedAvg;
		this.questCost = questCost;
		this.slayerXp = slayerXp;
		this.spawnXp = spawnXp;
	}

	/** „Wolves“, „Blazes“ aus „» Slay 10,000 Combat XP worth of Wolves.“ */
	public static Optional<Slayer> fromMobs(String mobs) {
		String m = mobs == null ? "" : mobs.strip().toLowerCase(Locale.ROOT);
		for (Slayer s : values()) if (m.startsWith(s.mobs)) return Optional.of(s);
		return Optional.empty();
	}

	/** Bossname aus Sidebar („Sven Packmaster IV“) oder Chat („SLAYER BOSS! The Sven Packmaster IV spawned!“). */
	public static Optional<Slayer> fromBoss(String text) {
		if (text == null) return Optional.empty();
		for (Slayer s : values()) if (s.bossIn(text) != null) return Optional.of(s);
		return Optional.empty();
	}

	/** Genau der Name eines Slayers, wie ihn RNG-Meter-Zeilen und Menüs schreiben: „Revenant Horror“, „Zombie Slayer“. */
	public static Optional<Slayer> fromName(String name) {
		for (Slayer s : values()) {
			if (s.bosses.contains(name) || name.equals(s.label + " Slayer")) return Optional.of(s);
		}
		return Optional.empty();
	}

	/** Höchste Boss-Stufe. */
	public int topTier() {
		return this == BLAZE ? 4 : slayerXp.length;
	}

	/** XP, die ein Boss ins RNG-Meter legt. Das Meter füllt sich erst ab T3. */
	public int rngXp(int tier) {
		if (tier < 3) return 0;
		return this == BLAZE ? Tier.values()[Math.min(tier, 4) - 1].slayerXp : slayerXp(tier);
	}

	private String bossIn(String text) {
		for (String b : bosses) if (text.contains(b)) return b;
		return null;
	}

	/** Stufe hinter dem Bossnamen; die eigenen Namen der T5-Bosse stehen auch ohne Zahl für T5. -1 = unbekannt. */
	public int tierIn(String text) {
		String boss = text == null ? null : bossIn(text);
		if (boss == null) return -1;
		Matcher m = Pattern.compile(Pattern.quote(boss) + "\\s+(V|IV|III|II|I)\\b").matcher(text);
		if (m.find()) return Numbers.roman(m.group(1));
		return boss.equals("Atoned Horror") || boss.equals("Conjoined Brood") || boss.equals("Packmaster Soul") ? 5 : -1;
	}

	/** Stufe aus der XP-Menge der Quest-Zeile, -1 = passt zu keiner. */
	public int tierFromGoal(String text) {
		Matcher m = GOAL_XP.matcher(text == null ? "" : text);
		if (!m.find()) return -1;
		long xp = Numbers.parseShortLong(m.group(1), -1);
		for (int i = 0; i < spawnXp.length; i++) if (spawnXp[i] == xp) return i + 1;
		return -1;
	}

	public long questCost(int tier) {
		return tier >= 1 && tier <= questCost.length ? questCost[tier - 1] : 0;
	}

	public int slayerXp(int tier) {
		return tier >= 1 && tier <= slayerXp.length ? slayerXp[tier - 1] : 0;
	}

	/** Geschätzter garantierter Drop eines getöteten Bosses. Magic Find wirkt seit SkyBlock 0.27.3 auch darauf. */
	public Optional<ProfitCalc.Item> guaranteedDrop(int tier, double magicFind) {
		if (tier < 1 || tier > guaranteedAvg.length) return Optional.empty();
		double factor = magicFind > 0 ? 1 + magicFind / 100 : 1;
		return Optional.of(new ProfitCalc.Item(guaranteed, Math.round(guaranteedAvg[tier - 1] * factor)));
	}
}
