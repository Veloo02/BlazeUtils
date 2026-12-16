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
		// Vor allen anderen Mods lesen: Fabric bricht ab, sobald eine Mod (SkyHanni, Skyblocker …) eine Zeile ausblendet –
		// sonst sähe BlazeUtils z. B. „SLAYER QUEST COMPLETE!“ nie. Wir lesen nur mit; ausgeblendet wird wie gewohnt.
		var early = dev.blazeutils.BlazeUtilsClient.id("read_first");
		ClientReceiveMessageEvents.ALLOW_GAME.addPhaseOrdering(early, net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE);
		ClientReceiveMessageEvents.ALLOW_GAME.register(early, ChatHook::onGameMessage);
	}

	private static final dev.blazeutils.core.chat.ChatStacker STACKER = new dev.blazeutils.core.chat.ChatStacker();
	/** G8: Text der zuletzt gezeigten (ggf. schon umgestalteten) Zeile der aktuellen Folge. */
	private static String lastShown = "";

	/**
	 * G7/G8/G9: Zeile umgestaltet neu anzeigen (nur lokal). @return true = Original wird ersetzt
	 */
	private static boolean restyle(Component message, ChatEvent event, String raw, long now) {
		var cfg = BlazeUtils.config();
		boolean g7 = cfg.feature("G7"), g8 = cfg.feature("G8"), g9 = cfg.feature("G9");
		if (!g7 && !g8 && !g9) return false;
		String clean = dev.blazeutils.core.text.Text.clean(raw);
		// G7: kompakte Drop-Zeile, Original beim Überfahren
		if (g7 && event.type() == ChatParser.Type.DROP && !event.name().isEmpty()) {
			STACKER.interrupt();
			double price = BlazeUtils.PRICES.price(event.name()).orElse(Double.NaN);
			String line = dev.blazeutils.core.chat.DropLine.compact(event.rarity(), event.name(), event.number(), price, event.magicFind(), cfg.germanNumbers);
			var c = dev.blazeutils.Messages.prefix().append(net.minecraft.network.chat.Component.literal(line)
					.withStyle(st -> st.withColor(0xFACC15).withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(message))));
			ChatDisplay.show(c);
			return true;
		}
		Component shown = message;
		boolean changed = false;
		// G9: Schlüsselwörter → farbiger Balken vor der Zeile (Original-Text und Klicks bleiben)
		if (g9) {
			java.util.List<String> words = new java.util.ArrayList<>(cfg.highlightWords);
			var p = Minecraft.getInstance().player;
			if (cfg.highlightOwnName && p != null) words.add(p.getGameProfile().name());
			if (dev.blazeutils.core.chat.Highlight.match(clean, words) != null) {
				shown = net.minecraft.network.chat.Component.literal("▌ ").withColor(0xFACC15).append(message);
				changed = true;
			}
		}
		// G8: gleiche Folgezeile → alte Zeile weg, neue mit (×n)
		if (g8) {
			int n = STACKER.observe(clean, now);
			if (n > 1 && ChatDisplay.removeLatest(lastShown)) {
				shown = shown.copy().append(net.minecraft.network.chat.Component.literal(dev.blazeutils.core.chat.ChatStacker.suffix(n))
						.withStyle(net.minecraft.ChatFormatting.GRAY));
				changed = true;
			}
			if (n > 0) lastShown = shown.getString();
		}
		if (changed) ChatDisplay.show(shown);
		return changed;
	}

	/** Testzeile wie eine Server-Meldung anzeigen (nur Anzeige: Filter + G7/G8/G9, kein Tracker). */
	public static void probe(String text) {
		Component c = Component.literal(text);
		long now = BlazeUtils.now();
		ChatEvent event = ChatParser.parse(text);
		ChatFilter.Decision d = BlazeUtils.CHAT_FILTER.decide(event, BlazeUtils.config().chat, true, now);
		if (d.hide()) {
			dev.blazeutils.Messages.info("Would be hidden: " + text);
			return;
		}
		if (!restyle(c, event, text, now)) ChatDisplay.show(c);
	}

	private static boolean onGameMessage(Component message, boolean overlay) {
		if (overlay) return true; // Actionbar (S44) liest ActionBarReader, nie filtern
		try {
			String raw = message.getString();
			DumpWriter.rememberChat(raw);
			if (!SidebarReader.onSkyBlock(Minecraft.getInstance())) {
				// Beim Serverwechsel kommen „You haven't claimed your Holidays Rewards yet!“ & Co., bevor die Sidebar
				// SkyBlock zeigt (Nutzer 0.3.17) – diese exakten Hypixel-Zeilen trotzdem nach Filter ausblenden.
				ChatEvent early = ChatParser.parse(raw);
				switch (early.type()) {
					case HOLIDAY_REMINDER, RADIO, EVENT_EXP, AUTOPET, LOADOUT -> {
						return !BlazeUtils.CHAT_FILTER.decide(early, BlazeUtils.config().chat, false, BlazeUtils.now()).hide();
					}
					default -> {
						return true;
					}
				}
			}
			long now = BlazeUtils.now();
			ChatEvent event = ChatParser.parse(raw);
			if (event.type() != ChatParser.Type.OTHER && event.type() != ChatParser.Type.SEPARATOR) {
				BlazeUtils.SIGNALS.add(now, "Chat", event.type() + (event.name().isEmpty() ? "" : " " + event.name()));
			}
			BlazeUtils.TRACKER.onChat(event, now);
			BlazeUtils.onChatEvent(event, now);
			ChatFilter.Decision d = BlazeUtils.CHAT_FILTER.decide(event, BlazeUtils.config().chat,
					BlazeUtils.TRACKER.blazeContext(now), now);
			if (d.hide()) {
				STACKER.interrupt();
				return false;
			}
			return !restyle(message, event, raw, now);
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Fehler im Chat-Hook – Nachricht wird normal angezeigt", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Error in chat hook", e);
			return true;
		}
	}
}
