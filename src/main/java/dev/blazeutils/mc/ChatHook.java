package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.chat.ChatFilter;
import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.ChatParser.ChatEvent;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.Set;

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

	/** G7/G9: Zeile umgestaltet neu anzeigen (nur lokal). @return true = Original wird ersetzt */
	private static boolean restyle(Component message, ChatEvent event, String raw) {
		var cfg = BlazeUtils.config();
		boolean g7 = cfg.feature("G7"), g9 = cfg.feature("G9");
		// G7: kompakte Drop-Zeile, Original beim Überfahren
		if (g7 && event.type() == ChatParser.Type.DROP && !event.name().isEmpty()) {
			// Feste Preise (Runen 1 Coin) gelten nur für Blaze, bei den anderen Slayern zählt der Markt (G17)
			double price = (BlazeUtils.TRACKER.blazeContext(BlazeUtils.now()) ? BlazeUtils.PRICES.price(event.name())
					: BlazeUtils.PRICES.market(event.name())).orElse(Double.NaN);
			String line = dev.blazeutils.core.chat.DropLine.compact(event.rarity(), event.name(), event.number(), price, event.magicFind(), cfg.germanNumbers);
			var c = dev.blazeutils.Messages.prefix().append(Component.literal(line)
					.withStyle(st -> st.withColor(0xFACC15).withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(message))));
			ChatDisplay.show(c);
			return true;
		}
		// G9: Schlüsselwörter → farbiger Balken vor der Zeile (Original-Text und Klicks bleiben)
		if (g9) {
			java.util.List<String> words = new java.util.ArrayList<>(cfg.highlightWords);
			var p = Minecraft.getInstance().player;
			if (cfg.highlightOwnName && p != null) words.add(p.getGameProfile().name());
			if (dev.blazeutils.core.chat.Highlight.match(dev.blazeutils.core.text.Text.clean(raw), words) != null) {
				ChatDisplay.show(Component.literal("▌ ").withColor(0xFACC15).append(message));
				return true;
			}
		}
		return false;
	}

	/** Testzeile wie eine Server-Meldung anzeigen (nur Anzeige: Filter + G7/G9, kein Tracker). */
	public static void probe(String text) {
		Component c = Component.literal(text);
		long now = BlazeUtils.now();
		ChatEvent event = ChatParser.parse(text);
		boolean other = BlazeUtils.OTHER_SLAYER.active(now);
		ChatFilter.Decision d = BlazeUtils.CHAT_FILTER.decide(event, BlazeUtils.config().chat, !other, other, now);
		if (d.hide() || ChatDisplay.hiddenBy(dev.blazeutils.core.chat.ChatStacker.key(text)) != null) {
			dev.blazeutils.Messages.info("Would be hidden: " + text);
			return;
		}
		if (!restyle(c, event, text)) ChatDisplay.show(c);
	}

	/**
	 * Diese Zeilen wertet SkyHanni selbst aus (Sacks, RNG-Anzeige, Boss-Zähler, Questkosten, Kill-Combo). Blockiert kämen sie dort nie an →
	 * durchlassen und gleich danach nur aus der Anzeige nehmen (Nutzerwunsch 0.3.23 für Sacks, seit 0.3.36 für alle).
	 */
	private static final Set<ChatParser.Type> SOFT = EnumSet.of(ChatParser.Type.SACKS, ChatParser.Type.RNG_METER, ChatParser.Type.QUEST_STARTED,
			ChatParser.Type.QUEST_COMPLETE, ChatParser.Type.QUEST_FAILED, ChatParser.Type.AUTO_SLAYER_COST, ChatParser.Type.KILL_COMBO,
			ChatParser.Type.COMBO_EXPIRED);

	/** Offene „weiche“ Ausblendungen: Anfang der Zeile und Versuche in Ticks. */
	private record Soft(String start, int tries) {
	}

	private static final ArrayDeque<Soft> SOFT_REMOVE = new ArrayDeque<>();

	/** Jeden Client-Tick: weich ausgeblendete Zeilen entfernen (max. 10 Ticks Versuch), neue Zeilen in der Anzeige bearbeiten (G8, G14, G16). */
	public static void tick() {
		softRemove(true);
		ChatDisplay.update();
	}

	/** Dasselbe direkt vor jedem Bild, damit eine Zeile nicht erst kurz doppelt aufblitzt. */
	public static void beforeDraw() {
		softRemove(false);
		ChatDisplay.update();
	}

	private static void softRemove(boolean countTry) {
		int n = SOFT_REMOVE.size();
		for (int i = 0; i < n; i++) {
			Soft p = SOFT_REMOVE.poll();
			if (ChatDisplay.removeLatestMatching(s -> s.startsWith(p.start))) continue;
			int tries = p.tries + (countTry ? 1 : 0);
			if (tries < 10) SOFT_REMOVE.add(new Soft(p.start, tries));
		}
	}

	private static boolean onGameMessage(Component message, boolean overlay) {
		if (overlay) return true; // Actionbar (S44) liest ActionBarReader, nie filtern
		try {
			String raw = message.getString();
			DumpWriter.rememberChat(raw);
			BlazeUtils.onGearLine(dev.blazeutils.core.text.Text.clean(raw), () -> LegacyText.of(message), BlazeUtils.now());
			if (!SidebarReader.onSkyBlock(Minecraft.getInstance())) {
				// Beim Serverwechsel kommen „You haven't claimed your Holidays Rewards yet!“ & Co., bevor die Sidebar
				// SkyBlock zeigt (Nutzer 0.3.17) – diese exakten Hypixel-Zeilen trotzdem nach Filter ausblenden.
				ChatEvent early = ChatParser.parse(raw);
				switch (early.type()) {
					case HOLIDAY_REMINDER, RADIO, EVENT_EXP, AUTOPET, LOADOUT, HOPPITY -> {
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
			BlazeUtils.OTHER_SLAYER.onChat(event, now);
			BlazeUtils.onChatEvent(event, now);
			dev.blazeutils.Slayers.onChat(event, now);
			dev.blazeutils.RngMeters.onChat(event, now); // nach den Trackern: Die RNG-Zeile kann selbst der Kill sein
			ChatFilter.Decision d = BlazeUtils.CHAT_FILTER.decide(event, BlazeUtils.config().chat,
					BlazeUtils.TRACKER.blazeContext(now), BlazeUtils.OTHER_SLAYER.active(now), now);
			if (d.hide()) {
				if (!SOFT.contains(event.type()) || !ChatDisplay.works()) return false;
				SOFT_REMOVE.add(new Soft(event.type() == ChatParser.Type.SACKS ? "[Sacks] " : event.text(), 0));
				return true;
			}
			return !restyle(message, event, raw);
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Fehler im Chat-Hook – Nachricht wird normal angezeigt", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Error in chat hook", e);
			return true;
		}
	}
}
