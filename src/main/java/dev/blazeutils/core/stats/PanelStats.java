package dev.blazeutils.core.stats;

import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.state.Run;
import dev.blazeutils.core.state.Session;

/**
 * C37/C38: alle Zahlen, aus denen die Zeilen des Session-Panels entstehen ({@link PanelRow}).
 * Eine Füllung je Ansicht (Session, heute, gesamt); -1 bzw. NaN heißt „unbekannt“.
 */
public final class PanelStats {
	/** Was das Panel gerade zeigt; der Knopf im Inventar schaltet der Reihe nach durch. */
	public enum View {
		SESSION("Session"), TODAY("Today"), TOTAL("Total");

		public final String label;

		View(String label) {
			this.label = label;
		}

		public View next() {
			return values()[(ordinal() + 1) % values().length];
		}
	}

	/** Zu welchem Slayer die Zahlen gehören. */
	public Slayer slayer = Slayer.BLAZE;
	public int kills;
	public int fails;
	public int deaths;
	public int cocoons;
	public int minibosses;
	public int drops;
	public int newPbs;
	public long wrongHits;
	public long reducedHits;
	/** Aktive Zeit der Ansicht (Uhr im Titel). */
	public long timeMs;
	public double killsPerHour;
	/** Mit den Drops, die schon gefallen, aber noch nicht ausgewertet sind; NaN = Profit aus oder noch keine Preise. */
	public double profit = Double.NaN;
	public double profitPerHour = Double.NaN;
	public long questCosts;
	public long avgKillMs = -1;
	public long bestKillMs = -1;
	public long avgSpawnMs = -1;
	public long avgIdleMs = -1;
	public double magicFind = Double.NaN;
	public String bestDrop = "";
	public double bestDropValue;
	public long slayerXp;

	// ab hier unabhängig von der Ansicht
	/** Restzeit des Gummys, ≤ 0 = Zeile weglassen. */
	public long gummyMs = -1;
	/** Session-Ziel in Bossen, 0 = Zeile weglassen. */
	public int goal;
	public int goalKills;
	public long goalEtaMs = -1;
	public int streak;
	public long lastRunMs = -1;
	public long pbMs = -1;
	/** Tier für PB und Level-Rechnung (1–4), bei den anderen Slayern für PB und Best kill (1–5, 0 = noch keins). */
	public int tier = 4;
	public int level = -1;
	public int bossesToLevel = -1;
	public String rngItem = "";
	public double rngProgress = -1;
	public int rngBossesLeft = -1;
	public double rngValuePerHour = -1;

	/** Zahlen der laufenden Session; Profit, Magic Find und bester Drop kommen vom Aufrufer. */
	public static PanelStats of(Session s, long now) {
		PanelStats p = new PanelStats();
		p.kills = s.kills();
		p.fails = s.fails();
		p.timeMs = s.activeMs(now);
		p.killsPerHour = s.killsPerHour();
		p.slayerXp = s.slayerXp();
		p.avgKillMs = s.averageKillMs();
		p.avgSpawnMs = s.averageSpawnMs();
		p.avgIdleMs = s.averageIdleMs();
		for (Run r : s.runs()) {
			p.add(r, true);
			long ms = r.killMs();
			if (ms > 0 && (p.bestKillMs < 0 || ms < p.bestKillMs)) p.bestKillMs = ms;
		}
		return p;
	}

