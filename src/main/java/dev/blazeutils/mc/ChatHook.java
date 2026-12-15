package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.chat.ChatFilter;
import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.ChatParser.ChatEvent;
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
		if (overlay) {
			// Actionbar (S44): nur lesen, nie filtern
			try {
				if (SidebarReader.onSkyBlock(Minecraft.getInstance())) BlazeUtils.onActionBar(dev.blazeutils.core.text.Text.clean(message.getString()));
			} catch (Exception e) {
				BlazeUtils.LOG.debug("Actionbar", e);
			}
			return true;
		}
		try {
			String raw = message.getString();
			DumpWriter.rememberChat(raw);
			if (!SidebarReader.onSkyBlock(Minecraft.getInstance())) return true;
			long now = BlazeUtils.now();
			ChatEvent event = ChatParser.parse(raw);
			if (event.type() != ChatParser.Type.OTHER && event.type() != ChatParser.Type.SEPARATOR) {
				BlazeUtils.SIGNALS.add(now, "Chat", event.type() + (event.name().isEmpty() ? "" : " " + event.name()));
			}
			BlazeUtils.TRACKER.onChat(event, now);
			BlazeUtils.onChatEvent(event, now);
			ChatFilter.Decision d = BlazeUtils.CHAT_FILTER.decide(event, BlazeUtils.config().chat,
					BlazeUtils.TRACKER.blazeContext(now), now);
			return !d.hide();
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Fehler im Chat-Hook – Nachricht wird normal angezeigt", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Fehler im Chat-Hook", e);
			return true;
		}
	}
}
