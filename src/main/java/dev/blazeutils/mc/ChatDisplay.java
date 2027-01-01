package dev.blazeutils.mc;

import com.google.common.collect.MapMaker;
import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.chat.ChatStacker;
import dev.blazeutils.core.chat.HideRule;
import dev.blazeutils.core.chat.QuietChat;
import dev.blazeutils.core.chat.RecentLines;
import dev.blazeutils.core.state.Run;
import dev.blazeutils.core.text.Text;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Chatzeilen nur in der eigenen Anzeige ändern: G16 blendet aus, was der Spieler im Chatfenster gewählt hat, G14 hält im
 * Bosskampf alles Unwichtige bis danach zurück, G8 stapelt Wiederholungen, die Sack-Zeile verschwindet.
 * Die Zeilen sind dann schon angekommen, jede andere Mod hat sie also gelesen. Zugriff per Reflection auf ChatComponent;
 * klappt das nicht, bleibt der Chat einfach, wie er ist.
 */
public final class ChatDisplay {
	private ChatDisplay() {
	}

	private static Field allField, linesField, scrollField;
	private static Method addLines;
	private static boolean failed;

	private static ChatComponent chat;
	/** Alle Nachrichten bzw. ihre umgebrochenen Zeilen, jeweils neueste zuerst. */
	private static List<GuiMessage> all = List.of();
	private static List<GuiMessage.Line> lines = List.of();

	private static final ChatStacker STACKER = new ChatStacker();
	/** Schon gezählte Nachrichten (nach Identität, nur solange es sie gibt) → Stapel-Schlüssel. Überlebt auch den Serverwechsel. */
	private static final Map<GuiMessage, String> COUNTED = new MapMaker().weakKeys().makeMap();

	/**
	 * Aus der Anzeige genommene Nachricht.
	 *
	 * @param drawn sie stand auch in den umgebrochenen Zeilen
	 * @param older die nächstältere Nachricht, null = keine
	 */
	private record Taken(GuiMessage message, boolean drawn, GuiMessage older) {
	}

	/** G16: letzte Zeilen für das Chatfenster. */
	public static final RecentLines<Component> RECENT = new RecentLines<>();
	/** G16: was eine Regel beim Anlegen aus dem Chat genommen hat, zuletzt Entferntes zuerst – zum Zurückholen. */
	private static final Map<HideRule, Deque<Taken>> TAKEN = new IdentityHashMap<>();

	/** G14: wartet auf das Ende des Kampfs {@link #heldFor}, älteste zuerst. */
	private static final Deque<Taken> HELD = new ArrayDeque<>();
	/** Der Chat selbst merkt sich nur 100 Nachrichten. */
	private static final int MAX_HELD = 200;
	private static Run heldFor;
	private static final QuietChat QUIET = new QuietChat();

	/** Lassen sich Zeilen nachträglich aus der Anzeige nehmen? Sonst muss {@link ChatHook} sie gleich abfangen. */
	static boolean works() {
		return !failed;
	}

	/** Listen des aktuellen Chats holen. @return false, wenn der Zugriff nicht geht */
	@SuppressWarnings("unchecked")
	private static boolean open() throws ReflectiveOperationException {
		if (failed) return false;
		ChatComponent now = Minecraft.getInstance().gui.hud.getChat();
		if (now == chat) return true;
		if (allField == null) {
			allField = field("allMessages");
			linesField = field("trimmedMessages");
			scrollField = field("chatScrollbarPos");
			addLines = ChatComponent.class.getDeclaredMethod("addMessageToDisplayQueue", GuiMessage.class);
			addLines.setAccessible(true);
		}
		all = (List<GuiMessage>) allField.get(now);
		lines = (List<GuiMessage.Line>) linesField.get(now);
		chat = now;
		return true;
	}

	private static Field field(String name) throws NoSuchFieldException {
		Field f = ChatComponent.class.getDeclaredField(name);
		f.setAccessible(true);
		return f;
	}

	private static void fail(Exception e) {
		failed = true;
		BlazeUtils.LOG.warn("Chat-Anzeige lässt sich nicht ändern – Zeilen bleiben einfach stehen", e);
		BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Chat display", e);
		// Zurückgehaltene Zeilen auf dem normalen Weg zeigen, damit nichts verloren geht
		List<Taken> left = List.copyOf(HELD);
		HELD.clear();
		left.forEach(t -> show(t.message().content()));
	}

