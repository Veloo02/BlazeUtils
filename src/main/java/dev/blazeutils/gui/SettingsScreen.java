package dev.blazeutils.gui;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.BlazeUtilsClient;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.core.chat.ChatFilter;
import dev.blazeutils.core.chat.ChatFilterSettings;
import dev.blazeutils.core.chat.ChatFilterSettings.Keys;
import dev.blazeutils.core.loot.DropTable;
import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.splits.SplitRecords;
import dev.blazeutils.core.text.Fmt;
import dev.blazeutils.hud.Theme;
import dev.blazeutils.hud.Ui;
import dev.blazeutils.mc.DumpWriter;
import dev.blazeutils.mc.Simulation;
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

	private enum Kind { HEADER, FOLD, TOGGLE, BUTTON, CYCLE, TEXT, INPUT }

	private record Item(Kind kind, String label, String desc, BooleanSupplier get, Consumer<Boolean> set,
						Runnable action, Supplier<String> value) {
	}

	private record Hit(int x1, int y1, int x2, int y2, Runnable action) {
	}

	/** D5: Bosse für den Chance-Rechner. */
	private static final int[] CHANCE_BOSSES = {10, 50, 100, 250, 500, 1000};
	private static int chanceIdx = 2;
	/** M3: Tier-Filter im Lexikon (0 = alle). */
	private static int lexiconTier = 4;
	/** M4: gewähltes Tier im Tier-Guide. */
	private static int guideTier = 4;
	/** Alte Bereichs-Nummern (vor dem Umbau), nur noch intern für die Inhalte. */
	private static final int OLD_OVERVIEW = 0, OLD_FIGHT = 1, OLD_SPLITS = 2, OLD_CHAT = 3, OLD_DROPS = 4, OLD_PREP = 5, OLD_UI = 6,
			OLD_PROFIT = 7, OLD_RUNS = 8, OLD_CARRY = 9, OLD_HELP = 10;

	/** Hauptseiten links, je Seite optionale Unter-Tabs oben. */
	private static final String[] PAGES = {"Kampf", "Spawn", "Chat", "Statistik", "Einstellungen", "Extras"};
	private static final String[] PAGE_ICONS = {"⚔", "⌛", "✉", "☰", "⚙", "★"};
	private static final String[][] TABS = {
			{},
			{},
			{"Meldungen", "Drops"},
			{"Überblick", "Splits & Session", "Profit", "Runs"},
			{"Allgemein", "Töne", "HUD", "Diagnose", "Regeln & Hilfe"},
			{"Training", "Carry"},
	};
	public static final int PAGE_KAMPF = 0, PAGE_SPAWN = 1, PAGE_CHAT = 2, PAGE_STATS = 3, PAGE_SETTINGS = 4, PAGE_EXTRAS = 5;

	private int category;
	private int tab;
	/** Aufgeklappte „Mehr …“-Bereiche (Schlüssel: Seite/Tab/Titel), bleiben für die Spielsitzung gemerkt. */
	private static final java.util.Set<String> EXPANDED = new java.util.HashSet<>();
	/** Beschreibung der Zeile unter der Maus (unten eingeblendet, falls abgeschnitten). */
	private String hoveredDesc;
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

	private dev.blazeutils.core.loot.SessionLoot.Sort lootSort = dev.blazeutils.core.loot.SessionLoot.Sort.VALUE;
	private final TextInput carryInput = new TextInput(16, "[A-Za-z0-9_]");
	private final TextInput checklistInput = new TextInput(32, "[^§]");
	/** E8: Wunsch-Pet (einmal aus der Config vorbelegt). */
	private boolean petInputTouched;
	private final TextInput petInput = new TextInput(32, "[^§]");
	/** E10: Merkzettel. */
	private final TextInput questNoteInput = new TextInput(48, "[^§]");
	private boolean questNoteTouched;
	/** R2: Testfeld für Muster. */
	private final TextInput patternInput = new TextInput(120, "[^§]");
	private final TextInput noteInput = new TextInput(80, "[^§]");
	/** Q6: Discord-Webhook-Adresse. */
	private final TextInput webhookInput = new TextInput(200, "[^§ ]");
	private boolean webhookTouched;
	/** J7: Kunden-Notiz, E14: eigener Checklisten-Punkt. */
	private final TextInput carryNoteInput = new TextInput(40, "[^§]");
	private final TextInput ownCheckInput = new TextInput(40, "[^§]");
	/** G12: neue eigene Filterregel. */
	private final TextInput customRuleInput = new TextInput(120, "[^§]");
	/** G9: neues Schlüsselwort. */
	private final TextInput highlightInput = new TextInput(30, "[^§]");
	private int quoteTier = 4;
	/** K5: Auswahl im Preis-Alarm. */
	private int alertItem;
	private int alertStep = 3;
	private int quoteCount = 10;
	/** C22: Setup-Tag. */
	private final TextInput tagInput = new TextInput(20, "[^§]");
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
		super(Component.literal("BlazeUtils"));
	}

	public SettingsScreen(int page) {
		this(page, 0);
	}

	public SettingsScreen(int page, int tab) {
		this();
		this.category = Math.max(0, Math.min(PAGES.length - 1, page));
		this.tab = Math.max(0, Math.min(Math.max(0, TABS[this.category].length - 1), tab));
	}

	// ------------------------------------------------------------------ Seiten (neuer Aufbau)

	/** Inhalt einer Seite/eines Tabs: Wichtiges oben, Seltenes unter „Mehr …“ eingeklappt. */
	private List<Item> items(int page, int t) {
		BlazeConfig cfg = BlazeUtils.config();
		List<Item> l = new ArrayList<>();
		String key = page + "/" + t + "/";
		switch (page) {
			case PAGE_KAMPF -> {
				List<Item> f = legacy(OLD_FIGHT);
				l.add(header("Anzeigen"));
				l.addAll(pick(f, "Attunement groß + Vorschau", "Boss-HP & Phase", "Dämonen-Panel", "Dolch-Hinweis", "Fire-Pillar-Countdown"));
				l.add(more("Mehr Anzeigen"));
				l.addAll(pick(f, "Hotbar-Markierung", "Statuszeile", "Boss-Kompaktzeile", "Säulen-Trefferbalken"));
				l.add(header("Warnungen"));
				l.addAll(pick(f, "Fire-Pits-Warnung", "Phasenwechsel-Banner", "Wenig Leben", "Grenze für „Wenig Leben“"));
				l.add(more("Mehr Warnungen"));
				l.addAll(pick(f, "Rare-Drop-Feier", "Inventar voll", "Fadenkreuz-Markierung", "Bildschirmrand-Puls"));
				l.addAll(section(f, "Boss-Panel"));
				l.addAll(section(f, "Kampf-Helfer"));
				return folds(l, key, "Boss-Panel", "Kampf-Helfer");
			}
			case PAGE_SPAWN -> {
				List<Item> f = legacy(OLD_FIGHT);
				l.add(header("Anzeigen"));
				l.addAll(pick(f, "Boss gleich da", "Spawn-Zwischenzeiten", "Mob-Zähler"));
				l.add(more("Mehr Anzeigen"));
				l.addAll(pick(f, "Spawn-Kompaktbalken", "Kill-Combo", "Spawn-Tempo-Trend", "„Miniboss möglich“", "Gebiets-Vergleich"));
				List<Item> prep = legacy(OLD_PREP);
				l.addAll(moreAfter(prep, "Warnung ohne Smoldering", "Mehr Vorbereitung"));
				return folds(l, key, "Eigene Checkliste");
			}
			case PAGE_CHAT -> {
				if (t == 0) return folds(legacy(OLD_CHAT), key, "Vorschau", "Optionen", "Eigene Regeln");
				return folds(legacy(OLD_DROPS), key, "Chance auf");
			}
			case PAGE_STATS -> {
				switch (t) {
					case 0 -> {
						List<Item> o = legacy(OLD_OVERVIEW);
						l.addAll(intro(o));
						for (String h : new String[]{"Aktuelle Session", "Bestzeiten", "Letzte Runs", "Statistik (alle", "Seit Installation", "Wann du",
								"Drops pro 100", "Drop-Chronik", "Jahresrückblick", "Trockenphasen", "Erfolge"}) l.addAll(section(o, h));
						return folds(l, key, "Statistik (alle", "Seit Installation", "Wann du", "Drops pro 100", "Drop-Chronik", "Jahresrückblick",
								"Trockenphasen", "Erfolge");
					}
					case 1 -> {
						List<Item> sp = legacy(OLD_SPLITS);
						sp = moreAfter(sp, "Layout", "Mehr Splits-Optionen");
						sp = moreAfter(sp, "Slayer-Level", "Mehr Session-Optionen");
						return folds(sp, key, "Analyse", "Fail-Analyse", "Sessions", "Ziele", "Sicherung", "Bestzeiten zurücksetzen");
					}
					case 2 -> {
						List<Item> pr = legacy(OLD_PROFIT);
						pr = moreAfter(pr, "Profit-Tracker", "Mehr Profit-Optionen");
						return folds(pr, key, "Watchlist-Items", "Tier-Vergleich", "Loot dieser Session");
					}
					default -> {
						return folds(legacy(OLD_RUNS), key, "Setups", "Top 10", "Auswertungen an/aus");
					}
				}
			}
			case PAGE_SETTINGS -> {
				switch (t) {
					case 1 -> {
						addSounds(l, cfg, legacy(OLD_FIGHT));
						return folds(l, key);
					}
					case 0 -> {
						ChatFilterSettings chat = cfg.chat;
						List<Item> ui = legacy(OLD_UI);
						List<Item> f = legacy(OLD_FIGHT);
						l.add(header("Schnellschalter"));
						l.add(toggle("HUD anzeigen", "Alle BlazeUtils-Anzeigen an/aus", () -> cfg.hudEnabled, v -> cfg.hudEnabled = v));
						l.add(toggle("Chat-Filter", "Slayer-Meldungen und häufige Drops ausblenden", () -> chat.enabled, v -> chat.enabled = v));
						l.addAll(pick(f, "Töne"));
						l.add(button("Töne anpassen …", "Ton, Tonhöhe und Lautstärke je Ereignis, lustige Vorlagen", () -> {
							tab = 1;
							scroll = 0;
						}));
						l.add(header("Darstellung"));
						l.addAll(pick(ui, "Farben für gut/schlecht", "Deutsches Zahlenformat", "Knopf im Pausenmenü", "Start-Meldung auf SkyBlock"));
						l.add(more("Barrierefreiheit"));
						l.addAll(pick(ui, "Großschrift", "Hoher Kontrast", "Animationen reduzieren", "Untertitel für Töne"));
						l.addAll(section(ui, "Profil"));
						l.addAll(section(ui, "Fokus-Modus"));
						l.addAll(section(ui, "Discord"));
						return folds(l, key, "Fokus-Modus", "Discord");
					}
					case 2 -> {
						List<Item> ui = legacy(OLD_UI);
						l.add(header("HUD"));
						l.add(button("HUD bearbeiten", "Elemente verschieben (ziehen), Größe (Mausrad), Farbe, an/aus", () -> BlazeUtilsClient.open(new HudEditorScreen(this))));
						l.addAll(pick(ui, "Layout-Vorlage", "Hintergrund hinter Panels"));
						l.add(button("Alle HUD-Elemente aus", "Danach einzeln einschalten, was du willst", () -> {
							for (var e : BlazeConfig.HUD_ELEMENTS.values()) cfg.features.put(e[0], false);
						}));
						l.add(header("Farben"));
						var themeNames = new ArrayList<>(Theme.PRESETS.keySet());
						Item themeItem = cycle("Farb-Vorlage", "Standard · SkyHanni-Stil · Eis · Lila · Smaragd · Inferno · Klassisch – Rechtsklick = zurück",
								() -> cfg.hudColorPreset, () -> stepTheme(cfg, themeNames, 1));
						ALT.put(themeItem, () -> stepTheme(cfg, themeNames, -1));
						l.add(themeItem);
						for (String[] c : Theme.CUSTOM) {
							String ck = c[0];
							Item ci = button(c[1], "Klick öffnet den Farbwähler", () -> BlazeUtilsClient.open(new ColorPickerScreen(this, c[1],
									Theme.current(ck), Theme.defaultColor(ck), col -> {
								cfg.hudColors.put(ck, col);
								cfg.hudColorPreset = "Eigene";
								BlazeUtils.applyTheme();
							}).withContrastAgainst("panel".equals(ck) ? Theme.TEXT : 0xFF000000 | Theme.PANEL_RGB)));
							SWATCH.put(ci, Theme.current(ck));
							l.add(ci);
						}
						l.add(button("Alle Farben zurücksetzen", "Zurück zu Orange/Dunkel", () -> {
							cfg.hudColors.clear();
							cfg.hudColorPreset = "Standard";
							BlazeUtils.applyTheme();
						}));
						l.addAll(section(ui, "HUD-Elemente"));
						l.add(header("Ausprobieren (ohne Boss)"));
						l.addAll(pick(ui, "Alle Anzeigen 10 s zeigen (Demo)", "Kampf simulieren (T4, 4× schnell)"));
						l.add(more("Mehr Tests"));
						l.addAll(pick(ui, "Warnung testen", "Rare-Drop-Feier testen"));
						return folds(l, key);
					}
					case 3 -> {
						addDiagnosis(l);
						List<Item> h = legacy(OLD_HELP);
						l.addAll(section(h, "Fehlersuche"));
						l.addAll(section(h, "Letzte Warnungen"));
						l.addAll(section(h, "Muster-Tester"));
						return folds(l, key, "Letzte Warnungen", "Muster-Tester");
					}
					default -> {
						List<Item> h = legacy(OLD_HELP);
						l.add(header("Was ist neu (" + CHANGES.size() + " Punkte)"));
						for (String c : CHANGES) l.add(text("• " + c));
						for (String s : new String[]{"Hilfe", "Was der Mod darf", "Andere Mods", "Warum ist das erlaubt?"}) l.addAll(section(h, s));
						return folds(l, key, "Was ist neu", "Warum ist das erlaubt?");
					}
				}
			}
			default -> {
				if (t == 0) {
					List<Item> h = legacy(OLD_HELP);
					for (String s : new String[]{"Training", "Mechanik-Lexikon", "Tier-Guide", "Glossar"}) l.addAll(section(h, s));
					return folds(l, key, "Mechanik-Lexikon", "Tier-Guide", "Glossar");
				}
				List<Item> c = legacy(OLD_CARRY);
				c = moreAfter(c, "Carry-Bosse automatisch zählen", "Mehr Carry-Funktionen");
				return folds(c, key, "Carry-Einnahmen", "Preisrechner");
			}
		}
	}

	/** Farbfeld rechts neben einer Zeile (Farb-Einstellungen). */
	/** Neuigkeiten mit Fundort (Einstellungen › Regeln & Hilfe). Bei neuen Punkten {@link #CHANGES_ID} erhöhen. */
	public static final int CHANGES_ID = 5;
	public static final List<String> CHANGES = List.of(
			"Chat: gleiche Zeilen stapeln (×2), Drop-Zeilen kürzen, Schlüsselwörter markieren – alles Standard aus (Chat › Filter)",
			"Mob-Coins: Verkäufe, Bank und Trades zählen nicht mehr mit",
			"Profit: Preise alle 15 s (Bazaar Sell Offer / Lowest BIN), Session-Profit + Profit/h immer mit aktuellen Preisen",
			"Farben: alle HUD-Farben frei per Farbwähler, Farb-Vorlagen (Einstellungen › HUD › Farben)",
			"Töne: je Ereignis Ton, Tonhöhe, Lautstärke + lustige Vorlagen (Einstellungen › Töne)",
			"Poison-Timer „ᛤ 14s“ im Boss-Panel (Kampf)",
			"Ziel-Anzeige: Name, HP, Attunement des Mobs unter dem Fadenkreuz (HUD-Element)",
			"Zeitlimit-Warnung mit nötigen DPS, PB-Tempo (HUD-Element), Boss-HP auch in Prozent (Kampf)",
			"Hotbar-Rahmen um den passenden Dolch, auch in der Dämonenphase (Kampf)",
			"RNG-Meter: Fortschritt + Bosse bis Garantie, Planer, RNG-Wert/h (Statistik › Profit)",
			"Verkaufsplan, beste Verkaufsart im Tooltip, Inventarwert, Preis-Watchlist, Profit-Meilensteine (Statistik › Profit)",
			"Mob-Coins und Aatrox-Rabatt in der Session (Statistik › Profit)",
			"Dolch-Stufen, Pet-Erinnerung, Merkzettel beim Quest-Start, Falsche-Mobs-Hinweis (Spawn › Mehr Vorbereitung)",
			"Gebiets-Vergleich der Spawnzeiten (Spawn), Vergleich nach Ausrüstung (Statistik › Runs, Tier wählen)",
			"Seltenheitsfarben in Drop-Listen, Drop-Screenshot (Standard aus)",
			"Simulation zählt nicht mehr für Bestzeiten und Statistik",
			"Dämonen-Countdown „Dämonen bei 100M (4s)“ im Boss-Panel (Kampf)",
			"Kill-Zeit-Verteilung mit Median und 90-%-Wert (Statistik › Runs, Tier wählen)",
			"RNG-Meter: geschätzte Spielzeit bis zur Garantie (Statistik › Profit)",
			"Verkaufs-Erinnerung ab einstellbarem Inventarwert (Statistik › Profit)",
			"Fehler-Trend: falsche Treffer der letzten 20 Kills (Statistik › Runs, Tier wählen)",
			"Müdigkeits-Hinweis, wenn deine letzten Kills deutlich langsamer werden (Statistik › Runs)",
			"Poison-Erinnerung 3 s vor Ablauf (Kampf › Boss-Panel, Standard aus)",
			"Ausrüstungs-Regeln „Name | Lore“ in der Checkliste (Spawn › Mehr Vorbereitung)",
			"Tier-Guide: Ablauf, Gefahren, Vorbereitung, typische Fehler je Tier (Extras)",
			"Mayor-Badge „XP ×1,25“ im Session-Panel (Statistik › Splits & Session)",
			"Suche findet auch Kürzel wie „B41“ (Suchfeld oben)",
			"Farbwähler zeigt die Lesbarkeit (Kontrast zum Panel)",
			"Discord-Webhook für PB und seltene Drops, Standard aus (Einstellungen › Allgemein › Discord)",
			"Eigene Chat-Filterregeln per regulärem Ausdruck (Chat › Eigene Regeln)",
			"Preis-Schnellcheck: /blazeutils price archfiend",
			"Profit-Anteile je Drop (Statistik › Profit)",
			"Konstanz deiner Kill-Zeiten (Statistik › Runs, Tier wählen)");

	private static final java.util.Map<Item, Integer> SWATCH = new java.util.IdentityHashMap<>();
	/** D13: Textzeilen mit eigener Farbe (Seltenheit). */
	private static final java.util.Map<Item, Integer> TEXT_COLOR = new java.util.IdentityHashMap<>();

	private static void stepTheme(BlazeConfig cfg, List<String> names, int dir) {
		int i = names.indexOf(cfg.hudColorPreset);
		String next = names.get(i < 0 ? 0 : Math.floorMod(i + dir, names.size()));
		cfg.hudColors.clear();
		cfg.hudColors.putAll(Theme.PRESETS.get(next));
		cfg.hudColorPreset = next;
		BlazeUtils.applyTheme();
	}

	/** Gewähltes Ereignis auf der Töne-Seite. */
	private static int soundEvent;
	private final TextInput soundIdInput = new TextInput(80, "[A-Za-z0-9_.:/ -]");
	/** Rechtsklick-Aktion (zurückblättern) für Auswahl-Zeilen. */
	private static final java.util.Map<Item, Runnable> ALT = new java.util.IdentityHashMap<>();
	private final List<Hit> altHits = new ArrayList<>();

	/** Töne frei einstellen: Vorlage, dann je Ereignis Ton, Tonhöhe, Lautstärke; eigene Ton-ID möglich. */
	private void addSounds(List<Item> l, BlazeConfig cfg, List<Item> fight) {
		l.add(header("Töne"));
		l.addAll(pick(fight, "Töne", "Lautstärke"));
		var presets = new ArrayList<>(dev.blazeutils.core.sound.SoundBoard.PRESETS.keySet());
		Runnable presetNext = () -> stepPreset(cfg, presets, 1);
		Item preset = cycle("Vorlage", "Standard · Dezent · Arcade · Lustig · Chaos · Bauernhof · Episch – Rechtsklick = zurück",
				() -> cfg.soundPreset, presetNext);
		ALT.put(preset, () -> stepPreset(cfg, presets, -1));
		l.add(preset);
		l.add(button("Alle Töne der Vorlage anhören", "Warnung, Hinweis, seltener Drop, Ticken, Attunement nacheinander", () -> {
			var ev = dev.blazeutils.core.sound.SoundBoard.Event.values();
			for (int i = 0; i < ev.length; i++) {
				String k = ev[i].key;
				dev.blazeutils.BlazeUtils.later(i * 600L, () -> dev.blazeutils.mc.Sounds.preview(k));
			}
		}));

		var events = dev.blazeutils.core.sound.SoundBoard.Event.values();
		var ev = events[Math.floorMod(soundEvent, events.length)];
		String k = ev.key;
		l.add(header("Einzeln anpassen"));
		Item evItem = cycle("Ereignis", "Welcher Ton bearbeitet wird – Rechtsklick = zurück", () -> ev.label, () -> soundEvent = (soundEvent + 1) % events.length);
		ALT.put(evItem, () -> soundEvent = Math.floorMod(soundEvent - 1, events.length));
		l.add(evItem);
		Item sound = cycle("Ton", "Klick = nächster, Rechtsklick = vorheriger – spielt sofort zur Probe",
				() -> dev.blazeutils.core.sound.SoundBoard.nameOf(dev.blazeutils.mc.Sounds.id(cfg, k)), () -> stepSound(cfg, k, 1));
		ALT.put(sound, () -> stepSound(cfg, k, -1));
		l.add(sound);
		Item pitch = cycle("Tonhöhe", "0,5 = tief · 2,0 = hoch", () -> String.format(java.util.Locale.GERMANY, "%.1f", cfg.soundPitch.getOrDefault(k, 1.0f)), () -> {
			cfg.soundPitch.put(k, dev.blazeutils.core.sound.SoundBoard.stepPitch(cfg.soundPitch.getOrDefault(k, 1.0f), 1));
			changed(cfg, k);
		});
		ALT.put(pitch, () -> {
			cfg.soundPitch.put(k, dev.blazeutils.core.sound.SoundBoard.stepPitch(cfg.soundPitch.getOrDefault(k, 1.0f), -1));
			changed(cfg, k);
		});
		l.add(pitch);
		Item vol = cycle("Lautstärke dieses Tons", "Zusätzlich zur Gesamt-Lautstärke", () -> Math.round(cfg.soundVolumes.getOrDefault(k, 1.0f) * 100) + " %", () -> {
			cfg.soundVolumes.put(k, dev.blazeutils.core.sound.SoundBoard.stepVolume(cfg.soundVolumes.getOrDefault(k, 1.0f), 1));
			changed(cfg, k);
		});
		ALT.put(vol, () -> {
			cfg.soundVolumes.put(k, dev.blazeutils.core.sound.SoundBoard.stepVolume(cfg.soundVolumes.getOrDefault(k, 1.0f), -1));
			changed(cfg, k);
		});
		l.add(vol);
		l.add(button("▶ Anhören", ev.label, () -> dev.blazeutils.mc.Sounds.preview(k)));
		l.add(header("Eigener Ton"));
		l.add(text("Jeder Minecraft-Ton geht, z. B. entity.cat.ambient oder block.note_block.banjo (Liste: Minecraft-Wiki „Sounds.json“)."));
		l.add(input("Ton-ID", "Strg+V zum Einfügen", soundIdInput));
		String typed = dev.blazeutils.core.sound.SoundBoard.normalize(soundIdInput.text);
		boolean valid = !typed.isEmpty() && dev.blazeutils.core.sound.SoundBoard.validId(typed);
		l.add(button("Für „" + ev.label + "“ übernehmen", soundIdInput.text.isBlank() ? "Erst eine ID eingeben" : valid ? typed : "Ungültige ID (nur a–z, 0–9, _ . / :)", () -> {
			if (!valid) return;
			cfg.soundIds.put(k, typed);
			cfg.soundPreset = "Eigene";
			dev.blazeutils.mc.Sounds.preview(k);
		}));
	}

	private static void stepPreset(BlazeConfig cfg, List<String> presets, int dir) {
		int i = presets.indexOf(cfg.soundPreset);
		String next = presets.get(i < 0 ? 0 : Math.floorMod(i + dir, presets.size()));
		dev.blazeutils.core.sound.SoundBoard.apply(next, cfg.soundIds, cfg.soundPitch, cfg.soundVolumes);
		cfg.soundPreset = next;
		dev.blazeutils.mc.Sounds.preview("warn");
	}

	private static void stepSound(BlazeConfig cfg, String k, int dir) {
		var next = dev.blazeutils.core.sound.SoundBoard.step(dev.blazeutils.mc.Sounds.id(cfg, k), dir);
		cfg.soundIds.put(k, next.id());
		changed(cfg, k);
	}

	private static void changed(BlazeConfig cfg, String k) {
		cfg.soundPreset = "Eigene";
		dev.blazeutils.mc.Sounds.preview(k);
	}

	/** „Was sieht die Mod?“ – live, damit man ohne Dump sieht, warum ein HUD fehlt. */
	private static void addDiagnosis(List<Item> l) {
		Minecraft mc = Minecraft.getInstance();
		l.add(header("Was sieht die Mod gerade?"));
		if (mc.level == null) {
			l.add(text("Keine Welt geladen."));
			return;
		}
		String title = dev.blazeutils.mc.SidebarReader.title(mc);
		List<String> lines = dev.blazeutils.mc.SidebarReader.rawLines(mc);
		boolean sb = dev.blazeutils.mc.SidebarReader.onSkyBlock(mc);
		var info = dev.blazeutils.core.parse.SidebarParser.parse(lines);
		BlazeConfig cfg = BlazeUtils.config();
		l.add(text(ok(sb) + " SkyBlock erkannt" + (title.isBlank() ? "  (keine Sidebar)" : "  (Titel: „" + dev.blazeutils.core.text.Text.clean(title) + "“)")));
		l.add(text(ok(cfg.hudEnabled) + " HUD eingeschaltet"));
		int on = 0, all = 0;
		for (var e : BlazeConfig.HUD_ELEMENTS.values()) {
			if (BlazeConfig.ALWAYS_ON.contains(e[0])) continue;
			all++;
			if (cfg.feature(e[0])) on++;
		}
		l.add(text(ok(on > 0) + " Anzeigen an: " + on + " von " + all + (on == 0 ? "  → Einstellungen › HUD" : "")));
		l.add(text("   Hinweis: Kampf-Anzeigen erscheinen erst mit aktiver Blaze-Quest (Sidebar „Slayer Quest“)."));
		l.add(text(ok(info.bossName().isPresent()) + " Slayer-Quest in der Sidebar"
				+ info.bossName().map(b -> ": " + b + info.tier().map(x -> " T" + x.number).orElse("")).orElse("")));
		if (info.bossName().isPresent()) {
			l.add(text(ok(info.isBlazeQuest()) + " Blaze-Quest  ·  Zustand: " + switch (info.state()) {
				case SPAWNING -> "Spawnphase" + (info.xpMax() > 0 ? " " + info.xpCurrent() + "/" + info.xpMax() : "");
				case BOSS -> "Boss lebt";
				case SLAIN -> "Boss besiegt";
				case UNKNOWN -> "unbekannt (Zeile unter dem Boss nicht erkannt)";
				default -> "–";
			}));
		}
		var run = BlazeUtils.TRACKER.current();
		l.add(text(ok(run != null) + " Tracker: " + BlazeUtils.TRACKER.state() + (run == null ? "  (startet mit der Blaze-Quest)" : "")));
		l.add(text("Gebiet: " + info.area().orElse("–") + "   ·   Sidebar-Zeilen: " + lines.size()));
		l.add(more("Sidebar-Zeilen (bereinigt)"));
		for (String line : lines) {
			String c = dev.blazeutils.core.text.Text.clean(line);
			if (!c.isEmpty()) l.add(text("   " + c));
		}
		l.add(header("Für Fehlerberichte"));
		l.add(button("Debug-Dump speichern", "Sidebar, Namensschilder, Chat → config/blazeutils/dumps/ (am besten während einer Blaze-Quest)", () -> {
			var file = DumpWriter.write(Minecraft.getInstance());
			BlazeUtils.flash(file != null ? "Dump gespeichert" : "Dump fehlgeschlagen", 3_000);
		}));
		l.add(button("Diagnose kopieren", "Versionen, aktive Features, andere Mods, letzte Fehler → Zwischenablage (ohne Spielername)", () -> {
			Minecraft.getInstance().keyboardHandler.setClipboard(BlazeUtils.diagnoseText());
			BlazeUtils.flash("Diagnose kopiert", 3_000);
		}));
	}

	private static String ok(boolean b) {
		return b ? "✔" : "✘";
	}

	/** Einklappbarer Bereich; alles bis zur nächsten Überschrift gehört dazu. */
	private static Item more(String label) {
		return new Item(Kind.FOLD, label, "", null, null, null, null);
	}

	/** Items vor der ersten Überschrift. */
	private static List<Item> intro(List<Item> src) {
		List<Item> out = new ArrayList<>();
		for (Item it : src) {
			if (it.kind == Kind.HEADER || it.kind == Kind.FOLD) break;
			out.add(it);
		}
		return out;
	}

	/** Überschrift (Anfang passt) samt Inhalt bis zur nächsten Überschrift, leer wenn nicht vorhanden. */
	private static List<Item> section(List<Item> src, String headerPrefix) {
		List<Item> out = new ArrayList<>();
		boolean in = false;
		for (Item it : src) {
			if (it.kind == Kind.HEADER) {
				if (in) break;
				in = it.label.startsWith(headerPrefix);
			}
			if (in) out.add(it);
		}
		return out;
	}

	/** Einzelne Bedien-Zeilen nach Namen, in der angegebenen Reihenfolge. */
	private static List<Item> pick(List<Item> src, String... labels) {
		List<Item> out = new ArrayList<>();
		for (String label : labels) {
			for (Item it : src) {
				if (it.kind != Kind.HEADER && it.kind != Kind.TEXT && it.label.equals(label)) {
					out.add(it);
					break;
				}
			}
		}
		return out;
	}

	/** Fügt nach der Zeile {@code label} ein „Mehr …“ ein: der Rest dieses Abschnitts ist eingeklappt. */
	private static List<Item> moreAfter(List<Item> src, String label, String moreLabel) {
		List<Item> out = new ArrayList<>(src.size() + 1);
		boolean done = false;
		for (int i = 0; i < src.size(); i++) {
			Item it = src.get(i);
			out.add(it);
			if (!done && it.kind != Kind.HEADER && it.label.equals(label)) {
				done = true;
				boolean restInSection = i + 1 < src.size() && src.get(i + 1).kind != Kind.HEADER;
				if (restInSection) out.add(more(moreLabel));
			}
		}
		return out;
	}

	/**
	 * Wandelt die genannten Überschriften in einklappbare Bereiche und blendet eingeklappte Inhalte aus.
	 * Aufklapp-Zustand pro Seite/Tab/Titel in {@link #EXPANDED}.
	 */
	private List<Item> folds(List<Item> src, String key, String... foldPrefixes) {
		if (flat) return src;
		List<Item> out = new ArrayList<>(src.size());
		boolean hidden = false;
		for (Item it : src) {
			boolean fold = it.kind == Kind.FOLD;
			if (it.kind == Kind.HEADER) {
				for (String p : foldPrefixes) if (it.label.startsWith(p)) fold = true;
			}
			if (fold) {
				String id = key + foldKey(it.label);
				boolean open = EXPANDED.contains(id);
				hidden = !open;
				out.add(new Item(Kind.FOLD, it.label, it.kind == Kind.HEADER ? "section" : "", () -> open, null, () -> {
					if (!EXPANDED.remove(id)) EXPANDED.add(id);
				}, null));
				continue;
			}
			if (it.kind == Kind.HEADER) hidden = false;
			if (!hidden) out.add(it);
		}
		return out;
	}

	/** Zähler wie „(3/12)“ aus dem Titel entfernen, damit der Aufklapp-Zustand stabil bleibt. */
	private static String foldKey(String label) {
		int i = label.indexOf(" (");
		return i > 0 ? label.substring(0, i) : label;
	}

	// ------------------------------------------------------------------ Inhalt

	private List<Item> legacy(int cat) {
		BlazeConfig cfg = BlazeUtils.config();
		ChatFilterSettings chat = cfg.chat;
		List<Item> l = new ArrayList<>();
		switch (cat) {
			case 0 -> {
				// N14: Hinweise, die Aufmerksamkeit brauchen
				long pricesAt = BlazeUtils.PRICES.lastUpdateMillis();
				if (cfg.feature("D2") && pricesAt > 0 && System.currentTimeMillis() - pricesAt > 30 * 60_000L) {
					l.add(text("⚠ Preise veraltet (Stand vor " + Fmt.timeShort(System.currentTimeMillis() - pricesAt) + ") – Profit ist nur ungefähr."));
				} else if (cfg.feature("D2") && !BlazeUtils.PRICES.lastError().isEmpty()) {
					l.add(text("⚠ " + BlazeUtils.PRICES.lastError()));
				}
				if (!cfg.hudEnabled) l.add(text("⚠ HUD ist ausgeschaltet."));
				l.add(header("Schnellschalter"));
				l.add(toggle("Chat-Filter", "Slayer-Meldungen und häufige Drops ausblenden", () -> chat.enabled, v -> chat.enabled = v));
				l.add(toggle("Töne", "Warnungen und seltene Drops mit Ton", () -> cfg.soundsEnabled, v -> cfg.soundsEnabled = v));
				l.add(toggle("HUD anzeigen", "Alle Anzeigen an/aus", () -> cfg.hudEnabled, v -> cfg.hudEnabled = v));
				l.add(header("Aktuelle Session"));
				l.add(text("Bosse " + BlazeUtils.SESSION.kills() + "  ·  pro Stunde " + String.format(Locale.ROOT, "%.1f", BlazeUtils.SESSION.killsPerHour())
						+ "  ·  Ø Kill " + Fmt.timeShort(BlazeUtils.SESSION.averageKillMs())));
				l.add(header("Bestzeiten"));
				for (Tier t : Tier.values()) {
					SplitRecords r = BlazeUtils.records().records.get(t.name());
					String pb = r == null ? "–" : Fmt.time(r.pbTotal());
					String sob = r == null ? "–" : Fmt.time(r.sumOfBest());
					String kill = r == null || r.pbKill < 0 ? "–" : Fmt.time(r.pbKill);
					String spawn = r == null || r.pbSpawn < 0 ? "–" : Fmt.time(r.pbSpawn);
					l.add(text("T" + t.number + "   PB " + pb + "   ·   Sum of Best " + sob + "   ·   Kill " + kill + "   ·   Spawn " + spawn));
				}
				// C31: Statistik über alle Runs
				var dash = dev.blazeutils.core.stats.Dashboard.compute(BlazeUtils.records().analyticsEntries());
				if (dash.totalRuns() > 0) {
					l.add(header("Statistik (alle Runs)"));
					l.add(text("Bosse gesamt " + dash.totalKills() + " von " + dash.totalRuns() + " Quests"
							+ (dash.hasProfit() ? "   ·   Profit gesamt " + Fmt.shortNumber(dash.totalProfit(), cfg.germanNumbers) : "")
							+ "   ·   längste Serie ohne Fail " + dash.longestNoFailStreak()));
					if (dash.mostCommonFail() != null) l.add(text("Häufigster Grund für nicht getötete Bosse: " + dash.mostCommonFail() + " (" + dash.mostCommonFailCount() + "×)"));
					for (var c : dash.tiers()) {
						String cons = Double.isNaN(c.consistency()) ? "" : "   ·   Konsistenz " + Math.round(c.consistency()) + " %";
						l.add(text("T" + tierNumber(c.tier()) + "   Ø letzte " + Math.min(c.kills(), dev.blazeutils.core.stats.Dashboard.RECENT)
								+ " " + Fmt.time(c.meanRecentMs()) + "   ·   Best " + Fmt.time(c.bestMs()) + "   ·   " + c.kills() + " Kills" + cons));
					}
				}
				// L11: seit Installation (unabhängig von der Run-Historie)
				var at = BlazeUtils.records().allTime;
				if (at != null && at.totalKills() + at.totalFails() > 0) {
					l.add(header("Seit Installation"));
					StringBuilder perTier = new StringBuilder();
					for (Tier t : Tier.values()) {
						int k = at.kills.getOrDefault(t.name(), 0);
						if (k > 0) perTier.append(perTier.length() == 0 ? "" : " · ").append("T").append(t.number).append(" ").append(k);
					}
					l.add(text("Bosse " + at.totalKills() + (perTier.length() > 0 ? " (" + perTier + ")" : "") + "   ·   nicht getötet " + at.totalFails()
							+ "   ·   Kampfzeit " + Fmt.duration(at.fightMillis) + "   ·   Quest-Zeit " + Fmt.duration(at.questMillis)));
					l.add(text("Slayer-XP ~" + Fmt.shortNumber(at.slayerXp, cfg.germanNumbers)
							+ (at.profit != 0 ? "   ·   Profit " + Fmt.shortNumber(at.profit, cfg.germanNumbers) : "")
							+ "   ·   Drops " + at.drops + "   ·   Tode " + at.deaths + "   ·   Säulen " + at.pillarsDestroyed
							+ (at.pillarsExploded > 0 ? " (" + at.pillarsExploded + " explodiert)" : "")));
				}
				if (at != null && !at.bestDrop.isEmpty()) {
					String when = java.time.Instant.ofEpochMilli(at.bestDropAt).atZone(java.time.ZoneId.systemDefault())
							.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));
					l.add(text("Wertvollster Drop: " + at.bestDrop + " (" + Fmt.shortNumber(at.bestDropValue, cfg.germanNumbers) + ", " + when + ")"));
				}
				// H6: Minibosses
				if (at != null && at.minibosses != null && !at.minibosses.isEmpty()) {
					StringBuilder mb = new StringBuilder("Minibosses: ");
					boolean first = true;
					for (var m : at.minibosses.entrySet()) {
						long mean = at.minibossMean(m.getKey());
						mb.append(first ? "" : "   ·   ").append(m.getKey().replace(" Demon", "")).append(' ').append(m.getValue()).append('×')
								.append(mean > 0 ? " (Ø " + Fmt.timeShort(mean) + ")" : "");
						first = false;
					}
					l.add(text(mb.toString()));
				}
				// C24: Tageszeit/Wochentag (T4-Kills)
				{
					List<dev.blazeutils.core.stats.Heatmap.Entry> hm = new java.util.ArrayList<>();
					for (var e : BlazeUtils.records().history) {
						if (!"IV".equals(e.tier) || !"KILLED".equals(e.outcome) || e.segmentEnds == null || e.segmentEnds.length == 0) continue;
						hm.add(new dev.blazeutils.core.stats.Heatmap.Entry(e.dateMillis, e.segmentEnds[e.segmentEnds.length - 1]));
					}
					var heat = dev.blazeutils.core.stats.Heatmap.of(hm, java.time.ZoneId.systemDefault());
					if (heat.runs() >= 10) {
						l.add(header("Wann du am schnellsten bist (T4)"));
						String insight = heat.insight();
						if (insight != null) l.add(text(insight + "."));
						for (String line : heat.lines(Fmt::time)) l.add(text(line));
					}
				}
				// D18: Drops pro 100 T4-Bosse gegen die Wiki-Chance
				{
					int kills4 = 0;
					java.util.Map<String, Integer> got = new java.util.HashMap<>();
					for (var e : BlazeUtils.records().history) {
						if (!"IV".equals(e.tier) || !"KILLED".equals(e.outcome)) continue;
						kills4++;
						for (String d : e.drops) {
							int x = d.indexOf("x ");
							String item = x > 0 && d.substring(0, x).chars().allMatch(Character::isDigit) ? d.substring(x + 2) : d;
							DropTable.find(item).ifPresent(bd -> got.merge(bd.name(), 1, Integer::sum));
						}
					}
					if (kills4 >= 50 && !got.isEmpty()) {
						l.add(header("Drops pro 100 T4-Bosse (du / Wiki)"));
						for (var d : DropTable.DROPS) {
							int n = got.getOrDefault(d.name(), 0);
							if (n == 0 && d.chancePercentT4() < 1.0) continue;
							l.add(rarityText(String.format(Locale.GERMANY, "%s:  %.1f / %s", d.name(), n * 100.0 / kills4, Fmt.percent(d.chancePercentT4())), d.name()));
						}
					}
				}
				// D8: Drop-Chronik
				if (cfg.feature("D8")) {
					var chron = dev.blazeutils.core.stats.DropChronicle.of(BlazeUtils.records().facts());
					if (!chron.isEmpty()) {
						l.add(header("Drop-Chronik (seltene Drops)"));
						java.time.format.DateTimeFormatter cdf = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yy");
						for (int i = 0; i < chron.size() && i < 15; i++) {
							var c = chron.get(i);
							String when = java.time.Instant.ofEpochMilli(c.dateMillis()).atZone(java.time.ZoneId.systemDefault()).format(cdf);
							l.add(rarityText(when + "  T" + tierNumber(c.tier()) + "  " + c.item() + "  ·  Boss #" + c.bossNumber()
									+ "  ·  " + c.bossesSincePrevious() + " Bosse seit dem letzten", c.item()));
						}
					}
				}
				// L12: Jahresrückblick (im Dezember auch automatisch oben auf der Seite sinnvoll)
				if (cfg.feature("L12")) {
					int year = java.time.LocalDate.now().getYear();
					var yr = dev.blazeutils.core.stats.YearReview.of(BlazeUtils.records().facts(), year, java.time.ZoneId.systemDefault()).lines();
					if (!yr.isEmpty()) {
						l.add(header("Jahresrückblick " + year));
						for (String line : yr) l.add(text(line));
					}
				}
				// B24: Säulen der letzten 20 Runs
				var ps = BlazeUtils.records().pillarSummary(null, 20);
				if (ps.runs() > 0) l.add(text("Säulen (letzte " + ps.runs() + " Runs): " + ps.line(cfg.germanNumbers)));
				l.add(header("Letzte Runs"));
				var hist = BlazeUtils.records().history;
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
				int t4Kills = (int) BlazeUtils.records().history.stream().filter(e -> "KILLED".equals(e.outcome) && "IV".equals(e.tier)).count();
				if (t4Kills >= 20) {
					double luck = dev.blazeutils.core.loot.DropStats.luckIndex(dropStats(), t4Kills, 0.25);
					if (!Double.isNaN(luck)) l.add(text(String.format(Locale.GERMANY, "Glücks-Index seltene Drops (T4, %d Bosse): %.2f×  (1 = normal)", t4Kills, luck)));
				}
				l.add(header("Erfolge (" + BlazeUtils.records().achievements.size() + "/" + dev.blazeutils.core.goals.Achievements.ALL.size() + ")"));
				for (var a : dev.blazeutils.core.goals.Achievements.ALL) {
					boolean got = BlazeUtils.records().achievements.contains(a.id());
					l.add(text((got ? "✔ " : "· ") + a.title() + " – " + a.description()));
				}
				l.add(header("Schnellzugriff"));
				l.add(button("HUD bearbeiten", "Panels verschieben (ziehen) und skalieren (Mausrad)", () -> BlazeUtilsClient.open(new HudEditorScreen(this))));
				l.add(button("Kampf simulieren (T4)", "Spielt einen kompletten Kampf ab – zum Ausprobieren ohne Hypixel", () -> {
					Simulation.start(Tier.IV, 3);
					onClose();
				}));
				l.add(button("Debug-Dump speichern", "Schreibt Sidebar, Namensschilder und Chat in eine Datei (für Fehlerberichte)", () -> {
					var file = DumpWriter.write(Minecraft.getInstance());
					BlazeUtils.flash(file != null ? "Dump gespeichert" : "Dump fehlgeschlagen", 3_000);
				}));
				l.add(button("Diagnose kopieren", "Mod-/MC-Version, aktive Features, andere Mods, letzte Fehler → Zwischenablage (ohne Spielername)", () -> {
					Minecraft.getInstance().keyboardHandler.setClipboard(BlazeUtils.diagnoseText());
					BlazeUtils.flash("Diagnose kopiert", 3_000);
				}));
			}
			case 1 -> {
				l.add(header("Anzeigen im Kampf"));
				l.add(feature("B1", "Attunement groß + Vorschau", "Aktuelles Attunement unter dem Fadenkreuz, darunter das nächste"));
				l.add(feature("B3", "Boss-HP & Phase", "Phase, HP und wann die Dämonen kommen"));
				l.add(feature("F12", "Statuszeile", "Eine Zeile: „T4 · 2:01.9 +1.2 · 17,8/h · 7,7M/h“ – frei platzierbar"));
				l.add(feature("H12", "Spawn-Zwischenzeiten", "Bei 25/50/75 % Spawn-Fortschritt: Abstand zur besten Spawnphase"));
				l.add(feature("H2", "Mob-Zähler", "Kills in der Spawnphase (jeder XP-Anstieg der Sidebar) und geschätzte Kills bis zum Boss"));
				l.add(feature("H14", "Spawn-Kompaktbalken", "Statt Panel nur ein dünner Balken über der Hotbar"));
				l.add(feature("H11", "Kill-Combo", "Aktuelle Kill-Combo aus dem Chat im Spawn-Panel"));
				l.add(feature("H7", "Spawn-Tempo-Trend", "Mini-Balken: Combat-XP pro Minute der letzten 5 Spawnphasen, Pfeil = schneller/langsamer"));
				l.add(feature("H3", "Gebiets-Vergleich", "Ø Spawnzeit je Gebiet (Smoldering Tomb, Stronghold, Wasteland …) aus deinen Runs, ab 3 Runs pro Gebiet"));
				if (cfg.feature("H3")) {
					java.util.List<java.util.Map.Entry<String, Long>> sp = new java.util.ArrayList<>();
					for (var e : BlazeUtils.records().history) {
						if (e.area == null || e.segmentEnds == null || e.segmentEnds.length == 0) continue;
						sp.add(java.util.Map.entry(e.area, e.segmentEnds[0]));
					}
					var rows = dev.blazeutils.core.stats.AreaCompare.rows(sp);
					if (rows.isEmpty()) l.add(text("Noch zu wenig Runs mit Gebiet (ab 3 je Gebiet)."));
					for (var r : rows) l.add(text(r.area() + ":  Ø Spawn " + Fmt.time(r.avgSpawnMs()) + "  (" + r.runs() + " Runs)"));
					String sum = dev.blazeutils.core.stats.AreaCompare.summary(rows);
					if (!sum.isEmpty()) l.add(text("→ " + sum));
				}
				l.add(feature("H4", "„Miniboss möglich“", "Ab T3: Hinweis, sobald seit dem letzten Miniboss 19 % Fortschritt dazukamen (Wiki-Regel)"));
				l.add(feature("B13", "Boss-Kompaktzeile", "Alles in einer Zeile: „T4 · P2/3 · 61.2M · AURIC 5 · ⌛2:41“ – z. B. statt des Boss-Panels"));
				l.add(feature("B4", "Dämonen-Panel", "Quazii und Typhoeus mit HP und Attunement bzw. IMMUN"));
				l.add(feature("B40", "Hotbar-Markierung", "Rahmen in Attunement-Farbe um den Hotbar-Slot mit dem passenden Dolch (nur wenn er nicht schon in der Hand ist)"));
				l.add(feature("B2", "Dolch-Hinweis", "Zeigt unter dem Attunement, ob der Dolch in deiner Hand passt"));
				l.add(feature("B6", "Fire-Pillar-Countdown", "Sekunden und Treffer der Säule (standardmäßig aus)"));
				l.add(feature("B22", "Säulen-Trefferbalken", "8 Striche unter dem Säulen-Countdown, je Treffer einer weniger"));
				l.add(header("Warnungen"));
				l.add(toggle("Töne", "Kurze lokale Töne bei Warnungen und seltenen Drops", () -> cfg.soundsEnabled, v -> cfg.soundsEnabled = v));
				l.add(cycle("Lautstärke", "", () -> Math.round(cfg.soundVolume * 100) + " %",
						() -> cfg.soundVolume = cfg.soundVolume >= 1f ? 0.2f : Math.min(1f, cfg.soundVolume + 0.2f)));
				l.add(button("Töne testen", "Warnung, Hinweis, seltener Drop", () -> {
					dev.blazeutils.mc.Sounds.play("warn");
					BlazeUtils.alert("TEST", 0xFFFACC15, 1_500);
				}));
				l.add(feature("D3", "Rare-Drop-Feier", "Großer Hinweis + Ton bei Drops mit ≤ 0,25 % Chance, inkl. „nach X Bossen“"));
				l.add(feature("B7", "Fire-Pits-Warnung", "T3/T4: Vorwarnung bei 36 %, großer Hinweis bei 33 %"));
				l.add(feature("B31", "Phasenwechsel-Banner", "„DÄMONEN“ / „PHASE 2“ kurz in der Mitte"));
				l.add(feature("H13", "Boss gleich da", "Hinweis bei 90 % Spawn-Fortschritt"));
				l.add(feature("B17", "Fadenkreuz-Markierung", "Vier kleine Striche ums Fadenkreuz: Attunement-Farbe wenn der Dolch passt, rot wenn nicht"));
				l.add(feature("B30", "Wenig Leben", "Große Warnung, wenn deine HP im Bosskampf unter die Grenze fallen"));
				l.add(feature("I6", "Bildschirmrand-Puls", "Roter Rand pulsiert bei Säule ≤ 2 s oder wenig Leben (aus bei „Animationen reduzieren“)"));
				l.add(cycle("Grenze für „Wenig Leben“", "", () -> cfg.lowHpPercent + " %", () -> cfg.lowHpPercent = cfg.lowHpPercent >= 50 ? 20 : cfg.lowHpPercent + 5));
				l.add(feature("D14", "Inventar voll", "Warnung während der Quest, wenn kein Platz mehr frei ist (Drops gehen sonst verloren)"));
				l.add(header("Boss-Panel: untere Zeile"));
				l.add(feature("B14", "Live-DPS", "Schaden pro Sekunde, gleitend über 3 s (Dämonenphasen pausieren)"));
				l.add(feature("B15", "Kill-Prognose", "„Kill ~0:44“: Rest-HP ÷ DPS + Ø-Dauer der kommenden Dämonenphasen, geglättet"));
				l.add(feature("B35", "Kampf-Zeitleiste", "Dünne Leiste unter dem Boss-Panel: Säulen, Dämonen, Phasen, Fire Pits, Tode, falsche Treffer"));
				l.add(feature("B33", "Trefferquote", "Anteil richtiger Treffer (♨-Zähler) gegen falsche Treffer"));
				l.add(feature("B39", "PB-Tempo", "HUD-Element: wie viel DPS du brauchst, um deine Bestzeit noch zu schlagen – grün, wenn du schnell genug bist"));
				l.add(feature("B38", "Zeitlimit-Warnung", "Wenn die Kill-Prognose 3 s lang nicht mehr ins Zeitlimit passt: Warnung + nötige DPS"));
				l.add(feature("B19", "Ziel-Anzeige", "Name, Level, HP und Attunement des Mobs unter deinem Fadenkreuz (nur sichtbare Mobs in Reichweite)"));
				l.add(feature("B9", "Poison-Timer", "„ᛤ 14s“ im Boss-Panel: wie lange dein Twilight-Arrow-Poison noch wirkt (ab Erscheinen des Symbols, ca. 20 s)"));
				if (cfg.feature("B9")) l.add(toggle("Poison-Erinnerung", "Ton + kurzer Hinweis, wenn das Poison nur noch 3 s hält", () -> cfg.poisonWarn, v -> cfg.poisonWarn = v));
				l.add(cycle("Boss-HP anzeigen als", "Im Boss-Panel: Zahl (61.2M), Prozent (68 %) oder beides",
						() -> switch (cfg.bossHpMode) { case 1 -> "Prozent"; case 2 -> "beides"; default -> "Zahl"; },
						() -> cfg.bossHpMode = (cfg.bossHpMode + 1) % 3));
				l.add(feature("B29", "Aura-Schaden", "„Aura 575/s“ im Boss-Panel: True Damage der Immolate-Aura in dieser Phase (Wiki-Werte)"));
				l.add(feature("B41", "Dämonen-Countdown", "Boss-Panel: „Dämonen bei 100M (4s)“ – Sekunden bis zur nächsten Dämonenphase bei deinen aktuellen DPS"));
				l.add(header("Kampf-Helfer"));
				l.add(feature("B16", "Attunement-Ring", "Vier Kästchen unter dem Attunement: aktuelles groß, nächstes umrandet"));
				l.add(feature("B18", "Treffer-Feedback", "„−1“ grün bei richtigem Treffer, „✖“ rot bei falschem Attunement (0,3 s)"));
				l.add(feature("B21", "Dämonen-Fortschritt", "Balken für beide Dämonen und „Boss zurück ~0:12“ aus deinem Schadenstempo"));
				l.add(feature("B25", "Säulen-Rettung", "Säule bei deinem Tempo nicht mehr zu schaffen → Warnung (Wither Cloak / Mithril Coat)"));
				l.add(feature("B32", "Boss nicht sichtbar", "Hinweis, wenn das Boss-Namensschild mitten im Kampf über 5 s fehlt"));
				l.add(feature("B34", "Phasen-Tipps", "Kurzer Tipp beim Phasenwechsel, einmal pro Kampf"));
				l.add(feature("M5", "Erstkontakt-Tipps", "Beim ersten Mal Säule, Dämonen, Miniboss … ein Satz im Chat – nur einmal überhaupt"));
				l.add(feature("I11", "Countdown-Ticken", "Leises Ticken in den letzten 3 s von Säule und Zeitlimit, Ton steigt"));
				l.add(feature("O5", "Ton je Attunement", "Jedes Attunement klingt beim Wechsel anders (tief Ashen … hoch Crystal) – Kampf ohne Blick aufs HUD"));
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
				l.add(feature("C17", "Getrennte Bestzeiten", "Unter den Splits: beste Kill-Zeit (Spawn → Kill) und beste Spawnzeit"));
				// C14: Zielzeit je Tier
				l.add(feature("C14", "Zielzeit", "Wunschzeit pro Tier – Hinweis beim Erreichen und Vorschlag fürs nächste Ziel"));
				if (cfg.feature("C14")) {
					for (Tier t : Tier.values()) {
						long pbT = BlazeUtils.records().forTier(t).pbTotal();
						Long target = cfg.targetTimes.get(t.name());
						long gap = target == null ? Long.MIN_VALUE : dev.blazeutils.core.goals.TargetTime.gap(pbT, target);
						List<Long> tierKills = new java.util.ArrayList<>();
						for (var e : BlazeUtils.records().history)
							if (t.name().equals(e.tier) && "KILLED".equals(e.outcome) && e.segmentEnds != null && e.segmentEnds.length > 0)
								tierKills.add(e.segmentEnds[e.segmentEnds.length - 1]);
						int rate = target == null ? -1 : dev.blazeutils.core.goals.TargetTime.hitRate(tierKills, target);
						String rateTxt = rate < 0 ? "" : " · in " + rate + " % der letzten " + Math.min(tierKills.size(), dev.blazeutils.core.goals.TargetTime.RECENT) + " Kills geschafft";
						String desc = target == null ? (pbT > 0 ? "Klick: Ziel = PB − 3 % (" + Fmt.time(dev.blazeutils.core.goals.TargetTime.suggest(pbT)) + ")" : "Erst eine PB nötig")
								: gap == Long.MIN_VALUE ? "Ziel " + Fmt.time(target)
								: (gap > 0 ? "Ziel " + Fmt.time(target) + " · noch " + Fmt.timeShort(gap) + " schneller" : "Ziel " + Fmt.time(target) + " geschafft – Klick: neues Ziel") + rateTxt;
						l.add(cycle("Zielzeit T" + t.number, desc, () -> target == null ? "–" : Fmt.time(target), () -> {
							long p = BlazeUtils.records().forTier(t).pbTotal();
							Long cur = cfg.targetTimes.get(t.name());
							if (cur != null && (p <= 0 || p > cur)) cfg.targetTimes.remove(t.name());          // nicht erreicht → löschen
							else if (p > 0) cfg.targetTimes.put(t.name(), dev.blazeutils.core.goals.TargetTime.suggest(p));
						}));
					}
				}
				// C27/C28: Reaktionszeiten
				l.add(feature("C27", "Säulen-Reaktionszeit", "Zeit vom Erscheinen der Säule bis zu deinem ersten Treffer"));
				l.add(feature("C28", "Attunement-Reaktionszeit", "Zeit vom Attunement-Wechsel bis zum ersten richtigen Treffer"));
				{
					long pSum = 0, aSum = 0;
					int pN = 0, aN = 0;
					var hs = BlazeUtils.records().history;
					for (int i = Math.max(0, hs.size() - 20); i < hs.size(); i++) {
						var e = hs.get(i);
						if (e.pillarReactMs > 0) {
							pSum += e.pillarReactMs;
							pN++;
						}
						if (e.attReactMs > 0) {
							aSum += e.attReactMs;
							aN++;
						}
					}
					String react = (cfg.feature("C27") && pN > 0 ? "Säule → Treffer Ø " + Fmt.seconds(pSum / pN) + "   " : "")
							+ (cfg.feature("C28") && aN > 0 ? "Wechsel → richtiger Treffer Ø " + Fmt.seconds(aSum / aN) : "");
					if (!react.isBlank()) l.add(text("Letzte 20 Runs: " + react.strip()));
				}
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
				// L7: XP-Rechner – Bosse je Tier bis zu jedem Level
				int lvl = BlazeUtils.records().slayerLevel;
				if (lvl >= 0 && lvl < dev.blazeutils.core.goals.SlayerLevel.MAX_LEVEL) {
					l.add(text("XP-Rechner (LVL " + lvl + ", Bonus ×" + cfg.slayerXpMultiplier + "):"));
					for (int target = lvl + 1; target <= dev.blazeutils.core.goals.SlayerLevel.MAX_LEVEL; target++) {
						StringBuilder row = new StringBuilder("  bis LVL " + target + ":");
						for (Tier t : Tier.values()) {
							int n = dev.blazeutils.core.goals.SlayerLevel.bossesToLevel(lvl, BlazeUtils.records().xpToNext, target, t.slayerXp, cfg.slayerXpMultiplier);
							row.append("   T").append(t.number).append(" ").append(n < 0 ? "?" : n);
						}
						l.add(text(row.toString()));
					}
					// C6/L8: Prognose mit deinem Tempo
					String fc = levelForecast(lvl, cfg);
					if (fc != null) l.add(text(fc));
				} else if (lvl < 0) {
					l.add(text("XP-Rechner: erscheint, sobald nach einem Kill die Level-Zeile im Chat kam."));
				}
				l.add(feature("I8", "Taskleiste blinken", "Boss spawnt, während du in einem anderen Fenster bist → Minecraft blinkt in der Taskleiste"));
				l.add(feature("C21", "Tagesrückblick", "Beim ersten Login des Tages: Bosse, beste Zeit und Profit von gestern"));
				l.add(feature("E3", "„Neue Quest?“", "20 s nach dem Kill ohne neue Quest ein dezenter Hinweis (startet nichts)"));
				l.add(feature("E17", "Maddox-Erinnerung", "„Talk to Maddox“ gesehen und 5 min keine neue Quest → Hinweis"));
				l.add(feature("C15", "PB-Feier", "Neue Bestzeit → großer goldener Hinweis mit Ton"));
				l.add(feature("L6", "Meilensteine", "100., 250., 500., 1000. … Blaze-Boss wird gefeiert"));
				l.add(feature("F7", "Knöpfe im Chat", "[Details], [Teilen] und [Rückgängig] hinter eigenen Meldungen"));
				l.add(feature("M6", "Fehler-Coach", "Nach dem Kill bis zu zwei konkrete Tipps im Chat"));
				l.add(feature("L4", "Erfolge", "Kleine Meilensteine (Übersicht zeigt alle)"));
				l.add(feature("D16", "Drop-Screenshot", "Bei seltenen Drops (≤ 0,25 %) automatisch ein Bild in den screenshots-Ordner – braucht die Rare-Drop-Feier (D3)"));
				l.add(feature("D13", "Seltenheitsfarben", "Drop-Listen (Session-Loot, Chronik, Drops pro 100) in Farbe nach Drop-Chance: grün ≥ 2 %, blau ≥ 1 %, lila ≥ 0,25 %, gold ≥ 0,1 %, pink darunter"));
				l.add(feature("D8", "Drop-Chronik", "Übersicht: alle seltenen Drops mit Datum und „Bosse seit dem letzten“"));
				l.add(feature("L12", "Jahresrückblick", "Übersicht: Bosse, beste T4, Lieblingszeit und seltenster Drop des Jahres"));
				l.add(feature("C22", "Setup-Tags", "Runs mit eigenem Etikett versehen (Runs-Seite oder /blazeutils tag) und Setups vergleichen"));
				l.add(button("Runs als CSV exportieren (Excel)", "Eine Datei pro Tier in config/blazeutils/export/", () -> {
					int files = dev.blazeutils.config.Exporter.exportCsv(true);
					BlazeUtils.flash(files > 0 ? files + " CSV-Datei(en) gespeichert" : "Noch keine Runs zum Exportieren", 4_000);
				}));
				l.add(button("HTML-Bericht erstellen", "Diagramme (Kill-Zeiten, Bosse pro Tag, Uhrzeiten, seltene Drops) als Datei in export/ – Knopf [Öffnen] im Chat",
						dev.blazeutils.config.Exporter::reportWithButton));
				l.add(button("PB-Splits für LiveSplit exportieren", "Eine .lss-Datei pro Tier mit PB und besten Abschnitten in config/blazeutils/export/", () -> {
					int files = dev.blazeutils.config.Exporter.exportLiveSplit();
					BlazeUtils.flash(files > 0 ? files + " LiveSplit-Datei(en) gespeichert" : "Noch keine PB zum Exportieren", 4_000);
				}));
				l.add(button("Ergebnis kopieren (zum Teilen)", "Letzte Zeit + Bosse/h in die Zwischenablage – senden machst du selbst", () -> {
					String t = BlazeUtils.shareText();
					Minecraft.getInstance().keyboardHandler.setClipboard(t);
					BlazeUtils.flash("Kopiert: " + t, 4_000);
				}));
				l.add(header("Sicherung"));
				l.add(button("Alles exportieren (Backup/Umzug)", "Einstellungen, Runs, PBs, Carry → eine Datei in config/blazeutils/export/", () -> {
					var f = dev.blazeutils.config.Exporter.exportAll("blazeutils-backup");
					BlazeUtils.flash(f != null ? "Gespeichert: " + f.getFileName() : "Export fehlgeschlagen", 5_000);
				}));
				l.add(danger("Neueste Sicherung einspielen", "Liest die neueste blazeutils-backup-*.json aus export/ – der jetzige Stand wird vorher gesichert", "import", () -> {
					String err = dev.blazeutils.config.Exporter.importLatest();
					BlazeUtils.flash(err.isEmpty() ? "Sicherung eingespielt" : err, 5_000);
				}));
				l.add(feature("F3", "Mayor-Badge", "Kleines „XP ×1,25“ oben im Session-Panel, wenn unten ein Slayer-XP-Bonus eingestellt ist"));
				l.add(cycle("Slayer-XP-Bonus (Mayor)", "Für XP pro Stunde: ×1 / ×1,25 (Slayer XP Buff) / ×1,5 (Work Smarter)",
						() -> "×" + String.format(Locale.GERMANY, "%.2f", cfg.slayerXpMultiplier),
						() -> cfg.slayerXpMultiplier = cfg.slayerXpMultiplier < 1.2 ? 1.25 : cfg.slayerXpMultiplier < 1.4 ? 1.5 : 1.0));
				l.add(choiceAfk(cfg));
				addGoals(l);
				addSessions(l, cfg);
				l.add(danger("Session zurücksetzen", "Zählt die aktuelle Session neu (30 s rückgängig machbar)", "session", BlazeUtils::resetSession));
				String undoLabel = BlazeUtils.UNDO.pending(BlazeUtils.now());
				if (undoLabel != null) l.add(button("Rückgängig: " + undoLabel + " zurücksetzen", "Noch " + BlazeUtils.UNDO.secondsLeft(BlazeUtils.now()) + " s möglich", () -> BlazeUtils.flash(BlazeUtils.undo(), 3_000)));
				for (Tier t : Tier.values()) addAnalysis(l, t);
				addFailAnalysis(l);
				l.add(header("Bestzeiten zurücksetzen"));
				for (Tier t : Tier.values()) {
					l.add(danger("PB T" + t.number + " löschen", "Bestzeit und beste Abschnitte dieses Tiers (30 s rückgängig machbar)", "pb" + t.number, () -> BlazeUtils.resetPb(t)));
				}
			}
			case 3 -> {
				l.add(toggle("Chat-Filter", "Haupt-Schalter: aus = alle Meldungen werden normal angezeigt",
						() -> chat.enabled, v -> chat.enabled = v));
				l.add(button("Alle ausblenden", "Alle Gruppen und alle Drops ausblenden", () -> chat.setAll(true)));
				l.add(button("Alle anzeigen", "Nichts ausblenden", () -> chat.setAll(false)));
				l.add(button("Standard", "Slayer-Meldungen aus, nur seltene Drops sichtbar", () -> cfg.chat = ChatFilterSettings.defaults()));
				// G10: Vorschau reagiert sofort auf die Schalter
				l.add(header("Vorschau"));
				for (var pv : dev.blazeutils.core.parse.PatternTester.preview(chat)) {
					l.add(text((pv.shown() ? "✔ sichtbar     " : "✖ ausgeblendet  ") + pv.line()));
				}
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
				l.add(group(chat, Keys.SLAYER_HEAL, "Slayer-Heilung", "„Your Slayer Kill gave you 160 HP healing for 10 seconds!“"));
				l.add(group(chat, Keys.AUTOPET, "Autopet-Meldungen", "„Autopet equipped your [Lvl 100] … VIEW RULE“ – überall"));
				l.add(group(chat, Keys.AUTO_SLAYER_COST, "Auto-Slayer-Kosten", "„Took … coins from your bank …“"));
				l.add(group(chat, Keys.MINIBOSS_SPAWN, "Miniboss gespawnt", "„MINIBOSS! The … spawned!“"));
				l.add(header("Optionen"));
				l.add(toggle("Nur bei Blaze-Quests", "Meldungen anderer Slayer nicht anfassen", () -> chat.onlyDuringBlazeQuest, v -> chat.onlyDuringBlazeQuest = v));
				l.add(toggle("Leerzeilen mit ausblenden", "Trennzeilen direkt nach ausgeblendeten Meldungen", () -> chat.hideAdjacentSeparators, v -> chat.hideAdjacentSeparators = v));
				l.add(text("Heute ausgeblendet: " + BlazeUtils.CHAT_FILTER.hiddenCount() + " Meldungen"));
				// G7/G8/G9: Anzeige umgestalten (nur lokal)
				l.add(header("Chat-Anzeige"));
				l.add(feature("G8", "Gleiche Zeilen stapeln", "Kommt dieselbe Meldung direkt nochmal, steht sie nur einmal da mit (×2), (×3) …"));
				l.add(feature("G7", "Drop-Zeilen kürzen", "„VERY RARE DROP! …“ wird zu „VERY RARE · Item · Wert · +MF“ – Original beim Überfahren"));
				l.add(feature("G9", "Schlüsselwörter markieren", "Zeilen mit deinen Wörtern bekommen einen gelben Balken ▌ davor"));
				if (cfg.feature("G9")) {
					l.add(toggle("Eigenen Namen markieren", "Dein Spielername zählt als Schlüsselwort", () -> cfg.highlightOwnName, v -> cfg.highlightOwnName = v));
					l.add(input("Neues Wort", "Ganze Wörter, Groß-/Kleinschreibung egal", highlightInput));
					l.add(button("Wort hinzufügen", highlightInput.text.isBlank() ? "" : "„" + highlightInput.text.strip() + "“", () -> {
						if (highlightInput.text.isBlank()) return;
						cfg.highlightWords.add(highlightInput.text.strip());
						highlightInput.text = "";
						focused = null;
					}));
					for (String w : List.copyOf(cfg.highlightWords)) l.add(button("✘ " + w, "Klick entfernt das Wort", () -> cfg.highlightWords.remove(w)));
				}
				// G12: eigene Regeln (nur ausblenden)
				l.add(header("Eigene Regeln"));
				l.add(text("Regulärer Ausdruck, Teiltreffer reicht – z. B. ^\\[Bazaar\\]  blendet Bazaar-Meldungen aus. Testen unter Einstellungen › Diagnose › Muster-Tester."));
				l.add(input("Neue Regel", "Passende Chatzeilen werden ausgeblendet (Verlauf: /blazeutils chatlog)", customRuleInput));
				boolean valid = ChatFilter.compile(customRuleInput.text) != null;
				l.add(button("Regel hinzufügen", customRuleInput.text.isBlank() ? "" : valid ? "„" + customRuleInput.text.strip() + "“" : "ungültiger Ausdruck", () -> {
					if (!valid) return;
					chat.customHide.add(customRuleInput.text.strip());
					customRuleInput.text = "";
					focused = null;
				}));
				for (String r : List.copyOf(chat.customHide))
					l.add(button("✘ " + r, ChatFilter.compile(r) == null ? "ungültig – wird ignoriert · Klick entfernt" : "Klick entfernt die Regel", () -> chat.customHide.remove(r)));
			}
			case 4 -> {
				l.add(toggle("Drop-Filter", "Aus = alle Drop-Meldungen werden angezeigt",
						() -> chat.isHidden(Keys.DROPS), v -> chat.hide.put(Keys.DROPS, v)));
				l.add(button("Nur RNG-Drops zeigen (≤ 0,25 %)", "Standard: z. B. High Class Archfiend Dice", () -> ChatFilter.applyThreshold(chat, 0.25)));
				l.add(button("Alles ab 1 % zeigen", "", () -> ChatFilter.applyThreshold(chat, 1.0)));
				l.add(button("Alle Drops zeigen", "", () -> DropTable.DROPS.forEach(d -> chat.showDrop.put(d.name(), true))));
				l.add(button("Alle Drops ausblenden", "", () -> DropTable.DROPS.forEach(d -> chat.showDrop.put(d.name(), false))));
				// D5: Drop-Chance-Rechner (T4-Chancen aus dem Wiki, ohne Magic Find)
				l.add(header("Chance auf mind. 1 Drop (T4)"));
				l.add(cycle("Anzahl Bosse", "Für wie viele kommende T4-Bosse gerechnet wird", () -> Integer.toString(CHANCE_BOSSES[chanceIdx]),
						() -> chanceIdx = (chanceIdx + 1) % CHANCE_BOSSES.length));
				for (var d : DropTable.DROPS) {
					if (d.chancePercentT4() > 1.0) continue;
					double p = dev.blazeutils.core.loot.LuckMath.atLeastOne(d.chancePercentT4() / 100.0, CHANCE_BOSSES[chanceIdx]);
					l.add(text(String.format(Locale.GERMANY, "%s:  %.1f %%  (Chance je Boss %s %%)", d.name(), p * 100,
							Fmt.percent(d.chancePercentT4()))));
				}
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
				l.add(feature("E13", "Coins-Check", "Beim Quest-Start: Hinweis, wenn die Purse nur noch für weniger als 3 Quests reicht"));
				l.add(feature("E4", "Falsches Gebiet", "Quest läuft, aber du bist 10 s lang nicht in einem Blaze-Gebiet → Hinweis"));
				l.add(feature("E11", "Freie Inventarplätze", "Checkliste der Spawnphase meldet zu wenig freie Plätze"));
				l.add(cycle("Mindestens frei", "", () -> Integer.toString(cfg.minFreeSlots), () -> cfg.minFreeSlots = cfg.minFreeSlots >= 10 ? 1 : cfg.minFreeSlots + 1));
				l.add(feature("E12", "Twilight Arrow Poison", "Checkliste meldet, wenn weniger Poison im Inventar ist als eingestellt"));
				l.add(cycle("Mindestens Poison", "", () -> Integer.toString(cfg.minPoison), () -> cfg.minPoison = cfg.minPoison >= 256 ? 0 : cfg.minPoison + 32));
				if (BlazeUtils.lastPurse >= 0) {
					StringBuilder cb = new StringBuilder("Purse reicht für: ");
					for (Tier t : Tier.values()) cb.append("T").append(t.number).append(" ")
							.append(dev.blazeutils.core.prep.CoinsCheck.questsLeft(BlazeUtils.lastPurse, BlazeUtils.questCost(t))).append("×  ");
					l.add(text(cb.toString().strip()));
				}
				l.add(button("Gummy-Timer starten (60 min)", "Falls der Mod das Essen verpasst hat", () -> BlazeUtils.GUMMY.add(BlazeUtils.now(), BlazeUtils.GUMMY_MS)));
				l.add(button("Gummy-Timer stoppen", "", BlazeUtils.GUMMY::clear));
				// E7: Dolch-Stufen
				l.add(feature("E7", "Dolch-Stufen", "Welche Dolche du hast (zuletzt im Inventar gesehen) und welche Stufe als nächstes kommt"));
				if (cfg.feature("E7")) {
					var dt = BlazeUtils.records().daggerTiers;
					for (var line : dev.blazeutils.core.model.DaggerLine.values()) {
						l.add(text(dev.blazeutils.core.prep.DaggerTiers.describe(line, dt == null ? 0 : dt.getOrDefault(line.name(), 0))));
					}
				}
				l.add(feature("E10", "Merkzettel beim Quest-Start", "Eigener Hinweis, z. B. „Blaze-Set = Wardrobe 3“ – es wird nichts automatisch angezogen"));
				if (cfg.feature("E10")) {
					if (questNoteInput.text.isEmpty() && !cfg.questNote.isEmpty() && !questNoteTouched) questNoteInput.text = cfg.questNote;
					l.add(input("Merkzettel", "Erscheint kurz bei jedem Blaze-Quest-Start – leer = aus", questNoteInput));
					l.add(button("Merkzettel übernehmen", questNoteInput.text.isBlank() ? "aus" : "„" + questNoteInput.text.strip() + "“", () -> {
						questNoteTouched = true;
						cfg.questNote = questNoteInput.text.strip();
					}));
				}
				l.add(feature("E16", "Ausrüstungs-Snapshot", "Beim Kill Waffe, Rüstung und Pet am Run merken → Runs-Seite: Vergleich nach Ausrüstung (Filter T1–T5)"));
				// E8: Pet-Erinnerung
				l.add(feature("E8", "Pet-Erinnerung", "Beim Quest-Start Hinweis, wenn nicht dein Wunsch-Pet aktiv ist (erkannt an „You summoned your …“ / Autopet im Chat)"));
				if (cfg.feature("E8")) {
					if (petInput.text.isEmpty() && !cfg.wishPet.isEmpty() && !petInputTouched) petInput.text = cfg.wishPet;
					l.add(input("Wunsch-Pet", "Teil des Namens reicht, z. B. „Phoenix“ – leer = keine Prüfung", petInput));
					l.add(button("Wunsch-Pet übernehmen", petInput.text.isBlank() ? "Prüfung aus" : "„" + petInput.text.strip() + "“", () -> {
						petInputTouched = true;
						cfg.wishPet = petInput.text.strip();
					}));
					var pets = BlazeUtils.PETS;
					l.add(text("Gerade aktiv: " + (!pets.known() ? "noch unbekannt (Pet einmal neu beschwören)" : pets.active().isEmpty() ? "kein Pet" : pets.active())));
				}
				l.add(feature("H10", "Falsche-Mobs-Hinweis", "Combat-XP kommt, aber die Quest bewegt sich nicht → Hinweis „Diese Mobs zählen nicht“"));
				l.add(header("Checkliste in der Spawnphase"));
				l.add(feature("E1", "Checkliste", "Zeigt im Spawn-Element rot, was fehlt: beide Dolch-Linien in der Hotbar, Smoldering, eigene Items"));
				l.add(feature("H5", "Miniboss-Panel", "Name, HP und Zeit seit Spawn des aktuellen Minibosses"));
				l.add(feature("E5", "Miniboss-Alarm", "Kurzer Hinweis bei Miniboss-Spawn + Zähler im Spawn-Element"));
				l.add(feature("E6", "Ausrüstungs-Regeln", "Eintrag „Name | Lore“, z. B. „Pyrochaos | Smoldering V“: ein Item mit diesem Namen (Inventar oder Rüstung) muss die Lore-Zeile haben"));
				l.add(input("Eigenes Item", "Teil des Namens reicht, z. B. „Wither Cloak“ (muss in der Hotbar sein) – oder „Name | Lore“ als Ausrüstungs-Regel", checklistInput));
				l.add(button("Zur Checkliste hinzufügen", checklistInput.text.isBlank() ? "" : "„" + checklistInput.text.strip() + "“", () -> {
					if (checklistInput.text.isBlank()) return;
					cfg.checklistItems.add(checklistInput.text.strip());
					checklistInput.text = "";
					focused = null;
				}));
				for (String it : List.copyOf(cfg.checklistItems)) {
					l.add(button("✘ " + it, "Klick entfernt den Eintrag", () -> cfg.checklistItems.remove(it)));
				}
				// E14: eigene Checkliste zum Abhaken
				{
					var own = BlazeUtils.records().ownChecklist;
					own.ensureDay(java.time.LocalDate.now().toString());
					l.add(header("Eigene Checkliste" + (own.items.isEmpty() ? "" : "  (" + own.open() + " offen)")));
					l.add(feature("E14", "Eigene Checkliste", "Punkte zum Abhaken, z. B. „Gummys gekauft“, „Booster Cookie aktiv“"));
					if (cfg.feature("E14")) {
						l.add(cycle("Zurücksetzen", "Wann die Haken wieder verschwinden", () -> own.daily ? "täglich" : "pro Session", () -> {
							own.daily = !own.daily;
							BlazeUtils.records().save();
						}));
						l.add(input("Neuer Punkt", "z. B. „Booster Cookie aktiv“", ownCheckInput));
						l.add(button("Hinzufügen", "", () -> {
							if (own.add(ownCheckInput.text)) BlazeUtils.records().save();
							ownCheckInput.text = "";
							focused = null;
						}));
						for (String it : List.copyOf(own.items)) {
							l.add(toggle(it, "Haken setzen/entfernen", () -> own.isChecked(it), v -> {
								own.toggle(it);
								BlazeUtils.records().save();
							}));
						}
						if (!own.items.isEmpty()) {
							l.add(cycle("Punkt entfernen", "Entfernt den ersten Punkt der Liste – mehrmals klicken für weitere",
									() -> own.items.isEmpty() ? "–" : own.items.get(0), () -> {
										if (!own.items.isEmpty()) own.remove(own.items.get(0));
										BlazeUtils.records().save();
									}));
						}
					}
				}
			}
			case 6 -> {
				l.add(toggle("HUD anzeigen", "Alle BlazeUtils-Anzeigen an/aus", () -> cfg.hudEnabled, v -> cfg.hudEnabled = v));
				l.add(cycle("Farben für gut/schlecht", "Für Farbenblindheit: Splits, Deltas, Warnungen", () -> Theme.PALETTES[Math.floorMod(cfg.palette, 3)], () -> {
					cfg.palette = (cfg.palette + 1) % 3;
					BlazeUtils.applyTheme();
				}));
				l.add(feature("O6", "Untertitel für Töne", "Kurze Textzeile, wenn ein Mod-Ton spielt (z. B. ohne Kopfhörer)"));
				l.add(toggle("Großschrift", "Alle Anzeigen eine Stufe größer (×1,25), deine eigenen Größen bleiben gespeichert (O2)",
						() -> cfg.largeText, v -> cfg.largeText = v));
				l.add(toggle("Animationen reduzieren", "Kein Ein-/Ausblenden, nichts blinkt (O4)", () -> cfg.reduceMotion, v -> cfg.reduceMotion = v));
				l.add(toggle("Hoher Kontrast", "Deckende Panels mit Rahmen, hellere Nebentexte (O3)", () -> cfg.highContrast, v -> {
					cfg.highContrast = v;
					BlazeUtils.applyTheme();
				}));
				// N8: Layout-Vorlagen (nur Positionen/Größen)
				l.add(cycle("Layout-Vorlage", "Standard · Zentriert (nah am Fadenkreuz) · Streamer (große Splits rechts) · Minimal – Farben/Schalter bleiben",
						() -> cfg.layout, () -> {
							var all = dev.blazeutils.config.Layouts.ALL;
							int i = Math.max(0, all.indexOf(cfg.layout));
							dev.blazeutils.config.Layouts.apply(cfg, all.get((i + 1) % all.size()));
							BlazeUtils.flash("Layout „" + cfg.layout + "“ – Feinschliff im HUD-Editor", 2_500);
						}));
				l.add(header("Profil"));
				l.add(cycle("Profil laden", "Standard · Minimal (nur Attunement/Phase) · Alles (ohne Kompakt-Doppel und Discord) · Carry · Streamer (große Splits). Fire Pillar bleibt, wie er ist",
						() -> cfg.profile, () -> {
							var all = dev.blazeutils.config.Profiles.BUILT_IN;
							int i = all.indexOf(cfg.profile);
							dev.blazeutils.config.Profiles.apply(cfg, all.get((i + 1) % all.size()));
						}));
				l.add(button("Aktuelle Schalter als „Eigenes“ speichern", "", () -> {
					dev.blazeutils.config.Profiles.saveCustom(cfg);
					BlazeUtils.flash("Eigenes Profil gespeichert", 2_000);
				}));
				if (!cfg.customProfile.isEmpty()) l.add(button("„Eigenes“ laden", "", () -> dev.blazeutils.config.Profiles.apply(cfg, dev.blazeutils.config.Profiles.CUSTOM)));
				l.add(button("Einrichtungs-Assistent öffnen", "Die drei Schritte vom ersten Start noch einmal", () -> BlazeUtilsClient.open(new SetupScreen())));
				// Q6: Discord-Webhook
				l.add(header("Discord"));
				l.add(feature("Q6", "Discord-Webhook", "Bei neuer PB oder seltenem Drop eine Nachricht in deinen eigenen Discord-Kanal (geht an Discord, nicht an Hypixel)"));
				if (cfg.feature("Q6")) {
					if (webhookInput.text.isEmpty() && !cfg.discordWebhook.isEmpty() && !webhookTouched) webhookInput.text = cfg.discordWebhook;
					l.add(input("Webhook-Adresse", "Discord: Kanal-Einstellungen › Integrationen › Webhooks › URL kopieren", webhookInput));
					boolean ok = dev.blazeutils.core.share.DiscordWebhook.validUrl(webhookInput.text);
					l.add(button("Adresse übernehmen", webhookInput.text.isBlank() ? "leer = aus" : ok ? "sieht gültig aus" : "keine Discord-Webhook-Adresse", () -> {
						webhookTouched = true;
						cfg.discordWebhook = ok ? webhookInput.text.strip() : "";
						BlazeUtils.flash(ok ? "Webhook gespeichert" : "Adresse entfernt", 2_500);
					}));
					l.add(toggle("Bei neuer PB", "", () -> cfg.webhookPb, v -> cfg.webhookPb = v));
					l.add(toggle("Bei seltenem Drop", "Drops ≤ 0,25 % wie bei der Rare-Drop-Feier", () -> cfg.webhookDrop, v -> cfg.webhookDrop = v));
					String st = dev.blazeutils.mc.Webhook.status();
					l.add(button("Testnachricht senden", st.isEmpty() ? "" : "Letzter Versuch: " + st, () -> dev.blazeutils.mc.Webhook.send("BlazeUtils-Test ✔", true)));
				}
				l.add(header("Fokus-Modus"));
				l.add(toggle("Fokus im Bosskampf automatisch", "Im Kampf nur Attunement, Säule, Boss-Panel und Warnungen – Taste dafür unter Steuerung",
						() -> cfg.focusAuto, v -> cfg.focusAuto = v));
				l.add(header("Allgemein"));
				l.add(feature("F11", "Knopf im Pausenmenü", "„BlazeUtils“ oben links im Esc-Menü öffnet dieses Menü"));
				l.add(header("Testen"));
				l.add(button("Warnung testen", "Zeigt „FIRE PITS!“ mit Ton – Menü schließen, um sie zu sehen", () -> {
					onClose();
					BlazeUtils.alert("FIRE PITS!", 0xFFF87171, 2_000);
				}));
				l.add(button("Rare-Drop-Feier testen", "", () -> {
					onClose();
					BlazeUtils.alert("HIGH CLASS ARCHFIEND DICE!", 0xFFFACC15, 3_500);
					BlazeUtils.flash("nach 1.337 Bossen", 5_000);
				}));
				l.add(button("Alle Anzeigen 10 s zeigen (Demo)", "Jedes HUD-Element mit Beispieldaten – auch ohne Boss, auch /blazeutils test", () -> {
					onClose();
					dev.blazeutils.hud.HudRenderer.demo(10_000);
				}));
				l.add(button("Kampf simulieren (T4, 4× schnell)", "Spielt einen ganzen Boss ab – zum Ausprobieren aller Anzeigen", () -> {
					onClose();
					dev.blazeutils.mc.Simulation.start(Tier.IV, 4);
				}));
				l.add(button("HUD bearbeiten", "Panels verschieben und skalieren", () -> BlazeUtilsClient.open(new HudEditorScreen(this))));
				l.add(cycle("Hintergrund hinter Panels", "Minimal-Stil: aus. Sonst dunkle Fläche mit Deckkraft",
						() -> cfg.panelBackgroundAlpha == 0 ? "aus" : Math.round(cfg.panelBackgroundAlpha / 2.55) + " %",
						() -> cfg.panelBackgroundAlpha = cfg.panelBackgroundAlpha >= 200 ? 0 : cfg.panelBackgroundAlpha + 50));
				l.add(toggle("Deutsches Zahlenformat", "„1,2 Mio.“ statt „1.2M“", () -> cfg.germanNumbers, v -> cfg.germanNumbers = v));
				l.add(toggle("Start-Meldung auf SkyBlock", "Einmal pro Spielstart „BlazeUtils aktiv: SkyBlock erkannt“ im Chat", () -> cfg.greetOnSkyBlock, v -> cfg.greetOnSkyBlock = v));
				l.add(header("HUD-Elemente"));
				for (var e : BlazeConfig.HUD_ELEMENTS.entrySet()) {
					String id = e.getValue()[0];
					l.add(toggle(e.getValue()[1], "Verschieben, Größe, Farbe: im HUD-Editor", () -> cfg.feature(id), v -> cfg.features.put(id, v)));
				}
			}
			case 7 -> {
				l.add(feature("K1", "Preis im Tooltip", "Blaze-Drops: Wert pro Stück/Stapel, T4-Chance, Bosse seit letztem Drop"));
				l.add(feature("K3", "Beste Verkaufsart", "Tooltip: sofort verkaufen, Verkaufsangebot (+X %), NPC oder Auktionshaus – nur Hinweis"));
				l.add(feature("K10", "Mob-Coins", "Purse-Zuwachs in der Spawnphase (Coins von normalen Mobs) – Wert steht hier im Menü"));
				if (cfg.feature("K10")) l.add(text("Mob-Coins diese Session: " + Fmt.shortNumber(BlazeUtils.MOB_COINS.session(), cfg.germanNumbers)));
				l.add(toggle("Aatrox: Slashed Pricing", "Mayor-Perk aktiv → Questkosten halb (nur falls die echte Abbuchung nicht im Chat erkannt wird, K6)",
						() -> cfg.slashedPricing, v -> cfg.slashedPricing = v));
				l.add(feature("K2", "Inventarwert", "HUD-Element: Wert des Blaze-Loots in deinem Inventar, wertvollste Posten zuerst"));
				if (cfg.feature("K2") && BlazeUtils.INV_WORTH.total() > 0) {
					var w = BlazeUtils.INV_WORTH;
					l.add(text("Gerade im Inventar: " + Fmt.shortNumber(w.total(), cfg.germanNumbers)
							+ (w.unknown() > 0 ? "  (" + w.unknown() + " Posten ohne Preis)" : "")));
				}
				// K15: Verkaufsplan – je Item die beste Verkaufsart
				l.add(feature("K15", "Verkaufsplan", "Liste deines Blaze-Loots im Inventar: je Item beste Verkaufsart (sofort, Angebot, Auktionshaus, NPC) und Wert – verkaufen machst du selbst"));
				if (cfg.feature("K15")) {
					var plan = dev.blazeutils.core.loot.SellAdvice.plan(BlazeUtils.INV_STACKS, n -> dev.blazeutils.core.loot.DropTable.find(n).isPresent(),
							BlazeUtils.PRICES::quote, cfg.sellTaxPercent);
					if (plan.isEmpty()) l.add(text(BlazeUtils.PRICES.known() == 0 ? "Keine Preise geladen." : "Kein Blaze-Loot mit Preis im Inventar."));
					double sum = 0;
					for (int i = 0; i < plan.size() && i < 10; i++) {
						var r = plan.get(i);
						sum += r.total();
						l.add(rarityText(r.count() + "× " + r.name() + "  →  " + r.advice().text() + "  ·  " + Fmt.shortNumber(r.total(), cfg.germanNumbers), r.name()));
					}
					if (plan.size() > 1) l.add(text("Zusammen: " + Fmt.shortNumber(sum, cfg.germanNumbers) + " (nach Gebühr)"));
				}
				// D4/D12: RNG-Meter
				l.add(feature("D4", "RNG-Meter", "Session-Anzeige: gewähltes Item, Fortschritt und ca. Bosse bis zur Garantie (aus der Chatzeile nach jedem Kill)"));
				if (cfg.feature("D4")) {
					var rng = BlazeUtils.RNG;
					var keys = new java.util.ArrayList<>(dev.blazeutils.core.loot.RngMeter.TARGETS.keySet());
					l.add(cycle("Gewähltes Item", "Wird automatisch aus „You set your … RNG Meter to drop …“ erkannt – hier nur falls das verpasst wurde",
							() -> rng.item().isEmpty() ? "unbekannt" : rng.item().replace("Enchanted Book (", "").replace(")", ""),
							() -> {
								int i = keys.indexOf(rng.item());
								rng.onSelected(keys.get((i + 1) % keys.size()));
								BlazeUtils.records().rngItem = rng.item();
							}));
					l.add(feature("K16", "RNG-Wert pro Stunde", "Preis des gewählten Items ÷ Ziel-XP × deine RNG-XP pro Stunde – zeigt, was das Meter „nebenbei“ verdient (Wert hier im Menü)"));
					if (cfg.feature("K16") && !rng.item().isEmpty()) {
						double v = rng.valuePerHour(BlazeUtils.PRICES.price(rng.item()).orElse(Double.NaN), BlazeUtils.SESSION.killsPerHour(), 0);
						if (v > 0) l.add(text("RNG-Wert diese Session: " + Fmt.shortNumber(v, cfg.germanNumbers) + "/h"));
					}
					if (rng.stored() >= 0) {
						long target = rng.target(0);
						int left = BlazeUtils.rngBossesLeft();
						l.add(text("Gespeichert: " + Fmt.shortNumber(rng.stored(), cfg.germanNumbers)
								+ (target > 0 ? " / " + Fmt.shortNumber(target, cfg.germanNumbers) + String.format(Locale.GERMANY, " (%.0f %%)", rng.progress(0) * 100) : "")
								+ (left >= 0 ? " · ca. " + left + " Bosse" : "")
								+ rngHours(left)));
					} else {
						l.add(text("Noch keine RNG-Zeile gesehen – kommt nach dem nächsten Kill."));
					}
					// D12: Planer – Wert pro Boss je Item
					double per = rng.xpPerKill() > 0 ? rng.xpPerKill() : Tier.IV.slayerXp;
					var plan = dev.blazeutils.core.loot.RngMeter.plan(n -> BlazeUtils.PRICES.price(n).orElse(Double.NaN), per);
					if (!plan.isEmpty()) {
						l.add(text(String.format(Locale.GERMANY, "Planer (%.0f XP/Kill): lohnt am meisten pro Boss –", per)));
						for (int i = 0; i < Math.min(4, plan.size()); i++) {
							var pl = plan.get(i);
							l.add(text("  " + (i + 1) + ". " + pl.item().replace("Enchanted Book (", "").replace(")", "") + "  "
									+ Fmt.shortNumber(pl.coinsPerBoss(), cfg.germanNumbers) + "/Boss · " + Math.round(pl.bosses()) + " Bosse"));
						}
					}
				}
				l.add(feature("D2", "Profit-Tracker", "Wert der Drops − Questkosten; Bazaar Sell Offer bzw. Lowest BIN, ganze Session wird bei jedem Abruf neu bewertet"));
				l.add(cycle("Preise abrufen alle", "Bazaar + Auktionshaus (Lowest BIN), nur auf SkyBlock – sonst alle 5 min", () -> cfg.priceRefreshSeconds + " s",
						() -> cfg.priceRefreshSeconds = cfg.priceRefreshSeconds <= 15 ? 30 : cfg.priceRefreshSeconds <= 30 ? 60 : cfg.priceRefreshSeconds <= 60 ? 300 : 15));
				l.add(cycle("Verkaufsgebühr", "Wird vom Verkaufswert abgezogen", () -> String.format(Locale.GERMANY, "%.2f %%", cfg.sellTaxPercent),
						() -> cfg.sellTaxPercent = cfg.sellTaxPercent < 1 ? 1.25 : cfg.sellTaxPercent < 1.5 ? 2.0 : 0));
				l.add(toggle("Derelict Ashe schätzen", "Kommt nie im Chat – Ø Menge je Tier × Magic Find", () -> cfg.includeDerelict, v -> cfg.includeDerelict = v));
				{
					double pph = dev.blazeutils.core.loot.SessionProfit.perHour(BlazeUtils.sessionProfit, BlazeUtils.SESSION.activeMs());
					long age = BlazeUtils.PRICES.lastUpdateMillis() < 0 ? -1 : (System.currentTimeMillis() - BlazeUtils.PRICES.lastUpdateMillis()) / 1000;
					l.add(text("Session-Profit: " + Fmt.shortNumber(BlazeUtils.sessionProfit, cfg.germanNumbers)
							+ (Double.isNaN(pph) ? "" : " · " + Fmt.shortNumber(pph, cfg.germanNumbers) + "/h")
							+ (age < 0 ? " · noch keine Preise" : " · Preise vor " + (age < 120 ? age + " s" : age / 60 + " min"))));
					long tried = BlazeUtils.PRICES.lastAttemptMillis() < 0 ? -1 : (System.currentTimeMillis() - BlazeUtils.PRICES.lastAttemptMillis()) / 1000;
					String err = BlazeUtils.PRICES.lastError();
					l.add(text("Abruf alle " + (dev.blazeutils.mc.PriceService.onSkyBlock ? cfg.priceRefreshSeconds + " s" : "5 min (nicht auf SkyBlock)")
							+ (tried < 0 ? "" : " · letzter Versuch vor " + tried + " s") + (err.isEmpty() ? " · ok" : " · " + err)));
				}
				// K18: Preis-Watchlist
				l.add(feature("K18", "Preis-Watchlist", "HUD-Element: gewählte Items mit aktuellem Preis und 24-h-Trend (Panel im HUD-Editor einschalten)"));
				l.add(feature("K17", "Profit-Meilensteine", "Kurze Feier + Ton, wenn der Session-Profit die nächste Stufe erreicht"));
				if (cfg.feature("K17")) l.add(cycle("Stufe", "Alle wie viel Coins gefeiert wird", () -> Fmt.shortNumber(cfg.profitStep, cfg.germanNumbers),
						() -> cfg.profitStep = cfg.profitStep >= 100_000_000 ? 5_000_000 : cfg.profitStep >= 50_000_000 ? 100_000_000 : cfg.profitStep >= 25_000_000 ? 50_000_000 : cfg.profitStep >= 10_000_000 ? 25_000_000 : 10_000_000));
				l.add(feature("K19", "Verkaufs-Erinnerung", "Einmalige Chatzeile, wenn dein Blaze-Loot im Inventar mehr wert ist als die Schwelle – erneut erst nach dem Verkaufen"));
				if (cfg.feature("K19")) l.add(cycle("Schwelle", "Ab diesem Inventarwert erinnern", () -> Fmt.shortNumber(cfg.sellReminderAt, cfg.germanNumbers),
						() -> cfg.sellReminderAt = cfg.sellReminderAt >= 100_000_000 ? 5_000_000 : cfg.sellReminderAt >= 50_000_000 ? 100_000_000
								: cfg.sellReminderAt >= 20_000_000 ? 50_000_000 : cfg.sellReminderAt >= 10_000_000 ? 20_000_000 : 10_000_000));
				// K9: Verbrauchskosten pro Stunde
				l.add(feature("K9", "Verbrauchskosten", "Gummy (1 pro Stunde, aktueller Preis) und eigene Kosten pro Stunde vom Profit/h abziehen"));
				if (cfg.feature("K9")) {
					l.add(toggle("Gummy einrechnen", "Re-heated Gummy Polar Bear: 1 Stück pro Stunde", () -> cfg.consumptionIncludeGummy, v -> cfg.consumptionIncludeGummy = v));
					l.add(cycle("Weitere Kosten pro Stunde", "Tränke, Pfeile, Poison … grob geschätzt", () -> Fmt.shortNumber(cfg.consumptionPerHour, cfg.germanNumbers), () -> {
						long[] steps = {0, 100_000, 250_000, 500_000, 1_000_000, 2_000_000};
						int i = 0;
						while (i < steps.length && steps[i] != cfg.consumptionPerHour) i++;
						cfg.consumptionPerHour = steps[(i + 1) % steps.length];
					}));
					double gummy = cfg.consumptionIncludeGummy ? BlazeUtils.PRICES.price("Re-heated Gummy Polar Bear").orElse(Double.NaN) : Double.NaN;
					long cost = dev.blazeutils.core.loot.Consumption.perHour(gummy, cfg.consumptionPerHour);
					double hours = BlazeUtils.SESSION.activeMs(BlazeUtils.now()) / 3_600_000.0;
					double pph = hours > 0.05 && BlazeUtils.sessionProfit != 0 ? BlazeUtils.sessionProfit / hours : Double.NaN;
					double net = dev.blazeutils.core.loot.Consumption.netPerHour(pph, cost);
					l.add(text("Verbrauch " + Fmt.shortNumber(cost, cfg.germanNumbers) + "/h"
							+ (Double.isNaN(net) ? "" : "  ·  Profit/h " + Fmt.shortNumber(pph, cfg.germanNumbers) + " → nach Verbrauch " + Fmt.shortNumber(net, cfg.germanNumbers))));
				}
				// K4/K5: Preisverlauf und Preis-Alarme
				l.add(feature("K4", "Preisverlauf", "Preise der Blaze-Drops 14 Tage lokal merken → Trend ▲▼ im Tooltip"));
				l.add(feature("K5", "Preis-Alarm", "Chat-Meldung mit Ton, wenn ein Drop über/unter deine Grenze fällt"));
				if (cfg.feature("K5")) {
					var drops = DropTable.DROPS;
					l.add(cycle("Item", "", () -> drops.get(Math.floorMod(alertItem, drops.size())).name(), () -> alertItem = (alertItem + 1) % drops.size()));
					String an = drops.get(Math.floorMod(alertItem, drops.size())).name();
					double cur = BlazeUtils.PRICES.price(an).orElse(Double.NaN);
					int[] pct = {-25, -10, 10, 25, 50};
					int pc = pct[Math.floorMod(alertStep, pct.length)];
					l.add(cycle("Grenze", Double.isNaN(cur) ? "Preis noch unbekannt" : "aktuell " + Fmt.shortNumber(cur, cfg.germanNumbers),
							() -> (pc > 0 ? "+" : "") + pc + " %" + (Double.isNaN(cur) ? "" : " = " + Fmt.shortNumber(cur * (1 + pc / 100.0), cfg.germanNumbers)),
							() -> alertStep = (alertStep + 1) % pct.length));
					l.add(button("Alarm hinzufügen", Double.isNaN(cur) ? "Erst Preise laden" : (pc > 0 ? "über " : "unter ") + Fmt.shortNumber(cur * (1 + pc / 100.0), cfg.germanNumbers), () -> {
						if (Double.isNaN(cur)) return;
						BlazeUtils.records().priceAlerts.alerts.add(new dev.blazeutils.core.loot.PriceAlerts.Alert(an, pc > 0, Math.round(cur * (1 + pc / 100.0))));
						BlazeUtils.records().save();
					}));
					for (var a : List.copyOf(BlazeUtils.records().priceAlerts.alerts)) {
						l.add(button("✘ " + a.title() + Fmt.shortNumber(a.price, cfg.germanNumbers), "Klick entfernt den Alarm", () -> {
							BlazeUtils.records().priceAlerts.alerts.remove(a);
							BlazeUtils.records().save();
						}));
					}
				}
				long last = BlazeUtils.PRICES.lastUpdateMillis();
				l.add(text("Preise: " + (last < 0 ? "noch nicht geladen" : BlazeUtils.PRICES.known() + " Items, Stand vor "
						+ Fmt.timeShort(System.currentTimeMillis() - last)) + (BlazeUtils.PRICES.lastError().isEmpty() ? "" : " · " + BlazeUtils.PRICES.lastError())));
				l.add(button("Preise jetzt aktualisieren", "", () -> {
					BlazeUtils.PRICES.start();
					java.util.concurrent.CompletableFuture.runAsync(BlazeUtils.PRICES::refreshNow);
				}));
				l.add(button("Session-Profit zurücksetzen", "", () -> {
					BlazeUtils.sessionProfit = 0;
					BlazeUtils.SESSION_PROFIT.clear();
					BlazeUtils.PROFIT_CURVE.clear();
					BlazeUtils.PROFIT_RARE.clear();
				}));
				if (cfg.feature("K18")) {
					l.add(header("Watchlist-Items (" + cfg.watchItems.size() + " gewählt)"));
					for (var d : dev.blazeutils.core.loot.DropTable.DROPS) {
						if (d.spawnPhase() || d.chancePercentT4() >= 100) continue;
						String n = d.name();
						l.add(toggle(n.replace("Enchanted Book (", "").replace(")", ""), "",
								() -> cfg.watchItems.contains(n), v -> {
									cfg.watchItems.remove(n);
									if (v) cfg.watchItems.add(n);
								}));
					}
				}
				addTierCompare(l, cfg);
				// D17: Session-Loot
				var rows = dev.blazeutils.core.loot.SessionLoot.table(BlazeUtils.SESSION.runs(), BlazeUtils.PRICES::price, lootSort);
				l.add(header("Loot dieser Session"));
				l.add(cycle("Sortieren nach", "", () -> switch (lootSort) {
					case VALUE -> "Wert";
					case COUNT -> "Menge";
					case RARITY -> "Seltenheit";
				}, () -> lootSort = dev.blazeutils.core.loot.SessionLoot.Sort.values()[(lootSort.ordinal() + 1) % 3]));
				if (rows.isEmpty()) l.add(text("Noch keine Drops in dieser Session."));
				for (var r : rows) {
					l.add(rarityText(r.amount() + "× " + r.item() + (r.drops() > 1 && r.amount() != r.drops() ? "  (" + r.drops() + " Drops)" : "")
							+ (r.value() > 0 ? "   ·   " + Fmt.shortNumber(r.value(), cfg.germanNumbers) : ""), r.item()));
				}
				if (!rows.isEmpty()) l.add(text("Summe: " + Fmt.shortNumber(dev.blazeutils.core.loot.SessionLoot.total(rows), cfg.germanNumbers)
						+ "  (Preise wie im Profit-Tracker, ohne Gebühr)"));
				// K13: Profit-Verlauf
				l.add(feature("K13", "Profit-Verlauf", "Kumulierter Session-Profit als Balkenzeile, │ = seltener Drop"));
				if (cfg.feature("K13") && BlazeUtils.PROFIT_CURVE.size() >= 2) {
					var curve = BlazeUtils.PROFIT_CURVE;
					l.add(text("Profit  " + dev.blazeutils.core.stats.Sparkline.withMarks(curve, BlazeUtils.PROFIT_RARE) + "  → "
							+ Fmt.shortNumber(curve.get(curve.size() - 1), cfg.germanNumbers)));
				}
				// D15: Shards (Session und gesamt laut Historie)
				l.add(feature("D15", "Shard-Tracker", "Inferno Demonlord Shard und Paragon Shard zählen, mit Wert"));
				if (cfg.feature("D15")) {
					List<String> sessionDrops = new java.util.ArrayList<>();
					for (var r : BlazeUtils.SESSION.runs()) for (var d : r.drops()) sessionDrops.add(d.amount() + "x " + d.item());
					List<String> allDrops = new java.util.ArrayList<>();
					for (var e : BlazeUtils.records().history) allDrops.addAll(e.drops);
					var se = dev.blazeutils.core.loot.Shards.count(sessionDrops);
					var all = dev.blazeutils.core.loot.Shards.count(allDrops);
					for (String n : dev.blazeutils.core.loot.Shards.NAMES) {
						var pr = BlazeUtils.PRICES.price(n);
						String val = pr.isPresent() && all.get(n) > 0 ? "  ·  Wert " + Fmt.shortNumber(pr.getAsDouble() * all.get(n), cfg.germanNumbers) : "";
						l.add(text(n + ":  Session " + se.get(n) + "  ·  Historie (max. 500 Runs) " + all.get(n) + val));
					}
				}
				// K21: Profit-Anteile je Drop (ganze Historie)
				l.add(feature("K21", "Profit-Anteile je Drop", "Welcher Drop hat über alle Runs wie viel Prozent deines Drop-Werts gebracht (aktuelle Preise)"));
				if (cfg.feature("K21")) {
					List<String> hist = new java.util.ArrayList<>();
					for (var e : BlazeUtils.records().history) hist.addAll(e.drops);
					var share = dev.blazeutils.core.loot.DropShare.of(hist, BlazeUtils.PRICES::price, 8);
					if (share.isEmpty()) l.add(text("Noch keine Drops mit Preis in der Historie."));
					for (var r : share) {
						l.add(rarityText(String.format(java.util.Locale.ROOT, "%3.0f %% ", r.percent()) + dev.blazeutils.core.loot.DropShare.bar(r.percent())
								+ "  " + r.item() + "  ·  " + Fmt.shortNumber(r.value(), cfg.germanNumbers), r.item()));
					}
				}
			}
			case 8 -> {
				// F8: Notiz zum letzten Run
				l.add(input("Notiz zum letzten Run", "z. B. „neues Pet“ oder „Lag-Spike“ – steht dann in der Historie", noteInput));
				l.add(button("Notiz speichern", "", () -> {
					boolean ok = BlazeUtils.records().noteLast(noteInput.text);
					BlazeUtils.flash(ok ? "Notiz gespeichert" : "Noch kein Run vorhanden", 2_500);
					if (ok) noteInput.text = "";
				}));
				// C22: Setup-Tag
				if (cfg.feature("C22")) {
					String cur = BlazeUtils.records().currentTag;
					l.add(input("Setup-Tag" + (cur.isEmpty() ? "" : " (aktuell: " + cur + ")"),
							"z. B. „Phoenix“ oder „Aurora“ – gilt für alle folgenden Runs, leer lassen = kein Tag", tagInput));
					l.add(button("Tag übernehmen", "", () -> {
						String t = BlazeUtils.setTag(tagInput.text);
						BlazeUtils.flash(t.isEmpty() ? "Setup-Tag entfernt" : "Setup-Tag: " + t, 2_500);
					}));
				}
				l.add(cycle("Tier", "Welche Runs angezeigt werden", () -> runTierFilter == 0 ? "alle" : "T" + runTierFilter,
						() -> runTierFilter = (runTierFilter + 1) % 5));
				var hist = BlazeUtils.records().history;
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
							+ (e.drops.isEmpty() ? "" : " · " + String.join(", ", e.drops))
							+ (e.note == null || e.note.isEmpty() ? "" : " · Notiz: " + e.note)
							+ (e.tag == null || e.tag.isEmpty() ? "" : " · Tag: " + e.tag);
					final long key = e.dateMillis;
					l.add(new Item(Kind.BUTTON, "T" + tn + "   " + res + "   ·   " + when, desc, null, null,
							() -> expandedRun = expandedRun == key ? -1 : key, () -> expandedRun == key ? "▾" : "▸"));
					if (expandedRun == key && e.gear != null) {
						String gd = dev.blazeutils.core.prep.GearSnapshot.describe(e.gear);
						if (!gd.isEmpty()) l.add(text("      " + gd)); // E16
					}
					if (expandedRun == key && e.timeline != null && !e.timeline.isEmpty()) {
						// B35: Zeitleiste des Kampfs
						l.add(text("      " + dev.blazeutils.core.state.FightTimeline.decode(e.timeline).summary(Fmt::timeShort)));
					}
					// C30: DPS-Verlauf
					if (expandedRun == key && cfg.feature("C30") && e.dps != null && e.dps.length > 1) {
						List<Double> v = new java.util.ArrayList<>();
						for (int d : e.dps) v.add((double) d);
						List<Integer> mk = new java.util.ArrayList<>();
						if (e.dpsMarks != null) for (int m : e.dpsMarks) mk.add(m);
						int max = 0;
						for (int d : e.dps) max = Math.max(max, d);
						l.add(text("      DPS  " + dev.blazeutils.core.stats.Sparkline.withMarks(v, mk) + "  (max " + Fmt.shortNumber(max, cfg.germanNumbers) + "/s, │ = Phase)"));
					}
					if (expandedRun == key && tn > 0 && e.segmentEnds != null) {
						Tier t = Tier.fromNumber(tn).orElseThrow();
						long[] d = SplitRecords.durations(e.segmentEnds);
						long[] best = BlazeUtils.records().forTier(t).bestSegments;
						long[] pbD = BlazeUtils.records().forTier(t).pbTotal() > 0 ? SplitRecords.durations(BlazeUtils.records().forTier(t).pbEnds) : new long[0];
						for (int k = 0; k < t.segmentNames().size() && k < d.length; k++) {
							String vs = k < best.length && best[k] > 0 && d[k] >= 0 ? "   (Best " + Fmt.time(best[k]) + ", " + Fmt.delta(d[k] - best[k]) + ")" : "";
							// C12: Vergleich mit dem PB-Run, Abschnitt für Abschnitt
							if (k < pbD.length && pbD[k] > 0 && d[k] >= 0) vs += "   vs PB " + Fmt.delta(d[k] - pbD[k]);
							l.add(text("      " + t.segmentNames().get(k) + ":  " + Fmt.time(d[k]) + vs));
						}
					}
				}
				if (shown == 0) l.add(text("Noch keine Runs" + (runTierFilter == 0 ? "." : " für T" + runTierFilter + ".")));
				// L10: persönliche Top 10
				if (runTierFilter != 0) {
					String tn = Tier.fromNumber(runTierFilter).map(Tier::name).orElse("");
					// C22: Ø Kill-Zeit je Setup-Tag
					var tagRows = cfg.feature("C22") ? dev.blazeutils.core.stats.TagStats.of(BlazeUtils.records().facts(), tn) : List.<dev.blazeutils.core.stats.TagStats.Row>of();
					if (tagRows.size() >= 2) {
						l.add(header("Setups T" + runTierFilter + " (Ø Kill-Zeit)"));
						for (var r : tagRows) l.add(text(r.tag() + ":  " + Fmt.time(r.meanMs()) + "  (" + Fmt.delta(r.deltaMs()) + " zum Ø, " + r.runs() + " Runs)"));
					}
					// E16: dasselbe automatisch nach Ausrüstung (Brustpanzer · Pet)
					var gearRows = cfg.feature("E16") ? dev.blazeutils.core.stats.TagStats.of(BlazeUtils.records().facts(true), tn) : List.<dev.blazeutils.core.stats.TagStats.Row>of();
					if (gearRows.size() >= 2) {
						l.add(header("Ausrüstung T" + runTierFilter + " (Ø Kill-Zeit)"));
						for (var r : gearRows) l.add(text((r.tag().equals("ohne Tag") ? "unbekannt" : r.tag()) + ":  " + Fmt.time(r.meanMs())
								+ "  (" + Fmt.delta(r.deltaMs()) + " zum Ø, " + r.runs() + " Runs)"));
					}
					List<dev.blazeutils.core.stats.TopRuns.Entry> entries = new java.util.ArrayList<>();
					for (var e : hist) {
						if (!tn.equals(e.tier) || !"KILLED".equals(e.outcome) || e.segmentEnds == null || e.segmentEnds.length == 0) continue;
						entries.add(new dev.blazeutils.core.stats.TopRuns.Entry(e.segmentEnds[e.segmentEnds.length - 1], e.dateMillis, e.lag));
					}
					var top = dev.blazeutils.core.stats.TopRuns.top(entries, 10);
					if (!top.isEmpty()) {
						l.add(header("Top 10 T" + runTierFilter));
						for (int r = 0; r < top.size(); r++) {
							var t = top.get(r);
							String when = java.time.Instant.ofEpochMilli(t.dateMillis()).atZone(java.time.ZoneId.systemDefault()).format(df);
							l.add(text((r + 1) + ".  " + Fmt.time(t.totalMs()) + "   ·   " + when + (t.lag() ? "   · LAG" : "")));
						}
					}
					// C33: Verteilung der Kill-Zeiten
					if (cfg.feature("C33")) {
						long[] ks = new long[entries.size()];
						for (int k = 0; k < ks.length; k++) ks[k] = entries.get(k).totalMs();
						var buckets = dev.blazeutils.core.stats.KillHistogram.of(ks);
						if (!buckets.isEmpty()) {
							l.add(header("Kill-Zeiten T" + runTierFilter + " (" + ks.length + " Kills)"));
							for (var b : buckets)
								l.add(text(Fmt.timeShort(b.fromMs()) + "–" + Fmt.timeShort(b.toMs()) + "   " + (b.bar().isEmpty() ? "·" : b.bar()) + "  " + b.count()));
							long last = ks[ks.length - 1];
							int pct = dev.blazeutils.core.stats.KillHistogram.fasterThanPercent(ks, last);
							l.add(text("Median " + Fmt.time(dev.blazeutils.core.stats.KillHistogram.percentile(ks, 0.5))
									+ "  ·  90 % unter " + Fmt.time(dev.blazeutils.core.stats.KillHistogram.percentile(ks, 0.9))
									+ (pct >= 0 ? "  ·  letzter Kill " + Fmt.time(last) + " schneller als " + pct + " %" : "")));
							long sd = dev.blazeutils.core.stats.KillHistogram.spreadMs(ks);
							if (sd >= 0) l.add(text("Konstanz: ±" + String.format(java.util.Locale.GERMANY, "%.1f s", sd / 1000.0) + "  (" + dev.blazeutils.core.stats.KillHistogram.consistency(ks)
									+ ")  ·  mittlere 50 % zwischen " + Fmt.time(dev.blazeutils.core.stats.KillHistogram.percentile(ks, 0.25))
									+ " und " + Fmt.time(dev.blazeutils.core.stats.KillHistogram.percentile(ks, 0.75))));
						}
					}
					// C34: Fehler-Trend (falsche Treffer der letzten Kills)
					if (cfg.feature("C34")) {
						List<Integer> wh = new java.util.ArrayList<>();
						for (var e : hist) if (tn.equals(e.tier) && "KILLED".equals(e.outcome)) wh.add(e.wrongHits);
						var et = dev.blazeutils.core.stats.ErrorTrend.of(wh);
						if (et != null) {
							l.add(header("Falsche Treffer T" + runTierFilter + " (letzte " + et.values().size() + " Kills)"));
							l.add(text(dev.blazeutils.core.stats.Sparkline.of(et.values()) + String.format(Locale.GERMANY, "   Ø vorher %.1f → zuletzt %.1f   ", et.earlier(), et.recent())
									+ (et.dir() < 0 ? "↓ besser" : et.dir() > 0 ? "↑ mehr Fehler" : "→ gleich")));
						}
					}
				} else {
					l.add(text("Tipp: Tier wählen → Top 10 der schnellsten Runs."));
				}
				l.add(header("Auswertungen an/aus"));
				l.add(feature("C30", "DPS-Verlauf", "Runs-Seite → Run aufklappen: DPS über den Kampf als Balkenzeile, │ = Phasengrenze"));
				l.add(feature("C33", "Kill-Zeit-Verteilung", "Runs-Seite → Tier wählen: Balken je Zeitklasse, Median, 90-%-Wert und wie gut dein letzter Kill war"));
				l.add(feature("C34", "Fehler-Trend", "Runs-Seite → Tier wählen: falsche Treffer der letzten 20 Kills als Verlauf, wirst du besser?"));
				l.add(feature("C35", "Müdigkeits-Hinweis", "Chatzeile, wenn deine letzten 5 Kills ≥ 15 % langsamer sind als vorher in der Session (ab 10 Kills, einmal bis du wieder schneller bist)"));
			}
			case 9 -> {
				l.add(feature("J1", "Carry-Bosse automatisch zählen", "Boss mit „<Kunde>'s SLAYER BOSS“ stirbt → +1 für den Kunden"));
				l.add(feature("J6", "Einnahmen", "Heute / 7 Tage / gesamt und Ø pro Carry-Boss"));
				l.add(feature("J7", "Kunden-Notizen", "Freitext pro Kunde, auch im Carry-Panel"));
				l.add(feature("J12", "Preisrechner", "Vorschlagspreise je Tier mit Mengenrabatt"));
				l.add(feature("J13", "Kill-Protokoll", "Jeder Kill mit Uhrzeit, kopierbar als Nachweis"));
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
					BlazeUtils.CARRY.add(carryInput.text, carryTier, carryCount, carryPrice);
					BlazeUtils.saveCarry();
					carryInput.text = "";
					focused = null;
				}));
				var book = BlazeUtils.CARRY;
				// J6: Einnahmen
				if (cfg.feature("J6") && (book.totalEarned > 0 || book.totalKills > 0)) {
					long nowMs = System.currentTimeMillis();
					long dayStart = java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
					l.add(header("Carry-Einnahmen"));
					l.add(text("Heute " + Fmt.shortNumber(book.earnedSince(dayStart), cfg.germanNumbers)
							+ "  ·  7 Tage " + Fmt.shortNumber(book.earnedSince(nowMs - 7L * 86_400_000L), cfg.germanNumbers)
							+ "  ·  gesamt " + Fmt.shortNumber(book.totalEarned, cfg.germanNumbers)));
					long avg = book.averagePerBoss();
					l.add(text("Carry-Bosse heute " + book.killsSince(dayStart) + "  ·  insgesamt " + book.totalKills
							+ (avg >= 0 ? "  ·  Ø " + Fmt.shortNumber(avg, cfg.germanNumbers) + " pro Boss" : "")));
				}
				// J12: Preisrechner
				if (cfg.feature("J12")) {
					l.add(header("Preisrechner"));
					l.add(cycle("Tier", "", () -> "T" + quoteTier, () -> quoteTier = quoteTier % 4 + 1));
					l.add(cycle("Preis pro Boss T" + quoteTier, "Dein Vorschlagspreis – wird gespeichert",
							() -> Fmt.shortNumber(book.tierPrices[quoteTier - 1], cfg.germanNumbers), () -> {
								int i = 0;
								while (i < CARRY_PRICES.length && CARRY_PRICES[i] != book.tierPrices[quoteTier - 1]) i++;
								book.tierPrices[quoteTier - 1] = CARRY_PRICES[(i + 1) % CARRY_PRICES.length];
								BlazeUtils.saveCarry();
							}));
					l.add(cycle("Anzahl Bosse", "", () -> Integer.toString(quoteCount), () -> {
						int i = 0;
						while (i < CARRY_COUNTS.length && CARRY_COUNTS[i] != quoteCount) i++;
						quoteCount = CARRY_COUNTS[(i + 1) % CARRY_COUNTS.length];
					}));
					l.add(cycle("Rabatt", "Mengenrabatt ab " + book.discountFrom + " Bossen", () -> book.discountPercent + " % ab " + book.discountFrom, () -> {
						book.discountPercent = book.discountPercent >= 25 ? 0 : book.discountPercent + 5;
						BlazeUtils.saveCarry();
					}));
					long q = book.quote(quoteTier, quoteCount);
					l.add(text("Gesamt: " + Fmt.shortNumber(q, cfg.germanNumbers) + "  (" + quoteCount + "× T" + quoteTier + ")"));
					l.add(button("Angebot kopieren", "Text in die Zwischenablage – senden machst du selbst",
							() -> Minecraft.getInstance().keyboardHandler.setClipboard(quoteCount + "x T" + quoteTier + " Blaze: "
									+ Fmt.shortNumber(q, cfg.germanNumbers) + " Coins")));
				}
				if (cfg.feature("J7")) l.add(input("Notiz für Kunden", "Erst Text eingeben, dann beim Kunden „Notiz übernehmen“", carryNoteInput));
				for (var c : BlazeUtils.CARRY.customers) {
					l.add(header(c.name + "  ·  " + c.done + "/" + c.ordered + " T" + c.tier + (c.finished() ? "  ✔" : "")));
					if (cfg.feature("J7") && c.note != null && !c.note.isEmpty()) l.add(text("Notiz: " + c.note));
					if (cfg.feature("J7")) l.add(button("Notiz übernehmen", carryNoteInput.text.isBlank() ? "Leeres Feld = Notiz löschen" : "„" + carryNoteInput.text.strip() + "“", () -> {
						c.note = carryNoteInput.text.strip();
						carryNoteInput.text = "";
						BlazeUtils.saveCarry();
					}));
					if (cfg.feature("J13") && !c.killTimes.isEmpty()) l.add(button("Kill-Protokoll kopieren", c.killTimes.size() + " Kills mit Uhrzeit in die Zwischenablage",
							() -> Minecraft.getInstance().keyboardHandler.setClipboard(dev.blazeutils.core.carry.CarryBook.killLog(c, java.time.ZoneId.systemDefault()))));
					l.add(text("Preis " + Fmt.shortNumber(c.pricePerBoss, cfg.germanNumbers) + " pro Boss  ·  bezahlt "
							+ Fmt.shortNumber(c.paid, cfg.germanNumbers) + "  ·  " + (c.owed() >= 0 ? "offen " : "Guthaben ")
							+ Fmt.shortNumber(Math.abs(c.owed()), cfg.germanNumbers)));
					l.add(button("+1 Boss erledigt", "Falls die automatische Zählung etwas verpasst hat", () -> {
						BlazeUtils.CARRY.markKill(c.name, System.currentTimeMillis());
						BlazeUtils.saveCarry();
					}));
					l.add(button("−1 Boss", "", () -> {
						BlazeUtils.CARRY.undoKill(c.name);
						BlazeUtils.saveCarry();
					}));
					l.add(button("Offenen Betrag als bezahlt markieren", "", () -> {
						if (c.owed() > 0) BlazeUtils.CARRY.pay(c.name, c.owed());
						BlazeUtils.saveCarry();
					}));
					l.add(button("Quittung kopieren", "Text in die Zwischenablage – senden machst du selbst",
							() -> Minecraft.getInstance().keyboardHandler.setClipboard(dev.blazeutils.core.carry.CarryBook.receipt(c))));
					l.add(danger("Kunde entfernen", "", "carry-" + c.name, () -> {
						BlazeUtils.CARRY.remove(c.name);
						BlazeUtils.saveCarry();
					}));
				}
				if (BlazeUtils.CARRY.customers.isEmpty()) l.add(text("Noch keine Kunden. Carry-Anzeige erscheint, sobald jemand eingetragen ist."));
			}
			default -> {
				l.add(header("Was der Mod darf"));
				l.add(text("BlazeUtils zeigt nur an, was das Spiel ohnehin zeigt, und führt eigene Statistik."));
				l.add(text("Er klickt nie, wechselt keine Items, sendet keine Befehle und verändert keine Pakete."));
				l.add(text("Hypixel erlaubt offiziell nur kosmetische Mods – SkyBlock-Hilfsmods laufen auf eigenes Risiko."));
				l.add(text("Grüner Punkt = unkritisch · gelber Punkt = Graubereich, standardmäßig aus. Maus über einen Schalter zeigt den Grund."));
				l.add(header("Warum ist das erlaubt?"));
				for (var r : dev.blazeutils.core.rules.FeatureRules.all().values()) {
					if (r.light() != dev.blazeutils.core.rules.FeatureRules.Light.GREEN) continue;
					l.add(text(r.id() + ":  " + r.why()));
				}
				if (!BlazeUtils.otherMods.isEmpty()) {
					l.add(header("Andere Mods"));
					for (var m : BlazeUtils.otherMods) l.add(text(dev.blazeutils.core.rules.ModCompat.hint(m)));
				}
				l.add(header("Fehlersuche"));
				l.add(feature("R1", "Signal-Monitor", "Kleine Liste oben rechts: die letzten 15 erkannten Signale (Chat, Sidebar, Namensschilder)"));
				l.add(feature("R8", "Performance-Overlay", "µs pro Frame für die HUD-Elemente, Scan-Dauer und -Intervall, Anzahl Namensschilder"));
				// I5: Warnungs-Verlauf
				var alerts = BlazeUtils.ALERTS.entries();
				if (!alerts.isEmpty()) {
					l.add(header("Letzte Warnungen"));
					java.time.format.DateTimeFormatter hms = java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss");
					for (int i = 0; i < alerts.size() && i < 30; i++) {
						var a = alerts.get(i);
						l.add(text(java.time.Instant.ofEpochMilli(a.at()).atZone(java.time.ZoneId.systemDefault()).format(hms) + "   " + a.text()
								+ (a.repeats() > 1 ? "  ×" + a.repeats() : "")));
					}
				}
				l.add(header("Muster-Tester"));
				l.add(input("Zeile testen", "Chat- oder Namensschild-Text einfügen (Strg+V) – zeigt, was erkannt und gefiltert wird", patternInput));
				if (!patternInput.text.isBlank()) {
					for (String line : dev.blazeutils.core.parse.PatternTester.test(patternInput.text, chat)) l.add(text("   " + line));
				}
				// M1: Attunement-Trainer
				l.add(header("Training"));
				l.add(feature("M10", "Neuling-Modus", "Erklärzeile über dem Attunement („SPIRIT = Twilight-Linie“), geht nach 25 Kills von selbst aus"));
				l.add(text("Wiki: /blazeutils wiki <Begriff> schreibt einen Link in den Chat (öffnet erst nach Klick)."));
				l.add(button("Säulen-Trainer starten", "Übungsspiel offline: 8 Treffer in 7 s auf ein wanderndes Ziel – " + PillarTrainerScreen.bestText(),
						() -> Minecraft.getInstance().gui.setScreen(new PillarTrainerScreen())));
				l.add(button("Attunement-Trainer starten", "Übungsspiel offline: Dolch wählen, umschalten, zuschlagen – " + TrainerScreen.bestText(),
						() -> Minecraft.getInstance().gui.setScreen(new TrainerScreen())));
				// M3: Mechanik-Lexikon
				l.add(header("Mechanik-Lexikon"));
				l.add(cycle("Tier", "Nur Fähigkeiten zeigen, die bei diesem Tier vorkommen", () -> lexiconTier == 0 ? "alle" : "T" + lexiconTier,
						() -> lexiconTier = (lexiconTier + 1) % 5));
				for (var e : dev.blazeutils.core.coach.Lexicon.forTier(lexiconTier)) {
					l.add(text(e.name() + "  (ab T" + e.minTier() + ")"));
					l.add(text("• " + e.text()));
					l.add(text("• Tipp: " + e.tip()));
				}
				// M4: Tier-Guide
				l.add(header("Tier-Guide"));
				l.add(cycle("Tier", "Karte für dieses Tier", () -> "T" + guideTier, () -> guideTier = guideTier % 4 + 1));
				for (var sec : dev.blazeutils.core.coach.TierGuide.of(guideTier)) {
					l.add(text(sec.title()));
					for (String line : sec.lines()) l.add(text("• " + line));
				}
				Tier gt = Tier.fromNumber(guideTier).orElse(Tier.IV);
				var rec = BlazeUtils.records().forTier(gt);
				if (rec.pbTotal() > 0) l.add(text("Deine PB auf T" + guideTier + ": " + Fmt.time(rec.pbTotal())));
				// M8: Glossar
				l.add(header("Glossar"));
				for (String[] gl : dev.blazeutils.core.coach.Lexicon.GLOSSARY) {
					l.add(text(gl[0] + ": " + gl[1]));
				}
				l.add(button("Erstkontakt-Tipps zurücksetzen", "Zeigt die einmaligen Tipps (M5) beim nächsten Mal wieder", () -> {
					BlazeUtils.records().tipsSeen.clear();
					BlazeUtils.records().save();
				}));
				l.add(header("Hilfe"));
				l.add(text("Menü öffnen: Taste (Steuerung → BlazeUtils) oder /blazeutils · alle Befehle: /blazeutils help"));
				l.add(text("Probleme? Einstellungen › Diagnose › „Debug-Dump speichern“ und die Datei weitergeben."));
			}
		}
		return l;
	}

	/** C2: Zeitverlust-Analyse je Tier (ab 3 erfolgreichen Runs). */
	private static void addAnalysis(List<Item> l, Tier t) {
		List<long[]> ends = new ArrayList<>();
		List<Integer> wrong = new ArrayList<>();
		List<int[]> wrongBySeg = new ArrayList<>();
		for (var e : BlazeUtils.records().history) {
			if (!"KILLED".equals(e.outcome) || !t.name().equals(e.tier) || e.partial || e.segmentEnds == null) continue;
			ends.add(e.segmentEnds);
			wrong.add(e.wrongHits);
			wrongBySeg.add(e.wrongBySegment);
		}
		if (ends.size() < 3) return;
		List<long[]> recent = ends.subList(Math.max(0, ends.size() - 20), ends.size());
		var r = dev.blazeutils.core.stats.SplitAnalysis.analyze(t.segmentNames(), recent,
				wrong.subList(Math.max(0, wrong.size() - 20), wrong.size()));
		l.add(header("Analyse T" + t.number + " – letzte " + r.runs() + " Runs"));
		l.add(text("Ø " + Fmt.time(Math.round(r.meanTotalMs())) + "   ·   Best " + Fmt.time(r.bestTotalMs())
				+ (Double.isNaN(r.meanWrongHits()) ? "" : String.format(Locale.GERMANY, "   ·   Ø falsche Treffer %.1f", r.meanWrongHits()))));
		// C5: falsche Treffer je Abschnitt (letzte 20) und Verlauf (letzte 10 gegen die 10 davor)
		double[] wrongMean = dev.blazeutils.core.stats.DaggerDiscipline.perSegmentMean(
				wrongBySeg.subList(Math.max(0, wrongBySeg.size() - 20), wrongBySeg.size()), t.segmentNames().size());
		int worst = dev.blazeutils.core.stats.DaggerDiscipline.worstSegment(wrongMean);
		for (int i = 0; i < r.segments().size(); i++) {
			var seg = r.segments().get(i);
			if (seg.samples() == 0) continue;
			String lever = i == r.lever() ? "   ← größter Hebel (bis -" + Fmt.timeShort(Math.round(seg.potentialMs())) + ")" : "";
			String wrongTxt = i < wrongMean.length && !Double.isNaN(wrongMean[i]) && wrongMean[i] > 0
					? String.format(Locale.GERMANY, "  ·  ✗ %.1f", wrongMean[i]) + (i == worst ? " (meiste)" : "") : "";
			l.add(text(seg.name() + ":  Ø " + Fmt.timeShort(Math.round(seg.meanMs())) + "  ·  Best " + Fmt.timeShort(seg.bestMs())
					+ "  ·  ±" + Math.round(seg.stdDevMs() / 1000) + "s" + wrongTxt + lever));
		}
		var trend = dev.blazeutils.core.stats.DaggerDiscipline.trend(wrong, 10);
		if (!Double.isNaN(trend.change())) {
			l.add(text(String.format(Locale.GERMANY, "Dolch-Disziplin: Ø %.1f falsche Treffer (letzte 10) gegen %.1f davor  %s",
					trend.recent(), trend.before(), trend.improving() ? "↓ besser" : trend.change() > 0.05 ? "↑ schlechter" : "→ gleich")));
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
		var entries = BlazeUtils.records().analyticsEntries();
		boolean any = false;
		for (Tier t : Tier.values()) {
			double rate = dev.blazeutils.core.stats.RunAnalytics.failRate(entries, t.name());
			if (Double.isNaN(rate)) continue;
			if (!any) {
				l.add(header("Fail-Analyse"));
				any = true;
			}
			var reasons = dev.blazeutils.core.stats.RunAnalytics.failReasons(entries, t.name());
			StringBuilder sb = new StringBuilder("T" + t.number + ":  " + Math.round(rate * 100) + " % nicht getötet");
			reasons.forEach((k, v) -> sb.append("  ·  ").append(k).append(" ").append(v));
			l.add(text(sb.toString()));
		}
	}

	/** K7 + D6: Was lohnt sich bei deinem Tempo? */
	private static void addTierCompare(List<Item> l, BlazeConfig cfg) {
		var rates = dev.blazeutils.core.stats.RunAnalytics.tierRates(BlazeUtils.records().analyticsEntries(), 20_000);
		double ev = dev.blazeutils.core.stats.RunAnalytics.expectedRareValueT4(BlazeUtils.PRICES::price);
		if (rates.isEmpty() && ev <= 0) return;
		l.add(header("Tier-Vergleich (deine Zeiten + 20 s fürs Neuholen)"));
		dev.blazeutils.core.stats.RunAnalytics.TierRates bestXp = null, bestCoins = null;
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

	/** D4: Spielzeit bis zur RNG-Garantie bei deinem Session-Tempo (ab 3 Kills). */
	private static String rngHours(int bossesLeft) {
		var se = BlazeUtils.SESSION;
		if (bossesLeft <= 0 || se.kills() < 3) return "";
		double h = dev.blazeutils.core.stats.Stats.hoursUntil(bossesLeft, se.killsPerHour());
		if (Double.isInfinite(h)) return "";
		return h < 1 ? " · ≈ " + Math.max(1, Math.round(h * 60)) + " min" : String.format(Locale.GERMANY, " · ≈ %.1f h", h);
	}

	/** D13: Zeile in Seltenheitsfarbe des Items (Schalter D13). */
	private Item rarityText(String label, String item) {
		Item it = text(label);
		if (BlazeUtils.config().feature("D13")) TEXT_COLOR.put(it, dev.blazeutils.core.loot.DropRarity.forItem(item));
		return it;
	}

	private static String tierNumber(String roman) {
		return Tier.parse(roman).map(t -> Integer.toString(t.number)).orElse("?");
	}

	/** D1: Trockenphasen aus der Run-Historie (nur getötete Bosse). */
	public static java.util.Map<String, dev.blazeutils.core.loot.DropStats.ItemStat> dropStats() {
		List<List<String>> bosses = new ArrayList<>();
		for (var e : BlazeUtils.records().history) {
			if (!"KILLED".equals(e.outcome)) continue;
			List<String> items = new ArrayList<>();
			for (String d : e.drops) {
				int x = d.indexOf("x ");
				items.add(x > 0 ? d.substring(x + 2) : d);
			}
			bosses.add(items);
		}
		return dev.blazeutils.core.loot.DropStats.compute(bosses);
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
		BlazeConfig cfg = BlazeUtils.config();
		Item it = toggle(label, desc, () -> cfg.feature(id), v -> cfg.features.put(id, v));
		FEATURE_ID.put(it, id);
		return it;
	}

	/** N15: Feature-ID je Schalter, für Ampel und „Warum erlaubt?“. */
	private static final java.util.Map<Item, String> FEATURE_ID = new java.util.IdentityHashMap<>();
	private String hoveredFeature;

	private static Item group(ChatFilterSettings s, String key, String label, String desc) {
		return toggle(label, desc, () -> s.isHidden(key), v -> s.hide.put(key, v));
	}

	private static Item button(String label, String desc, Runnable action) {
		return new Item(Kind.BUTTON, label, desc, null, null, action, null);
	}

	private static Item cycle(String label, String desc, Supplier<String> value, Runnable next) {
		return new Item(Kind.CYCLE, label, desc, null, null, next, value);
	}

	/** C6/L8: „LVL 8: noch 163× T4 ≈ 9,4 h · bei 8,4 h/Woche etwa am 22.12.2026“, null ohne Tempo. */
	private static String levelForecast(int lvl, BlazeConfig cfg) {
		var store = BlazeUtils.records();
		var sessions = store.sessions == null ? java.util.List.<dev.blazeutils.core.stats.SessionSummary>of() : store.sessions;
		double perHour = BlazeUtils.SESSION.kills() >= 3 ? BlazeUtils.SESSION.killsPerHour() : Double.NaN;
		String tierName = "IV";
		if (!sessions.isEmpty()) {
			var last = sessions.get(sessions.size() - 1);
			if (Double.isNaN(perHour) && last.kills >= 3) perHour = last.killsPerHour();
			if (!last.mainTier.isEmpty()) tierName = last.mainTier;
		}
		if (Double.isNaN(perHour) || perHour <= 0) return null;
		Tier tier = Tier.parse(tierName).orElse(Tier.IV);
		int bosses = dev.blazeutils.core.goals.SlayerLevel.bossesToLevel(lvl, store.xpToNext, lvl + 1, tier.slayerXp, cfg.slayerXpMultiplier);
		double hours = dev.blazeutils.core.goals.LevelForecast.hours(bosses, perHour);
		if (Double.isNaN(hours)) return null;
		long[] act = new long[sessions.size()], when = new long[sessions.size()];
		for (int i = 0; i < sessions.size(); i++) {
			act[i] = sessions.get(i).activeMs;
			when[i] = sessions.get(i).endMillis;
		}
		double perWeek = dev.blazeutils.core.goals.LevelForecast.hoursPerWeek(act, when, System.currentTimeMillis());
		var date = dev.blazeutils.core.goals.LevelForecast.date(hours, perWeek, java.time.LocalDate.now());
		String h = String.format(Locale.GERMANY, "%.1f", hours);
		return "Prognose LVL " + (lvl + 1) + ": noch " + bosses + "× T" + tier.number + " ≈ " + h + " h Spielzeit"
				+ (date == null ? "" : String.format(Locale.GERMANY, " · bei %.1f h/Woche etwa am %s", perWeek,
				date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))));
	}

	// ------------------------------------------------------------------ C32/F10 Sessions

	private static String sessionRow(String label, dev.blazeutils.core.stats.SessionSummary x, boolean german) {
		if (x == null) return label + ":  –";
		String perH = String.format(Locale.GERMANY, "%.1f", x.killsPerHour());
		String pph = Double.isNaN(x.profitPerHour()) ? "–" : Fmt.shortNumber(x.profitPerHour(), german);
		String wrong = Double.isNaN(x.wrongPerKill()) ? "–" : String.format(Locale.GERMANY, "%.1f", x.wrongPerKill());
		return label + ":  " + x.kills + " Bosse · " + perH + "/h · Ø Kill " + Fmt.time(x.avgKillMs) + " · Profit/h " + pph + " · falsche Treffer Ø " + wrong;
	}

	private void addSessions(List<Item> l, BlazeConfig cfg) {
		var store = BlazeUtils.records();
		if (store.sessions == null) store.sessions = new java.util.ArrayList<>();
		var all = store.sessions;
		l.add(header("Sessions"));
		l.add(feature("D11", "Magic-Find-Hinweis", "Einmal pro Session, wenn dein Magic Find unter 80 % deines üblichen Werts liegt (Pet vergessen?)"));
		l.add(feature("C8", "Abschlusskarte", "Beim Session-Ende (Reset oder 30 min Pause vor der nächsten Quest) eine Zusammenfassung im Chat"));
		var current = BlazeUtils.SESSION.hasRuns() ? BlazeUtils.summarize(BlazeUtils.SESSION) : null;
		l.add(text(sessionRow("Jetzt", current, cfg.germanNumbers)));
		l.add(text(sessionRow("Letzte", all.isEmpty() ? null : all.get(all.size() - 1), cfg.germanNumbers)));
		var best = dev.blazeutils.core.stats.SessionSummary.best(all);
		l.add(text(sessionRow("Beste" + (best == null ? "" : " (" + best.name + ")"), best, cfg.germanNumbers)));
		if (all.isEmpty()) {
			l.add(text("Noch keine abgeschlossene Session im Archiv."));
			return;
		}
		l.add(text("Archiv (neueste zuerst, " + all.size() + " gespeichert):"));
		for (int i = all.size() - 1, shown = 0; i >= 0 && shown < 10; i--, shown++) {
			var x = all.get(i);
			String mf = Double.isNaN(x.avgMagicFind) ? "" : " · MF Ø " + Math.round(x.avgMagicFind) + " %";
			String drop = x.bestDrop.isEmpty() ? "" : " · " + x.bestDrop;
			l.add(danger(x.name + "  ·  " + x.kills + " Bosse" + (x.mainTier.isEmpty() ? "" : " T" + tierNumber(x.mainTier))
							+ " · " + String.format(Locale.GERMANY, "%.1f", x.killsPerHour()) + "/h" + drop + mf,
					"2× klicken löscht diese Session aus dem Archiv", "sess-" + x.startMillis, () -> {
						all.remove(x);
						store.save();
					}));
		}
	}

	// ------------------------------------------------------------------ L3 Ziele

	private static final dev.blazeutils.core.goals.Goals.Type[] GOAL_TYPES = dev.blazeutils.core.goals.Goals.Type.values();
	private static final String[] GOAL_TYPE_NAMES = {"Anzahl Bosse", "PB unter …", "Slayer-Level", "Profit gesamt", "Item droppen"};
	private static final long[][] GOAL_TARGETS = {
			{10, 50, 100, 250, 500, 1_000, 2_500},
			{180_000, 165_000, 150_000, 135_000, 120_000, 105_000, 90_000},
			{5, 6, 7, 8, 9},
			{100_000_000L, 500_000_000L, 1_000_000_000L, 2_500_000_000L, 5_000_000_000L},
			{1}};
	private static int goalType;
	private static int goalTier = 3;
	private static int goalTarget = 2;
	private static int goalItem;

	private static java.util.List<String> goalItems() {
		java.util.List<String> out = new java.util.ArrayList<>();
		for (var d : dev.blazeutils.core.loot.DropTable.DROPS) if (d.chancePercentT4() <= 1.0) out.add(d.name());
		return out;
	}

	private static dev.blazeutils.core.goals.Goals.Goal draftGoal() {
		var type = GOAL_TYPES[goalType];
		long[] targets = GOAL_TARGETS[goalType];
		long target = targets[Math.floorMod(goalTarget, targets.length)];
		var items = goalItems();
		String item = type == dev.blazeutils.core.goals.Goals.Type.DROP && !items.isEmpty() ? items.get(Math.floorMod(goalItem, items.size())) : "";
		boolean tiered = type == dev.blazeutils.core.goals.Goals.Type.KILLS || type == dev.blazeutils.core.goals.Goals.Type.PB_UNDER;
		return new dev.blazeutils.core.goals.Goals.Goal(type, tiered ? Tier.values()[goalTier].name() : "", target, item, System.currentTimeMillis());
	}

	private void addGoals(List<Item> l) {
		var store = BlazeUtils.records();
		if (store.goals == null) store.goals = new dev.blazeutils.core.goals.Goals();
		var goals = store.goals;
		l.add(header("Ziele"));
		l.add(feature("L3", "Ziele", "Eigene Ziele mit Fortschritt, Meldung beim Erreichen"));
		var facts = BlazeUtils.goalFacts();
		for (var g : new java.util.ArrayList<>(goals.active)) {
			var pr = dev.blazeutils.core.goals.Goals.progress(g, facts);
			l.add(danger(g.title() + "   ·   " + pr.text() + "   ·   " + Math.round(pr.fraction() * 100) + " %", "Klicken (2×) entfernt das Ziel",
					"goal-" + System.identityHashCode(g), () -> {
						goals.active.remove(g);
						store.save();
					}));
		}
		if (goals.active.isEmpty()) l.add(text("Noch keine Ziele – unten zusammenstellen und hinzufügen."));
		// L9: Wochen-Aufgaben
		l.add(feature("L9", "Wochen-Aufgaben", "Jede Woche bis zu 3 Aufgaben aus deiner eigenen Statistik"));
		if (BlazeUtils.config().feature("L9")) {
			store.ensureChallenges(java.time.LocalDate.now(), System.currentTimeMillis());
			for (var c : store.challenges.list) {
				l.add(text((c.done ? "✔ " : "· ") + c.title(Fmt::time) + "   ·   " + Math.min(c.progress, c.target) + "/" + c.target));
			}
		}
		l.add(cycle("Neues Ziel: Art", "Was du erreichen willst", () -> GOAL_TYPE_NAMES[goalType], () -> {
			goalType = (goalType + 1) % GOAL_TYPES.length;
			goalTarget = 0;
		}));
		var type = GOAL_TYPES[goalType];
		if (type == dev.blazeutils.core.goals.Goals.Type.KILLS || type == dev.blazeutils.core.goals.Goals.Type.PB_UNDER) {
			l.add(cycle("Neues Ziel: Tier", "", () -> "T" + Tier.values()[goalTier].number, () -> goalTier = (goalTier + 1) % Tier.values().length));
		}
		if (type == dev.blazeutils.core.goals.Goals.Type.DROP) {
			l.add(cycle("Neues Ziel: Item", "Nur seltene Drops (≤ 1 %)", () -> draftGoal().item, () -> goalItem++));
		} else {
			l.add(cycle("Neues Ziel: Wert", "", () -> draftGoal().title(), () -> goalTarget++));
		}
		l.add(button("Ziel hinzufügen: " + draftGoal().title(), "", () -> {
			boolean ok = goals.add(draftGoal());
			store.save();
			BlazeUtils.flash(ok ? "Ziel hinzugefügt" : "Dieses Ziel gibt es schon", 2_500);
			BlazeUtils.checkGoals();
		}));
		if (!goals.archive.isEmpty()) {
			StringBuilder b = new StringBuilder();
			for (int i = goals.archive.size() - 1; i >= 0 && i >= goals.archive.size() - 5; i--) {
				if (b.length() > 0) b.append(" · ");
				b.append(goals.archive.get(i).title());
			}
			l.add(text("Erreicht: " + b));
		}
	}

	/** C20: AFK-Schwelle der Session-Uhr. */
	private Item choiceAfk(BlazeConfig cfg) {
		int[] steps = {1, 2, 5, 10};
		return cycle("AFK-Pause nach", "Ohne Bewegung/Umschauen so lange → Session-Uhr hält an, „PAUSE“ im Session-Element (C20)",
				() -> cfg.feature("C20") ? cfg.afkMinutes + " min" : "aus",
				() -> {
					if (!cfg.feature("C20")) {
						cfg.features.put("C20", true);
						cfg.afkMinutes = steps[0];
						return;
					}
					int i = 0;
					while (i < steps.length && steps[i] != cfg.afkMinutes) i++;
					if (i >= steps.length - 1) cfg.features.put("C20", false);
					else cfg.afkMinutes = steps[i + 1];
				});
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
		altHits.clear();
		hoveredDesc = null;
		Font font = Minecraft.getInstance().font;

		// Kopfzeile
		Ui.text(g, font, "BLAZE", 10, 9, 1, Theme.ACCENT, true);
		Ui.text(g, font, "UTILS", 10 + font.width("BLAZE"), 9, 1, Theme.TEXT, true);
		int sw = Math.min(180, Math.max(100, width - SIDEBAR_W - 120));
		int sx1 = SIDEBAR_W + 12, sx2 = sx1 + sw;
		g.fill(sx1, 5, sx2, 21, searchFocused ? Theme.ACCENT : Theme.LINE);
		g.fill(sx1 + 1, 6, sx2 - 1, 20, Theme.BG_INPUT);
		String shown = search.isEmpty() && !searchFocused ? "Suchen …" : search + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
		Ui.text(g, font, fit(font, shown, sw - 10), sx1 + 5, 9, 1, search.isEmpty() ? Theme.TEXT_3 : Theme.TEXT, false);
		hits.add(new Hit(sx1, 5, sx2, 21, () -> searchFocused = true));
		if (sx2 + 70 < width) Ui.textRight(g, font, "ESC schließt", width - 10, 9, 1, Theme.TEXT_3);
		Ui.hair(g, 0, width, HEADER_H - 1, Theme.LINE);

		// Seitenleiste
		g.fill(0, HEADER_H, SIDEBAR_W, height, 0xFF0D0D0F);
		g.fill(SIDEBAR_W - 1, HEADER_H, SIDEBAR_W, height, Theme.LINE);
		int y = HEADER_H + 8;
		for (int i = 0; i < PAGES.length; i++) {
			boolean active = i == category && search.isEmpty();
			boolean hover = Ui.inside(mx, my, 0, y, SIDEBAR_W - 1, y + 20);
			if (active || hover) g.fill(0, y, SIDEBAR_W - 1, y + 20, active ? Theme.BG_RAISED : Theme.BG_HOVER);
			if (active) g.fill(0, y, 2, y + 20, Theme.ACCENT);
			Ui.text(g, font, PAGE_ICONS[i], 10, y + 6, 1, active ? Theme.ACCENT : Theme.TEXT_3, false);
			Ui.text(g, font, PAGES[i], 24, y + 6, 1, active ? Theme.TEXT : Theme.TEXT_2, false);
			final int idx = i;
			hits.add(new Hit(0, y, SIDEBAR_W - 1, y + 20, () -> {
				category = idx;
				tab = 0;
				search = "";
				scroll = 0;
			}));
			y += 22;
		}
		Ui.text(g, font, "BlazeUtils " + VERSION, 10, height - 12, 1, Theme.TEXT_OFF, false);

		// Tabs
		int cx1 = SIDEBAR_W + 12, cx2 = width - 12;
		int top = HEADER_H + 6;
		String[] tabs = TABS[category];
		if (search.isEmpty() && tabs.length > 0) {
			int tx = cx1;
			for (int i = 0; i < tabs.length; i++) {
				int w = font.width(tabs[i]) + 14;
				boolean active = i == tab;
				boolean hover = Ui.inside(mx, my, tx, top, tx + w, top + 16);
				if (active || hover) g.fill(tx, top, tx + w, top + 16, active ? Theme.BG_RAISED : Theme.BG_HOVER);
				if (active) g.fill(tx, top + 15, tx + w, top + 16, Theme.ACCENT);
				Ui.text(g, font, tabs[i], tx + 7, top + 4, 1, active ? Theme.TEXT : Theme.TEXT_2, false);
				final int idx = i;
				hits.add(new Hit(tx, top, tx + w, top + 16, () -> {
					tab = idx;
					scroll = 0;
				}));
				tx += w + 2;
			}
			Ui.hair(g, cx1, cx2, top + 16, Theme.LINE);
			top += 22;
		}
		contentTop = top;

		// Inhalt
		List<Item> list = visibleItems();
		contentHitStart = hits.size();
		g.enableScissor(SIDEBAR_W, top, width, height);
		int cy = top - (int) Math.round(scroll);
		int textW = cx2 - cx1;
		for (Item it : list) {
			List<String> wrapped = it.kind == Kind.TEXT ? wrap(font, it.label, textW) : null;
			int h = switch (it.kind) {
				case HEADER -> HEADER_ROW_H;
				case FOLD -> 18;
				case TEXT -> 11 * wrapped.size() + 2;
				default -> ROW_H;
			};
			if (cy + h >= top && cy <= height) drawItem(g, font, it, wrapped, cx1, cy, cx2, h, mx, my);
			cy += h + (it.kind == Kind.HEADER || it.kind == Kind.TEXT ? 0 : 3);
		}
		g.disableScissor();
		contentHeight = cy + (int) Math.round(scroll) - top;
		if (list.isEmpty()) Ui.text(g, font, search.isEmpty() ? "Hier ist noch nichts." : "Nichts gefunden.", cx1, top + 4, 1, Theme.TEXT_3, false);

		// Fußzeile: volle Beschreibung bzw. „Warum erlaubt?“ (N15) für die Zeile unter der Maus
		String tip = hoveredDesc;
		if (hoveredFeature != null) {
			String why = dev.blazeutils.core.rules.FeatureRules.tooltip(hoveredFeature);
			if (!why.isEmpty()) tip = tip == null ? why : tip + "  ·  " + why;
			hoveredFeature = null;
		}
		if (tip != null && !tip.isEmpty()) {
			List<String> tl = wrap(font, tip, width - SIDEBAR_W - 24);
			if (tl.size() > 3) tl = tl.subList(0, 3);
			int fh = tl.size() * 10 + 6;
			g.fill(SIDEBAR_W, height - fh, width, height, 0xF50D0D0F);
			Ui.hair(g, SIDEBAR_W, width, height - fh, Theme.LINE);
			for (int i = 0; i < tl.size(); i++) Ui.text(g, font, tl.get(i), SIDEBAR_W + 12, height - fh + 4 + i * 10, 1, Theme.TEXT_2, false);
		}
	}

	private int contentTop = HEADER_H + 6;
	private int contentHitStart;
	private static final String VERSION = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("blazeutils")
			.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");

	/** Text auf Breite kürzen (mit „…“). */
	private static String fit(Font font, String s, int w) {
		if (font.width(s) <= w) return s;
		return font.plainSubstrByWidth(s, Math.max(0, w - font.width("…"))) + "…";
	}

	/** Text an Wortgrenzen auf Breite umbrechen; führende Einrückung bleibt für Folgezeilen. */
	private static List<String> wrap(Font font, String s, int w) {
		List<String> out = new ArrayList<>();
		if (font.width(s) <= w) {
			out.add(s);
			return out;
		}
		String indent = s.startsWith("   ") ? "   " : "";
		String rest = s;
		while (!rest.isEmpty()) {
			if (font.width(rest) <= w) {
				out.add(rest);
				break;
			}
			String cut = font.plainSubstrByWidth(rest, w);
			int sp = cut.lastIndexOf(' ');
			if (sp > indent.length() + 4) cut = cut.substring(0, sp);
			if (cut.isEmpty()) cut = rest.substring(0, 1);
			out.add(cut);
			rest = indent + rest.substring(cut.length()).stripLeading();
			if (rest.isBlank()) break;
			if (out.size() > 20) break;
		}
		return out;
	}

	private void drawItem(GuiGraphicsExtractor g, Font font, Item it, List<String> wrapped, int x1, int y, int x2, int h, int mx, int my) {
		boolean hover = Ui.inside(mx, my, x1, y, x2, y + h) && my > contentTop;
		switch (it.kind) {
			case HEADER -> {
				Ui.text(g, font, fit(font, it.label.toUpperCase(Locale.ROOT), x2 - x1), x1, y + 7, 1, Theme.ACCENT, false);
			}
			case FOLD -> {
				boolean open = it.get != null && it.get.getAsBoolean();
				boolean section = "section".equals(it.desc);
				if (hover) g.fill(x1, y, x2, y + h, Theme.BG_HOVER);
				String arrow = open ? "▾ " : "▸ ";
				String label = section ? it.label.toUpperCase(Locale.ROOT) : it.label + (open ? "" : " …");
				Ui.text(g, font, arrow + fit(font, label, x2 - x1 - 20), x1 + 2, y + 5, 1, section ? Theme.ACCENT : Theme.TEXT_2, false);
				Ui.hair(g, x1, x2, y + h - 1, Theme.LINE);
				if (it.action != null) hits.add(new Hit(x1, y, x2, y + h, it.action));
			}
			case TEXT -> {
				int tc = TEXT_COLOR.getOrDefault(it, Theme.TEXT_2);
				for (int i = 0; i < wrapped.size(); i++) Ui.text(g, font, wrapped.get(i), x1, y + 2 + i * 11, 1, tc, false);
			}
			default -> {
				Ui.pixelRect(g, x1, y, x2, y + h, hover ? Theme.BG_HOVER : Theme.BG_RAISED);
				String fid = FEATURE_ID.get(it);
				if (fid != null) {
					// N15: Ampelpunkt links neben dem Namen
					var rule = dev.blazeutils.core.rules.FeatureRules.of(fid);
					int dot = rule.map(r -> r.light() == dev.blazeutils.core.rules.FeatureRules.Light.GREEN ? Theme.GOOD : Theme.WARN).orElse(Theme.TEXT_3);
					g.fill(x1 + 3, y + h / 2 - 1, x1 + 5, y + h / 2 + 1, dot);
					if (hover) hoveredFeature = fid;
				}
				// Rechts: Schalter / Wert / Eingabefeld – Breite reservieren, damit nichts überlappt
				int right;
				if (it.kind == Kind.TOGGLE) right = 34;
				else if (it.kind == Kind.INPUT) right = Math.min(150, (x2 - x1) / 2) + 12;
				else if (it.kind == Kind.CYCLE) right = Math.min(font.width((ALT.containsKey(it) ? "‹  " : "") + it.value.get() + "  ›") + 16, (x2 - x1) / 2);
				else {
					String v = it.value != null ? it.value.get() : "";
					right = Math.min(font.width(v.isEmpty() ? "›" : v) + 16, (x2 - x1) / 3);
				}
				int textW = x2 - x1 - 8 - right;
				Ui.text(g, font, fit(font, it.label, textW), x1 + 8, y + (it.desc.isEmpty() ? 9 : 4), 1, Theme.TEXT, false);
				if (!it.desc.isEmpty()) {
					Ui.text(g, font, fit(font, it.desc, textW), x1 + 8, y + 15, 1, Theme.TEXT_3, false);
					if (hover && font.width(it.desc) > textW) hoveredDesc = it.desc;
				}
				if (it.kind == Kind.TOGGLE) {
					boolean on = it.get.getAsBoolean();
					int tx = x2 - 26, ty = y + h / 2 - 4;
					g.fill(tx, ty, tx + 16, ty + 8, on ? Theme.ACCENT_DIM : Theme.LINE_STRONG);
					g.fill(on ? tx + 9 : tx + 1, ty + 1, on ? tx + 15 : tx + 7, ty + 7, on ? Theme.ACCENT : Theme.TEXT_3);
					hits.add(new Hit(x1, y, x2, y + h, () -> it.set.accept(!it.get.getAsBoolean())));
				} else if (it.kind == Kind.INPUT) {
					int fx1 = x2 - right + 4, fx2 = x2 - 8;
					TextInput in = inputs.get(it);
					boolean f = in != null && in == focused;
					g.fill(fx1, y + 5, fx2, y + h - 5, f ? Theme.ACCENT : Theme.LINE);
					g.fill(fx1 + 1, y + 6, fx2 - 1, y + h - 6, Theme.BG_INPUT);
					String val = it.value.get();
					// Beim Tippen das Ende zeigen
					int fw = fx2 - fx1 - 8;
					if (font.width(val) > fw) val = "…" + new StringBuilder(font.plainSubstrByWidth(new StringBuilder(val).reverse().toString(), fw - 6)).reverse();
					Ui.text(g, font, val, fx1 + 4, y + 9, 1, in == null || in.text.isEmpty() ? Theme.TEXT_3 : Theme.TEXT, false);
					hits.add(new Hit(x1, y, x2, y + h, it.action));
				} else if (it.kind == Kind.CYCLE) {
					Runnable alt = ALT.get(it);
					Ui.textRight(g, font, (alt != null ? "‹  " : "") + fit(font, it.value.get(), right - 22) + "  ›", x2 - 8, y + 9, 1, Theme.ACCENT);
					hits.add(new Hit(x1, y, x2, y + h, it.action));
					if (alt != null) altHits.add(new Hit(x1, y, x2, y + h, alt));
				} else {
					String v = it.value != null ? it.value.get() : "";
					int vc = v.startsWith("Nochmal") ? Theme.BAD : Theme.TEXT_3;
					Integer sw = SWATCH.get(it);
					if (sw != null) {
						int sx = x2 - 40;
						g.fill(sx - 1, y + 6, sx + 23, y + h - 6, Theme.LINE_STRONG);
						g.fill(sx, y + 7, sx + 22, y + h - 7, sw | 0xFF000000);
					}
					Ui.textRight(g, font, v.isEmpty() ? "›" : fit(font, v, right - 12), x2 - 8, y + 9, 1, vc);
					hits.add(new Hit(x1, y, x2, y + h, it.action));
				}
			}
		}
	}

	/** Bei der Suche: alle Seiten ohne Einklappen durchsuchen. */
	private boolean flat;

	/** Zwischenspeicher: Inhalte (inkl. Statistiken über alle Runs) nicht jedes Bild neu berechnen. */
	private List<Item> cached;
	private String cachedKey = "";
	private long cachedAt;
	private boolean dirty = true;

	private List<Item> visibleItems() {
		String k = category + "/" + tab + "/" + search;
		long now = System.currentTimeMillis();
		if (!dirty && cached != null && k.equals(cachedKey) && now - cachedAt < 500) return cached;
		cached = buildItems();
		cachedKey = k;
		cachedAt = now;
		dirty = false;
		return cached;
	}

	private List<Item> buildItems() {
		inputs.clear();
		ALT.clear();
		SWATCH.clear();
		TEXT_COLOR.clear();
		FEATURE_ID.clear();
		if (search.isEmpty()) return items(category, tab);
		String q = search.toLowerCase(Locale.ROOT);
		List<Item> out = new ArrayList<>();
		java.util.Set<String> seen = new java.util.HashSet<>();
		flat = true;
		try {
			for (int c = 0; c < PAGES.length; c++) {
				int n = Math.max(1, TABS[c].length);
				for (int t = 0; t < n; t++) {
					for (Item it : items(c, t)) {
						if (it.kind == Kind.HEADER || it.kind == Kind.TEXT || it.kind == Kind.FOLD) continue;
						String fid = FEATURE_ID.get(it); // Suche auch nach Kürzel, z. B. „B41“
						if (!(it.label.toLowerCase(Locale.ROOT).contains(q) || it.desc.toLowerCase(Locale.ROOT).contains(q)
								|| (fid != null && fid.equalsIgnoreCase(q.strip())))) continue;
						if (seen.add(it.kind + "|" + it.label)) out.add(it);
					}
				}
			}
		} finally {
			flat = false;
		}
		return out;
	}

	// ------------------------------------------------------------------ Eingaben

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		dirty = true;
		double mx = event.x(), my = event.y();
		if (event.button() == 1) {
			// Rechtsklick: Auswahl zurückblättern
			for (Hit h : altHits) {
				if (Ui.inside(mx, my, h.x1, h.y1, h.x2, h.y2) && my > contentTop) {
					h.action.run();
					return true;
				}
			}
			return super.mouseClicked(event, doubleClick);
		}
		searchFocused = false;
		focused = null;
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			boolean visibleHit = i < contentHitStart || my > contentTop;
			if (Ui.inside(mx, my, h.x1, h.y1, h.x2, h.y2) && visibleHit) {
				h.action.run();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		int visible = height - contentTop - 12;
		scroll = Math.max(0, Math.min(Math.max(0, contentHeight - visible), scroll - v * 24));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		dirty = true;
		if (focused != null) {
			int key = event.key();
			// Strg+V (GLFW: V = 86, Strg = Bit 0x2 in modifiers): Zwischenablage einfügen, unerlaubte Zeichen weglassen
			if (key == 86 && (event.modifiers() & 0x2) != 0) {
				String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
				StringBuilder b = new StringBuilder(focused.text);
				clip.codePoints().forEach(cp -> {
					String c = new String(Character.toChars(cp));
					if (b.length() < focused.max && c.matches(focused.allowed) && cp >= 0x20) b.append(c);
				});
				focused.text = b.toString();
				return true;
			}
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
		dirty = true;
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
		ConfigManager.saveConfig(BlazeUtils.config());
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
