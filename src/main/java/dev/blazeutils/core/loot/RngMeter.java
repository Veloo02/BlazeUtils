package dev.blazeutils.core.loot;

import dev.blazeutils.core.model.Slayer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * D4/D12: RNG-Meter eines Slayers. Gespeicherte XP kommt nach jedem Kill aus dem Chat (S17), das gewählte Item aus dem Chat (S17b)
 * oder aus den RNG-Menüs ({@link RngMenu}). Ziele stehen in {@link RngItem}.
 */
public final class RngMeter {
	/** Blaze: Anzeigename (wie DropTable) → Ziel-XP. */
	public static final Map<String, Long> TARGETS = new LinkedHashMap<>();

	static {
		for (RngItem i : RngItem.of(Slayer.BLAZE)) TARGETS.put(i.name(), i.xp());
	}

	/** Wie viele Kills für den XP-Schnitt zählen. */
	private static final int AVG_OVER = 10;

	/** Stand zum Speichern (Gson). */
	public static final class Save {
		public String item = "";
		public long stored = -1;
		/** Ziel laut Menü, nur für Items, die nicht in {@link RngItem} stehen. */
		public long target = -1;
		public double perKill = -1;
		public int tier = -1;
	}

	public final Slayer slayer;
	private long stored = -1;
	private String item = "";
	private long menuTarget = -1;
	private int tier = -1;
	/** Schnitt vor dem letzten Neustart, gilt bis zum ersten neuen Kill. */
	private double savedPerKill = -1;
	private final ArrayDeque<Long> gains = new ArrayDeque<>();

	public RngMeter() {
		this(Slayer.BLAZE);
	}

	public RngMeter(Slayer slayer) {
		this.slayer = slayer;
	}

	/** S17: neue gespeicherte XP. Ein Rücksprung (Item bekommen/zurückgesetzt) startet den Schnitt nicht neu. */
	public void onStored(long xp) {
		onStored(xp, tier);
	}

	/** @param bossTier Stufe des getöteten Bosses, -1 = unbekannt. Eine andere Stufe bringt andere XP, der Schnitt beginnt dann neu. */
	public void onStored(long xp, int bossTier) {
		if (xp < 0) return;
		if (bossTier > 0 && bossTier != tier) {
			tier = bossTier;
			gains.clear();
			savedPerKill = -1;
		}
		if (stored >= 0 && xp > stored) {
			gains.addLast(xp - stored);
			while (gains.size() > AVG_OVER) gains.removeFirst();
		}
		stored = xp;
	}

	/** Stand aus einem Menü: zählt nicht als Kill. */
	public void onMenu(long xp) {
		if (xp >= 0) stored = xp;
	}

	/** S17b: gewähltes Item (Anzeigename aus der Chatzeile), leer = keins. */
	public void onSelected(String name) {
		onSelected(name, -1);
	}

	/** @param target Ziel laut Menü oder -1 */
	public void onSelected(String name, long target) {
		String n = canonical(slayer, name);
		if (!n.equals(item)) menuTarget = -1;
		item = n;
		if (target > 0) menuTarget = target;
	}

	public long stored() {
		return stored;
	}

	public String item() {
		return item;
	}

	/** Stufe des letzten Bosses, -1 = unbekannt. */
	public int tier() {
		return tier;
	}

	/** Stufe zum Rechnen: die letzte, die das Meter füllt (ab T3), sonst die höchste. */
	public int planTier() {
		return slayer.rngXp(tier) > 0 ? tier : slayer.topTier();
	}

	public void restore(String item, long stored) {
		Save s = new Save();
		s.item = item;
		s.stored = stored;
		restore(s);
	}

	public void restore(Save s) {
		item = s.item == null ? "" : s.item;
		stored = s.stored;
		menuTarget = s.target;
		savedPerKill = s.perKill;
		tier = s.tier;
		gains.clear();
	}

	public Save save() {
		Save s = new Save();
		s.item = item;
		s.stored = stored;
		s.target = menuTarget;
		s.perKill = xpPerKill();
		s.tier = tier;
		return s;
	}

	/** Ziel-XP des gewählten Items, mit eigenem Wert (>0) vorrangig; -1 = unbekannt. */
	public long target(long override) {
		if (override > 0) return override;
		return RngItem.find(slayer, item).map(RngItem::xp).orElse(item.isEmpty() ? -1 : menuTarget);
	}

