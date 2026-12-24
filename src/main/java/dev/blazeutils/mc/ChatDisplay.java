package dev.blazeutils.mc;

import com.google.common.collect.MapMaker;
import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.chat.ChatStacker;
import dev.blazeutils.core.text.Text;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Chatzeilen nur in der eigenen Anzeige ändern: G8 stapelt Wiederholungen, die Sack-Zeile verschwindet.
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
	private static GuiMessage newest;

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
		BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Chat stacking", e);
	}

	/** G8: Wiederholungen stapeln. Läuft vor jedem Bild und jeden Tick, kostet ohne neue Zeile nur einen Vergleich. */
	public static void stack() {
		try {
			if (!open() || all.isEmpty() || all.get(0) == newest) return;
			boolean on = BlazeUtils.config().feature("G8");
			int fresh = 0;
			while (fresh < all.size() && !COUNTED.containsKey(all.get(fresh))) fresh++;
			// Älteste neue Zeile zuerst, damit auch mehrere gleiche in einem Tick richtig zählen
			for (int i = fresh - 1; i >= 0; i--) {
				GuiMessage m = all.get(i);
				String key = ChatStacker.key(m.content().getString());
				COUNTED.put(m, key);
				int n = STACKER.count(key);
				if (on && n > 1) replace(i, key, n);
			}
			newest = all.get(0);
		} catch (Exception e) {
			fail(e);
		}
	}

	/** Letzte Zeile mit demselben Text weg, die neue an Stelle {@code at} bekommt „(×n)“. */
	private static void replace(int at, String key, int n) throws ReflectiveOperationException {
		GuiMessage.Line anchor = anchor();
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
		restore(anchor);
	}

	/** Nachricht samt ihren umgebrochenen Zeilen entfernen. */
	private static void remove(int i) {
		GuiMessage m = all.remove(i);
		lines.removeIf(l -> l.parent() == m);
	}

	/** Umgebrochene Zeilen einer Nachricht neu erzeugen; der Rest des Chats bleibt unangetastet. */
	private static void redraw(GuiMessage old, GuiMessage now) throws ReflectiveOperationException {
		int first = 0;
		while (first < lines.size() && lines.get(first).parent() != old) first++;
		if (first == lines.size()) return; // steht nicht (mehr) in der Anzeige
		// Minecraft fügt immer ganz unten an → neuere Zeilen solange beiseitelegen
		List<GuiMessage.Line> newer = List.copyOf(lines.subList(0, first));
		lines.subList(0, first).clear();
		lines.removeIf(l -> l.parent() == old);
		addLines.invoke(chat, now);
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
