package dev.blazeutils.core.stats;

import dev.blazeutils.core.goals.SessionGoal;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.text.Fmt;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * C37: wählbare Zeilen des Session-Panels. Die Config merkt sich „Zeilen-ID → an/aus“; die Reihenfolge der Map ist
 * die Reihenfolge im Panel. Ab Werk sind genau die Zeilen an, die das Panel vorher fest gezeigt hat.
 */
public enum PanelRow {
	BOSSES("bosses", "Bosses", "Show killed bosses.", true),
	PER_HOUR("per_hour", "per hour", "Show bosses per hour.", true),
	PROFIT("profit", "Profit", "Show your profit.", true),
	PROFIT_HOUR("profit_hour", "Profit/h", "Show profit per hour.", true),
	GUMMY("gummy", "Gummy", "Show remaining Smoldering time.", true),
	GOAL("goal", "Goal", "Show progress to your session goal.", true),
	PROFIT_BOSS("profit_boss", "Profit/boss", "Show average profit per boss.", false),
	QUEST_COST("quest_cost", "Quest cost", "Show coins spent on quests.", false),
	FAILS("fails", "Fails", "Show failed quests.", false),
	SUCCESS("success", "Success", "Show the share of killed bosses.", false),
	STREAK("streak", "Streak", "Show kills in a row without a fail.", false),
	DEATHS("deaths", "Deaths", "Show how often you died.", false),
	COCOONS("cocoons", "Cocoons", "Show how often your boss got cocooned.", false),
	MINIBOSSES("minibosses", "Minibosses", "Show spawned minibosses.", false),
	WRONG_HITS("wrong_hits", "Wrong hits", "Show wrong attunement hits per boss.", false),
	REDUCED_HITS("reduced_hits", "Reduced hits", "Show Hellion Shield hits per boss.", false),
	AVG_KILL("avg_kill", "Avg kill", "Show average time from spawn to kill.", false),
	BEST_KILL("best_kill", "Best kill", "Show your fastest kill.", false),
	AVG_SPAWN("avg_spawn", "Avg spawn", "Show average time to spawn the boss.", false),
	AVG_IDLE("avg_idle", "Avg idle", "Show average time between two quests.", false),
	LAST_RUN("last_run", "Last run", "Show the time of your last run.", false),
	PB("pb", "PB", "Show your personal best.", false),
	NEW_PBS("new_pbs", "New PBs", "Show how many PBs you set.", false),
	MAGIC_FIND("magic_find", "Magic Find", "Show average Magic Find of your drops.", false),
	DROPS("drops", "Drops", "Show how many drops you got.", false),
	BEST_DROP("best_drop", "Best drop", "Show your most valuable drop.", false),
	SLAYER_XP("slayer_xp", "Slayer XP", "Show gained Slayer XP.", false),
	SLAYER_XP_HOUR("slayer_xp_hour", "Slayer XP/h", "Show Slayer XP per hour.", false),
	LEVEL("level", "Slayer level", "Show bosses until your next Slayer level.", false),
	RNG("rng", "RNG Meter", "Show progress of your RNG Meter item.", false),
	RNG_VALUE("rng_value", "RNG value/h", "Show what your RNG Meter is worth per hour.", false);

	/** Farbe des Werts; das HUD übersetzt sie in Theme-Farben. */
	public enum Tone { NORMAL, MUTED, GOOD, WARN, RNG }

	/** Fertige Zeile. {@code bar} 0..1 zeichnet einen Fortschrittsstrich darunter, -1 = keiner. */
	public record Line(PanelRow row, String label, String value, Tone tone, double bar) {
	}

	/** Diese Werte gibt es nur bei Blaze; bei den anderen Slayern fehlen die Zeilen. */
	private static final Set<PanelRow> BLAZE_ONLY = EnumSet.of(GUMMY, STREAK, WRONG_HITS, REDUCED_HITS, NEW_PBS, LEVEL, RNG, RNG_VALUE);

	private static final String UNKNOWN = "–";
	private static final long GUMMY_LOW_MS = 5 * 60_000L;

	public final String id;
	public final String label;
	public final String description;
	public final boolean defaultOn;

	PanelRow(String id, String label, String description, boolean defaultOn) {
		this.id = id;
		this.label = label;
		this.description = description;
		this.defaultOn = defaultOn;
	}

