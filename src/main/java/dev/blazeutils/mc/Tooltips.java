package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.loot.DropStats;
import dev.blazeutils.core.loot.DropTable;
import dev.blazeutils.core.text.Fmt;
import dev.blazeutils.core.text.Text;
import dev.blazeutils.gui.SettingsScreen;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * K1/D11: Zusatzzeilen im Item-Tooltip – nur für Blaze-Slayer-Drops.
 * Zeigt Preis (Stück und Stapel), Drop-Chance T4 und deine aktuelle Trockenphase.
 * ❓ API: Fabric API {@code ItemTooltipCallback} (Signatur in 26.2 prüfen: stack, context, flag, lines).
 */
public final class Tooltips {
	private static Map<String, DropStats.ItemStat> cache;
	private static int cacheSize = -1;

	private Tooltips() {
	}

	public static void register() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			try {
				add(stack, lines);
			} catch (Exception e) {
				BlazeUtils.LOG.debug("Tooltip-Fehler", e);
			}
		});
	}

	private static void add(ItemStack stack, List<Component> lines) {
		var cfg = BlazeUtils.config();
		if (cfg == null || !cfg.feature("K1") || stack.isEmpty()) return;
		String name = Text.clean(stack.getHoverName().getString());
		var drop = DropTable.find(name);
		if (drop.isEmpty()) return;
		lines.add(Component.literal(""));
		var price = BlazeUtils.PRICES.price(name);
		if (price.isPresent()) {
			int count = Math.max(1, stack.getCount());
			String line = "Wert " + Fmt.shortNumber(price.getAsDouble(), cfg.germanNumbers)
					+ (count > 1 ? "  ·  Stapel " + Fmt.shortNumber(price.getAsDouble() * count, cfg.germanNumbers) : "");
			// K4: Trend gegen gestern aus dem lokalen Preisverlauf
			if (cfg.feature("K4") && BlazeUtils.records().priceHistory != null) {
				var ph = BlazeUtils.records().priceHistory;
				String arrow = dev.blazeutils.core.loot.PriceHistory.arrow(ph.changePercent(drop.get().name(), price.getAsDouble(), System.currentTimeMillis()));
				var vals = ph.values(drop.get().name());
				if (!arrow.isEmpty()) line += "  ·  " + arrow + " (24 h)";
				if (vals.size() >= 3) line += "  " + dev.blazeutils.core.stats.Sparkline.of(dev.blazeutils.core.stats.Sparkline.shrink(vals, 14));
			}
			lines.add(Component.literal(line).withColor(dev.blazeutils.hud.Theme.ACCENT));
		}
		// K3: beste Verkaufsart (nur Info)
		if (cfg.feature("K3")) {
			var q = BlazeUtils.PRICES.quote(name);
			if (q != null) {
				var adv = dev.blazeutils.core.loot.SellAdvice.best(q, cfg.sellTaxPercent);
				if (adv.method() != dev.blazeutils.core.loot.SellAdvice.Method.UNKNOWN) {
					String extra = q.onBazaar() && !Double.isNaN(q.sellOffer()) && !Double.isNaN(q.instantSell())
							? "  (sofort " + Fmt.shortNumber(q.instantSell(), cfg.germanNumbers) + " · Angebot " + Fmt.shortNumber(q.sellOffer(), cfg.germanNumbers) + ")" : "";
					lines.add(Component.literal("Tipp: " + adv.text() + extra).withColor(0xFF67E8F9));
				}
			}
		}
		double chance = drop.get().chancePercentT4();
		if (chance > 0) {
			lines.add(Component.literal("T4-Chance " + String.format(Locale.GERMANY, "%.3f", chance).replaceAll("0+$", "").replaceAll(",$", "") + " %"
					+ "  ·  ~1 pro " + Math.round(drop.get().expectedInterval()) + " Bossen").withColor(0xFFA8A29E));
		}
		var stat = stats().getOrDefault(drop.get().name(), stats().get(name));
		if (stat != null && cfg.feature("D1")) {
			lines.add(Component.literal("Seit letztem Drop: " + stat.bossesSinceLast() + " Bosse").withColor(stat.dryRatio() > 2 ? 0xFFFBBF24 : 0xFFA8A29E));
		}
	}

	private static Map<String, DropStats.ItemStat> stats() {
		int size = BlazeUtils.records().history.size();
		if (cache == null || size != cacheSize) {
			cache = SettingsScreen.dropStats();
			cacheSize = size;
		}
		return cache;
	}
}
