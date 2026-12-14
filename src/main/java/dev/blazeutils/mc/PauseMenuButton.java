package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.gui.SettingsScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;

/**
 * F11: kleiner Knopf „BlazeUtils“ oben links im Pausenmenü – Menü ohne Taste/Befehl erreichbar.
 * API 26.2: {@code Screens.getWidgets} (Fabric), {@code Button.builder(...).bounds(...)}.
 */
public final class PauseMenuButton {
	private PauseMenuButton() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof PauseScreen) || BlazeUtils.config() == null || !BlazeUtils.config().feature("F11")) return;
			try {
				Screens.getWidgets(screen).add(Button.builder(Component.literal("BlazeUtils"), b -> dev.blazeutils.BlazeUtilsClient.open(new SettingsScreen()))
						.bounds(4, 4, 80, 20).build());
			} catch (Throwable t) {
				BlazeUtils.LOG.warn("Pausenmenü-Knopf konnte nicht hinzugefügt werden", t);
				dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Pausenmenü-Knopf konnte nicht hinzugefügt werden", t);
			}
		});
	}
}
