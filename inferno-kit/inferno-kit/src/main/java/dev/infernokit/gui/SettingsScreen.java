package dev.infernokit.gui;

import dev.infernokit.InfernoKit;
import dev.infernokit.InfernoKitClient;
import dev.infernokit.config.ConfigManager;
import dev.infernokit.config.InfernoConfig;
import dev.infernokit.core.chat.ChatFilter;
import dev.infernokit.core.chat.ChatFilterSettings;
import dev.infernokit.core.chat.ChatFilterSettings.Keys;
import dev.infernokit.core.loot.DropTable;
import dev.infernokit.core.model.Tier;
import dev.infernokit.core.splits.SplitRecords;
import dev.infernokit.core.text.Fmt;
import dev.infernokit.hud.Theme;
import dev.infernokit.hud.Ui;
import dev.infernokit.mc.DumpWriter;
import dev.infernokit.mc.Simulation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Einstellungsmenü (A3/N4) im Obsidian-Design: Seitenleiste mit Bereichen, Suche, Karten mit Schaltern.
 * Alles ist per Maus bedienbar – Befehle sind nur eine Ergänzung. Vorbild für die 26.2-APIs: Kaiser's Slayers KsScreen.
 */
public class SettingsScreen extends Screen {
	private static final int SIDEBAR_W = 118;
	private static final int HEADER_H = 26;
	private static final int ROW_H = 26;
	private static final int HEADER_ROW_H = 18;

	private enum Kind { HEADER, TOGGLE, BUTTON, CYCLE, TEXT, INPUT }

	private record Item(Kind kind, String label, String desc, BooleanSupplier get, Consumer<Boolean> set,
						Runnable action, Supplier<String> value) {
	}

	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {
	}

	private static final String[] CATEGORIES = {"Übersicht", "Kampf", "Splits & Session", "Chat-Filter", "Drops im Chat", "Vorbereitung", "Oberfläche", "Profit", "Runs", "Carry", "Regeln & Hilfe"};

	private int category;
	/** C11: Filter und aufgeklappter Run in der Run-Historie. */
	private int runTierFilter;
	private long expandedRun = -1;
	/** J1: Eingabe für neue Carry-Kunden. */
	/** Einfaches Textfeld (Carry-Name, Checklisten-Item). */
	private static final class TextInput {
		String text = "";
		final int max;
		final String allowed;

		TextInput(int max, String allowed) {
			this.max = max;
			this.allowed = allowed;
		}
	}

	private dev.infernokit.core.loot.SessionLoot.Sort lootSort = dev.infernokit.core.loot.SessionLoot.Sort.VALUE;
	private final TextInput carryInput = new TextInput(16, "[A-Za-z0-9_]");
	private final TextInput checklistInput = new TextInput(32, "[^§]");
	private TextInput focused;
	private final java.util.Map<Item, TextInput> inputs = new java.util.IdentityHashMap<>();
	private int carryTier = 4;
	private int carryCount = 10;
	private long carryPrice = 1_000_000;
	private static final int[] CARRY_COUNTS = {1, 3, 5, 10, 15, 20, 25, 50};
	private static final long[] CARRY_PRICES = {0, 250_000, 500_000, 750_000, 1_000_000, 1_500_000, 2_000_000, 3_000_000, 5_000_000};
	private String search = "";
	private boolean searchFocused;
	private double scroll;
	private int contentHeight;
	private final List<Hit> hits = new ArrayList<>();
	/** Gefährliche Knöpfe brauchen einen zweiten Klick innerhalb von 3 s. */
	private String armed = "";
	private long armedUntil;

	public SettingsScreen() {
		super(Component.literal("Inferno Kit"));
	}

	public SettingsScreen(int category) {
		this();
		this.category = Math.max(0, Math.min(CATEGORIES.length - 1, category));
	}

	// ------------------------------------------------------------------ Inhalt