	/**
	 * Zahlen eines Zählers (heute oder gesamt).
	 *
	 * @param timeMs Zeit dieser Ansicht – heute die aktive Zeit, gesamt die Summe aller Quests
	 */
	public static PanelStats of(AllTime a, long timeMs) {
		PanelStats p = new PanelStats();
		p.kills = a.totalKills();
		p.fails = a.totalFails();
		p.timeMs = Math.max(0, timeMs);
		p.deaths = a.deaths;
		p.cocoons = a.cocoons;
		p.minibosses = a.totalMinibosses();
		p.drops = a.drops;
		p.newPbs = a.newPbs;
		p.wrongHits = a.wrongHits;
		p.reducedHits = a.reducedHits;
		p.profit = a.profit;
		p.questCosts = a.questCosts;
		p.avgKillMs = a.killSamples == 0 ? -1 : a.killMillis / a.killSamples;
		p.bestKillMs = a.bestKillMs;
		p.avgSpawnMs = a.spawnSamples == 0 ? -1 : a.spawnMillis / a.spawnSamples;
		p.avgIdleMs = a.idleSamples == 0 ? -1 : a.idleMillis / a.idleSamples;
		p.magicFind = a.magicFindSamples == 0 ? Double.NaN : a.magicFindSum / a.magicFindSamples;
		p.bestDrop = a.bestDrop == null ? "" : a.bestDrop;
		p.bestDropValue = a.bestDropValue;
		p.slayerXp = a.slayerXp;
		return p;
	}

	/**
	 * Tode, Kokons, Drops und Treffer eines beendeten Runs dazuzählen.
	 *
	 * @param withMinibosses aus, wenn sie schon beim Erscheinen gezählt wurden (heute und gesamt)
	 */
	public void add(Run r, boolean withMinibosses) {
		addCounts(r, withMinibosses);
		wrongHits += r.wrongHits();
		reducedHits += r.reducedHits();
	}

	/**
	 * Nur die reinen Zähler eines noch laufenden Runs. Treffer bleiben weg: sie werden als Schnitt je Boss gezeigt
	 * und würden den Schnitt während des Kampfs hochtreiben.
	 */
	public void addCounts(Run r, boolean withMinibosses) {
		deaths += r.deaths();
		if (r.cocooned()) cocoons++;
		if (withMinibosses) minibosses += r.minibosses();
		drops += r.drops().size();
	}

	/**
	 * C42: Rekorde der Stufe statt der über alle Stufen gemischten Werte.
	 *
	 * @param view  Werte der gezeigten Ansicht
	 * @param total Werte seit Installation (die PB gilt in jeder Ansicht)
	 */
	public void best(int tier, TierStats view, TierStats total) {
		this.tier = tier;
		bestKillMs = view.bestKillMs;
		pbMs = total.bestTotalMs;
	}

	/** Gescheiterte und getötete Bosse. */
	public int runs() {
		return kills + fails;
	}

	/** Beispielwerte für HUD-Editor und Vorschau. */
	public static PanelStats sample() {
		PanelStats p = new PanelStats();
		p.kills = 23;
		p.fails = 1;
		p.deaths = 2;
		p.cocoons = 4;
		p.minibosses = 9;
		p.drops = 61;
		p.newPbs = 1;
		p.wrongHits = 154;
		p.reducedHits = 38;
		p.timeMs = 57 * 60_000L;
		p.killsPerHour = 24.2;
		p.profit = 12_400_000;
		p.profitPerHour = 13_100_000;
		p.questCosts = 3_600_000;
		p.avgKillMs = 27_400;
		p.bestKillMs = 21_900;
		p.avgSpawnMs = 71_500;
		p.avgIdleMs = 2_100;
		p.magicFind = 184;
		p.bestDrop = "Archfiend Dice";
		p.bestDropValue = 2_100_000;
		p.slayerXp = 34_500;
		p.gummyMs = 42 * 60_000L + 10_000;
		p.goal = 50;
		p.goalKills = 23;
		p.goalEtaMs = 67 * 60_000L;
		p.streak = 18;
		p.lastRunMs = 98_300;
		p.pbMs = 84_600;
		p.level = 8;
		p.bossesToLevel = 208;
		p.rngItem = "Enchanted Book (Duplex I)";
		p.rngProgress = 0.62;
		p.rngBossesLeft = 38;
		p.rngValuePerHour = 410_000;
		return p;
	}
}
