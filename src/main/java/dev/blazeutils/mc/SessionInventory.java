package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.Slayers;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.hud.HudRenderer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;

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
				&& (SidebarReader.onSkyBlock(Minecraft.getInstance()) || Slayers.session().hasRuns());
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
			PanelClicks.register(screen, SessionInventory::click);
		});
	}

	/** Antwort: Ging der Klick auf einen unserer Knöpfe? */
	private static boolean click(MouseButtonEvent event) {
		for (int[] b : HudRenderer.SESSION_BUTTONS) {
			if (event.x() < b[0] || event.x() >= b[2] || event.y() < b[1] || event.y() >= b[3]) continue;
			if (b[4] == 0) {
				var session = Slayers.session();
				if (session.stopped()) session.resume(Slayers.current() != null, BlazeUtils.now());
				else session.setStopped(true, BlazeUtils.now());
			} else if (b[4] == 1) {
				BlazeUtils.resetSession();
			} else {
				BlazeConfig cfg = BlazeUtils.config();
				if (b[4] == 4) cfg.sessionCollapsed = !cfg.sessionCollapsed;
				else if (b[4] == 3) cfg.sessionView(cfg.sessionView().next()); // Session → Today → Total
				else cfg.hideProfit = !cfg.hideProfit;
				ConfigManager.saveConfig(cfg);
			}
			return true;
		}
		return false;
	}
}