	private List<Item> items(int cat) {
		InfernoConfig cfg = InfernoKit.config();
		ChatFilterSettings chat = cfg.chat;
		List<Item> l = new ArrayList<>();
		switch (cat) {
			case 0 -> {
				l.add(header("Aktuelle Session"));
				l.add(text("Bosse " + InfernoKit.SESSION.kills() + "  ·  pro Stunde " + String.format(Locale.ROOT, "%.1f", InfernoKit.SESSION.killsPerHour())
						+ "  ·  Ø Kill " + Fmt.timeShort(InfernoKit.SESSION.averageKillMs())));
				l.add(header("Bestzeiten"));
				for (Tier t : Tier.values()) {
					SplitRecords r = InfernoKit.records().records.get(t.name());
					String pb = r == null ? "–" : Fmt.time(r.pbTotal());
					String sob = r == null ? "–" : Fmt.time(r.sumOfBest());
					l.add(text("T" + t.number + "   PB " + pb + "   ·   Sum of Best " + sob));
				}
				l.add(header("Letzte Runs"));
				var hist = InfernoKit.records().history;
				int shown = 0;
				for (int i = hist.size() - 1; i >= 0 && shown < 5; i--, shown++) {
					var e = hist.get(i);
					long total = e.segmentEnds != null && e.segmentEnds.length > 0 ? e.segmentEnds[e.segmentEnds.length - 1] : -1;
					String res = "KILLED".equals(e.outcome) ? Fmt.time(total) : e.outcome.toLowerCase(Locale.ROOT);
					l.add(text("T" + tierNumber(e.tier) + "   " + res + (e.wrongHits > 0 ? "   · falsche Treffer: " + e.wrongHits : "")
							+ (e.drops.isEmpty() ? "" : "   · " + String.join(", ", e.drops))));
				}
				if (hist.isEmpty()) l.add(text("Noch keine Runs – starte eine Blaze-Quest."));
				l.add(header("Trockenphasen (seltene Drops)"));
				for (var st : dropStats().values()) {
					if (st.expectedInterval() < 100 || Double.isInfinite(st.expectedInterval())) continue;
					l.add(text(st.item() + ":  seit " + st.bossesSinceLast() + " Bossen  ·  erwartet etwa alle " + Math.round(st.expectedInterval())
							+ (st.count() > 0 ? "  ·  schon " + st.count() + "×" : "")));
				}
				int t4Kills = (int) InfernoKit.records().history.stream().filter(e -> "KILLED".equals(e.outcome) && "IV".equals(e.tier)).count();
				if (t4Kills >= 20) {
					double luck = dev.infernokit.core.loot.DropStats.luckIndex(dropStats(), t4Kills, 0.25);
					if (!Double.isNaN(luck)) l.add(text(String.format(Locale.GERMANY, "Glücks-Index seltene Drops (T4, %d Bosse): %.2f×  (1 = normal)", t4Kills, luck)));
				}
				l.add(header("Erfolge (" + InfernoKit.records().achievements.size() + "/" + dev.infernokit.core.goals.Achievements.ALL.size() + ")"));
				for (var a : dev.infernokit.core.goals.Achievements.ALL) {
					boolean got = InfernoKit.records().achievements.contains(a.id());
					l.add(text((got ? "✔ " : "· ") + a.title() + " – " + a.description()));
				}
				l.add(header("Schnellzugriff"));
				l.add(button("HUD bearbeiten", "Panels verschieben (ziehen) und skalieren (Mausrad)", () -> InfernoKitClient.open(new HudEditorScreen(this))));
				l.add(button("Kampf simulieren (T4)", "Spielt einen kompletten Kampf ab – zum Ausprobieren ohne Hypixel", () -> {
					Simulation.start(Tier.IV, 3);
					onClose();
				}));
				l.add(button("Debug-Dump speichern", "Schreibt Sidebar, Namensschilder und Chat in eine Datei (für Fehlerberichte)", () -> {
					var file = DumpWriter.write(Minecraft.getInstance());
					InfernoKit.flash(file != null ? "Dump gespeichert" : "Dump fehlgeschlagen", 3_000);
				}));
			}
			case 1 -> {
				l.add(header("Anzeigen im Kampf"));
				l.add(feature("B1", "Attunement groß + Vorschau", "Aktuelles Attunement unter dem Fadenkreuz, darunter das nächste"));
				l.add(feature("B3", "Boss-HP & Phase", "Phase, HP und wann die Dämonen kommen"));
				l.add(feature("B4", "Dämonen-Panel", "Quazii und Typhoeus mit HP und Attunement bzw. IMMUN"));
				l.add(feature("B2", "Dolch-Hinweis", "Zeigt unter dem Attunement, ob der Dolch in deiner Hand passt"));
				l.add(feature("B6", "Fire-Pillar-Countdown", "Sekunden und Treffer der Säule (standardmäßig aus)"));
				l.add(header("Warnungen"));
				l.add(toggle("Töne", "Kurze lokale Töne bei Warnungen und seltenen Drops", () -> cfg.soundsEnabled, v -> cfg.soundsEnabled = v));
				l.add(cycle("Lautstärke", "", () -> Math.round(cfg.soundVolume * 100) + " %",
						() -> cfg.soundVolume = cfg.soundVolume >= 1f ? 0.2f : Math.min(1f, cfg.soundVolume + 0.2f)));
				l.add(button("Töne testen", "Warnung, Hinweis, seltener Drop", () -> {
					dev.infernokit.mc.Sounds.play("warn");
					InfernoKit.alert("TEST", 0xFFFACC15, 1_500);
				}));
				l.add(feature("D3", "Rare-Drop-Feier", "Großer Hinweis + Ton bei Drops mit ≤ 0,25 % Chance, inkl. „nach X Bossen“"));
				l.add(feature("B7", "Fire-Pits-Warnung", "T3/T4: Vorwarnung bei 36 %, großer Hinweis bei 33 %"));
				l.add(feature("B31", "Phasenwechsel-Banner", "„DÄMONEN“ / „PHASE 2“ kurz in der Mitte"));
				l.add(feature("H13", "Boss gleich da", "Hinweis bei 90 % Spawn-Fortschritt"));
				l.add(feature("B17", "Fadenkreuz-Markierung", "Vier kleine Striche ums Fadenkreuz: Attunement-Farbe wenn der Dolch passt, rot wenn nicht"));
				l.add(feature("B30", "Wenig Leben", "Große Warnung, wenn deine HP im Bosskampf unter die Grenze fallen"));
				l.add(cycle("Grenze für „Wenig Leben“", "", () -> cfg.lowHpPercent + " %", () -> cfg.lowHpPercent = cfg.lowHpPercent >= 50 ? 20 : cfg.lowHpPercent + 5));
				l.add(feature("D14", "Inventar voll", "Warnung während der Quest, wenn kein Platz mehr frei ist (Drops gehen sonst verloren)"));
				l.add(header("Boss-Panel: untere Zeile"));
				l.add(feature("B14", "Live-DPS", "Schaden pro Sekunde, gleitend über 3 s (Dämonenphasen pausieren)"));
				l.add(feature("B15", "Kill-Prognose", "„Kill ~0:44“: Rest-HP ÷ DPS + Ø-Dauer der kommenden Dämonenphasen, geglättet"));
				l.add(feature("B33", "Trefferquote", "Anteil richtiger Treffer (♨-Zähler) gegen falsche Treffer"));
			}
			case 2 -> {
				l.add(header("Splits"));
				l.add(feature("C1", "Inferno Splits", "Zeiten pro Phase live gegen deine Bestzeit"));
				l.add(cycle("Vergleichen mit", "PB · Sum of Best (beste Abschnitte) · Ø der letzten 10 Kills – auch per Taste umschaltbar",
						() -> switch (cfg.splitCompare) {
							case PB -> "Bestzeit (PB)";
							case SUM_OF_BEST -> "Sum of Best";
							case AVERAGE_10 -> "Ø letzte 10";
						}, () -> cfg.splitCompare = cfg.splitCompare.next()));
				l.add(cycle("Layout", "Detail = alle Abschnitte · Kompakt = aktueller Abschnitt · Mini = eine Zeile",
						() -> new String[]{"Detail", "Kompakt", "Mini"}[Math.floorMod(cfg.splitsLayout, 3)], () -> cfg.splitsLayout = (cfg.splitsLayout + 1) % 3));
				l.add(feature("C13", "Ghost-Vergleich", "Im Boss-Panel: wie viel HP du gegenüber deiner Bestzeit voraus bist"));
				l.add(feature("C16", "Lag-Erkennung", "Markiert Runs, in denen der Server spürbar laggt (geschätzte TPS < 17)"));
				l.add(toggle("Lag-Runs nicht als PB werten", "Runs mit spürbarem Server-Lag zählen nicht für Bestzeiten",
						() -> cfg.ignoreLagRunsForPb, v -> cfg.ignoreLagRunsForPb = v));
				l.add(header("Session"));
				l.add(feature("C3", "Session-Anzeige", "Bosse, Bosse pro Stunde, Ø Kill, Slayer-XP pro Stunde"));
				l.add(cycle("Session-Ziel", "Bosse pro Session – Fortschritt + Restzeit im Session-Element", () -> cfg.sessionGoal == 0 ? "aus" : cfg.sessionGoal + " Bosse", () -> {
					int[] goals = {0, 10, 25, 50, 75, 100, 150, 200};
					int i = 0;
					while (i < goals.length && goals[i] != cfg.sessionGoal) i++;
					cfg.sessionGoal = goals[(i + 1) % goals.length];
				}));
				l.add(feature("C19", "Trend bei Bosse/h", "↑/↓ wenn die letzten 30 min deutlich schneller/langsamer waren (ab 40 min Session)"));
				l.add(feature("L1", "Slayer-Level", "„LVL 8 · noch 12× T4“ – Stand aus der Chatzeile nach dem Kill, dazwischen geschätzt"));
				l.add(feature("I8", "Taskleiste blinken", "Boss spawnt, während du in einem anderen Fenster bist → Minecraft blinkt in der Taskleiste"));
				l.add(feature("C21", "Tagesrückblick", "Beim ersten Login des Tages: Bosse, beste Zeit und Profit von gestern"));
				l.add(feature("M6", "Fehler-Coach", "Nach dem Kill bis zu zwei konkrete Tipps im Chat"));
				l.add(feature("L4", "Erfolge", "Kleine Meilensteine (Übersicht zeigt alle)"));
				l.add(button("Runs als CSV exportieren (Excel)", "Eine Datei pro Tier in config/infernokit/export/", () -> {
					int files = dev.infernokit.config.Exporter.exportCsv(true);
					InfernoKit.flash(files > 0 ? files + " CSV-Datei(en) gespeichert" : "Noch keine Runs zum Exportieren", 4_000);
				}));
				l.add(cycle("Slayer-XP-Bonus (Mayor)", "Für XP pro Stunde: ×1 / ×1,25 (Slayer XP Buff) / ×1,5 (Work Smarter)",
						() -> "×" + String.format(Locale.GERMANY, "%.2f", cfg.slayerXpMultiplier),
						() -> cfg.slayerXpMultiplier = cfg.slayerXpMultiplier < 1.2 ? 1.25 : cfg.slayerXpMultiplier < 1.4 ? 1.5 : 1.0));
				l.add(danger("Session zurücksetzen", "Zählt die aktuelle Session neu", "session", InfernoKit.SESSION::reset));
				for (Tier t : Tier.values()) addAnalysis(l, t);
				addFailAnalysis(l);
				l.add(header("Bestzeiten zurücksetzen"));
				for (Tier t : Tier.values()) {
					l.add(danger("PB T" + t.number + " löschen", "Bestzeit und beste Abschnitte dieses Tiers", "pb" + t.number, () -> {
						InfernoKit.records().records.remove(t.name());
						InfernoKit.records().save();
					}));
				}
			}
			case 3 -> {
				l.add(toggle("Chat-Filter", "Haupt-Schalter: aus = alle Meldungen werden normal angezeigt",
						() -> chat.enabled, v -> chat.enabled = v));
				l.add(button("Alle ausblenden", "Alle Gruppen und alle Drops ausblenden", () -> chat.setAll(true)));
				l.add(button("Alle anzeigen", "Nichts ausblenden", () -> chat.setAll(false)));
				l.add(button("Standard", "Slayer-Meldungen aus, nur seltene Drops sichtbar", () -> cfg.chat = ChatFilterSettings.defaults()));
				l.add(header("Slayer-Meldungen ausblenden"));
				l.add(group(chat, Keys.QUEST_STARTED, "SLAYER QUEST STARTED!", "Großbuchstaben-Meldung beim Quest-Start"));
				l.add(group(chat, Keys.QUEST_GOAL, "» Slay … Combat XP worth of Blazes", "Ziel der Quest"));
				l.add(group(chat, Keys.BOSS_SLAIN, "NICE! SLAYER BOSS SLAIN!", "Boss getötet"));
				l.add(group(chat, Keys.QUEST_COMPLETE, "SLAYER QUEST COMPLETE!", "Quest abgeschlossen"));
				l.add(group(chat, Keys.LEVEL_LINE, "Blaze Slayer LVL … Next LVL in …", "Level-Zeile nach dem Kill"));
				l.add(group(chat, Keys.MADDOX_TALK, "» Talk to Maddox …", "Hinweis zum XP-Abholen"));
				l.add(group(chat, Keys.RNG_METER, "RNG Meter - … Stored XP", "RNG-Meter-Zeile"));
				l.add(group(chat, Keys.QUEST_FAILED, "SLAYER QUEST FAILED! / cancelled", "Fehlschlag (Standard: anzeigen)"));
				l.add(group(chat, Keys.LEVEL_UP, "LVL UP! ➜ …", "Level-Up (Standard: anzeigen)"));
				l.add(header("Sonstiges ausblenden"));
				l.add(group(chat, Keys.HELLION_SPAM, "Falsches Attunement / Hellion Shield", "„Strike using the … attunement“ und „Your hit was reduced …“"));
				l.add(group(chat, Keys.MINIBOSS_CREDIT, "Kill-Credit für Miniboss", "„You received kill credit …“"));
				l.add(group(chat, Keys.MADDOX_RING, "Maddox-Anruf (✆ RING...)", ""));
				l.add(group(chat, Keys.KILL_COMBO, "Kill-Combo-Meldungen", "„+5 Kill Combo …“ und „Kill Combo has expired“"));
				l.add(group(chat, Keys.SACKS, "Sack-Meldungen", "„[Sacks] +12 items.“ – überall, nicht nur bei Blaze"));
				l.add(group(chat, Keys.AUTO_SLAYER_COST, "Auto-Slayer-Kosten", "„Took … coins from your bank …“"));
				l.add(group(chat, Keys.MINIBOSS_SPAWN, "Miniboss gespawnt", "„MINIBOSS! The … spawned!“"));
				l.add(header("Optionen"));
				l.add(toggle("Nur bei Blaze-Quests", "Meldungen anderer Slayer nicht anfassen", () -> chat.onlyDuringBlazeQuest, v -> chat.onlyDuringBlazeQuest = v));
				l.add(toggle("Leerzeilen mit ausblenden", "Trennzeilen direkt nach ausgeblendeten Meldungen", () -> chat.hideAdjacentSeparators, v -> chat.hideAdjacentSeparators = v));
				l.add(text("Heute ausgeblendet: " + InfernoKit.CHAT_FILTER.hiddenCount() + " Meldungen"));
			}
			case 4 -> {
				l.add(toggle("Drop-Filter", "Aus = alle Drop-Meldungen werden angezeigt",
						() -> chat.isHidden(Keys.DROPS), v -> chat.hide.put(Keys.DROPS, v)));
				l.add(button("Nur RNG-Drops zeigen (≤ 0,25 %)", "Standard: z. B. High Class Archfiend Dice", () -> ChatFilter.applyThreshold(chat, 0.25)));
				l.add(button("Alles ab 1 % zeigen", "", () -> ChatFilter.applyThreshold(chat, 1.0)));
				l.add(button("Alle Drops zeigen", "", () -> DropTable.DROPS.forEach(d -> chat.showDrop.put(d.name(), true))));
				l.add(button("Alle Drops ausblenden", "", () -> DropTable.DROPS.forEach(d -> chat.showDrop.put(d.name(), false))));
				l.add(header("Einzeln (an = im Chat anzeigen)"));
				for (DropTable.BlazeDrop d : DropTable.DROPS) {
					if (d.chancePercentT4() >= 100) continue; // Derelict Ashe erscheint nie im Chat
					String chance = d.spawnPhase() ? "Spawnphase" : String.format(Locale.GERMANY, "%s %%", trim(d.chancePercentT4()));
					l.add(toggle(d.name(), chance, () -> ChatFilter.visible(d.name(), chat), v -> chat.showDrop.put(d.name(), v)));
				}
				l.add(toggle("Unbekannte Drops anzeigen", "Neue Drops, die noch nicht in der Liste stehen", () -> chat.showUnknownDrops, v -> chat.showUnknownDrops = v));
				l.add(toggle("Nur während Blaze-Quests filtern", "Drops anderer Inhalte nie ausblenden", () -> chat.dropsOnlyInBlazeContext, v -> chat.dropsOnlyInBlazeContext = v));
			}
			case 5 -> {
				l.add(header("Smoldering"));
				l.add(feature("E2", "Gummy-Timer", "Restzeit von Smoldering (Re-heated Gummy Polar Bear) in der Session-Anzeige"));
				l.add(feature("E15", "Warnung ohne Smoldering", "Hinweis beim Betreten von Smoldering Tomb / Stronghold ohne aktiven Effekt"));
				l.add(button("Gummy-Timer starten (60 min)", "Falls der Mod das Essen verpasst hat", () -> InfernoKit.GUMMY.add(InfernoKit.now(), InfernoKit.GUMMY_MS)));
				l.add(button("Gummy-Timer stoppen", "", InfernoKit.GUMMY::clear));
				l.add(header("Checkliste in der Spawnphase"));
				l.add(feature("E1", "Checkliste", "Zeigt im Spawn-Element rot, was fehlt: beide Dolch-Linien in der Hotbar, Smoldering, eigene Items"));
				l.add(feature("E5", "Miniboss-Alarm", "Kurzer Hinweis bei Miniboss-Spawn + Zähler im Spawn-Element"));
				l.add(input("Eigenes Item", "Teil des Namens reicht, z. B. „Wither Cloak“ – muss in der Hotbar sein", checklistInput));
				l.add(button("Zur Checkliste hinzufügen", checklistInput.text.isBlank() ? "" : "„" + checklistInput.text.strip() + "“", () -> {
					if (checklistInput.text.isBlank()) return;
					cfg.checklistItems.add(checklistInput.text.strip());
					checklistInput.text = "";
					focused = null;
				}));
				for (String it : List.copyOf(cfg.checklistItems)) {
					l.add(button("✘ " + it, "Klick entfernt den Eintrag", () -> cfg.checklistItems.remove(it)));
				}
			}
			case 6 -> {
				l.add(toggle("HUD anzeigen", "Alle Inferno-Kit-Anzeigen an/aus", () -> cfg.hudEnabled, v -> cfg.hudEnabled = v));
				l.add(cycle("Farben für gut/schlecht", "Für Farbenblindheit: Splits, Deltas, Warnungen", () -> Theme.PALETTES[Math.floorMod(cfg.palette, 3)], () -> {
					cfg.palette = (cfg.palette + 1) % 3;
					Theme.applyPalette(cfg.palette);
				}));
				l.add(feature("F11", "Knopf im Pausenmenü", "„Inferno Kit“ oben links im Esc-Menü öffnet dieses Menü"));
				l.add(header("Testen"));
				l.add(button("Warnung testen", "Zeigt „FIRE PITS!“ mit Ton – Menü schließen, um sie zu sehen", () -> {
					onClose();
					InfernoKit.alert("FIRE PITS!", 0xFFF87171, 2_000);
				}));
				l.add(button("Rare-Drop-Feier testen", "", () -> {
					onClose();
					InfernoKit.alert("HIGH CLASS ARCHFIEND DICE!", 0xFFFACC15, 3_500);
					InfernoKit.flash("nach 1.337 Bossen", 5_000);
				}));
				l.add(button("Kampf simulieren (T4, 4× schnell)", "Spielt einen ganzen Boss ab – zum Ausprobieren aller Anzeigen", () -> {
					onClose();
					dev.infernokit.mc.Simulation.start(Tier.IV, 4);
				}));
				l.add(button("HUD bearbeiten", "Panels verschieben und skalieren", () -> InfernoKitClient.open(new HudEditorScreen(this))));
				l.add(cycle("Hintergrund hinter Panels", "Minimal-Stil: aus. Sonst dunkle Fläche mit Deckkraft",
						() -> cfg.panelBackgroundAlpha == 0 ? "aus" : Math.round(cfg.panelBackgroundAlpha / 2.55) + " %",
						() -> cfg.panelBackgroundAlpha = cfg.panelBackgroundAlpha >= 200 ? 0 : cfg.panelBackgroundAlpha + 50));
				l.add(toggle("Deutsches Zahlenformat", "„1,2 Mio.“ statt „1.2M“", () -> cfg.germanNumbers, v -> cfg.germanNumbers = v));
				l.add(header("HUD-Elemente"));
				for (var e : InfernoConfig.HUD_ELEMENTS.entrySet()) {
					String id = e.getValue()[0];
					l.add(toggle(e.getValue()[1], "Verschieben, Größe, Farbe: im HUD-Editor", () -> cfg.feature(id), v -> cfg.features.put(id, v)));
				}
			}
			case 7 -> {
				l.add(feature("K1", "Preis im Tooltip", "Blaze-Drops: Wert pro Stück/Stapel, T4-Chance, Bosse seit letztem Drop"));
				l.add(feature("D2", "Profit-Tracker", "Wert der Drops − Questkosten; Preise von der Hypixel-Bazaar-API (alle 5 min)"));
				l.add(cycle("Verkaufsgebühr", "Wird vom Verkaufswert abgezogen", () -> String.format(Locale.GERMANY, "%.2f %%", cfg.sellTaxPercent),
						() -> cfg.sellTaxPercent = cfg.sellTaxPercent < 1 ? 1.25 : cfg.sellTaxPercent < 1.5 ? 2.0 : 0));
				l.add(toggle("Derelict Ashe schätzen", "Kommt nie im Chat – Ø Menge je Tier × Magic Find", () -> cfg.includeDerelict, v -> cfg.includeDerelict = v));
				l.add(text("Session-Profit: " + Fmt.shortNumber(InfernoKit.sessionProfit, cfg.germanNumbers)));
				long last = InfernoKit.PRICES.lastUpdateMillis();
				l.add(text("Preise: " + (last < 0 ? "noch nicht geladen" : InfernoKit.PRICES.known() + " Items, Stand vor "
						+ Fmt.timeShort(System.currentTimeMillis() - last)) + (InfernoKit.PRICES.lastError().isEmpty() ? "" : " · " + InfernoKit.PRICES.lastError())));
				l.add(button("Preise jetzt aktualisieren", "", () -> {
					InfernoKit.PRICES.start();
					java.util.concurrent.CompletableFuture.runAsync(InfernoKit.PRICES::refreshNow);
				}));
				l.add(button("Session-Profit zurücksetzen", "", () -> InfernoKit.sessionProfit = 0));
				addTierCompare(l, cfg);
				// D17: Session-Loot
				var rows = dev.infernokit.core.loot.SessionLoot.table(InfernoKit.SESSION.runs(), InfernoKit.PRICES::price, lootSort);
				l.add(header("Loot dieser Session"));
				l.add(cycle("Sortieren nach", "", () -> switch (lootSort) {
					case VALUE -> "Wert";
					case COUNT -> "Menge";
					case RARITY -> "Seltenheit";
				}, () -> lootSort = dev.infernokit.core.loot.SessionLoot.Sort.values()[(lootSort.ordinal() + 1) % 3]));
				if (rows.isEmpty()) l.add(text("Noch keine Drops in dieser Session."));
				for (var r : rows) {
					l.add(text(r.amount() + "× " + r.item() + (r.drops() > 1 && r.amount() != r.drops() ? "  (" + r.drops() + " Drops)" : "")
							+ (r.value() > 0 ? "   ·   " + Fmt.shortNumber(r.value(), cfg.germanNumbers) : "")));
				}
				if (!rows.isEmpty()) l.add(text("Summe: " + Fmt.shortNumber(dev.infernokit.core.loot.SessionLoot.total(rows), cfg.germanNumbers)
						+ "  (Preise wie im Profit-Tracker, ohne Gebühr)"));
			}
			case 8 -> {
				l.add(cycle("Tier", "Welche Runs angezeigt werden", () -> runTierFilter == 0 ? "alle" : "T" + runTierFilter,
						() -> runTierFilter = (runTierFilter + 1) % 5));
				var hist = InfernoKit.records().history;
				java.time.format.DateTimeFormatter df = java.time.format.DateTimeFormatter.ofPattern("dd.MM. HH:mm");
				int shown = 0;
				for (int i = hist.size() - 1; i >= 0 && shown < 40; i--) {
					var e = hist.get(i);
					int tn = Tier.parse(e.tier).map(t -> t.number).orElse(0);
					if (runTierFilter != 0 && tn != runTierFilter) continue;
					shown++;
					long total = e.segmentEnds != null && e.segmentEnds.length > 0 ? e.segmentEnds[e.segmentEnds.length - 1] : -1;
					String when = java.time.Instant.ofEpochMilli(e.dateMillis).atZone(java.time.ZoneId.systemDefault()).format(df);
					String res = "KILLED".equals(e.outcome) ? Fmt.time(total) : e.outcome.toLowerCase(Locale.ROOT);
					String desc = (e.wrongHits > 0 ? e.wrongHits + " falsche Treffer" : "keine falschen Treffer")
							+ (e.lag ? " · LAG" : "") + (e.profit != null ? " · " + Fmt.shortNumber(e.profit, cfg.germanNumbers) : "")
							+ (e.drops.isEmpty() ? "" : " · " + String.join(", ", e.drops));
					final long key = e.dateMillis;
					l.add(new Item(Kind.BUTTON, "T" + tn + "   " + res + "   ·   " + when, desc, null, null,
							() -> expandedRun = expandedRun == key ? -1 : key, () -> expandedRun == key ? "▾" : "▸"));
					if (expandedRun == key && tn > 0 && e.segmentEnds != null) {
						Tier t = Tier.fromNumber(tn).orElseThrow();
						long[] d = SplitRecords.durations(e.segmentEnds);
						long[] best = InfernoKit.records().forTier(t).bestSegments;
						for (int k = 0; k < t.segmentNames().size() && k < d.length; k++) {
							String vs = k < best.length && best[k] > 0 && d[k] >= 0 ? "   (Best " + Fmt.time(best[k]) + ", " + Fmt.delta(d[k] - best[k]) + ")" : "";
							l.add(text("      " + t.segmentNames().get(k) + ":  " + Fmt.time(d[k]) + vs));
						}
					}
				}
				if (shown == 0) l.add(text("Noch keine Runs" + (runTierFilter == 0 ? "." : " für T" + runTierFilter + ".")));
			}
			case 9 -> {
				l.add(feature("J1", "Carry-Bosse automatisch zählen", "Boss mit „<Kunde>'s SLAYER BOSS“ stirbt → +1 für den Kunden"));
				l.add(header("Kunde hinzufügen"));
				l.add(input("Name", "Minecraft-Name des Kunden", carryInput));
				l.add(cycle("Tier", "", () -> "T" + carryTier, () -> carryTier = carryTier % 4 + 1));
				l.add(cycle("Anzahl Bosse", "", () -> Integer.toString(carryCount), () -> {
					int i = 0;
					while (i < CARRY_COUNTS.length && CARRY_COUNTS[i] != carryCount) i++;
					carryCount = CARRY_COUNTS[(i + 1) % CARRY_COUNTS.length];
				}));
				l.add(cycle("Preis pro Boss", "", () -> Fmt.shortNumber(carryPrice, cfg.germanNumbers), () -> {
					int i = 0;
					while (i < CARRY_PRICES.length && CARRY_PRICES[i] != carryPrice) i++;
					carryPrice = CARRY_PRICES[(i + 1) % CARRY_PRICES.length];
				}));
				l.add(button("Hinzufügen", carryInput.text.isBlank() ? "Erst einen Namen eingeben" : carryInput.text + " · " + carryCount + "× T" + carryTier, () -> {
					if (carryInput.text.isBlank()) return;
					InfernoKit.CARRY.add(carryInput.text, carryTier, carryCount, carryPrice);
					InfernoKit.saveCarry();
					carryInput.text = "";
					focused = null;
				}));
				for (var c : InfernoKit.CARRY.customers) {
					l.add(header(c.name + "  ·  " + c.done + "/" + c.ordered + " T" + c.tier + (c.finished() ? "  ✔" : "")));
					l.add(text("Preis " + Fmt.shortNumber(c.pricePerBoss, cfg.germanNumbers) + " pro Boss  ·  bezahlt "
							+ Fmt.shortNumber(c.paid, cfg.germanNumbers) + "  ·  " + (c.owed() >= 0 ? "offen " : "Guthaben ")
							+ Fmt.shortNumber(Math.abs(c.owed()), cfg.germanNumbers)));
					l.add(button("+1 Boss erledigt", "Falls die automatische Zählung etwas verpasst hat", () -> {
						InfernoKit.CARRY.markKill(c.name, System.currentTimeMillis());
						InfernoKit.saveCarry();
					}));
					l.add(button("−1 Boss", "", () -> {
						InfernoKit.CARRY.undoKill(c.name);
						InfernoKit.saveCarry();
					}));
					l.add(button("Offenen Betrag als bezahlt markieren", "", () -> {
						if (c.owed() > 0) InfernoKit.CARRY.pay(c.name, c.owed());
						InfernoKit.saveCarry();
					}));
					l.add(button("Quittung kopieren", "Text in die Zwischenablage – senden machst du selbst",
							() -> Minecraft.getInstance().keyboardHandler.setClipboard(dev.infernokit.core.carry.CarryBook.receipt(c))));
					l.add(danger("Kunde entfernen", "", "carry-" + c.name, () -> {
						InfernoKit.CARRY.remove(c.name);
						InfernoKit.saveCarry();
					}));
				}
				if (InfernoKit.CARRY.customers.isEmpty()) l.add(text("Noch keine Kunden. Carry-Anzeige erscheint, sobald jemand eingetragen ist."));
			}
			default -> {
				l.add(header("Was der Mod darf"));
				l.add(text("Inferno Kit zeigt nur an, was das Spiel ohnehin zeigt, und führt eigene Statistik."));
				l.add(text("Er klickt nie, wechselt keine Items, sendet keine Befehle und verändert keine Pakete."));
				l.add(text("Hypixel erlaubt offiziell nur kosmetische Mods – SkyBlock-Hilfsmods laufen auf eigenes Risiko."));
				l.add(header("Hilfe"));
				l.add(text("Menü öffnen: Taste (Steuerung → Inferno Kit) oder /inferno"));
				l.add(text("Probleme? „Debug-Dump speichern“ in der Übersicht und die Datei weitergeben."));
			}
		}
		return l;
	}

