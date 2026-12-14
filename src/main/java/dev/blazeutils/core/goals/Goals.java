package dev.blazeutils.core.goals;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * L3: eigene Ziele mit Fortschritt („100 T4-Bosse“, „PB T4 unter 2:30“, „Blaze LVL 9“, „1B Profit“, „HCAD droppen“).
 * Wird mit Gson in runs.json gespeichert – nur einfache Felder.
 */
public final class Goals {
	public enum Type { KILLS, PB_UNDER, LEVEL, PROFIT, DROP }

	public static final class Goal {
		public Type type = Type.KILLS;
		/** Tier-Name (I–IV) für KILLS/PB_UNDER, sonst leer. */
		public String tier = "IV";
		/** Anzahl, Millisekunden, Level oder Coins. */
		public long target;
		/** Item für DROP. */
		public String item = "";
		public long createdAt;
		public long doneAt = -1;

		public Goal() {
		}

		public Goal(Type type, String tier, long target, String item, long createdAt) {
			this.type = type;
			this.tier = tier == null ? "" : tier;
			this.target = target;
			this.item = item == null ? "" : item;
			this.createdAt = createdAt;
		}

		public boolean done() {
			return doneAt >= 0;
		}

		public String title() {
			String t = "T" + tierNumber(tier);
			return switch (type) {
				case KILLS -> target + " " + t + "-Bosse";
				case PB_UNDER -> "PB " + t + " unter " + time(target);
				case LEVEL -> "Blaze LVL " + target;
				case PROFIT -> money(target) + " Profit";
				case DROP -> item + " droppen";
			};
		}
	}

	/** Was der Mod gerade weiß. {@code pbMs} -1 = keine PB, {@code level} -1 = unbekannt. */
	public record Facts(Map<String, Integer> kills, Map<String, Long> pbMs, int level, double profit, Map<String, Integer> dropItems) {
	}

	/** Fortschritt 0..1 und Text wie „37/100“. */
	public record Progress(double fraction, String text) {
	}

	public List<Goal> active = new ArrayList<>();
	public List<Goal> archive = new ArrayList<>();

	public static Progress progress(Goal g, Facts f) {
		return switch (g.type) {
			case KILLS -> {
				int k = f.kills().getOrDefault(g.tier, 0);
				yield new Progress(ratio(k, g.target), Math.min(k, g.target) + "/" + g.target);
			}
			case PB_UNDER -> {
				long pb = f.pbMs().getOrDefault(g.tier, -1L);
				if (pb < 0) yield new Progress(0, "noch keine PB");
				yield new Progress(pb <= g.target ? 1 : Math.max(0, Math.min(0.99, g.target / (double) pb)), "PB " + time(pb));
			}
			case LEVEL -> new Progress(f.level() < 0 ? 0 : ratio(f.level(), g.target), f.level() < 0 ? "Level unbekannt" : "LVL " + f.level() + "/" + g.target);
			case PROFIT -> new Progress(ratio(Math.max(0, f.profit()), g.target), money(Math.max(0, f.profit())) + "/" + money(g.target));
			case DROP -> {
				int n = f.dropItems().getOrDefault(g.item, 0);
				yield new Progress(n > 0 ? 1 : 0, n > 0 ? n + "× gedroppt" : "noch nicht");
			}
		};
	}

	/** Neue Ziele hinzufügen (gleiches Ziel doppelt wird ignoriert). @return false bei Duplikat */
	public boolean add(Goal g) {
		for (Goal o : active) {
			if (o.type == g.type && o.tier.equals(g.tier) && o.target == g.target && o.item.equals(g.item)) return false;
		}
		active.add(g);
		return true;
	}

	/** Erreichte Ziele ins Archiv verschieben. @return die gerade erreichten (für den Toast) */
	public List<Goal> check(Facts f, long now) {
		List<Goal> reached = new ArrayList<>();
		for (Goal g : new ArrayList<>(active)) {
			if (progress(g, f).fraction() >= 1.0) {
				g.doneAt = now;
				active.remove(g);
				archive.add(g);
				reached.add(g);
			}
		}
		while (archive.size() > 50) archive.remove(0);
		return reached;
	}

	private static double ratio(double v, double target) {
		return target <= 0 ? 1 : Math.max(0, Math.min(1, v / target));
	}

	static int tierNumber(String tier) {
		return switch (tier == null ? "" : tier) {
			case "I" -> 1;
			case "II" -> 2;
			case "III" -> 3;
			default -> 4;
		};
	}

	static String time(long ms) {
		long s = ms / 1000;
		return s / 60 + ":" + String.format(Locale.ROOT, "%02d", s % 60);
	}

	static String money(double v) {
		if (v >= 1e9) return trim(v / 1e9) + "B";
		if (v >= 1e6) return trim(v / 1e6) + "M";
		if (v >= 1e3) return trim(v / 1e3) + "k";
		return Long.toString(Math.round(v));
	}

	private static String trim(double v) {
		String s = String.format(Locale.ROOT, "%.1f", v);
		return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
	}
}
