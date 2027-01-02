package dev.blazeutils.core.stats;

import dev.blazeutils.core.loot.SessionProfit;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.model.Tier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/** C41: Slayer und Stufen nach Profit pro Stunde, XP pro Stunde und Zeit pro Boss vergleichen. Grundlage sind die Zähler „gesamt“. */
public final class SlayerCompare {
	/** Ab so vielen Bossen zählt eine Stufe als Bestwert, darunter entscheidet der Zufall. */
	public static final int MIN_KILLS = 3;

	public enum Sort {
		PROFIT("Profit per Hour"), XP("XP per Hour"), TIME("Time per Boss");

		public final String label;

		Sort(String label) {
			this.label = label;
		}

		public Sort next() {
			return values()[(ordinal() + 1) % values().length];
		}

		/** Je größer, desto besser; unbekannt steht hinten. */
		private double rank(Row r) {
			double v = switch (this) {
				case PROFIT -> r.profitPerHour;
				case XP -> r.xpPerHour;
				case TIME -> r.bossMs < 0 ? Double.NaN : -r.bossMs;
			};
			return Double.isNaN(v) ? Double.NEGATIVE_INFINITY : v;
		}
	}

	/**
	 * @param tier          1–5, 0 = alle Stufen des Slayers
	 * @param profitPerHour NaN = unbekannt
	 * @param xpPerHour     NaN = unbekannt
	 * @param bossMs        Questzeit je getötetem Boss (gescheiterte Quests kosten auch Zeit), -1 = unbekannt
	 */
	public record Row(Slayer slayer, int tier, int kills, int fails, long questMs, double profitPerHour, double xpPerHour, long bossMs) {
	}

	/** @param unsplit getötete Bosse, die in keiner Stufe stehen: vor 0.3.43, mitten in der Quest erkannt oder Stufe unbekannt */
	public record Group(Row all, List<Row> tiers, int unsplit) {
	}

	private SlayerCompare() {
	}

	/** Slayer ohne einen Run fehlen. */
	public static List<Group> of(Function<Slayer, AllTime> totals, Sort sort) {
		List<Group> out = new ArrayList<>();
		for (Slayer s : Slayer.values()) {
			AllTime a = totals.apply(s);
			if (a == null || a.totalKills() + a.totalFails() == 0) continue;
			Row all = row(s, 0, a.totalKills(), a.totalFails(), a.questMillis, a.profit == 0 ? Double.NaN : a.profit, a.questMillis, a.slayerXp);
			List<Row> tiers = new ArrayList<>();
			int split = 0;
			if (a.tiers != null) for (var e : a.tiers.entrySet()) {
				int tier = tierNumber(s, e.getKey());
				TierStats t = e.getValue();
				if (tier < 1 || t == null || t.kills + t.fails == 0) continue;
				split += t.kills;
				tiers.add(row(s, tier, t.kills, t.fails, t.questMillis, t.profit, t.profitMillis, t.slayerXp));
			}
			tiers.sort(Comparator.comparingInt(Row::tier));
			out.add(new Group(all, List.copyOf(tiers), Math.max(0, all.kills - split)));
		}
		out.sort(Comparator.comparingDouble((Group g) -> sort.rank(g.all)).reversed());
		return out;
	}

	private static Row row(Slayer s, int tier, int kills, int fails, long ms, double profit, long profitMs, long xp) {
		return new Row(s, tier, kills, fails, ms, profitMs <= 0 ? Double.NaN : SessionProfit.perHour(profit, profitMs),
				ms <= 0 ? Double.NaN : xp * 3_600_000.0 / ms, kills == 0 || ms <= 0 ? -1 : ms / kills);
	}

	/** Beste Stufe über alle Slayer, null wenn noch keine genug Bosse hat. */
	public static Row best(List<Group> groups, Sort by) {
		Row best = null;
		for (Group g : groups) for (Row r : g.tiers) {
			if (r.kills < MIN_KILLS || by.rank(r) == Double.NEGATIVE_INFINITY) continue;
			if (best == null || by.rank(r) > by.rank(best)) best = r;
		}
		return best;
	}

	private static int tierNumber(Slayer s, String key) {
		if (s == Slayer.BLAZE) return Tier.parse(key).map(t -> t.number).orElse(-1);
		try {
			return Integer.parseInt(key);
		} catch (NumberFormatException e) {
			return -1;
		}
	}
}