	/** C2: Zeitverlust-Analyse je Tier (ab 3 erfolgreichen Runs). */
	private static void addAnalysis(List<Item> l, Tier t) {
		List<long[]> ends = new ArrayList<>();
		List<Integer> wrong = new ArrayList<>();
		for (var e : InfernoKit.records().history) {
			if (!"KILLED".equals(e.outcome) || !t.name().equals(e.tier) || e.partial || e.segmentEnds == null) continue;
			ends.add(e.segmentEnds);
			wrong.add(e.wrongHits);
		}
		if (ends.size() < 3) return;
		List<long[]> recent = ends.subList(Math.max(0, ends.size() - 20), ends.size());
		var r = dev.infernokit.core.stats.SplitAnalysis.analyze(t.segmentNames(), recent,
				wrong.subList(Math.max(0, wrong.size() - 20), wrong.size()));
		l.add(header("Analyse T" + t.number + " – letzte " + r.runs() + " Runs"));
		l.add(text("Ø " + Fmt.time(Math.round(r.meanTotalMs())) + "   ·   Best " + Fmt.time(r.bestTotalMs())
				+ (Double.isNaN(r.meanWrongHits()) ? "" : String.format(Locale.GERMANY, "   ·   Ø falsche Treffer %.1f", r.meanWrongHits()))));
		for (int i = 0; i < r.segments().size(); i++) {
			var seg = r.segments().get(i);
			if (seg.samples() == 0) continue;
			String lever = i == r.lever() ? "   ← größter Hebel (bis -" + Fmt.timeShort(Math.round(seg.potentialMs())) + ")" : "";
			l.add(text(seg.name() + ":  Ø " + Fmt.timeShort(Math.round(seg.meanMs())) + "  ·  Best " + Fmt.timeShort(seg.bestMs())
					+ "  ·  ±" + Math.round(seg.stdDevMs() / 1000) + "s" + lever));
		}
	}

