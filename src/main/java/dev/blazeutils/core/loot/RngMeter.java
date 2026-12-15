package dev.blazeutils.core.loot;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * D4/D12: Blaze-RNG-Meter. Gespeicherte XP kommt nach jedem Kill aus dem Chat (S17), das gewählte Item
 * aus „You set your Inferno Demonlord RNG Meter to drop …!“ (S17b). Ziel-XP je Item aus dem NEU-Repo
 * ({@code constants/rngscore.json}, Stand 12/2026) – im Spiel ändert Hypixel das selten, deshalb überschreibbar.
 */
public final class RngMeter {
	/** Anzeigename (wie DropTable) → Ziel-XP. */
	public static final Map<String, Long> TARGETS = new LinkedHashMap<>();

	static {
		TARGETS.put("Enchanted Blaze Powder", 10_000L);
		TARGETS.put("Bundle of Magma Arrows", 10_000L);
		TARGETS.put("Gabagool Distillate", 10_000L);
		TARGETS.put("Wisp's Ice-Flavored Water I Splash Potion", 20_000L);
		TARGETS.put("Lavatears Rune", 20_000L);
		TARGETS.put("Mana Disintegrator", 20_000L);
		TARGETS.put("Kelvin Inverter", 20_000L);
		TARGETS.put("Scorched Power Crystal", 20_000L);
		TARGETS.put("Fine Opal Gemstone", 20_000L);
		TARGETS.put("Enchanted Book (Duplex I)", 25_000L);
		TARGETS.put("Scorched Books", 50_000L);
		TARGETS.put("Archfiend Dice", 50_000L);
		TARGETS.put("Enchanted Book (Smoldering VI)", 200_000L);
		TARGETS.put("Fiery Burst Rune", 200_000L);
		TARGETS.put("High Class Archfiend Dice", 200_000L);
		TARGETS.put("Wilson's Engineering Plans", 500_000L);
		TARGETS.put("Subzero Inverter", 500_000L);
		TARGETS.put("Flame Dye", 25_000_000L);
	}

	/** Wie viele Kills für den XP-Schnitt zählen. */
	private static final int AVG_OVER = 10;

	private long stored = -1;
	private String item = "";
	private final java.util.ArrayDeque<Long> gains = new java.util.ArrayDeque<>();

	/** S17: neue gespeicherte XP. Ein Rücksprung (Item bekommen/zurückgesetzt) startet den Schnitt nicht neu. */
	public void onStored(long xp) {
		if (xp < 0) return;
		if (stored >= 0 && xp > stored) {
			gains.addLast(xp - stored);
			while (gains.size() > AVG_OVER) gains.removeFirst();
		}
		stored = xp;
	}

	/** S17b: gewähltes Item (Anzeigename aus der Chatzeile). */
	public void onSelected(String name) {
		item = canonical(name);
	}

	public long stored() {
		return stored;
	}

	public String item() {
		return item;
	}

	public void restore(String item, long stored) {
		this.item = item == null ? "" : item;
		this.stored = stored;
	}

	/** Ziel-XP des gewählten Items, mit eigenem Wert (>0) vorrangig; -1 = unbekannt. */
	public long target(long override) {
		if (override > 0) return override;
		Long t = TARGETS.get(item);
		return t == null ? -1 : t;
	}

	/** 0..1 oder -1. */
	public double progress(long override) {
		long t = target(override);
		if (t <= 0 || stored < 0) return -1;
		return Math.min(1, (double) stored / t);
	}

	/** Ø XP pro Kill aus den letzten Kills; -1 solange keiner gemessen. */
	public double xpPerKill() {
		if (gains.isEmpty()) return -1;
		double s = 0;
		for (long g : gains) s += g;
		return s / gains.size();
	}

	/** Bosse bis zur Garantie (aufgerundet), -1 = unbekannt. XP pro Kill: gemessen oder vom Tier. */
	public int bossesLeft(long override, double fallbackXpPerKill) {
		long t = target(override);
		double per = xpPerKill() > 0 ? xpPerKill() : fallbackXpPerKill;
		if (t <= 0 || stored < 0 || per <= 0) return -1;
		return (int) Math.ceil(Math.max(0, t - stored) / per);
	}

	/**
	 * K16: Gegenwert des Meters pro Stunde = Itempreis ÷ Ziel-XP × RNG-XP pro Stunde (gemessener Schnitt pro Kill
	 * × Kills pro Stunde). -1, wenn etwas fehlt.
	 */
	public double valuePerHour(double price, double killsPerHour, long override) {
		long t = target(override);
		double per = xpPerKill();
		if (t <= 0 || per <= 0 || killsPerHour <= 0 || Double.isNaN(price) || price <= 0) return -1;
		return price / t * per * killsPerHour;
	}

	/** Bekannten Namen finden (Groß/Klein, Bücher auch ohne „Enchanted Book (…)“). */
	public static String canonical(String name) {
		if (name == null) return "";
		String n = name.strip();
		for (String k : TARGETS.keySet()) {
			if (k.equalsIgnoreCase(n)) return k;
			if (k.startsWith("Enchanted Book (") && k.substring(16, k.length() - 1).equalsIgnoreCase(n)) return k;
		}
		return n;
	}

	/** D12: Wert pro Boss, wenn dieses Item gewählt ist (Preis ÷ Bosse bis Garantie). */
	public record Plan(String item, long target, double price, double bosses, double coinsPerBoss) {
	}

	/** D12: alle Items nach Coins pro Boss sortiert (Preise fehlen → ausgelassen). */
	public static java.util.List<Plan> plan(java.util.function.ToDoubleFunction<String> price, double xpPerKill) {
		java.util.List<Plan> out = new java.util.ArrayList<>();
		if (xpPerKill <= 0) return out;
		for (var e : TARGETS.entrySet()) {
			double p = price.applyAsDouble(e.getKey());
			if (Double.isNaN(p) || p <= 0) continue;
			double bosses = e.getValue() / xpPerKill;
			out.add(new Plan(e.getKey(), e.getValue(), p, bosses, p / bosses));
		}
		out.sort((a, b) -> Double.compare(b.coinsPerBoss(), a.coinsPerBoss()));
		return out;
	}
}
