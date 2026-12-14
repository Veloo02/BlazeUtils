package dev.blazeutils.core.chat;

import dev.blazeutils.core.chat.ChatFilterSettings.Keys;
import dev.blazeutils.core.loot.DropTable;
import dev.blazeutils.core.parse.ChatParser.ChatEvent;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * Entscheidet, ob eine Chatzeile ausgeblendet wird (G0–G4, G11). Verändert nichts am Netzwerk –
 * die Minecraft-Schicht gibt bei {@code hide == true} in {@code ALLOW_GAME} einfach {@code false} zurück.
 * Wichtig: Signale werden VOR dem Filtern an den Tracker gegeben (siehe G-chat.md, Technik-Pflicht).
 */
public final class ChatFilter {
	public static final long SEPARATOR_WINDOW_MS = 150;
	public static final int LOG_SIZE = 200;

	public record Decision(boolean hide, String reason) {
		static final Decision SHOW = new Decision(false, "");
	}

	/** Eintrag im Verlauf ausgeblendeter Meldungen (G11). */
	public record Hidden(long at, String text, String reason) {
	}

	private final Deque<Hidden> log = new ArrayDeque<>();
	private long lastHiddenAt = Long.MIN_VALUE / 2;
	private long hiddenCount;

	/**
	 * @param blazeContext Blaze-Quest läuft oder ist gerade beendet ({@code SlayerTracker#blazeContext})
	 */
	public Decision decide(ChatEvent e, ChatFilterSettings s, boolean blazeContext, long now) {
		Decision d = evaluate(e, s, blazeContext, now);
		if (d.hide()) {
			lastHiddenAt = now;
			hiddenCount++;
			log.addFirst(new Hidden(now, e.text(), d.reason()));
			while (log.size() > LOG_SIZE) log.removeLast();
		}
		return d;
	}

	private Decision evaluate(ChatEvent e, ChatFilterSettings s, boolean blazeContext, long now) {
		if (!s.enabled) return Decision.SHOW;
		boolean questScope = !s.onlyDuringBlazeQuest || blazeContext;
		return switch (e.type()) {
			case QUEST_STARTED -> rule(s, Keys.QUEST_STARTED, questScope);
			case QUEST_GOAL -> rule(s, Keys.QUEST_GOAL, questScope || e.name().toLowerCase().contains("blaze"));
			case BOSS_SLAIN -> rule(s, Keys.BOSS_SLAIN, questScope);
			case QUEST_COMPLETE -> rule(s, Keys.QUEST_COMPLETE, questScope);
			case SLAYER_LEVEL -> rule(s, Keys.LEVEL_LINE, questScope);
			case MADDOX_TALK -> rule(s, Keys.MADDOX_TALK, questScope);
			case RNG_METER -> rule(s, Keys.RNG_METER, questScope);
			case QUEST_FAILED, QUEST_CANCELLED -> rule(s, Keys.QUEST_FAILED, questScope);
			case LEVEL_UP -> rule(s, Keys.LEVEL_UP, questScope);
			case WRONG_ATTUNEMENT, HELLION_REDUCED -> rule(s, Keys.HELLION_SPAM, true);
			case MINIBOSS_CREDIT -> rule(s, Keys.MINIBOSS_CREDIT, questScope);
			case MADDOX_RING -> rule(s, Keys.MADDOX_RING, true);
			case AUTO_SLAYER_COST -> rule(s, Keys.AUTO_SLAYER_COST, questScope);
			case MINIBOSS_SPAWNED -> rule(s, Keys.MINIBOSS_SPAWN, questScope);
			case BOSS_SPAWNED -> rule(s, Keys.BOSS_SPAWNED, questScope);
			case KILL_COMBO, COMBO_EXPIRED -> rule(s, Keys.KILL_COMBO, questScope);
			case SACKS -> rule(s, Keys.SACKS, true);
			case SLAYER_HEAL -> rule(s, Keys.SLAYER_HEAL, true);
			case AUTOPET -> rule(s, Keys.AUTOPET, true);
			case DROP -> dropRule(e, s, blazeContext);
			case SEPARATOR -> s.hideAdjacentSeparators && now - lastHiddenAt <= SEPARATOR_WINDOW_MS
					? new Decision(true, "Trennzeile") : Decision.SHOW;
			default -> Decision.SHOW;
		};
	}

	private static Decision rule(ChatFilterSettings s, String key, boolean inScope) {
		return inScope && s.isHidden(key) ? new Decision(true, key) : Decision.SHOW;
	}

	private static Decision dropRule(ChatEvent e, ChatFilterSettings s, boolean blazeContext) {
		if (!s.isHidden(Keys.DROPS)) return Decision.SHOW;
		if (s.dropsOnlyInBlazeContext && !blazeContext) return Decision.SHOW;
		return visible(e.name(), s) ? Decision.SHOW : new Decision(true, "Drop: " + e.name());
	}

	/** Ist ein Drop laut Einstellungen sichtbar? (Für Menü-Vorschau G10 auch öffentlich.) */
	public static boolean visible(String itemName, ChatFilterSettings s) {
		Optional<DropTable.BlazeDrop> drop = DropTable.find(itemName);
		if (drop.isEmpty()) return s.showUnknownDrops;
		Boolean explicit = s.showDrop.get(drop.get().name());
		return explicit != null ? explicit : drop.get().defaultVisible();
	}

	/** Schnellwahl (G2): alle Drops mit Chance ≤ {@code percent} anzeigen, den Rest ausblenden. */
	public static void applyThreshold(ChatFilterSettings s, double percent) {
		for (DropTable.BlazeDrop d : DropTable.DROPS) {
			s.showDrop.put(d.name(), !d.spawnPhase() && d.chancePercentT4() > 0 && d.chancePercentT4() <= percent);
		}
	}

	/** Verlauf der ausgeblendeten Meldungen, neueste zuerst (G11). */
	public List<Hidden> hiddenLog() {
		return List.copyOf(log);
	}

	public long hiddenCount() {
		return hiddenCount;
	}
}
