package dev.infernokit.mc;

import dev.infernokit.InfernoKit;
import dev.infernokit.core.chat.ChatFilter;
import dev.infernokit.core.parse.ChatParser;
import dev.infernokit.core.parse.ChatParser.ChatEvent;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Liest jede System-Chatzeile genau EINMAL: erst Signal an den Tracker, dann Filter-Entscheidung (G-chat.md, Technik-Pflicht).
 * Ausblenden = {@code ALLOW_GAME} gibt false zurück. Keine Pakete werden verändert oder gesendet.
 */
public final class ChatHook {
	private ChatHook() {
	}

	public static void register() {
		ClientReceiveMessageEvents.ALLOW_GAME.register(ChatHook::onGameMessage);
	}

	private static boolean onGameMessage(Component message, boolean overlay) {
		if (overlay) return true; // Actionbar (S44) später auswerten, nie filtern
		try {
			String raw = message.getString();
			DumpWriter.rememberChat(raw);
			if (!SidebarReader.onSkyBlock(Minecraft.getInstance())) return true;
			long now = InfernoKit.now();
			ChatEvent event = ChatParser.parse(raw);
			InfernoKit.TRACKER.onChat(event, now);
			InfernoKit.onChatEvent(event, now);
			ChatFilter.Decision d = InfernoKit.CHAT_FILTER.decide(event, InfernoKit.config().chat,
					InfernoKit.TRACKER.blazeContext(now), now);
			return !d.hide();
		} catch (Exception e) {
			InfernoKit.LOG.warn("Fehler im Chat-Hook – Nachricht wird normal angezeigt", e);
			return true;
		}
	}
}
