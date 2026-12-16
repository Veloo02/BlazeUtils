package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * G7/G8/G9: angezeigte Chatzeilen lokal umgestalten (nur Anzeige im eigenen Chat, nichts geht an den Server).
 * G8 entfernt dafür die vorherige gestapelte Zeile aus dem Chatverlauf (Reflection auf ChatComponent, nur lokal).
 * Klappt das nicht, bleibt die alte Zeile einfach stehen – nichts geht verloren.
 */
public final class ChatDisplay {
	private ChatDisplay() {
	}

	private static Field allMessages;
	private static Method refresh;
	private static boolean failed;

	/** Neueste Zeile mit genau diesem Text entfernen (sucht nur in den letzten 20). @return true wenn entfernt */
	@SuppressWarnings("unchecked")
	public static boolean removeLatest(String text) {
		if (failed || text == null || text.isEmpty()) return false;
		try {
			ChatComponent chat = Minecraft.getInstance().gui.hud.getChat();
			if (allMessages == null) {
				allMessages = ChatComponent.class.getDeclaredField("allMessages");
				allMessages.setAccessible(true);
				refresh = ChatComponent.class.getDeclaredMethod("refreshTrimmedMessages");
				refresh.setAccessible(true);
			}
			List<GuiMessage> list = (List<GuiMessage>) allMessages.get(chat);
			for (int i = 0; i < Math.min(20, list.size()); i++) {
				if (text.equals(list.get(i).content().getString())) {
					list.remove(i);
					refresh.invoke(chat);
					return true;
				}
			}
		} catch (Exception e) {
			failed = true;
			BlazeUtils.LOG.warn("Chat stapeln (G8) nicht möglich – Zeilen bleiben einfach stehen: {}", e.toString());
			BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Chat stacking", e);
		}
		return false;
	}

	/** Eigene (lokale) Zeile anzeigen. */
	/** Neueste passende Zeile entfernen (nur die letzten 20). @return true wenn entfernt */
	@SuppressWarnings("unchecked")
	public static boolean removeLatestMatching(java.util.function.Predicate<String> match) {
		if (failed) return false;
		try {
			ChatComponent chat = Minecraft.getInstance().gui.hud.getChat();
			if (allMessages == null) {
				allMessages = ChatComponent.class.getDeclaredField("allMessages");
				allMessages.setAccessible(true);
				refresh = ChatComponent.class.getDeclaredMethod("refreshTrimmedMessages");
				refresh.setAccessible(true);
			}
			List<GuiMessage> list = (List<GuiMessage>) allMessages.get(chat);
			for (int i = 0; i < Math.min(20, list.size()); i++) {
				if (match.test(dev.blazeutils.core.text.Text.clean(list.get(i).content().getString()))) {
					list.remove(i);
					refresh.invoke(chat);
					return true;
				}
			}
		} catch (Exception e) {
			failed = true;
			dev.blazeutils.BlazeUtils.LOG.warn("Chat-Zeile konnte nicht entfernt werden", e);
		}
		return false;
	}

	public static void show(Component c) {
		Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(c);
	}
}
