package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;

/**
 * S44: liest die Actionbar, egal ob sie als System-Chat (overlay) oder als eigenes Actionbar-Paket kam.
 * Beide Wege landen in {@code Hud.overlayMessageString}; das Feld wird jeden Tick nur GELESEN (Reflection, kein Mixin).
 */
public final class ActionBarReader {
	private static Field field;
	private static boolean broken;
	private static Component lastSeen;
	private static volatile String lastText = "";

	private ActionBarReader() {
	}

	public static void tick(Minecraft mc) {
		if (broken || mc == null || mc.gui == null || mc.player == null) return;
		try {
			if (field == null) {
				field = mc.gui.hud.getClass().getDeclaredField("overlayMessageString");
				field.setAccessible(true);
			}
			Object v = field.get(mc.gui.hud);
			if (!(v instanceof Component c) || c == lastSeen) return;
			lastSeen = c;
			String cleaned = dev.blazeutils.core.text.Text.clean(c.getString());
			lastText = cleaned;
			if (SidebarReader.onSkyBlock(mc)) BlazeUtils.onActionBar(cleaned);
		} catch (ReflectiveOperationException | RuntimeException e) {
			broken = true; // einmal loggen, dann aus
			BlazeUtils.LOG.warn("Actionbar nicht lesbar – H10 bleibt stumm", e);
		}
	}

	/** Für den Dump: zuletzt gesehene Actionbar (bereinigt). */
	public static String last() {
		return lastText;
	}
}
