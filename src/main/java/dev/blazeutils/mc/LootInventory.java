package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.hud.HudRenderer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * K22: Profit-Tracker im Inventar (und in Kisten-Menüs) zeigen, mit eigenen Knöpfen Session/Total/Reset.
 * Nur eigene Anzeige: Klicks auf die Knöpfe werden abgefangen, alles andere geht unverändert ans Spiel.
 */
public final class LootInventory {
	private LootInventory() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof AbstractContainerScreen<?>)) return;
			ScreenEvents.afterExtract(screen).register((sc, g, mx, my, delta) -> {
				try {
					var cfg = BlazeUtils.config();
					if (cfg == null || !cfg.feature("K22") || !SidebarReader.onSkyBlock(Minecraft.getInstance()) && !BlazeUtils.SESSION.hasRuns()) {
						HudRenderer.LOOT_BUTTONS.clear();
						return;
					}
					HudRenderer.lootTracker(g, Minecraft.getInstance().font, cfg, BlazeUtils.lootData(cfg.lootMode == 1), true);
				} catch (Throwable t) {
					HudRenderer.LOOT_BUTTONS.clear();
					BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Loot tracker in inventory", t);
				}
			});
			ScreenMouseEvents.allowMouseClick(screen).register((sc, event) -> {
				for (int[] b : HudRenderer.LOOT_BUTTONS) {
					if (event.x() >= b[0] && event.x() < b[2] && event.y() >= b[1] && event.y() < b[3]) {
						var cfg = BlazeUtils.config();
						switch (b[4]) {
							case 0 -> cfg.lootMode = 0;
							case 1 -> cfg.lootMode = 1;
							default -> BlazeUtils.resetSession();
						}
						dev.blazeutils.config.ConfigManager.saveConfig(cfg);
						return false; // Klick gehört zum Tracker, nicht ans Inventar
					}
				}
				return true;
			});
		});
	}
}