	public static PanelRow byId(String id) {
		for (PanelRow r : values()) if (r.id.equals(id)) return r;
		return null;
	}

	// ------------------------------------------------------------------ Auswahl und Reihenfolge

	/** Gespeicherte Auswahl lesen: unbekannte IDs fallen weg, fehlende Zeilen kommen mit ihrem Standard hinten dazu. */
	public static LinkedHashMap<PanelRow, Boolean> layout(Map<String, Boolean> saved) {
		LinkedHashMap<PanelRow, Boolean> out = new LinkedHashMap<>();
		if (saved != null) {
			for (var e : saved.entrySet()) {
				PanelRow r = byId(e.getKey());
				if (r != null) out.put(r, Boolean.TRUE.equals(e.getValue()));
			}
		}
		for (PanelRow r : values()) out.putIfAbsent(r, r.defaultOn);
		return out;
	}

	public static LinkedHashMap<String, Boolean> save(Map<PanelRow, Boolean> layout) {
		LinkedHashMap<String, Boolean> out = new LinkedHashMap<>();
		layout.forEach((r, on) -> out.put(r.id, on));
		return out;
	}

	/** Eingeschaltete Zeilen in der gewählten Reihenfolge. */
	public static List<PanelRow> visible(Map<String, Boolean> saved) {
		List<PanelRow> out = new ArrayList<>();
		layout(saved).forEach((r, on) -> {
			if (on) out.add(r);
		});
		return out;
	}

	/** Zeile an eine andere Stelle ziehen. */
	public static LinkedHashMap<String, Boolean> move(Map<String, Boolean> saved, PanelRow row, int to) {
		LinkedHashMap<PanelRow, Boolean> now = layout(saved);
		List<PanelRow> order = new ArrayList<>(now.keySet());
		order.remove(row);
		order.add(Math.max(0, Math.min(order.size(), to)), row);
		LinkedHashMap<PanelRow, Boolean> next = new LinkedHashMap<>();
		for (PanelRow r : order) next.put(r, now.get(r));
		return save(next);
	}

	public static LinkedHashMap<String, Boolean> set(Map<String, Boolean> saved, PanelRow row, boolean on) {
		LinkedHashMap<PanelRow, Boolean> now = layout(saved);
		now.put(row, on);
		return save(now);
	}

	// ------------------------------------------------------------------ Inhalt

	/** Alle sichtbaren Zeilen mit Inhalt; Zeilen ohne Sinn im Moment (kein Gummy aktiv, kein Ziel) fehlen. */
	public static List<Line> lines(List<PanelRow> rows, PanelStats s, boolean hideProfit, boolean german) {
		List<Line> out = new ArrayList<>(rows.size());
		for (PanelRow r : rows) {
			if (s.slayer != Slayer.BLAZE && BLAZE_ONLY.contains(r)) continue;
			Line l = r.line(s, hideProfit, german);
			if (l != null) out.add(l);
		}
		return out;
	}