	private Item input(String label, String desc, TextInput in) {
		Item it = new Item(Kind.INPUT, label, desc, null, null, () -> focused = in,
				() -> in.text.isEmpty() && focused != in ? "anklicken und tippen" : in.text + (focused == in ? "_" : ""));
		inputs.put(it, in);
		return it;
	}

	/** C25: Fail-Quote und Gründe je Tier. */
	private static void addFailAnalysis(List<Item> l) {
		var entries = InfernoKit.records().analyticsEntries();
		boolean any = false;
		for (Tier t : Tier.values()) {
			double rate = dev.infernokit.core.stats.RunAnalytics.failRate(entries, t.name());
			if (Double.isNaN(rate)) continue;
			if (!any) {
				l.add(header("Fail-Analyse"));
				any = true;
			}
			var reasons = dev.infernokit.core.stats.RunAnalytics.failReasons(entries, t.name());
			StringBuilder sb = new StringBuilder("T" + t.number + ":  " + Math.round(rate * 100) + " % nicht getötet");
			reasons.forEach((k, v) -> sb.append("  ·  ").append(k).append(" ").append(v));
			l.add(text(sb.toString()));
		}
	}

	/** K7 + D6: Was lohnt sich bei deinem Tempo? */
	private static void addTierCompare(List<Item> l, InfernoConfig cfg) {
		var rates = dev.infernokit.core.stats.RunAnalytics.tierRates(InfernoKit.records().analyticsEntries(), 20_000);
		double ev = dev.infernokit.core.stats.RunAnalytics.expectedRareValueT4(InfernoKit.PRICES::price);
		if (rates.isEmpty() && ev <= 0) return;
		l.add(header("Tier-Vergleich (deine Zeiten + 20 s fürs Neuholen)"));
		dev.infernokit.core.stats.RunAnalytics.TierRates bestXp = null, bestCoins = null;
		for (var r : rates) {
			l.add(text("T" + r.tier().number + ":  " + Fmt.shortNumber(r.xpPerHour(), cfg.germanNumbers) + " XP/h"
					+ (r.hasProfit() ? "  ·  " + Fmt.shortNumber(r.profitPerHour(), cfg.germanNumbers) + " Coins/h" : "")
					+ "  ·  Zyklus " + Fmt.timeShort(r.avgCycleMs()) + "  ·  " + r.kills() + " Kills"));
			if (r.kills() >= 3 && (bestXp == null || r.xpPerHour() > bestXp.xpPerHour())) bestXp = r;
			if (r.kills() >= 3 && r.hasProfit() && (bestCoins == null || r.profitPerHour() > bestCoins.profitPerHour())) bestCoins = r;
		}
		if (bestXp != null) {
			l.add(text("→ XP: T" + bestXp.tier().number + (bestCoins != null ? "   ·   Coins: T" + bestCoins.tier().number : "")));
		}
		if (ev > 0) {
			l.add(text("Erwartungswert seltene Drops pro T4-Boss: " + Fmt.shortNumber(ev, cfg.germanNumbers) + " (Chance × aktueller Preis)"));
		}
	}