	/** Neue Zeilen ausblenden, zurückhalten oder stapeln. Läuft vor jedem Bild und jeden Tick, kostet ohne neue Zeile fast nichts. */
	public static void update() {
		try {
			if (!open()) return;
			var cfg = BlazeUtils.config();
			long now = BlazeUtils.now();
			Run run = BlazeUtils.TRACKER.current();
			boolean hold = QUIET.holds(cfg.chat.enabled && cfg.feature("G14"), run, chat.isChatFocused(), now);
			int fresh = 0;
			while (fresh < all.size() && !COUNTED.containsKey(all.get(fresh))) fresh++;
			// Beim Serverwechsel (kein Spieler) stellt Minecraft den Chat gerade wieder her und würde Eingefügtes überschreiben
			boolean over = !HELD.isEmpty() && (!hold || run != heldFor) && Minecraft.getInstance().player != null;
			if (fresh == 0 && !over) return;

			GuiMessage.Line anchor = anchor();
			int back = over ? release(fresh) : 0;
			// Älteste neue Zeile zuerst, damit auch mehrere gleiche in einem Tick richtig zählen
			for (int i = fresh + back - 1; i >= 0; i--) {
				GuiMessage m = all.get(i);
				String key = ChatStacker.key(m.content().getString());
				COUNTED.put(m, key);
				HideRule rule = hiddenBy(key);
				if (rule != null) {
					rule.hidden++;
					BlazeUtils.CHAT_FILTER.remember(key, "Hidden by you", now);
					i = take(i, new ArrayDeque<>());
					continue;
				}
				if (i < fresh) { // die übrigen kommen gerade erst aus HELD zurück
					if (!key.isEmpty()) RECENT.add(key, m.content(), now);
					if (hold && !important(m, cfg.chat.quietFriends)) {
						HELD.add(remove(i));
						heldFor = run;
						if (HELD.size() > MAX_HELD) HELD.remove();
						continue;
					}
				}
				int n = STACKER.count(key);
				if (n > 1 && cfg.feature("G8")) replace(i, key, n);
			}
			restore(anchor);
		} catch (Exception e) {
			fail(e);
		}
	}

	/** G16: Werden gewählte Zeilen gerade ausgeblendet? */
	public static boolean hides() {
		return BlazeUtils.config().chat.enabled && BlazeUtils.config().feature("G16");
	}

	/** G16: Regel, die eine Zeile ausblendet; null = keine oder der Filter ist aus. */
	static HideRule hiddenBy(String key) {
		return hides() ? HideRule.find(BlazeUtils.config().chat.hideLines, key) : null;
	}

	/** G14: Muss die Zeile auch im Kampf sofort dastehen? */
	private static boolean important(GuiMessage m, boolean friends) {
		// Rückmeldung von Minecraft selbst, z. B. „Saved screenshot as …“
		boolean vanilla = m.source() == GuiMessageSource.SYSTEM_CLIENT && m.content().getContents() instanceof TranslatableContents;
		return vanilla || QuietChat.important(m.content().getString(), friends);
	}

	/**
	 * G14: zurückgehaltene Zeilen zeigen, direkt über den {@code at} Zeilen, die gerade erst kamen – so bleiben Kill und Drops
	 * ganz unten. Mit neuer Uhrzeit, sonst wären sie schon verblasst.
	 *
	 * @return wie viele Zeilen dazugekommen sind
	 */
	private static int release(int at) throws ReflectiveOperationException {
		int ticks = Minecraft.getInstance().gui.hud.getGuiTicks();
		List<Taken> back = QuietChat.withoutEmptyFrames(HELD, t -> t.message().content().getString());
		for (Taken t : back) {
			GuiMessage m = t.message();
			insert(at, new GuiMessage(ticks, m.content(), m.signature(), m.source(), m.tag()), t.drawn());
		}
		dropHeld();
		BlazeUtils.SIGNALS.add(BlazeUtils.now(), "Quiet chat", back.size() + " lines shown");
		return back.size();
	}

	/** G14: So viele Zeilen warten gerade auf das Ende des Kampfs. */
	static int waiting() {
		return HELD.size();
	}

	private static void dropHeld() {
		HELD.clear();
		heldFor = null;
	}

	/** Server verlassen: Minecraft leert den Chat, also auch alles vergessen, was zurückkommen könnte. */
	public static void onLeave() {
		dropHeld();
		TAKEN.clear();
	}

	/** G16: Regel ist neu oder hat sich geändert → passende Zeilen sofort aus dem Chat nehmen. */
	public static void hide(HideRule rule) {
		try {
			if (!hides() || !open()) return;
			GuiMessage.Line anchor = anchor();
			Deque<Taken> taken = TAKEN.computeIfAbsent(rule, r -> new ArrayDeque<>());
			for (int i = all.size() - 1; i >= 0; i--) {
				String key = COUNTED.get(all.get(i));
				if (key != null && rule.matches(key)) i = take(i, taken);
			}
			restore(anchor);
		} catch (Exception e) {
			fail(e);
		}
	}

	/** G16: Regel ist weg → was sie beim Anlegen aus dem Chat genommen hat, kommt an seine alte Stelle zurück. */
	public static void unhide(HideRule rule) {
		try {
			Deque<Taken> taken = TAKEN.remove(rule);
			if (taken == null || !open()) return;
			GuiMessage.Line anchor = anchor();
			for (Taken t : taken) insert(place(t), t.message(), t.drawn());
			restore(anchor);
		} catch (Exception e) {
			fail(e);
		}
	}