	/** @return null, wenn die Zeile gerade nichts zu zeigen hat */
	Line line(PanelStats s, boolean hideProfit, boolean german) {
		return switch (this) {
			case BOSSES -> value(Integer.toString(s.kills));
			case PER_HOUR -> value(oneDigit(s.killsPerHour));
			case PROFIT -> Double.isNaN(s.profit) ? null : value(coins(s.profit, hideProfit, german));
			case PROFIT_HOUR -> Double.isNaN(s.profit) ? null : value(coins(s.profitPerHour, hideProfit, german));
			case PROFIT_BOSS -> Double.isNaN(s.profit) ? null
					: value(coins(s.kills == 0 ? Double.NaN : s.profit / s.kills, hideProfit, german));
			case GUMMY -> s.gummyMs <= 0 ? null
					: new Line(this, label, Fmt.timeShort(s.gummyMs), s.gummyMs < GUMMY_LOW_MS ? Tone.WARN : Tone.NORMAL, -1);
			case GOAL -> {
				if (s.goal <= 0) yield null;
				boolean done = s.goalKills >= s.goal;
				yield new Line(this, "Goal " + Math.min(s.goalKills, s.goal) + "/" + s.goal,
						done ? "✔" : s.goalEtaMs < 0 ? UNKNOWN : Fmt.timeShort(s.goalEtaMs), done ? Tone.GOOD : Tone.MUTED,
						SessionGoal.progress(s.goalKills, s.goal));
			}
			case QUEST_COST -> value(Fmt.shortNumber(s.questCosts, german));
			case FAILS -> value(Integer.toString(s.fails));
			case SUCCESS -> value(s.runs() == 0 ? UNKNOWN : Math.round(100.0 * s.kills / s.runs()) + " %");
			case STREAK -> value(Integer.toString(s.streak));
			case DEATHS -> value(Integer.toString(s.deaths));
			case COCOONS -> value(Integer.toString(s.cocoons));
			case MINIBOSSES -> value(Integer.toString(s.minibosses));
			case WRONG_HITS -> value(perBoss(s.wrongHits, s.runs()));
			case REDUCED_HITS -> value(perBoss(s.reducedHits, s.runs()));
			case AVG_KILL -> value(Fmt.time(s.avgKillMs));
			case BEST_KILL -> new Line(this, s.slayer == Slayer.BLAZE ? label : tiered(s), Fmt.time(s.bestKillMs), Tone.NORMAL, -1);
			case AVG_SPAWN -> value(Fmt.time(s.avgSpawnMs));
			case AVG_IDLE -> value(Fmt.time(s.avgIdleMs));
			case LAST_RUN -> value(Fmt.time(s.lastRunMs));
			case PB -> new Line(this, tiered(s), Fmt.time(s.pbMs), Tone.NORMAL, -1);
			case NEW_PBS -> value(Integer.toString(s.newPbs));
			case MAGIC_FIND -> value(Double.isNaN(s.magicFind) ? UNKNOWN : Long.toString(Math.round(s.magicFind)));
			case DROPS -> value(Integer.toString(s.drops));
			case BEST_DROP -> s.bestDrop.isEmpty() || s.bestDropValue <= 0 ? value(UNKNOWN)
					: new Line(this, shortItem(s.bestDrop), coins(s.bestDropValue, hideProfit, german), Tone.NORMAL, -1);
			case SLAYER_XP -> value(Fmt.shortNumber(s.slayerXp, german));
			case SLAYER_XP_HOUR -> value(s.timeMs < 60_000 ? UNKNOWN : Fmt.shortNumber(s.slayerXp * 3_600_000.0 / s.timeMs, german));
			case LEVEL -> s.level < 0 ? value(UNKNOWN)
					: new Line(this, "LVL " + s.level, s.bossesToLevel < 0 ? "max" : s.bossesToLevel + "× T" + s.tier, Tone.MUTED, -1);
			case RNG -> s.rngItem.isEmpty() || s.rngProgress < 0 ? value(UNKNOWN)
					: new Line(this, "RNG " + shortItem(s.rngItem), Math.round(s.rngProgress * 100) + " %"
							+ (s.rngBossesLeft >= 0 ? " ~" + s.rngBossesLeft : ""), s.rngProgress >= 1 ? Tone.GOOD : Tone.RNG, -1);
			case RNG_VALUE -> value(s.rngValuePerHour < 0 ? UNKNOWN : Fmt.shortNumber(s.rngValuePerHour, german));
		};
	}

	/** „PB T4“, ohne bekannte Stufe nur „PB“. */
	private String tiered(PanelStats s) {
		return s.tier > 0 ? label + " T" + s.tier : label;
	}

	private Line value(String v) {
		return new Line(this, label, v, Tone.NORMAL, -1);
	}

	private static String coins(double v, boolean hidden, boolean german) {
		return hidden ? "Hidden" : Double.isNaN(v) ? UNKNOWN : Fmt.shortNumber(v, german);
	}

	private static String perBoss(long hits, int runs) {
		return runs == 0 ? UNKNOWN : oneDigit(hits / (double) runs) + "/boss";
	}

	private static String oneDigit(double v) {
		return String.format(Locale.ROOT, "%.1f", v);
	}

	/** „Enchanted Book (Duplex I)“ → „Duplex I“. */
	private static String shortItem(String name) {
		return name.replaceFirst("Enchanted Book \\((.+)\\)$", "$1");
	}
}