	private static String tierNumber(String roman) {
		return Tier.parse(roman).map(t -> Integer.toString(t.number)).orElse("?");
	}

	/** D1: Trockenphasen aus der Run-Historie (nur getötete Bosse). */
	public static java.util.Map<String, dev.infernokit.core.loot.DropStats.ItemStat> dropStats() {
		List<List<String>> bosses = new ArrayList<>();
		for (var e : InfernoKit.records().history) {
			if (!"KILLED".equals(e.outcome)) continue;
			List<String> items = new ArrayList<>();
			for (String d : e.drops) {
				int x = d.indexOf("x ");
				items.add(x > 0 ? d.substring(x + 2) : d);
			}
			bosses.add(items);
		}
		return dev.infernokit.core.loot.DropStats.compute(bosses);
	}

	private static String trim(double v) {
		String s = String.format(Locale.GERMANY, "%.4f", v);
		while (s.contains(",") && (s.endsWith("0") || s.endsWith(","))) s = s.substring(0, s.length() - 1);
		return s;
	}

	private static Item header(String label) {
		return new Item(Kind.HEADER, label, "", null, null, null, null);
	}

	private static Item text(String label) {
		return new Item(Kind.TEXT, label, "", null, null, null, null);
	}

	private static Item toggle(String label, String desc, BooleanSupplier get, Consumer<Boolean> set) {
		return new Item(Kind.TOGGLE, label, desc, get, set, null, null);
	}

