package dev.infernokit.mc;

import dev.infernokit.InfernoKit;
import dev.infernokit.gui.SettingsScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;

/**
 * F11: kleiner Knopf „Inferno Kit“ oben links im Pausenmenü – Menü ohne Taste/Befehl erreichbar.
 * API 26.2: {@code Screens.getWidgets} (Fabric), {@code Button.builder(...).bounds(...)}.
 */
public final class PauseMenuButton {
	private PauseMenuButton() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof PauseScreen) || InfernoKit.config() == null || !InfernoKit.config().feature("F11")) return;
			try {
				Screens.getWidgets(screen).add(Button.builder(Component.literal("Inferno Kit"), b -> dev.infernokit.InfernoKitClient.open(new SettingsScreen()))
						.bounds(4, 4, 80, 20).build());
			} catch (Throwable t) {
				InfernoKit.LOG.warn("Pausenmenü-Knopf konnte nicht hinzugefügt werden", t);
			}
		});
	}
}
