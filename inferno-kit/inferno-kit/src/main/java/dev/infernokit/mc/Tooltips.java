package dev.infernokit.mc;

import dev.infernokit.InfernoKit;
import dev.infernokit.core.loot.DropStats;
import dev.infernokit.core.loot.DropTable;
import dev.infernokit.core.text.Fmt;
import dev.infernokit.core.text.Text;
import dev.infernokit.gui.SettingsScreen;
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
				InfernoKit.LOG.debug("Tooltip-Fehler", e);
			}
		});
	}

	private static void add(ItemStack stack, List<Component> lines) {
		var cfg = InfernoKit.config();
		if (cfg == null || !cfg.feature("K1") || stack.isEmpty()) return;
		String name = Text.clean(stack.getHoverName().getString());
		var drop = DropTable.find(name);
		if (drop.isEmpty()) return;
		lines.add(Component.literal(""));
		var price = InfernoKit.PRICES.price(name);
		if (price.isPresent()) {
			int count = Math.max(1, stack.getCount());
			String line = "Wert " + Fmt.shortNumber(price.getAsDouble(), cfg.germanNumbers)
					+ (count > 1 ? "  ·  Stapel " + Fmt.shortNumber(price.getAsDouble() * count, cfg.germanNumbers) : "");
			lines.add(Component.literal(line).withColor(0xFFFF6A1A));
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
		int size = InfernoKit.records().history.size();
		if (cache == null || size != cacheSize) {
			cache = SettingsScreen.dropStats();
			cacheSize = size;
		}
		return cache;
	}
}
