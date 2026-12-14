package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * I8: lässt das Minecraft-Fenster in der Taskleiste blinken (nur wenn es nicht im Vordergrund ist).
 * Reine Fenster-Funktion des Betriebssystems, nichts im Spiel.
 * ❓ API: {@code Window#handle()} – in 26.2 ggf. {@code getWindow()} o. ä.; LWJGL-GLFW ist im Client enthalten.
 */
public final class WindowAttention {
	private WindowAttention() {
	}

	public static void requestIfUnfocused() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.isWindowActive()) return;
		try {
			GLFW.glfwRequestWindowAttention(mc.getWindow().handle());
		} catch (Throwable t) {
			BlazeUtils.LOG.warn("Fenster-Hinweis fehlgeschlagen", t);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Fenster-Hinweis fehlgeschlagen", t);
		}
	}
}
