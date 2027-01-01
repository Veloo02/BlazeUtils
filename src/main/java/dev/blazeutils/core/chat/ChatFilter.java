package dev.blazeutils.core.chat;

import dev.blazeutils.core.chat.ChatFilterSettings.Keys;
import dev.blazeutils.core.loot.DropTable;
import dev.blazeutils.core.parse.ChatParser.ChatEvent;
import dev.blazeutils.core.parse.ChatParser.Type;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Function;

/**
 * Entscheidet, ob eine Chatzeile ausgeblendet wird (G0–G4, G11). Verändert nichts am Netzwerk –
 * die Minecraft-Schicht gibt bei {@code hide == true} in {@code ALLOW_GAME} einfach {@code false} zurück.
 * Wichtig: Signale werden VOR dem Filtern an den Tracker gegeben (siehe G-chat.md, Technik-Pflicht).
 */
public final class ChatFilter {
	public static final long SEPARATOR_WINDOW_MS = 150;
	public static final int LOG_SIZE = 200;

	/** Haben nie einen Rahmen: Eine Trennlinie direkt danach gehört schon zur nächsten Meldung und bleibt stehen. */
	private static final Set<Type> SINGLE_LINES = EnumSet.of(Type.SACKS, Type.AUTOPET, Type.LOADOUT, Type.RADIO, Type.EVENT_EXP,
			Type.IMMUNE_MAGIC, Type.MOB_COCOONED, Type.FLARE, Type.SLAYER_HEAL, Type.KILL_COMBO, Type.COMBO_EXPIRED, Type.DROP,
			Type.WRONG_ATTUNEMENT, Type.HELLION_REDUCED);

	public record Decision(boolean hide, String reason) {
		static final Decision SHOW = new Decision(false, "");
	}

	/** Eintrag im Verlauf ausgeblendeter Meldungen (G11). */
	public record Hidden(long at, String text, String reason) {
	}

	/** G17: Bei diesen Präfixen bleibt ein Drop auch ohne bekannten Preis stehen – lieber eine Zeile zu viel als einen Core übersehen. */
	private static final Set<String> TOP_RARITIES = Set.of("CRAZY RARE", "INSANE", "PRAY TO RNGESUS");

	/** G15: Wert eines Drops in Coins, leer = kein Preis bekannt. */
	private final Function<ChatEvent, OptionalDouble> dropValue;
	/** G17: Preis für ein Stück eines Items, leer = kein Preis bekannt. */
	private final Function<String, OptionalDouble> unitPrice;

	public ChatFilter() {
		this(e -> OptionalDouble.empty());
	}

	public ChatFilter(Function<ChatEvent, OptionalDouble> dropValue) {
		this(dropValue, name -> OptionalDouble.empty());
	}

	public ChatFilter(Function<ChatEvent, OptionalDouble> dropValue, Function<String, OptionalDouble> unitPrice) {
		this.dropValue = dropValue;
		this.unitPrice = unitPrice;
	}

	/** Leerer Filter mit denselben Preisen – für Vorschau und Muster-Tester, die nichts mitzählen sollen. */
	public ChatFilter fresh() {
		return new ChatFilter(dropValue, unitPrice);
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

	/** Ohne anderen Slayer. */
	public Decision decide(ChatEvent e, ChatFilterSettings s, boolean blazeContext, long now) {
		return decide(e, s, blazeContext, false, now);
	}

	/**
	 * @param blazeContext Blaze-Quest läuft oder ist gerade beendet ({@code SlayerTracker#blazeContext})
	 * @param otherSlayer  der Spieler macht gerade einen anderen Slayer ({@code OtherSlayer#active})
	 */
	public Decision decide(ChatEvent e, ChatFilterSettings s, boolean blazeContext, boolean otherSlayer, long now) {
		Decision d = evaluate(e, s, blazeContext, otherSlayer, now);
		if (d.hide()) {
			if (!SINGLE_LINES.contains(e.type())) lastHiddenAt = now;
			remember(e.text(), d.reason(), now);
		}
		return d;
	}

	/** Ausgeblendete Zeile in den Verlauf (G11) – auch für Zeilen, die erst in der Anzeige verschwinden (G16). */
	public void remember(String text, String reason, long now) {
		hiddenCount++;
		log.addFirst(new Hidden(now, text, reason));
		while (log.size() > LOG_SIZE) log.removeLast();
	}

	private Decision evaluate(ChatEvent e, ChatFilterSettings s, boolean blazeContext, boolean otherSlayer, long now) {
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
			case DROP -> dropRule(e, s, blazeContext, otherSlayer);
			case SEPARATOR -> s.hideAdjacentSeparators && now - lastHiddenAt <= SEPARATOR_WINDOW_MS
					? new Decision(true, "Separator line") : Decision.SHOW;
			default -> Decision.SHOW;
		};
	}