	private static Item feature(String id, String label, String desc) {
		InfernoConfig cfg = InfernoKit.config();
		return toggle(label, desc, () -> cfg.feature(id), v -> cfg.features.put(id, v));
	}

	private static Item group(ChatFilterSettings s, String key, String label, String desc) {
		return toggle(label, desc, () -> s.isHidden(key), v -> s.hide.put(key, v));
	}

	private static Item button(String label, String desc, Runnable action) {
		return new Item(Kind.BUTTON, label, desc, null, null, action, null);
	}

	private static Item cycle(String label, String desc, Supplier<String> value, Runnable next) {
		return new Item(Kind.CYCLE, label, desc, null, null, next, value);
	}

	private Item danger(String label, String desc, String key, Runnable action) {
		return new Item(Kind.BUTTON, label, desc, null, null, () -> {
			if (armed.equals(key) && System.currentTimeMillis() < armedUntil) {
				action.run();
				armed = "";
			} else {
				armed = key;
				armedUntil = System.currentTimeMillis() + 3_000;
			}
		}, () -> armed.equals(key) && System.currentTimeMillis() < armedUntil ? "Nochmal klicken" : "");
	}

	// ------------------------------------------------------------------ Zeichnen

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, width, height, Theme.BG_BASE);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		super.extractRenderState(g, mx, my, delta);
		hits.clear();
		Font font = Minecraft.getInstance().font;

		// Kopfzeile
		Ui.text(g, font, "INFERNO", 10, 9, 1, Theme.ACCENT, true);
		Ui.text(g, font, "KIT", 10 + font.width("INFERNO "), 9, 1, Theme.TEXT, true);
		int sx1 = width / 2 - 90, sx2 = width / 2 + 90;
		g.fill(sx1, 5, sx2, 21, searchFocused ? Theme.ACCENT : Theme.LINE);
		g.fill(sx1 + 1, 6, sx2 - 1, 20, Theme.BG_INPUT);
		String shown = search.isEmpty() && !searchFocused ? "Suchen …" : search + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
		Ui.text(g, font, shown, sx1 + 5, 9, 1, search.isEmpty() ? Theme.TEXT_3 : Theme.TEXT, false);
		hits.add(new Hit(sx1, 5, sx2, 21, () -> searchFocused = true));
		Ui.textRight(g, font, "ESC schließt", width - 10, 9, 1, Theme.TEXT_3);
		Ui.hair(g, 0, width, HEADER_H - 1, Theme.LINE);

		// Seitenleiste
		g.fill(0, HEADER_H, SIDEBAR_W, height, 0xFF0D0D0F);
		g.fill(SIDEBAR_W - 1, HEADER_H, SIDEBAR_W, height, Theme.LINE);
		int y = HEADER_H + 6;
		for (int i = 0; i < CATEGORIES.length; i++) {
			boolean active = i == category && search.isEmpty();
			boolean hover = Ui.inside(mx, my, 0, y, SIDEBAR_W - 1, y + 18);
			if (active || hover) g.fill(0, y, SIDEBAR_W - 1, y + 18, active ? Theme.BG_RAISED : Theme.BG_HOVER);
			if (active) g.fill(0, y, 2, y + 18, Theme.ACCENT);
			Ui.text(g, font, CATEGORIES[i], 10, y + 5, 1, active ? Theme.TEXT : Theme.TEXT_2, false);
			final int idx = i;
			hits.add(new Hit(0, y, SIDEBAR_W - 1, y + 18, () -> {
				category = idx;
				search = "";
				scroll = 0;
			}));
			y += 20;
		}

		// Inhalt
		List<Item> list = visibleItems();
		int cx1 = SIDEBAR_W + 12, cx2 = width - 12;
		int top = HEADER_H + 6;
		g.enableScissor(SIDEBAR_W, HEADER_H, width, height);
		int cy = top - (int) Math.round(scroll);
		for (Item it : list) {
			int h = it.kind == Kind.HEADER ? HEADER_ROW_H : it.kind == Kind.TEXT ? 13 : ROW_H;
			if (cy + h >= HEADER_H && cy <= height) drawItem(g, font, it, cx1, cy, cx2, h, mx, my);
			cy += h + (it.kind == Kind.HEADER || it.kind == Kind.TEXT ? 0 : 3);
		}
		g.disableScissor();
		contentHeight = cy + (int) Math.round(scroll) - top;
		if (list.isEmpty()) Ui.text(g, font, "Nichts gefunden.", cx1, top + 4, 1, Theme.TEXT_3, false);
	}

	private void drawItem(GuiGraphicsExtractor g, Font font, Item it, int x1, int y, int x2, int h, int mx, int my) {
		switch (it.kind) {
			case HEADER -> Ui.text(g, font, it.label.toUpperCase(Locale.ROOT), x1, y + 7, 1, Theme.TEXT_3, false);
			case TEXT -> Ui.text(g, font, it.label, x1, y + 2, 1, Theme.TEXT_2, false);
			default -> {
				boolean hover = Ui.inside(mx, my, x1, y, x2, y + h) && my > HEADER_H;
				Ui.pixelRect(g, x1, y, x2, y + h, hover ? Theme.BG_HOVER : Theme.BG_RAISED);
				Ui.text(g, font, it.label, x1 + 8, y + (it.desc.isEmpty() ? 9 : 4), 1, Theme.TEXT, false);
				if (!it.desc.isEmpty()) Ui.text(g, font, it.desc, x1 + 8, y + 15, 1, Theme.TEXT_3, false);
				if (it.kind == Kind.TOGGLE) {
					boolean on = it.get.getAsBoolean();
					int tx = x2 - 26, ty = y + h / 2 - 4;
					g.fill(tx, ty, tx + 16, ty + 8, on ? Theme.ACCENT_DIM : Theme.LINE_STRONG);
					g.fill(on ? tx + 9 : tx + 1, ty + 1, on ? tx + 15 : tx + 7, ty + 7, on ? Theme.ACCENT : Theme.TEXT_3);
					hits.add(new Hit(x1, y, x2, y + h, () -> it.set.accept(!it.get.getAsBoolean())));
				} else if (it.kind == Kind.INPUT) {
					int fx1 = x2 - 150, fx2 = x2 - 8;
					TextInput in = inputs.get(it);
					boolean f = in != null && in == focused;
					g.fill(fx1, y + 5, fx2, y + h - 5, f ? Theme.ACCENT : Theme.LINE);
					g.fill(fx1 + 1, y + 6, fx2 - 1, y + h - 6, Theme.BG_INPUT);
					Ui.text(g, font, it.value.get(), fx1 + 4, y + 9, 1, in == null || in.text.isEmpty() ? Theme.TEXT_3 : Theme.TEXT, false);
					hits.add(new Hit(x1, y, x2, y + h, it.action));
				} else if (it.kind == Kind.CYCLE) {
					Ui.textRight(g, font, it.value.get() + "  ›", x2 - 8, y + 9, 1, Theme.ACCENT);
					hits.add(new Hit(x1, y, x2, y + h, it.action));
				} else {
					String v = it.value != null ? it.value.get() : "";
					int vc = v.startsWith("Nochmal") ? Theme.BAD : Theme.TEXT_3;
					Ui.textRight(g, font, v.isEmpty() ? "›" : v, x2 - 8, y + 9, 1, vc);
					hits.add(new Hit(x1, y, x2, y + h, it.action));
				}
			}
		}
	}

	private List<Item> visibleItems() {
		inputs.clear();
		if (search.isEmpty()) return items(category);
		String q = search.toLowerCase(Locale.ROOT);
		List<Item> out = new ArrayList<>();
		for (int c = 0; c < CATEGORIES.length; c++) {
			for (Item it : items(c)) {
				if (it.kind == Kind.HEADER || it.kind == Kind.TEXT) continue;
				if (it.label.toLowerCase(Locale.ROOT).contains(q) || it.desc.toLowerCase(Locale.ROOT).contains(q)) out.add(it);
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ Eingaben

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		searchFocused = false;
		focused = null;
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (Ui.inside(mx, my, h.x1, h.y1, h.x2, h.y2) && (my > HEADER_H || h.y2 <= HEADER_H)) {
				h.action.run();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		int visible = height - HEADER_H - 12;
		scroll = Math.max(0, Math.min(Math.max(0, contentHeight - visible), scroll - v * 24));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (focused != null) {
			int key = event.key();
			if (key == 259 && !focused.text.isEmpty()) {
				focused.text = focused.text.substring(0, focused.text.length() - 1);
				return true;
			}
			if (key == 257 || key == 335 || key == 256) {
				focused = null;
				return true;
			}
		}
		if (searchFocused) {
			int key = event.key();
			if (key == 259 && !search.isEmpty()) { // Backspace
				search = search.substring(0, search.length() - 1);
				return true;
			}
			if (key == 257 || key == 335) { // Enter
				searchFocused = false;
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (focused != null) {
			String c = event.codepointAsString();
			if (focused.text.length() < focused.max && c.matches(focused.allowed)) focused.text += c;
			return true;
		}
		if (searchFocused && search.length() < 40) {
			search += event.codepointAsString();
			scroll = 0;
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public void onClose() {
		ConfigManager.saveConfig(InfernoKit.config());
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
