package dev.blazeutils.mc;

import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.function.Predicate;

/** Mausklicks auf eine eigene Anzeige, die neben einem offenen Menü steht. Alle anderen gehen unverändert ans Spiel. */
public final class PanelClicks {
	private PanelClicks() {
	}

	/**
	 * @param mine Antwort: Gehört der Klick zur eigenen Anzeige? Dann bekommt das Spiel auch das Loslassen nicht. Es hielte das sonst
	 *             für einen Klick neben das Menü und ließe das Item fallen, das man gerade an der Maus hat.
	 */
	public static void register(Screen screen, Predicate<MouseButtonEvent> mine) {
		int[] held = {-1};
		ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
			if (!mine.test(event)) return true;
			held[0] = event.button();
			return false;
		});
		ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> {
			if (event.button() != held[0]) return true;
			held[0] = -1;
			return false;
		});
	}
}
