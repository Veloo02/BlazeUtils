package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.Messages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/**
 * D16: lokaler Screenshot bei einem seltenen Drop (wie F2, nur automatisch). Standard aus.
 * Landet im normalen screenshots-Ordner als {@code blazeutils_<Item>_<Zeit>.png}.
 */
public final class DropScreenshot {
	private DropScreenshot() {
	}

	public static void take(String item) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.gameRenderer == null) return;
		String safe = item.replaceAll("[^A-Za-z0-9]+", "_");
		String stamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss"));
		try {
			Screenshot.grab(mc.gameDirectory, "blazeutils_" + safe + "_" + stamp + ".png", mc.gameRenderer.mainRenderTarget(), 1,
					c -> Messages.info("Drop-Screenshot gespeichert: " + safe + " (Ordner screenshots)"));
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Drop-Screenshot fehlgeschlagen", e);
		}
	}
}