	/** 0..1 oder -1. */
	public double progress(long override) {
		long t = target(override);
		if (t <= 0 || stored < 0) return -1;
		return Math.min(1, (double) stored / t);
	}

	/** Ø XP pro Kill aus den letzten Kills; -1 solange keiner gemessen. */
	public double xpPerKill() {
		if (gains.isEmpty()) return savedPerKill;
		double s = 0;
		for (long g : gains) s += g;
		return s / gains.size();
	}

	/** XP pro Kill zum Rechnen: gemessen, sonst was {@link #planTier()} bringt. */
	public double planXp() {
		return xpPerKill() > 0 ? xpPerKill() : slayer.rngXp(planTier());
	}

	/**
	 * Bosse, bis das Item sicher droppt, -1 = unbekannt. Das volle Meter wirkt erst beim nächsten Boss („guaranteed to drop the next
	 * time you defeat the boss“), deshalb einer mehr als zum Füllen. XP pro Kill: gemessen oder vom Tier.
	 */
	public int bossesLeft(long override, double fallbackXpPerKill) {
		long t = target(override);
		double per = xpPerKill() > 0 ? xpPerKill() : fallbackXpPerKill;
		if (t <= 0 || stored < 0 || per <= 0) return -1;
		return (int) Math.ceil(Math.max(0, t - stored) / per) + 1;
	}

	/**
	 * K16: Gegenwert des Meters pro Stunde = Wert des Drops ÷ Ziel-XP × RNG-XP pro Stunde (gemessener Schnitt pro Kill
	 * × Kills pro Stunde). -1, wenn etwas fehlt.
	 */
	public double valuePerHour(double price, double killsPerHour, long override) {
		long t = target(override);
		double per = xpPerKill();
		if (t <= 0 || per <= 0 || killsPerHour <= 0 || Double.isNaN(price) || price <= 0) return -1;
		return price / t * per * killsPerHour;
	}

	/** Bekannten Blaze-Namen finden (Groß/Klein, Bücher auch ohne „Enchanted Book (…)“). */
	public static String canonical(String name) {
		return canonical(Slayer.BLAZE, name);
	}

	public static String canonical(Slayer slayer, String name) {
		if (name == null) return "";
		return RngItem.find(slayer, name).map(RngItem::name).orElse(name.strip());
	}

	/** So viele Bosse macht niemand für ein Item: Dyes brauchen 50.000 und lägen sonst wegen einzelner Mondpreise vorn. */
	private static final int MAX_BOSSES = 10_000;

	/** D12: Wert pro Boss, wenn dieses Item gewählt ist (Wert des Drops ÷ Bosse zum Füllen). */
	public record Plan(String item, long target, double price, double bosses, double coinsPerBoss) {
	}

	/**
	 * D12: alle Items nach Coins pro Boss sortiert. Es fehlt, was keinen Preis hat, auf dieser Stufe nicht droppen
	 * kann oder unerreichbar ist ({@link #MAX_BOSSES}). Übrige XP
	 * bleibt nach dem Drop stehen, deshalb zählen die Bosse hier ungerundet.
	 *
	 * @param price Preis pro Stück, NaN = keiner
	 * @param level dein Slayer-Level, -1 = unbekannt (dann zählt nur die Stufe)
	 */
	public static List<Plan> plan(Slayer slayer, ToDoubleFunction<RngItem> price, double xpPerKill, int tier, int level) {
		List<Plan> out = new ArrayList<>();
		if (xpPerKill <= 0) return out;
		for (RngItem i : RngItem.of(slayer)) {
			if (i.minTier() > tier || (level >= 0 && i.level() > level)) continue;
			double p = price.applyAsDouble(i) * i.amount(tier);
			if (Double.isNaN(p) || p <= 0) continue;
			double bosses = i.xp() / xpPerKill;
			if (bosses > MAX_BOSSES) continue;
			out.add(new Plan(i.name(), i.xp(), p, bosses, p / bosses));
		}
		out.sort((a, b) -> Double.compare(b.coinsPerBoss(), a.coinsPerBoss()));
		return out;
	}
}