	private static Decision rule(ChatFilterSettings s, String key, boolean inScope) {
		return inScope && s.isHidden(key) ? new Decision(true, key) : Decision.SHOW;
	}

	private Decision dropRule(ChatEvent e, ChatFilterSettings s, boolean blazeContext, boolean otherSlayer) {
		if (!s.isHidden(Keys.DROPS)) return Decision.SHOW;
		boolean unknown = DropTable.find(e.name()).isEmpty();
		if (s.otherSlayers() && fromOtherSlayer(e, unknown && !blazeContext, otherSlayer)) {
			OptionalDouble price = unitPrice.apply(e.name());
			if (price.isPresent()) {
				return price.getAsDouble() >= s.otherSlayerMinCoins ? Decision.SHOW : new Decision(true, "Cheap drop: " + e.name());
			}
			if (otherSlayer) return TOP_RARITIES.contains(e.rarity()) ? Decision.SHOW : new Decision(true, "Drop: " + e.name());
		}
		// Bekannte Blaze-Drops (Kelvin Inverter …) immer nach Drop-Liste filtern – auch wenn die Quest-Erkennung
		// gerade nichts weiß (Nutzer-Meldung 0.3.1). Nur unbekannte Items brauchen den Blaze-Kontext.
		if (s.dropsOnlyInBlazeContext && !blazeContext && unknown) return Decision.SHOW;
		OptionalDouble value = s.dropMinCoins > 0 ? dropValue.apply(e) : OptionalDouble.empty();
		if (visible(e.name(), value, s)) return Decision.SHOW;
		boolean cheap = value.isPresent() && value.getAsDouble() < s.dropMinCoins;
		return new Decision(true, (cheap ? "Cheap drop: " : "Drop: ") + e.name());
	}

	/**
	 * G17: Kommt der Drop von einem anderen Slayer? Ist die Quest gerade nicht erkennbar, verrät es die Schreibweise:
	 * Slayer-Bosse setzen ihr Item in Klammern, „RARE DROP! Enchanted Ender Pearl“ von normalen Mobs nicht.
	 */
	private static boolean fromOtherSlayer(ChatEvent e, boolean notBlaze, boolean otherSlayer) {
		// „RARE DROP! You dug out a Griffin Feather!“ gehört nie zu einem Slayer
		if (otherSlayer) return !e.name().startsWith("You ");
		return notBlaze && e.text().startsWith(e.rarity() + " DROP! (");
	}

	/** Ist ein Drop laut Drop-Liste sichtbar (ohne Mindestwert)? */
	public static boolean visible(String itemName, ChatFilterSettings s) {
		return visible(itemName, OptionalDouble.empty(), s);
	}

	/**
	 * Ist ein Drop sichtbar? Mit Mindestwert (G15) entscheidet der Preis statt der Standard-Liste, damit „ab 250k“ auch
	 * häufige, aber wertvolle Drops zeigt. Ausgeschaltete Items bleiben immer aus; ohne bekannten Preis gilt die Liste.
	 *
	 * @param value Preis × Menge, leer = unbekannt
	 */
	public static boolean visible(String itemName, OptionalDouble value, ChatFilterSettings s) {
		Optional<DropTable.BlazeDrop> drop = DropTable.find(itemName);
		Boolean explicit = drop.map(d -> s.showDrop.get(d.name())).orElse(null);
		if (Boolean.FALSE.equals(explicit)) return false;
		if (s.dropMinCoins > 0 && value.isPresent()) return value.getAsDouble() >= s.dropMinCoins;
		if (drop.isEmpty()) return s.showUnknownDrops;
		return explicit != null || drop.get().defaultVisible();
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