	/** Zeile {@code i} ausblenden, ihren leeren Rahmen gleich mit. @return Index, unter dem die neueren Zeilen weitergehen */
	private static int take(int i, Deque<Taken> taken) {
		taken.push(remove(i));
		int[] frame = ChatStacker.emptyFrame(k -> all.get(k).content().getString(), all.size(), i);
		if (frame == null) return i;
		for (int k = frame[1]; k >= frame[0]; k--) taken.push(remove(k));
		return Math.min(i, frame[0]);
	}

	/** Frühere Stelle einer Nachricht: direkt vor ihrem Nachbarn, sonst nach der Zeit. */
	private static int place(Taken t) {
		if (t.older() == null) return all.size();
		for (int i = 0; i < all.size(); i++) if (all.get(i) == t.older()) return i;
		int i = 0;
		while (i < all.size() && all.get(i).addedTime() > t.message().addedTime()) i++;
		return i;
	}

	/** Nachricht an Stelle {@code at} einfügen. */
	private static void insert(int at, GuiMessage m, boolean draw) throws ReflectiveOperationException {
		all.add(at, m);
		if (!draw) return;
		int first = 0;
		for (int i = 0; i < at; i++) {
			GuiMessage newer = all.get(i);
			while (first < lines.size() && lines.get(first).parent() == newer) first++;
		}
		draw(first, m);
	}

	/** Letzte Zeile mit demselben Text weg, die neue an Stelle {@code at} bekommt „(×n)“. */
	private static void replace(int at, String key, int n) throws ReflectiveOperationException {
		for (int i = at + 1; i < all.size(); i++) {
			if (!key.equals(COUNTED.get(all.get(i)))) continue;
			remove(i);
			int[] frame = ChatStacker.emptyFrame(k -> all.get(k).content().getString(), all.size(), i);
			// Nur alte Zeilen: der Rahmen der neuen Meldung ist vielleicht noch nicht vollständig
			if (frame != null && frame[0] > at) for (int k = frame[1]; k >= frame[0]; k--) remove(k);
			break;
		}
		GuiMessage m = all.get(at);
		GuiMessage stacked = new GuiMessage(m.addedTime(), m.content().copy()
				.append(Component.literal(ChatStacker.suffix(n)).withStyle(ChatFormatting.GRAY)), m.signature(), m.source(), m.tag());
		COUNTED.put(stacked, key);
		all.set(at, stacked);
		redraw(m, stacked);
	}

	/** Nachricht samt ihren umgebrochenen Zeilen entfernen. */
	private static Taken remove(int i) {
		GuiMessage m = all.remove(i);
		return new Taken(m, lines.removeIf(l -> l.parent() == m), i < all.size() ? all.get(i) : null);
	}

	/** Umgebrochene Zeilen einer Nachricht neu erzeugen; der Rest des Chats bleibt unangetastet. */
	private static void redraw(GuiMessage old, GuiMessage now) throws ReflectiveOperationException {
		int first = 0;
		while (first < lines.size() && lines.get(first).parent() != old) first++;
		if (first == lines.size()) return; // steht nicht (mehr) in der Anzeige
		lines.removeIf(l -> l.parent() == old);
		draw(first, now);
	}

	/** Umgebrochene Zeilen an Stelle {@code first}. Minecraft fügt immer ganz unten an → neuere Zeilen solange beiseitelegen. */
	private static void draw(int first, GuiMessage m) throws ReflectiveOperationException {
		List<GuiMessage.Line> newer = List.copyOf(lines.subList(0, first));
		lines.subList(0, first).clear();
		addLines.invoke(chat, m);
		lines.addAll(0, newer);
	}

	/** Beim Zurückscrollen: unterste sichtbare Zeile, null = Chat steht ganz unten. */
	private static GuiMessage.Line anchor() throws ReflectiveOperationException {
		int pos = scrollField.getInt(chat);
		return pos > 0 && pos < lines.size() ? lines.get(pos) : null;
	}

	/** Nach einer Änderung wieder dieselbe Zeile nach unten setzen, damit beim Lesen nichts springt. */
	private static void restore(GuiMessage.Line anchor) throws ReflectiveOperationException {
		if (anchor == null) return;
		for (int i = 0; i < lines.size(); i++) {
			if (lines.get(i) == anchor) {
				scrollField.setInt(chat, Math.max(0, Math.min(i, lines.size() - chat.getLinesPerPage())));
				return;
			}
		}
		chat.scrollChat(0); // Zeile selbst ist weg: Position nur in den gültigen Bereich holen
	}

	/** Neueste passende Zeile entfernen (nur die letzten 20). @return true wenn entfernt */
	public static boolean removeLatestMatching(Predicate<String> match) {
		try {
			if (!open()) return false;
			for (int i = 0; i < Math.min(20, all.size()); i++) {
				if (!match.test(Text.clean(all.get(i).content().getString()))) continue;
				GuiMessage.Line anchor = anchor();
				remove(i);
				restore(anchor);
				return true;
			}
		} catch (Exception e) {
			fail(e);
		}
		return false;
	}

	/** Eigene (lokale) Zeile anzeigen. */
	public static void show(Component c) {
		Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(c);
	}
}
