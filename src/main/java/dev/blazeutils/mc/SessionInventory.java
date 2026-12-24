package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.hud.HudRenderer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * C3: Session-Panel auch im Inventar (und in Kisten-Menüs) zeigen, mit eigenen Knöpfen „Stop/Resume“ und „Reset“.
 * Nur eigene Anzeige: ein Klick auf den Knopf wird abgefangen, alles andere geht unverändert ans Spiel.
 */
public final class SessionInventory {
	private SessionInventory() {
	}

	private static boolean active() {
		var cfg = BlazeUtils.config();
		return cfg != null && cfg.feature("C3") && cfg.sessionInInventory
				&& (SidebarReader.onSkyBlock(Minecraft.getInstance()) || BlazeUtils.SESSION.hasRuns());
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof AbstractContainerScreen<?>)) return;
			ScreenEvents.afterExtract(screen).register((sc, g, mx, my, delta) -> {
				try {
					if (!active()) {
						HudRenderer.SESSION_BUTTONS.clear();
						return;
					}
					HudRenderer.mouseX = mx;
					HudRenderer.mouseY = my;
					HudRenderer.sessionPanel(g, Minecraft.getInstance().font, BlazeUtils.config(), true);
				} catch (Throwable t) {
					HudRenderer.SESSION_BUTTONS.clear();
					BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Session panel in inventory", t);
				}
			});
			ScreenMouseEvents.allowMouseClick(screen).register((sc, event) -> {
				for (int[] b : HudRenderer.SESSION_BUTTONS) {
					if (event.x() >= b[0] && event.x() < b[2] && event.y() >= b[1] && event.y() < b[3]) {
						if (b[4] == 0) {
							if (BlazeUtils.SESSION.stopped()) BlazeUtils.SESSION.resume(BlazeUtils.TRACKER.current() != null, BlazeUtils.now());
							else BlazeUtils.SESSION.setStopped(true, BlazeUtils.now());
						} else if (b[4] == 1) BlazeUtils.resetSession();
						else if (b[4] == 4) {
							BlazeUtils.config().sessionCollapsed = !BlazeUtils.config().sessionCollapsed;
							dev.blazeutils.config.ConfigManager.saveConfig(BlazeUtils.config());
						} else if (b[4] == 3) {
							BlazeUtils.config().sessionView(BlazeUtils.config().sessionView().next()); // Session → Today → Total
							dev.blazeutils.config.ConfigManager.saveConfig(BlazeUtils.config());
						} else {
							BlazeUtils.config().hideProfit = !BlazeUtils.config().hideProfit;
							dev.blazeutils.config.ConfigManager.saveConfig(BlazeUtils.config());
						}
						return false; // Klick gehört zum Knopf, nicht ans Inventar
					}
				}
				return true;
			});
		});
	}
}
