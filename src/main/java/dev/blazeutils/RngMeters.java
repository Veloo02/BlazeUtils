package dev.blazeutils;

import dev.blazeutils.core.loot.RngItem;
import dev.blazeutils.core.loot.RngMenu;
import dev.blazeutils.core.loot.RngMeter;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.state.Run;
import dev.blazeutils.core.state.SlayerTracker;
import dev.blazeutils.core.stats.PanelStats;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** D4/D12/K16: die RNG-Meter aller Slayer. Das von Blaze ist {@link BlazeUtils#RNG}. */
public final class RngMeters {
	private static final Map<Slayer, RngMeter> METERS = new EnumMap<>(Slayer.class);
	/** „RNG Meter - 1,234 Stored XP“ nennt den Slayer nicht, die Zeile davor („Wolf Slayer LVL 7 …“) schon. */
	private static final long SAME_BLOCK_MS = 3_000;
	private static Slayer named;
	private static long namedAt;

	private RngMeters() {
	}

	public static RngMeter of(Slayer s) {
		return s == Slayer.BLAZE ? BlazeUtils.RNG : METERS.computeIfAbsent(s, RngMeter::new);
	}

	// ------------------------------------------------------------------ Speichern

	static void restore() {
		var r = BlazeUtils.records();
		if (r.rng == null) r.rng = new java.util.LinkedHashMap<>();
		if (r.otherLevels == null) r.otherLevels = new java.util.LinkedHashMap<>();
		if (!r.rng.containsKey(Slayer.BLAZE.name())) {
			RngMeter.Save old = new RngMeter.Save();
			old.item = r.rngItem;
			old.stored = r.rngStored;
			r.rng.put(Slayer.BLAZE.name(), old);
		}
		for (Slayer s : Slayer.values()) {
			RngMeter.Save save = r.rng.get(s.name());
			of(s).restore(save == null ? new RngMeter.Save() : save);
		}
	}

	/** Stand in die Daten übernehmen, geschrieben werden sie mit dem nächsten Speichern. */
	public static void keep(Slayer s) {
		BlazeUtils.records().rng.put(s.name(), of(s).save());
	}

	// ------------------------------------------------------------------ Lesen

	public static void onChat(ChatParser.ChatEvent e, long now) {
		switch (e.type()) {
			case SLAYER_LEVEL -> {
				int colon = e.name().indexOf(':');
				Slayer s = name(e.name().substring(0, colon), now);
				if (s != null && s != Slayer.BLAZE) BlazeUtils.records().otherLevels.put(s.name(), Integer.parseInt(e.name().substring(colon + 1)));
			}
			case LEVEL_UP -> {
				Slayer s = name(e.name(), now);
				if (s != null && s != Slayer.BLAZE) BlazeUtils.records().otherLevels.put(s.name(), (int) e.number());
			}
			case MADDOX_TALK -> ChatParser.rngSlayer(e.text()).ifPresent(s -> name(s.label, now));
			case RNG_SET, RNG_RESELECT -> ChatParser.rngSlayer(e.text()).ifPresent(s -> {
				of(s).onSelected(e.name());
				keep(s);
			});
			case RNG_METER -> {
				Slayer s = named != null && now - namedAt <= SAME_BLOCK_MS ? named
						: BlazeUtils.TRACKER.blazeContext(now) ? Slayer.BLAZE : killed(Slayers.TRACKER, now);
				if (s == null) return;
				of(s).onStored(e.number(), tier(s, now));
				keep(s);
			}
			default -> {
			}
		}
	}

	private static Slayer name(String label, long now) {
		Slayer s = Slayer.fromName(label + " Slayer").orElse(null);
		if (s != null) {
			named = s;
			namedAt = now;
		}
		return s;
	}

	/** Slayer des Bosses, der gerade gestorben ist, sonst der laufenden Quest. */
	private static Slayer killed(SlayerTracker t, long now) {
		if (!t.blazeContext(now)) return null;
		Run last = t.lastFinished();
		return last != null && now - last.endAt() <= 15_000 ? last.slayer() : t.current() == null ? null : t.current().slayer();
	}

	/** Stufe dieses Bosses, -1 = unbekannt. Mit Auto-Slayer läuft hier schon die nächste Quest, deshalb zuerst der beendete Run. */
	private static int tier(Slayer s, long now) {
		SlayerTracker t = s == Slayer.BLAZE ? BlazeUtils.TRACKER : Slayers.TRACKER;
		if (killed(t, now) != s) return -1;
		Run last = t.lastFinished();
		return (last != null && now - last.endAt() <= 15_000 ? last : t.current()).tierNumber();
	}

	public static void onMenu(RngMenu.Reading r) {
		RngMeter m = of(r.slayer());
		if (r.item() != null) m.onSelected(r.item(), r.target());
		m.onMenu(r.stored());
		keep(r.slayer());
	}

	// ------------------------------------------------------------------ Rechnen

	/** Blaze: Preise wie im Profit (mit den festen Preisen). Sonst Marktpreis, wie in {@link Slayers}. */
	private static double price(Slayer s, RngItem i) {
		OptionalDouble p = s == Slayer.BLAZE ? BlazeUtils.PRICES.price(i.name()) : OptionalDouble.empty();
		return (p.isPresent() ? p : BlazeUtils.PRICES.marketById(i.priceId())).orElse(Double.NaN);
	}

	public static int bossesLeft(Slayer s) {
		return of(s).bossesLeft(0, of(s).planXp());
	}

	/** Was das gewählte Item auf deiner Stufe wert ist, mit Stückzahl. NaN = kein Preis. */
	private static double selectedValue(Slayer s) {
		return RngItem.find(s, of(s).item()).map(i -> price(s, i) * i.amount(of(s).planTier())).orElse(Double.NaN);
	}

	public static double killsPerHour(Slayer s) {
		return (s == Slayer.BLAZE ? BlazeUtils.SESSION : Slayers.book(s).session).killsPerHour();
	}

	public static double valuePerHour(Slayer s, double killsPerHour) {
		return of(s).valuePerHour(selectedValue(s), killsPerHour, 0);
	}

	/** Slayer-Level, -1 = unbekannt. */
	public static int level(Slayer s) {
		return s == Slayer.BLAZE ? BlazeUtils.records().slayerLevel : BlazeUtils.records().otherLevels.getOrDefault(s.name(), -1);
	}

	public static List<RngMeter.Plan> plan(Slayer s) {
		RngMeter m = of(s);
		return RngMeter.plan(s, i -> price(s, i), m.planXp(), m.planTier(), level(s));
	}

	/** C37: Zeilen „RNG Meter“ und „RNG value/h“ im Session-Panel. */
	static void fill(PanelStats p, Slayer s) {
		p.rngItem = of(s).item();
		p.rngProgress = of(s).progress(0);
		p.rngBossesLeft = bossesLeft(s);
		p.rngValuePerHour = valuePerHour(s, p.killsPerHour);
	}

	/** D4: Fortschritt nach einem Kill als Chatzeile. */
	static void line(Slayer s) {
		RngMeter m = of(s);
		if (!BlazeUtils.config().feature("D4") || m.item().isEmpty() || m.progress(0) < 0) return;
		int left = bossesLeft(s);
		Messages.info("RNG: " + RngItem.shortName(m.item()) + " " + Math.round(m.progress(0) * 100) + " %"
				+ (left < 0 ? "" : " · ~" + left + (left == 1 ? " boss" : " bosses")));
	}

	static void dump(StringBuilder b) {
		b.append("\n== RNG meters ==\n");
		for (Slayer s : Slayer.values()) {
			RngMeter m = of(s);
			if (m.stored() < 0 && m.item().isEmpty()) continue;
			b.append(s.label).append(": '").append(m.item()).append("' ").append(m.stored()).append('/').append(m.target(0))
					.append(" xp/kill=").append(m.planXp()).append(m.xpPerKill() > 0 ? " (seen)" : " (table)").append(" T").append(m.tier())
					.append(" level=").append(level(s)).append(" left=").append(bossesLeft(s)).append('\n');
		}
	}
}
