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
	private List<String> compiledFrom = List.of();
	private List<java.util.regex.Pattern> compiledRules = List.of();

	/** G12: gültige Muster (ungültige werden übersprungen), zwischengespeichert bis sich die Liste ändert. */
	private List<java.util.regex.Pattern> compiled(List<String> rules) {
		if (!rules.equals(compiledFrom)) {
			List<java.util.regex.Pattern> out = new java.util.ArrayList<>();
			for (String r : rules) {
				java.util.regex.Pattern p = compile(r);
				if (p != null) out.add(p);
			}
			compiledFrom = List.copyOf(rules);
			compiledRules = out;
		}
		return compiledRules;
	}

	/** G12: Muster prüfen; null bei leerem oder ungültigem Ausdruck. */
	public static java.util.regex.Pattern compile(String rule) {
		if (rule == null || rule.isBlank()) return null;
		try {
			return java.util.regex.Pattern.compile(rule.strip());
		} catch (java.util.regex.PatternSyntaxException ex) {
			return null;
		}
	}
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
		// G12: eigene Regeln zuerst
		if (s.customHide != null && !s.customHide.isEmpty() && e.text() != null) {
			for (java.util.regex.Pattern p : compiled(s.customHide)) if (p.matcher(e.text()).find()) return new Decision(true, "Custom rule");
		}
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
			case HOLIDAY_REMINDER -> rule(s, Keys.HOLIDAY_REMINDER, true);
			case RADIO -> rule(s, Keys.RADIO, true);
			case IMMUNE_MAGIC -> rule(s, Keys.IMMUNE_MAGIC, true);
			case EVENT_EXP -> rule(s, Keys.EVENT_EXP, true);
			case MOB_COCOONED -> rule(s, Keys.MOB_COCOON, true);
			case LOADOUT -> rule(s, Keys.LOADOUT, true);
			case RNG_RESELECT -> rule(s, Keys.RNG_RESELECT, true);
			case FLARE -> rule(s, Keys.FLARE, true);
			case HOPPITY -> rule(s, Keys.HOPPITY, true);
			case DROP -> dropRule(e, s, blazeContext);
			case SEPARATOR -> s.hideAdjacentSeparators && now - lastHiddenAt <= SEPARATOR_WINDOW_MS
					? new Decision(true, "Separator line") : Decision.SHOW;
			default -> Decision.SHOW;
		};
	}

	private static Decision rule(ChatFilterSettings s, String key, boolean inScope) {
		return inScope && s.isHidden(key) ? new Decision(true, key) : Decision.SHOW;
	}

	private static Decision dropRule(ChatEvent e, ChatFilterSettings s, boolean blazeContext) {
		if (!s.isHidden(Keys.DROPS)) return Decision.SHOW;
		// Bekannte Blaze-Drops (Kelvin Inverter …) immer nach Drop-Liste filtern – auch wenn die Quest-Erkennung
		// gerade nichts weiß (Nutzer-Meldung 0.3.1). Nur unbekannte Items brauchen den Blaze-Kontext.
		if (s.dropsOnlyInBlazeContext && !blazeContext && DropTable.find(e.name()).isEmpty()) return Decision.SHOW;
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
