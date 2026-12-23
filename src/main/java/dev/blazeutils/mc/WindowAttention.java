package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import net.minecraft.client.Minecraft;

/**
 * I8: lässt das Minecraft-Fenster in der Taskleiste blinken (nur wenn es nicht im Vordergrund ist).
 * Reine Fenster-Funktion des Betriebssystems, nichts im Spiel.
 * Ohne direkten GLFW-/SDL-Import: 26.3 nutzt SDL ({@code SDL_FlashWindow}), 26.2 GLFW – per Reflection.
 */
public final class WindowAttention {
	private WindowAttention() {
	}

	/** SDL_FLASH_UNTIL_FOCUSED */
	private static final int SDL_FLASH_UNTIL_FOCUSED = 2;

	public static void requestIfUnfocused() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.isWindowActive()) return;
		try {
			long handle = mc.getWindow().handle();
			Class<?> sdl = find("org.lwjgl.sdl.SDLVideo");
			if (sdl != null) {
				sdl.getMethod("SDL_FlashWindow", long.class, int.class).invoke(null, handle, SDL_FLASH_UNTIL_FOCUSED);
			} else {
				Class.forName("org.lwjgl.glfw.GLFW").getMethod("glfwRequestWindowAttention", long.class).invoke(null, handle);
			}
		} catch (Throwable t) {
			BlazeUtils.LOG.warn("Window flash failed", t);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Window flash failed", t);
		}
	}

	private static Class<?> find(String name) {
		try {
			return Class.forName(name);
		} catch (ClassNotFoundException e) {
			return null;
		}
	}
}
