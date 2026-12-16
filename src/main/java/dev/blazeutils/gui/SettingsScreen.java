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
	private static final String[] PAGES = {"Fight", "Spawn", "Chat", "Stats", "Settings", "Extras"};
	private static final String[] PAGE_ICONS = {"⚔", "⌛", "✉", "☰", "⚙", "★"};
	private static final String[][] TABS = {
			{},
			{},
			{"Messages", "Drops"},
			{"Overview", "Splits & Session", "Profit", "Runs"},
			{"General", "Sounds", "HUD", "Diagnostics", "Rules & Help"},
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
				l.add(header("Displays"));
				l.addAll(pick(f, "Attunement Display", "Boss HP & Phase", "Demon Panel", "Dagger Hint", "Fire Pillar Countdown"));
				l.add(more("More Displays"));
				l.addAll(pick(f, "Hotbar Dagger Highlight", "Status Line", "Compact Boss Line", "Pillar Hit Bar"));
				l.add(header("Warnings"));
				l.addAll(pick(f, "Fire Pits Warning", "Phase Change Banner", "Low Health", "Low health limit"));
				l.add(more("More Warnings"));
				l.addAll(pick(f, "Rare Drop Alert", "Inventory Full", "Crosshair Marker", "Screen Edge Pulse"));
				l.addAll(section(f, "Boss Panel"));
				l.addAll(section(f, "Fight Helpers"));
				return folds(l, key, "Boss Panel", "Fight Helpers");
			}
			case PAGE_SPAWN -> {
				List<Item> f = legacy(OLD_FIGHT);
				l.add(header("Displays"));
				l.addAll(pick(f, "Boss Spawning Soon", "Spawn Splits", "Mob Counter"));
				l.add(more("More Displays"));
				l.addAll(pick(f, "Compact Spawn Bar", "Kill Combo", "Spawn Speed Trend", "Miniboss Possible", "Area Comparison"));
				List<Item> prep = legacy(OLD_PREP);
				l.addAll(moreAfter(prep, "No Smoldering Warning", "More Prep"));
				return folds(l, key, "Custom Checklist");
			}
			case PAGE_CHAT -> {
				if (t == 0) return folds(legacy(OLD_CHAT), key, "Preview", "Options", "Custom Rules");
				return folds(legacy(OLD_DROPS), key, "Chance for");
			}
			case PAGE_STATS -> {
				switch (t) {
					case 0 -> {
						List<Item> o = legacy(OLD_OVERVIEW);
						l.addAll(intro(o));
						for (String h : new String[]{"Current Session", "Personal Bests", "Recent Runs", "Stats (all", "Since install", "When you",
								"Drops per 100", "Drop History", "Year in Review", "Dry Streaks", "Achievements"}) l.addAll(section(o, h));
						return folds(l, key, "Stats (all", "Since install", "When you", "Drops per 100", "Drop History", "Year in Review",
								"Dry Streaks", "Achievements");
					}
					case 1 -> {
						List<Item> sp = legacy(OLD_SPLITS);
						sp = moreAfter(sp, "Layout", "More Split Options");
						sp = moreAfter(sp, "Slayer Level", "More Session Options");
						return folds(sp, key, "Analysis", "Fail Analysis", "Sessions", "Goals", "Backup", "Reset personal bests");
					}
					case 2 -> {
						List<Item> pr = legacy(OLD_PROFIT);
						pr = moreAfter(pr, "Profit Tracker", "More Profit Options");
						return folds(pr, key, "Watchlist items", "Tier Comparison", "Session Loot");
					}
					default -> {
						return folds(legacy(OLD_RUNS), key, "Setups", "Top 10", "Stats on/off");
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
						l.add(header("Quick Toggles"));
						l.add(toggle("Show HUD", "All BlazeUtils displays on/off", () -> cfg.hudEnabled, v -> cfg.hudEnabled = v));
						l.add(toggle("Chat Filter", "Hide slayer messages and common drops", () -> chat.enabled, v -> chat.enabled = v));
						l.addAll(pick(f, "Sounds"));
						l.add(button("Customize sounds …", "Sound, pitch and volume per event, fun presets", () -> {
							tab = 1;
							scroll = 0;
						}));
						l.add(header("Appearance"));
						l.addAll(pick(ui, "Good/bad colors", "German Number Format", "Pause Menu Button", "Welcome Message on SkyBlock"));
						l.add(more("Accessibility"));
						l.addAll(pick(ui, "Large Text", "High Contrast", "Reduce Animations", "Sound Subtitles"));
						l.addAll(section(ui, "Profile"));
						l.addAll(section(ui, "Focus Mode"));
						l.addAll(section(ui, "Discord"));
						return folds(l, key, "Focus Mode", "Discord");
					}
					case 2 -> {
						List<Item> ui = legacy(OLD_UI);
						l.add(header("HUD"));
						l.add(button("Edit HUD", "Move elements (drag), size (scroll), color, on/off", () -> BlazeUtilsClient.open(new HudEditorScreen(this))));
						l.addAll(pick(ui, "Layout preset", "Panel background"));
						l.add(button("All HUD elements off", "Then turn on whatever you want", () -> {
							for (var e : BlazeConfig.HUD_ELEMENTS.values()) cfg.features.put(e[0], false);
						}));
						l.add(header("Colors"));
						var themeNames = new ArrayList<>(Theme.PRESETS.keySet());
						Item themeItem = cycle("Color preset", "Color presets – right-click = back",
								() -> cfg.hudColorPreset, () -> stepTheme(cfg, themeNames, 1));
						ALT.put(themeItem, () -> stepTheme(cfg, themeNames, -1));
						l.add(themeItem);
						for (String[] c : Theme.CUSTOM) {
							String ck = c[0];
							Item ci = button(c[1], "Click opens the color picker", () -> BlazeUtilsClient.open(new ColorPickerScreen(this, c[1],
									Theme.current(ck), Theme.defaultColor(ck), col -> {
								cfg.hudColors.put(ck, col);
								cfg.hudColorPreset = "Eigene";
								BlazeUtils.applyTheme();
							}).withContrastAgainst("panel".equals(ck) ? Theme.TEXT : 0xFF000000 | Theme.PANEL_RGB)));
							SWATCH.put(ci, Theme.current(ck));
							l.add(ci);
						}
						l.add(button("Reset all colors", "Back to orange/dark", () -> {
							cfg.hudColors.clear();
							cfg.hudColorPreset = "Standard";
							BlazeUtils.applyTheme();
						}));
						l.addAll(section(ui, "HUD Elements"));
						l.add(header("Try it (no boss needed)"));
						l.addAll(pick(ui, "Show all displays for 10 s (demo)", "Simulate fight (T4, 4× speed)"));
						l.add(more("More Tests"));
						l.addAll(pick(ui, "Test warning", "Test rare drop alert"));
						return folds(l, key);
					}
					case 3 -> {
						addDiagnosis(l);
						List<Item> h = legacy(OLD_HELP);
						l.addAll(section(h, "Troubleshooting"));
						l.addAll(section(h, "Recent Warnings"));
						l.addAll(section(h, "Pattern Tester"));
						return folds(l, key, "Recent Warnings", "Pattern Tester");
					}
					default -> {
						List<Item> h = legacy(OLD_HELP);
						l.add(header("What's new (" + CHANGES.size() + " points)"));
						for (String c : CHANGES) l.add(text("• " + c));
						for (String s : new String[]{"Help", "What the mod may do", "Other Mods", "Why is this allowed?"}) l.addAll(section(h, s));
						return folds(l, key, "What's New", "Why is this allowed?");
					}
				}
			}
			default -> {
				if (t == 0) {
					List<Item> h = legacy(OLD_HELP);
					for (String s : new String[]{"Training", "Mechanics Guide", "Tier Guide", "Glossary"}) l.addAll(section(h, s));
					return folds(l, key, "Mechanics Guide", "Tier Guide", "Glossary");
				}
				List<Item> c = legacy(OLD_CARRY);
				c = moreAfter(c, "Auto-count carry bosses", "More Carry Options");
				return folds(c, key, "Carry Earnings", "Price Calculator");
			}
		}
	}

	/** Farbfeld rechts neben einer Zeile (Farb-Einstellungen). */
	/** Neuigkeiten mit Fundort (Einstellungen › Regeln & Hilfe). Bei neuen Punkten {@link #CHANGES_ID} erhöhen. */
	public static final int CHANGES_ID = 5;
	public static final List<String> CHANGES = List.of(
			"Chat: stack repeated lines (×2), compact drop lines, highlight keywords – all off by default (Chat › Filter)",
			"Mob coins: sales, bank and trades no longer count",
			"Profit: prices every 15 s (Bazaar sell offer / Lowest BIN), session profit + profit/h always with current prices",
			"Colors: every HUD color via color picker, color presets (Settings › HUD › Colors)",
			"Sounds: sound, pitch, volume per event + fun presets (Settings › Sounds)",
			"Poison timer \"ᛤ 14s\" in the boss panel (Fight)",
			"Target info: name, HP, attunement of the mob under the crosshair (HUD element)",
			"Time limit warning with required DPS, PB pace (HUD element), boss HP in percent (Fight)",
			"Hotbar frame around the right dagger, also in the demon phase (Fight)",
			"RNG meter: progress + bosses to guarantee, planner, RNG value/h (Stats › Profit)",
			"Sell plan, best sell method in tooltip, inventory value, price watchlist, profit milestones (Stats › Profit)",
			"Mob coins and Aatrox discount in the session (Stats › Profit)",
			"Dagger tiers, pet reminder, quest-start note, wrong-mobs hint (Spawn › More Prep)",
			"Spawn time by area (Spawn), compare by gear (Stats › Runs, pick tier)",
			"Rarity colors in drop lists, drop screenshot (off by default)",
			"Simulation no longer counts for PBs and stats",
			"Demon countdown \"Demons at 100M (4s)\" in the boss panel (Fight)",
			"Kill time distribution with median and 90th percentile (Stats › Runs, pick tier)",
			"RNG meter: estimated playtime to guarantee (Stats › Profit)",
			"Sell reminder from a set inventory value (Stats › Profit)",
			"Mistake trend: wrong hits of the last 20 kills (Stats › Runs, pick tier)",
			"Fatigue hint when your recent kills get much slower (Stats › Runs)",
			"Poison reminder 3 s before it ends (Fight › Boss Panel, off by default)",
			"Gear rules \"Name | Lore\" in the checklist (Spawn › More Prep)",
			"Tier guide: flow, dangers, prep, common mistakes per tier (Extras)",
			"Mayor badge \"XP ×1.25\" in the session panel (Stats › Splits & Session)",
			"Search also finds IDs like \"B41\" (search box at the top)",
			"Color picker shows readability (contrast to panel)",
			"Discord webhook for PBs and rare drops, off by default (Settings › General › Discord)",
			"Custom chat filter rules via regex (Chat › Custom Rules)",
			"Quick price check: /blazeutils price archfiend",
			"Profit share per drop (Stats › Profit)",
			"Consistency of your kill times (Stats › Runs, pick tier)");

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
		l.add(header("Sounds"));
		l.addAll(pick(fight, "Sounds", "Volume"));
		var presets = new ArrayList<>(dev.blazeutils.core.sound.SoundBoard.PRESETS.keySet());
		Runnable presetNext = () -> stepPreset(cfg, presets, 1);
		Item preset = cycle("Preset", "Presets – right-click = back",
				() -> cfg.soundPreset, presetNext);
		ALT.put(preset, () -> stepPreset(cfg, presets, -1));
		l.add(preset);
		l.add(button("Play all sounds of the preset", "Warning, hint, rare drop, tick, attunement in a row", () -> {
			var ev = dev.blazeutils.core.sound.SoundBoard.Event.values();
			for (int i = 0; i < ev.length; i++) {
				String k = ev[i].key;
				dev.blazeutils.BlazeUtils.later(i * 600L, () -> dev.blazeutils.mc.Sounds.preview(k));
			}
		}));

		var events = dev.blazeutils.core.sound.SoundBoard.Event.values();
		var ev = events[Math.floorMod(soundEvent, events.length)];
		String k = ev.key;
		l.add(header("Customize individually"));
		Item evItem = cycle("Event", "Which sound you're editing – right-click = back", () -> ev.label, () -> soundEvent = (soundEvent + 1) % events.length);
		ALT.put(evItem, () -> soundEvent = Math.floorMod(soundEvent - 1, events.length));
		l.add(evItem);
		Item sound = cycle("Sound", "Click = next, right-click = previous – plays a preview",
				() -> dev.blazeutils.core.sound.SoundBoard.nameOf(dev.blazeutils.mc.Sounds.id(cfg, k)), () -> stepSound(cfg, k, 1));
		ALT.put(sound, () -> stepSound(cfg, k, -1));
		l.add(sound);
		Item pitch = cycle("Pitch", "0.5 = low · 2.0 = high", () -> String.format(java.util.Locale.GERMANY, "%.1f", cfg.soundPitch.getOrDefault(k, 1.0f)), () -> {
			cfg.soundPitch.put(k, dev.blazeutils.core.sound.SoundBoard.stepPitch(cfg.soundPitch.getOrDefault(k, 1.0f), 1));
			changed(cfg, k);
		});
		ALT.put(pitch, () -> {
			cfg.soundPitch.put(k, dev.blazeutils.core.sound.SoundBoard.stepPitch(cfg.soundPitch.getOrDefault(k, 1.0f), -1));
			changed(cfg, k);
		});
		l.add(pitch);
		Item vol = cycle("Volume of this sound", "On top of the master volume", () -> Math.round(cfg.soundVolumes.getOrDefault(k, 1.0f) * 100) + " %", () -> {
			cfg.soundVolumes.put(k, dev.blazeutils.core.sound.SoundBoard.stepVolume(cfg.soundVolumes.getOrDefault(k, 1.0f), 1));
			changed(cfg, k);
		});
		ALT.put(vol, () -> {
			cfg.soundVolumes.put(k, dev.blazeutils.core.sound.SoundBoard.stepVolume(cfg.soundVolumes.getOrDefault(k, 1.0f), -1));
			changed(cfg, k);
		});
		l.add(vol);
		l.add(button("▶ Play", ev.label, () -> dev.blazeutils.mc.Sounds.preview(k)));
		l.add(header("Custom sound"));
		l.add(text("Any Minecraft sound works, e.g. entity.cat.ambient or block.note_block.banjo (list: Minecraft wiki \"Sounds.json\")."));
		l.add(input("Sound ID", "Ctrl+V to paste", soundIdInput));
		String typed = dev.blazeutils.core.sound.SoundBoard.normalize(soundIdInput.text);
		boolean valid = !typed.isEmpty() && dev.blazeutils.core.sound.SoundBoard.validId(typed);
		l.add(button("Use for \"" + ev.label + "\"", soundIdInput.text.isBlank() ? "Enter an ID first" : valid ? typed : "Invalid ID (only a–z, 0–9, _ . / :)", () -> {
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
		l.add(header("What does the mod see right now?"));
		if (mc.level == null) {
			l.add(text("No world loaded."));
			return;
		}
		String title = dev.blazeutils.mc.SidebarReader.title(mc);
		List<String> lines = dev.blazeutils.mc.SidebarReader.rawLines(mc);
		boolean sb = dev.blazeutils.mc.SidebarReader.onSkyBlock(mc);
		var info = dev.blazeutils.core.parse.SidebarParser.parse(lines);
		BlazeConfig cfg = BlazeUtils.config();
		l.add(text(ok(sb) + " SkyBlock detected" + (title.isBlank() ? "  (no sidebar)" : "  (title: \"" + dev.blazeutils.core.text.Text.clean(title) + "\")")));
		l.add(text(ok(cfg.hudEnabled) + " HUD enabled"));
		int on = 0, all = 0;
		for (var e : BlazeConfig.HUD_ELEMENTS.values()) {
			if (BlazeConfig.ALWAYS_ON.contains(e[0])) continue;
			all++;
			if (cfg.feature(e[0])) on++;
		}
		l.add(text(ok(on > 0) + " displays on: " + on + " of " + all + (on == 0 ? "  → Settings › HUD" : "")));
		l.add(text("   Note: fight displays only appear with an active Blaze quest (sidebar \"Slayer Quest\")."));
		l.add(text(ok(info.bossName().isPresent()) + " Slayer quest in sidebar"
				+ info.bossName().map(b -> ": " + b + info.tier().map(x -> " T" + x.number).orElse("")).orElse("")));
		if (info.bossName().isPresent()) {
			l.add(text(ok(info.isBlazeQuest()) + " Blaze quest  ·  state: " + switch (info.state()) {
				case SPAWNING -> "Spawn Phase" + (info.xpMax() > 0 ? " " + info.xpCurrent() + "/" + info.xpMax() : "");
				case BOSS -> "Boss alive";
				case SLAIN -> "Boss defeated";
				case UNKNOWN -> "unknown (line below the boss not detected)";
				default -> "–";
			}));
		}
		var run = BlazeUtils.TRACKER.current();
		l.add(text(ok(run != null) + " Tracker: " + BlazeUtils.TRACKER.state() + (run == null ? "  (starts with the Blaze quest)" : "")));
		l.add(text("Area: " + info.area().orElse("–") + "   ·   Sidebar lines: " + lines.size()));
		l.add(more("Sidebar lines (cleaned)"));
		for (String line : lines) {
			String c = dev.blazeutils.core.text.Text.clean(line);
			if (!c.isEmpty()) l.add(text("   " + c));
		}
		l.add(header("For bug reports"));
		l.add(button("Save debug dump", "Sidebar, nametags, chat → config/blazeutils/dumps/ (best during a Blaze quest)", () -> {
			var file = DumpWriter.write(Minecraft.getInstance());
			BlazeUtils.flash(file != null ? "Dump saved" : "Dump failed", 3_000);
		}));
		l.add(button("Copy diagnostics", "Versions, active features, other mods, recent errors → clipboard (no player name)", () -> {
			Minecraft.getInstance().keyboardHandler.setClipboard(BlazeUtils.diagnoseText());
			BlazeUtils.flash("Diagnostics copied", 3_000);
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
					l.add(text("⚠ Prices outdated (as of " + Fmt.timeShort(System.currentTimeMillis() - pricesAt) + ") – profit is only approximate."));
				} else if (cfg.feature("D2") && !BlazeUtils.PRICES.lastError().isEmpty()) {
					l.add(text("⚠ " + BlazeUtils.PRICES.lastError()));
				}
				if (!cfg.hudEnabled) l.add(text("⚠ HUD is turned off."));
				l.add(header("Quick Toggles"));
				l.add(toggle("Chat Filter", "Hide slayer messages and common drops", () -> chat.enabled, v -> chat.enabled = v));
				l.add(toggle("Sounds", "Sound on warnings and rare drops", () -> cfg.soundsEnabled, v -> cfg.soundsEnabled = v));
				l.add(toggle("Show HUD", "All displays on/off", () -> cfg.hudEnabled, v -> cfg.hudEnabled = v));
				l.add(header("Current Session"));
				l.add(text("Bosses " + BlazeUtils.SESSION.kills() + "  ·  per hour " + String.format(Locale.ROOT, "%.1f", BlazeUtils.SESSION.killsPerHour())
						+ "  ·  avg kill " + Fmt.timeShort(BlazeUtils.SESSION.averageKillMs())));
				l.add(header("Personal Bests"));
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
					l.add(header("Stats (all runs)"));
					l.add(text("Total bosses " + dash.totalKills() + " of " + dash.totalRuns() + " quests"
							+ (dash.hasProfit() ? "   ·   Total profit " + Fmt.shortNumber(dash.totalProfit(), cfg.germanNumbers) : "")
							+ "   ·   Longest streak without fail " + dash.longestNoFailStreak()));
					if (dash.mostCommonFail() != null) l.add(text("Most common reason for bosses not killed: " + dash.mostCommonFail() + " (" + dash.mostCommonFailCount() + "×)"));
					for (var c : dash.tiers()) {
						String cons = Double.isNaN(c.consistency()) ? "" : "   ·   Consistency " + Math.round(c.consistency()) + " %";
						l.add(text("T" + tierNumber(c.tier()) + "   Avg last " + Math.min(c.kills(), dev.blazeutils.core.stats.Dashboard.RECENT)
								+ " " + Fmt.time(c.meanRecentMs()) + "   ·   Best " + Fmt.time(c.bestMs()) + "   ·   " + c.kills() + " kills" + cons));
					}
				}
				// L11: seit Installation (unabhängig von der Run-Historie)
				var at = BlazeUtils.records().allTime;
				if (at != null && at.totalKills() + at.totalFails() > 0) {
					l.add(header("Since install"));
					StringBuilder perTier = new StringBuilder();
					for (Tier t : Tier.values()) {
						int k = at.kills.getOrDefault(t.name(), 0);
						if (k > 0) perTier.append(perTier.length() == 0 ? "" : " · ").append("T").append(t.number).append(" ").append(k);
					}
					l.add(text("Bosses " + at.totalKills() + (perTier.length() > 0 ? " (" + perTier + ")" : "") + "   ·   Not killed " + at.totalFails()
							+ "   ·   Fight time " + Fmt.duration(at.fightMillis) + "   ·   Quest time " + Fmt.duration(at.questMillis)));
					l.add(text("Slayer XP ~" + Fmt.shortNumber(at.slayerXp, cfg.germanNumbers)
							+ (at.profit != 0 ? "   ·   Profit " + Fmt.shortNumber(at.profit, cfg.germanNumbers) : "")
							+ "   ·   Drops " + at.drops + "   ·   Deaths " + at.deaths + "   ·   Pillars " + at.pillarsDestroyed
							+ (at.pillarsExploded > 0 ? " (" + at.pillarsExploded + " exploded)" : "")));
				}
				if (at != null && !at.bestDrop.isEmpty()) {
					String when = java.time.Instant.ofEpochMilli(at.bestDropAt).atZone(java.time.ZoneId.systemDefault())
							.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));
					l.add(text("Most valuable drop: " + at.bestDrop + " (" + Fmt.shortNumber(at.bestDropValue, cfg.germanNumbers) + ", " + when + ")"));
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
						l.add(header("When you're fastest (T4)"));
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
						l.add(header("Drops per 100 T4 bosses (you / wiki)"));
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
						l.add(header("Drop History (rare drops)"));
						java.time.format.DateTimeFormatter cdf = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yy");
						for (int i = 0; i < chron.size() && i < 15; i++) {
							var c = chron.get(i);
							String when = java.time.Instant.ofEpochMilli(c.dateMillis()).atZone(java.time.ZoneId.systemDefault()).format(cdf);
							l.add(rarityText(when + "  T" + tierNumber(c.tier()) + "  " + c.item() + "  ·  Boss #" + c.bossNumber()
									+ "  ·  " + c.bossesSincePrevious() + " bosses since the last one", c.item()));
						}
					}
				}
				// L12: Jahresrückblick (im Dezember auch automatisch oben auf der Seite sinnvoll)
				if (cfg.feature("L12")) {
					int year = java.time.LocalDate.now().getYear();
					var yr = dev.blazeutils.core.stats.YearReview.of(BlazeUtils.records().facts(), year, java.time.ZoneId.systemDefault()).lines();
					if (!yr.isEmpty()) {
						l.add(header("Year in review " + year));
						for (String line : yr) l.add(text(line));
					}
				}
				// B24: Säulen der letzten 20 Runs
				var ps = BlazeUtils.records().pillarSummary(null, 20);
				if (ps.runs() > 0) l.add(text("Pillars (last " + ps.runs() + " runs): " + ps.line(cfg.germanNumbers)));
				l.add(header("Recent Runs"));
				var hist = BlazeUtils.records().history;
				int shown = 0;
				for (int i = hist.size() - 1; i >= 0 && shown < 5; i--, shown++) {
					var e = hist.get(i);
					long total = e.segmentEnds != null && e.segmentEnds.length > 0 ? e.segmentEnds[e.segmentEnds.length - 1] : -1;
					String res = "KILLED".equals(e.outcome) ? Fmt.time(total) : e.outcome.toLowerCase(Locale.ROOT);
					l.add(text("T" + tierNumber(e.tier) + "   " + res + (e.wrongHits > 0 ? "   · Wrong hits: " + e.wrongHits : "")
							+ (e.drops.isEmpty() ? "" : "   · " + String.join(", ", e.drops))));
				}
				if (hist.isEmpty()) l.add(text("No runs yet – start a Blaze quest."));
				l.add(header("Dry Streaks (rare drops)"));
				for (var st : dropStats().values()) {
					if (st.expectedInterval() < 100 || Double.isInfinite(st.expectedInterval())) continue;
					l.add(text(st.item() + ":  since " + st.bossesSinceLast() + " bosses  ·  expected about every " + Math.round(st.expectedInterval())
							+ (st.count() > 0 ? "  ·  already " + st.count() + "×" : "")));
				}
				int t4Kills = (int) BlazeUtils.records().history.stream().filter(e -> "KILLED".equals(e.outcome) && "IV".equals(e.tier)).count();
				if (t4Kills >= 20) {
					double luck = dev.blazeutils.core.loot.DropStats.luckIndex(dropStats(), t4Kills, 0.25);
					if (!Double.isNaN(luck)) l.add(text(String.format(Locale.GERMANY, "Luck index rare drops (T4, %d bosses): %.2f×  (1 = normal)", t4Kills, luck)));
				}
				l.add(header("Achievements (" + BlazeUtils.records().achievements.size() + "/" + dev.blazeutils.core.goals.Achievements.ALL.size() + ")"));
				for (var a : dev.blazeutils.core.goals.Achievements.ALL) {
					boolean got = BlazeUtils.records().achievements.contains(a.id());
					l.add(text((got ? "✔ " : "· ") + a.title() + " – " + a.description()));
				}
				l.add(header("Quick Actions"));
				l.add(button("Edit HUD", "Move panels (drag) and scale (scroll)", () -> BlazeUtilsClient.open(new HudEditorScreen(this))));
				l.add(button("Simulate fight (T4)", "Plays a full fight – to try it without Hypixel", () -> {
					Simulation.start(Tier.IV, 3);
					onClose();
				}));
				l.add(button("Save debug dump", "Writes sidebar, nametags and chat to a file (for bug reports)", () -> {
					var file = DumpWriter.write(Minecraft.getInstance());
					BlazeUtils.flash(file != null ? "Dump saved" : "Dump failed", 3_000);
				}));
				l.add(button("Copy diagnostics", "Mod/MC version, active features, other mods, recent errors → clipboard (no player name)", () -> {
					Minecraft.getInstance().keyboardHandler.setClipboard(BlazeUtils.diagnoseText());
					BlazeUtils.flash("Diagnostics copied", 3_000);
				}));
			}
			case 1 -> {
				l.add(header("Fight Displays"));
				l.add(feature("B1", "Attunement Display", "Current attunement under the crosshair, next one below"));
				l.add(feature("B3", "Boss HP & Phase", "Phase, HP and when the demons come"));
				l.add(feature("F12", "Status Line", "One line: \"T4 · 2:01.9 +1.2 · 17.8/h · 7.7M/h\" – place anywhere"));
				l.add(feature("H12", "Spawn Splits", "At 25/50/75 % spawn progress: gap to your best spawn phase"));
				l.add(feature("H2", "Mob Counter", "Kills in the spawn phase (every sidebar XP increase) and estimated kills until the boss"));
				l.add(feature("H14", "Compact Spawn Bar", "Thin bar above the hotbar instead of a panel"));
				l.add(feature("H11", "Kill Combo", "Current kill combo from chat in the spawn panel"));
				l.add(feature("H7", "Spawn Speed Trend", "Mini bars: combat XP per minute of the last 5 spawn phases, arrow = faster/slower"));
				l.add(feature("H3", "Area Comparison", "Avg spawn time per area (Smoldering Tomb, Stronghold, Wasteland …) from your runs, from 3 runs per area"));
				if (cfg.feature("H3")) {
					java.util.List<java.util.Map.Entry<String, Long>> sp = new java.util.ArrayList<>();
					for (var e : BlazeUtils.records().history) {
						if (e.area == null || e.segmentEnds == null || e.segmentEnds.length == 0) continue;
						sp.add(java.util.Map.entry(e.area, e.segmentEnds[0]));
					}
					var rows = dev.blazeutils.core.stats.AreaCompare.rows(sp);
					if (rows.isEmpty()) l.add(text("Not enough runs with an area yet (3 per area needed)."));
					for (var r : rows) l.add(text(r.area() + ":  avg spawn " + Fmt.time(r.avgSpawnMs()) + "  (" + r.runs() + " runs)"));
					String sum = dev.blazeutils.core.stats.AreaCompare.summary(rows);
					if (!sum.isEmpty()) l.add(text("→ " + sum));
				}
				l.add(feature("H4", "Miniboss Possible", "T3+: hint once 19 % progress was gained since the last miniboss (wiki rule)"));
				l.add(feature("B13", "Compact Boss Line", "Everything in one line: \"T4 · P2/3 · 61.2M · AURIC 5 · ⌛2:41\" – e.g. instead of the boss panel"));
				l.add(feature("B4", "Demon Panel", "Quazii and Typhoeus with HP and attunement or IMMUNE"));
				l.add(feature("B40", "Hotbar Dagger Highlight", "Frame in attunement color around the hotbar slot with the right dagger (only if not already held)"));
				l.add(feature("B2", "Dagger Hint", "Shows whether the dagger in your hand is right"));
				l.add(feature("B6", "Fire Pillar Countdown", "Pillar seconds and hits (off by default)"));
				l.add(feature("B22", "Pillar Hit Bar", "8 bars under the pillar countdown, one less per hit"));
				l.add(header("Warnings"));
				l.add(toggle("Sounds", "Short local sounds on warnings and rare drops", () -> cfg.soundsEnabled, v -> cfg.soundsEnabled = v));
				l.add(cycle("Volume", "", () -> Math.round(cfg.soundVolume * 100) + " %",
						() -> cfg.soundVolume = cfg.soundVolume >= 1f ? 0.2f : Math.min(1f, cfg.soundVolume + 0.2f)));
				l.add(button("Test sounds", "Warning, hint, rare drop", () -> {
					dev.blazeutils.mc.Sounds.play("warn");
					BlazeUtils.alert("TEST", 0xFFFACC15, 1_500);
				}));
				l.add(feature("D3", "Rare Drop Alert", "Big alert + sound on drops with ≤ 0.25 % chance, incl. \"after X bosses\""));
				l.add(feature("B7", "Fire Pits Warning", "T3/T4: early warning at 36 %, big alert at 33 %"));
				l.add(feature("B31", "Phase Change Banner", "\"DEMONS\" / \"PHASE 2\" briefly in the center"));
				l.add(feature("H13", "Boss Spawning Soon", "Hint at 90 % spawn progress"));
				l.add(feature("B17", "Crosshair Marker", "Four small lines around the crosshair: attunement color if the dagger is right, red if not"));
				l.add(feature("B30", "Low Health", "Big warning when your HP drops below the limit during the boss fight"));
				l.add(feature("I6", "Screen Edge Pulse", "Red edge pulses at pillar ≤ 2 s or low health (off with \"Reduce Animations\")"));
				l.add(cycle("Low health limit", "", () -> cfg.lowHpPercent + " %", () -> cfg.lowHpPercent = cfg.lowHpPercent >= 50 ? 20 : cfg.lowHpPercent + 5));
				l.add(feature("D14", "Inventory Full", "Warning during the quest when your inventory is full (drops would be lost)"));
				l.add(header("Boss panel: bottom line"));
				l.add(feature("B14", "Live DPS", "Damage per second, rolling 3 s (pauses during demon phases)"));
				l.add(feature("B15", "Kill ETA", "\"Kill ~0:44\": remaining HP ÷ DPS + avg duration of upcoming demon phases, smoothed"));
				l.add(feature("B35", "Fight Timeline", "Thin bar under the boss panel: pillars, demons, phases, fire pits, deaths, wrong hits"));
				l.add(feature("B33", "Hit Accuracy", "Share of correct hits (♨ counter) vs wrong hits"));
				l.add(feature("B39", "PB Pace", "HUD element: DPS you need to still beat your PB – green when you're fast enough"));
				l.add(feature("B38", "Time Limit Warning", "When the kill ETA exceeds the time limit for 3 s: warning + required DPS"));
				l.add(feature("B19", "Target Info", "Name, level, HP and attunement of the mob under your crosshair (only visible mobs in range)"));
				l.add(feature("B9", "Poison Timer", "\"ᛤ 14s\" in the boss panel: how long your Twilight Arrow Poison lasts (from when the symbol appears, about 20 s)"));
				if (cfg.feature("B9")) l.add(toggle("Poison Reminder", "Sound + short hint when poison has 3 s left", () -> cfg.poisonWarn, v -> cfg.poisonWarn = v));
				l.add(cycle("Show boss HP as", "In the boss panel: number (61.2M), percent (68 %) or both",
						() -> switch (cfg.bossHpMode) { case 1 -> "Percent"; case 2 -> "both"; default -> "Number"; },
						() -> cfg.bossHpMode = (cfg.bossHpMode + 1) % 3));
				l.add(feature("B29", "Aura Damage", "\"Aura 575/s\" in the boss panel: true damage of the Immolate aura in this phase (wiki values)"));
				l.add(feature("B41", "Demon Countdown", "Boss panel: \"Demons at 100M (4s)\" – seconds until the next demon phase at your current DPS"));
				l.add(header("Fight Helpers"));
				l.add(feature("B16", "Attunement Ring", "Four boxes under the attunement: current big, next outlined"));
				l.add(feature("B18", "Hit Feedback", "\"−1\" green on correct hit, \"✖\" red on wrong attunement (0.3 s)"));
				l.add(feature("B21", "Demon Progress", "Bars for both demons and \"Boss back ~0:12\" from your damage rate"));
				l.add(feature("B25", "Pillar Rescue Warning", "Pillar can't be broken at your pace → warning (Wither Cloak / Mithril Coat)"));
				l.add(feature("B32", "Boss Not Visible", "Hint when the boss nametag is missing for 5 s mid-fight"));
				l.add(feature("B34", "Phase Tips", "Short tip on phase change, once per fight"));
				l.add(feature("M5", "First-Time Tips", "One chat tip the first time you see a pillar, demons, miniboss … – only once ever"));
				l.add(feature("I11", "Countdown Ticks", "Quiet ticking in the last 3 s of pillar and time limit, rising pitch"));
				l.add(feature("O5", "Sound per Attunement", "Each attunement has its own sound on switch (low Ashen … high Crystal) – fight without looking at the HUD"));
			}
			case 2 -> {
				l.add(header("Splits"));
				l.add(feature("C1", "Inferno Splits", "Live times per phase vs your PB"));
				l.add(cycle("Compare with", "PB · Sum of Best (best segments) · avg of last 10 kills – also switchable by key",
						() -> switch (cfg.splitCompare) {
							case PB -> "Personal Best";
							case SUM_OF_BEST -> "Sum of Best";
							case AVERAGE_10 -> "Avg last 10";
						}, () -> cfg.splitCompare = cfg.splitCompare.next()));
				l.add(cycle("Layout", "Detail = all segments · Kompakt = current segment · Mini = one line",
						() -> new String[]{"Detail", "Kompakt", "Mini"}[Math.floorMod(cfg.splitsLayout, 3)], () -> cfg.splitsLayout = (cfg.splitsLayout + 1) % 3));
				l.add(feature("C17", "Separate PBs", "Below the splits: best kill time (spawn → kill) and best spawn time"));
				// C14: Zielzeit je Tier
				l.add(feature("C14", "Target Time", "Target time per tier – alert when reached and a suggestion for the next goal"));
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
						String rateTxt = rate < 0 ? "" : " · in " + rate + " % of the last " + Math.min(tierKills.size(), dev.blazeutils.core.goals.TargetTime.RECENT) + " kills";
						String desc = target == null ? (pbT > 0 ? "Click: target = PB − 3 % (" + Fmt.time(dev.blazeutils.core.goals.TargetTime.suggest(pbT)) + ")" : "Needs a PB first")
								: gap == Long.MIN_VALUE ? "Goal " + Fmt.time(target)
								: (gap > 0 ? "Goal " + Fmt.time(target) + " · " + Fmt.timeShort(gap) + " faster" : "Goal " + Fmt.time(target) + " reached – click: new goal") + rateTxt;
						l.add(cycle("Target time T" + t.number, desc, () -> target == null ? "–" : Fmt.time(target), () -> {
							long p = BlazeUtils.records().forTier(t).pbTotal();
							Long cur = cfg.targetTimes.get(t.name());
							if (cur != null && (p <= 0 || p > cur)) cfg.targetTimes.remove(t.name());          // nicht erreicht → löschen
							else if (p > 0) cfg.targetTimes.put(t.name(), dev.blazeutils.core.goals.TargetTime.suggest(p));
						}));
					}
				}
				// C27/C28: Reaktionszeiten
				l.add(feature("C27", "Pillar Reaction Time", "Time from pillar spawn to your first hit"));
				l.add(feature("C28", "Attunement Reaction Time", "Time from attunement switch to the first correct hit"));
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
					String react = (cfg.feature("C27") && pN > 0 ? "Pillar → hit avg " + Fmt.seconds(pSum / pN) + "   " : "")
							+ (cfg.feature("C28") && aN > 0 ? "Switch → correct hit avg " + Fmt.seconds(aSum / aN) : "");
					if (!react.isBlank()) l.add(text("Last 20 runs: " + react.strip()));
				}
				l.add(feature("C13", "Ghost Comparison", "In the boss panel: how much HP you're ahead of your PB"));
				l.add(feature("C16", "Lag Detection", "Marks runs where the server lags noticeably (estimated TPS < 17)"));
				l.add(toggle("Don't count lag runs as PB", "Runs with noticeable server lag don't count for PBs",
						() -> cfg.ignoreLagRunsForPb, v -> cfg.ignoreLagRunsForPb = v));
				l.add(header("Session"));
				l.add(feature("C3", "Session Panel", "Bosses, bosses per hour, profit, profit per hour"));
				l.add(cycle("Session Goal", "Bosses per session – progress + time left in the session panel", () -> cfg.sessionGoal == 0 ? "off" : cfg.sessionGoal + " bosses", () -> {
					int[] goals = {0, 10, 25, 50, 75, 100, 150, 200};
					int i = 0;
					while (i < goals.length && goals[i] != cfg.sessionGoal) i++;
					cfg.sessionGoal = goals[(i + 1) % goals.length];
				}));
				l.add(feature("C19", "Bosses/h Trend", "↑/↓ when the last 30 min were clearly faster/slower (from 40 min session)"));
				l.add(feature("L1", "Slayer Level", "\"LVL 8 · 12× T4 left\" – from the chat line after the kill, estimated in between"));
				// L7: XP-Rechner – Bosse je Tier bis zu jedem Level
				int lvl = BlazeUtils.records().slayerLevel;
				if (lvl >= 0 && lvl < dev.blazeutils.core.goals.SlayerLevel.MAX_LEVEL) {
					l.add(text("XP Calculator (LVL " + lvl + ", bonus ×" + cfg.slayerXpMultiplier + "):"));
					for (int target = lvl + 1; target <= dev.blazeutils.core.goals.SlayerLevel.MAX_LEVEL; target++) {
						StringBuilder row = new StringBuilder("  to LVL " + target + ":");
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
					l.add(text("XP calculator: appears once the level line shows up in chat after a kill."));
				}
				l.add(feature("I8", "Flash Taskbar", "Boss spawns while you're in another window → Minecraft flashes in the taskbar"));
				l.add(feature("C21", "Daily Recap", "On first login of the day: bosses, best time and profit from yesterday"));
				l.add(feature("E3", "New Quest Reminder", "Subtle hint 20 s after a kill without a new quest (starts nothing)"));
				l.add(feature("E17", "Maddox Reminder", "\"Talk to Maddox\" seen and no new quest for 5 min → hint"));
				l.add(feature("C15", "PB Celebration", "New PB → big golden alert with sound"));
				l.add(feature("L6", "Milestones", "Celebrates your 100th, 250th, 500th, 1000th … Blaze boss"));
				l.add(feature("F7", "Chat Buttons", "[Details], [Share] and [Undo] after the mod's messages"));
				l.add(feature("M6", "Mistake Coach", "Up to two concrete tips in chat after the kill"));
				l.add(feature("L4", "Achievements", "Small milestones (overview shows all)"));
				l.add(feature("D16", "Drop Screenshot", "Auto screenshot on rare drops (≤ 0.25 %) into the screenshots folder – needs Rare Drop Alert"));
				l.add(feature("D13", "Rarity Colors", "Color drop lists by chance: green ≥ 2 %, blue ≥ 1 %, purple ≥ 0.25 %, gold ≥ 0.1 %, pink below"));
				l.add(feature("D8", "Drop History", "Overview: all rare drops with date and \"bosses since last\""));
				l.add(feature("L12", "Year in Review", "Overview: bosses, best T4, favorite time and rarest drop of the year"));
				l.add(feature("C22", "Setup Tags", "Label runs with your own tag (Runs page or /blazeutils tag) and compare setups"));
				l.add(button("Export runs as CSV (Excel)", "One file per tier in config/blazeutils/export/", () -> {
					int files = dev.blazeutils.config.Exporter.exportCsv(true);
					BlazeUtils.flash(files > 0 ? files + " CSV file(s) saved" : "No runs to export yet", 4_000);
				}));
				l.add(button("Create HTML report", "Charts (kill times, bosses per day, time of day, rare drops) as a file in export/ – [Open] button in chat",
						dev.blazeutils.config.Exporter::reportWithButton));
				l.add(button("Export PB splits for LiveSplit", "One .lss file per tier with PB and best segments in config/blazeutils/export/", () -> {
					int files = dev.blazeutils.config.Exporter.exportLiveSplit();
					BlazeUtils.flash(files > 0 ? files + " LiveSplit file(s) saved" : "No PB to export yet", 4_000);
				}));
				l.add(button("Copy result (to share)", "Last time + bosses/h to clipboard – you send it yourself", () -> {
					String t = BlazeUtils.shareText();
					Minecraft.getInstance().keyboardHandler.setClipboard(t);
					BlazeUtils.flash("Copied: " + t, 4_000);
				}));
				l.add(header("Backup"));
				l.add(button("Export everything (backup/move)", "Settings, runs, PBs, carry → one file in config/blazeutils/export/", () -> {
					var f = dev.blazeutils.config.Exporter.exportAll("blazeutils-backup");
					BlazeUtils.flash(f != null ? "Stored: " + f.getFileName() : "Export failed", 5_000);
				}));
				l.add(danger("Restore newest backup", "Reads the newest blazeutils-backup-*.json from export/ – current state is backed up first", "import", () -> {
					String err = dev.blazeutils.config.Exporter.importLatest();
					BlazeUtils.flash(err.isEmpty() ? "Backup restored" : err, 5_000);
				}));
				l.add(feature("F3", "Mayor Badge", "Small \"XP ×1.25\" at the top of the session panel when a Slayer XP bonus is set below"));
				l.add(cycle("Slayer XP bonus (Mayor)", "For XP per hour: ×1 / ×1.25 (Slayer XP Buff) / ×1.5 (Work Smarter)",
						() -> "×" + String.format(Locale.GERMANY, "%.2f", cfg.slayerXpMultiplier),
						() -> cfg.slayerXpMultiplier = cfg.slayerXpMultiplier < 1.2 ? 1.25 : cfg.slayerXpMultiplier < 1.4 ? 1.5 : 1.0));
				l.add(choiceAfk(cfg));
				addGoals(l);
				addSessions(l, cfg);
				l.add(danger("Reset session", "Restarts the current session (undo within 30 s)", "session", BlazeUtils::resetSession));
				String undoLabel = BlazeUtils.UNDO.pending(BlazeUtils.now());
				if (undoLabel != null) l.add(button("Undo: " + undoLabel + " reset", "Possible for " + BlazeUtils.UNDO.secondsLeft(BlazeUtils.now()) + " s", () -> BlazeUtils.flash(BlazeUtils.undo(), 3_000)));
				for (Tier t : Tier.values()) addAnalysis(l, t);
				addFailAnalysis(l);
				l.add(header("Reset personal bests"));
				for (Tier t : Tier.values()) {
					l.add(danger("PB T" + t.number + " delete", "PB and best segments of this tier (undo within 30 s)", "pb" + t.number, () -> BlazeUtils.resetPb(t)));
				}
			}
			case 3 -> {
				l.add(toggle("Chat Filter", "Master switch: off = all messages are shown normally",
						() -> chat.enabled, v -> chat.enabled = v));
				l.add(button("Hide all", "Hide all groups and all drops", () -> chat.setAll(true)));
				l.add(button("Show all", "Hide nothing", () -> chat.setAll(false)));
				l.add(button("Standard", "Slayer messages off, only rare drops visible", () -> cfg.chat = ChatFilterSettings.defaults()));
				// G10: Vorschau reagiert sofort auf die Schalter
				l.add(header("Preview"));
				for (var pv : dev.blazeutils.core.parse.PatternTester.preview(chat)) {
					l.add(text((pv.shown() ? "✔ visible     " : "✖ ausgeblendet  ") + pv.line()));
				}
				l.add(header("Hide slayer messages"));
				l.add(group(chat, Keys.QUEST_STARTED, "SLAYER QUEST STARTED!", "Big message at quest start"));
				l.add(group(chat, Keys.QUEST_GOAL, "» Slay … Combat XP worth of Blazes", "Quest goal"));
				l.add(group(chat, Keys.BOSS_SLAIN, "NICE! SLAYER BOSS SLAIN!", "Boss killed"));
				l.add(group(chat, Keys.QUEST_COMPLETE, "SLAYER QUEST COMPLETE!", "Quest completed"));
				l.add(group(chat, Keys.LEVEL_LINE, "Blaze Slayer LVL … Next LVL in …", "Level line after the kill"));
				l.add(group(chat, Keys.MADDOX_TALK, "» Talk to Maddox …", "XP Claim Reminder"));
				l.add(group(chat, Keys.RNG_METER, "RNG Meter - … Stored XP", "RNG meter line"));
				l.add(group(chat, Keys.QUEST_FAILED, "SLAYER QUEST FAILED! / cancelled", "Failed (default: show)"));
				l.add(group(chat, Keys.LEVEL_UP, "LVL UP! ➜ …", "Level-up (default: show)"));
				l.add(header("Hide other"));
				l.add(group(chat, Keys.HELLION_SPAM, "Wrong attunement / Hellion Shield", "\"Strike using the … attunement\" and \"Your hit was reduced …\""));
				l.add(group(chat, Keys.MINIBOSS_CREDIT, "Miniboss kill credit", "\"You received kill credit …\""));
				l.add(group(chat, Keys.MADDOX_RING, "Maddox call (✆ RING...)", ""));
				l.add(group(chat, Keys.KILL_COMBO, "Kill Combo Messages", "\"+5 Kill Combo …\" and \"Kill Combo has expired\""));
				l.add(group(chat, Keys.SACKS, "Sack Messages", "\"[Sacks] +12 items.\" – everywhere, not only Blaze"));
				l.add(group(chat, Keys.SLAYER_HEAL, "Slayer Heal", "\"Your Slayer Kill gave you 160 HP healing for 10 seconds!\""));
				l.add(group(chat, Keys.AUTOPET, "Autopet Messages", "\"Autopet equipped your [Lvl 100] … VIEW RULE\" – everywhere"));
				l.add(group(chat, Keys.AUTO_SLAYER_COST, "Auto-Slayer Cost", "\"Took … coins from your bank …\""));
				l.add(group(chat, Keys.MINIBOSS_SPAWN, "Miniboss spawned", "\"MINIBOSS! The … spawned!\""));
				l.add(header("Options"));
				l.add(toggle("Only during Blaze quests", "Don't touch messages from other slayers", () -> chat.onlyDuringBlazeQuest, v -> chat.onlyDuringBlazeQuest = v));
				l.add(toggle("Also hide blank lines", "Separator lines right after hidden messages", () -> chat.hideAdjacentSeparators, v -> chat.hideAdjacentSeparators = v));
				l.add(text("Hidden today: " + BlazeUtils.CHAT_FILTER.hiddenCount() + " messages"));
				// G7/G8/G9: Anzeige umgestalten (nur lokal)
				l.add(header("Chat Display"));
				l.add(feature("G8", "Stack Repeated Lines", "When the same message repeats, it shows once with (×2), (×3) …"));
				l.add(feature("G7", "Compact Drop Lines", "\"VERY RARE DROP! …\" becomes \"VERY RARE · Item · Value · +MF\" – original on hover"));
				l.add(feature("G9", "Highlight Keywords", "Lines with your words get a yellow bar ▌ in front"));
				if (cfg.feature("G9")) {
					l.add(toggle("Highlight my name", "Your player name counts as a keyword", () -> cfg.highlightOwnName, v -> cfg.highlightOwnName = v));
					l.add(input("New word", "Whole words, case-insensitive", highlightInput));
					l.add(button("Add word", highlightInput.text.isBlank() ? "" : "\"" + highlightInput.text.strip() + "\"", () -> {
						if (highlightInput.text.isBlank()) return;
						cfg.highlightWords.add(highlightInput.text.strip());
						highlightInput.text = "";
						focused = null;
					}));
					for (String w : List.copyOf(cfg.highlightWords)) l.add(button("✘ " + w, "Click removes the word", () -> cfg.highlightWords.remove(w)));
				}
				// G12: eigene Regeln (nur ausblenden)
				l.add(header("Custom Rules"));
				l.add(text("Regex, partial match is enough – e.g. ^\\[Bazaar\\]  hides Bazaar messages. Test under Settings › Diagnostics › Pattern Tester."));
				l.add(input("New rule", "Matching chat lines are hidden (log: /blazeutils chatlog)", customRuleInput));
				boolean valid = ChatFilter.compile(customRuleInput.text) != null;
				l.add(button("Add rule", customRuleInput.text.isBlank() ? "" : valid ? "\"" + customRuleInput.text.strip() + "\"" : "invalid regex", () -> {
					if (!valid) return;
					chat.customHide.add(customRuleInput.text.strip());
					customRuleInput.text = "";
					focused = null;
				}));
				for (String r : List.copyOf(chat.customHide))
					l.add(button("✘ " + r, ChatFilter.compile(r) == null ? "invalid – ignored · click removes" : "Click removes the rule", () -> chat.customHide.remove(r)));
			}
			case 4 -> {
				l.add(toggle("Drop Filter", "Off = all drop messages are shown",
						() -> chat.isHidden(Keys.DROPS), v -> chat.hide.put(Keys.DROPS, v)));
				l.add(button("Only show RNG drops (≤ 0.25 %)", "Default: e.g. High Class Archfiend Dice", () -> ChatFilter.applyThreshold(chat, 0.25)));
				l.add(button("Show everything 1 % and rarer", "", () -> ChatFilter.applyThreshold(chat, 1.0)));
				l.add(button("Show all drops", "", () -> DropTable.DROPS.forEach(d -> chat.showDrop.put(d.name(), true))));
				l.add(button("Hide all drops", "", () -> DropTable.DROPS.forEach(d -> chat.showDrop.put(d.name(), false))));
				// D5: Drop-Chance-Rechner (T4-Chancen aus dem Wiki, ohne Magic Find)
				l.add(header("Chance for at least 1 drop (T4)"));
				l.add(cycle("Boss count", "How many upcoming T4 bosses to calculate", () -> Integer.toString(CHANCE_BOSSES[chanceIdx]),
						() -> chanceIdx = (chanceIdx + 1) % CHANCE_BOSSES.length));
				for (var d : DropTable.DROPS) {
					if (d.chancePercentT4() > 1.0) continue;
					double p = dev.blazeutils.core.loot.LuckMath.atLeastOne(d.chancePercentT4() / 100.0, CHANCE_BOSSES[chanceIdx]);
					l.add(text(String.format(Locale.GERMANY, "%s:  %.1f %%  (chance per boss %s %%)", d.name(), p * 100,
							Fmt.percent(d.chancePercentT4()))));
				}
				l.add(header("Individual (on = show in chat)"));
				for (DropTable.BlazeDrop d : DropTable.DROPS) {
					if (d.chancePercentT4() >= 100) continue; // Derelict Ashe erscheint nie im Chat
					String chance = d.spawnPhase() ? "Spawn Phase" : String.format(Locale.GERMANY, "%s %%", trim(d.chancePercentT4()));
					l.add(toggle(d.name(), chance, () -> ChatFilter.visible(d.name(), chat), v -> chat.showDrop.put(d.name(), v)));
				}
				l.add(toggle("Show unknown drops", "New drops that aren't in the list yet", () -> chat.showUnknownDrops, v -> chat.showUnknownDrops = v));
				l.add(toggle("Only filter during Blaze quests", "Never hide drops from other content", () -> chat.dropsOnlyInBlazeContext, v -> chat.dropsOnlyInBlazeContext = v));
			}
			case 5 -> {
				l.add(header("Smoldering"));
				l.add(feature("E2", "Gummy Timer", "Time left on Smoldering (Re-heated Gummy Polar Bear) in the session panel"));
				l.add(feature("E15", "No Smoldering Warning", "Hint when entering Smoldering Tomb / Stronghold without the effect"));
				l.add(feature("E13", "Coins Check", "At quest start: hint when your purse covers fewer than 3 quests"));
				l.add(feature("E4", "Wrong Area", "Quest running but you're not in a Blaze area for 10 s → hint"));
				l.add(feature("E11", "Free Inventory Slots", "Spawn checklist warns about too few free slots"));
				l.add(cycle("Minimum free", "", () -> Integer.toString(cfg.minFreeSlots), () -> cfg.minFreeSlots = cfg.minFreeSlots >= 10 ? 1 : cfg.minFreeSlots + 1));
				l.add(feature("E12", "Twilight Arrow Poison", "Checklist warns when you carry less poison than set"));
				l.add(cycle("Minimum poison", "", () -> Integer.toString(cfg.minPoison), () -> cfg.minPoison = cfg.minPoison >= 256 ? 0 : cfg.minPoison + 32));
				if (BlazeUtils.lastPurse >= 0) {
					StringBuilder cb = new StringBuilder("Purse covers: ");
					for (Tier t : Tier.values()) cb.append("T").append(t.number).append(" ")
							.append(dev.blazeutils.core.prep.CoinsCheck.questsLeft(BlazeUtils.lastPurse, BlazeUtils.questCost(t))).append("×  ");
					l.add(text(cb.toString().strip()));
				}
				l.add(button("Start Gummy timer (60 min)", "In case the mod missed you eating it", () -> BlazeUtils.GUMMY.add(BlazeUtils.now(), BlazeUtils.GUMMY_MS)));
				l.add(button("Stop Gummy timer", "", BlazeUtils.GUMMY::clear));
				// E7: Dolch-Stufen
				l.add(feature("E7", "Dagger Tiers", "Which daggers you have (last seen in inventory) and which tier comes next"));
				if (cfg.feature("E7")) {
					var dt = BlazeUtils.records().daggerTiers;
					for (var line : dev.blazeutils.core.model.DaggerLine.values()) {
						l.add(text(dev.blazeutils.core.prep.DaggerTiers.describe(line, dt == null ? 0 : dt.getOrDefault(line.name(), 0))));
					}
				}
				l.add(feature("E10", "Note at Quest Start", "Your own note, e.g. \"Blaze set = Wardrobe 3\" – nothing is equipped automatically"));
				if (cfg.feature("E10")) {
					if (questNoteInput.text.isEmpty() && !cfg.questNote.isEmpty() && !questNoteTouched) questNoteInput.text = cfg.questNote;
					l.add(input("Quest Note", "Shows briefly at every Blaze quest start – empty = off", questNoteInput));
					l.add(button("Save note", questNoteInput.text.isBlank() ? "off" : "\"" + questNoteInput.text.strip() + "\"", () -> {
						questNoteTouched = true;
						cfg.questNote = questNoteInput.text.strip();
					}));
				}
				l.add(feature("E16", "Gear Snapshot", "Remember weapon, armor and pet per run → Runs page: compare by gear"));
				// E8: Pet-Erinnerung
				l.add(feature("E8", "Pet Reminder", "Hint at quest start if your preferred pet isn't active (from \"You summoned your …\" / Autopet in chat)"));
				if (cfg.feature("E8")) {
					if (petInput.text.isEmpty() && !cfg.wishPet.isEmpty() && !petInputTouched) petInput.text = cfg.wishPet;
					l.add(input("Preferred pet", "Part of the name is enough, e.g. \"Phoenix\" – empty = no check", petInput));
					l.add(button("Save preferred pet", petInput.text.isBlank() ? "Check off" : "\"" + petInput.text.strip() + "\"", () -> {
						petInputTouched = true;
						cfg.wishPet = petInput.text.strip();
					}));
					var pets = BlazeUtils.PETS;
					l.add(text("Active now: " + (!pets.known() ? "unknown yet (re-summon your pet once)" : pets.active().isEmpty() ? "no pet" : pets.active())));
				}
				l.add(feature("H10", "Wrong Mobs Hint", "Combat XP comes in but the quest doesn't move → hint \"These mobs don't count\""));
				l.add(header("Spawn Checklist"));
				l.add(feature("E1", "Checklist", "Shows in red in the spawn panel what's missing: both dagger lines in hotbar, Smoldering, your items"));
				l.add(feature("H5", "Miniboss Panel", "Name, HP and time since spawn of the current miniboss"));
				l.add(feature("E5", "Miniboss Alert", "Short alert on miniboss spawn + counter in the spawn panel"));
				l.add(feature("E6", "Gear Rules", "Entry \"Name | Lore\", e.g. \"Pyrochaos | Smoldering V\": an item with this name (inventory or armor) must have that lore line"));
				l.add(input("Custom item", "Part of the name is enough, e.g. \"Wither Cloak\" (must be in hotbar) – or \"Name | Lore\" as gear rule", checklistInput));
				l.add(button("Add to checklist", checklistInput.text.isBlank() ? "" : "\"" + checklistInput.text.strip() + "\"", () -> {
					if (checklistInput.text.isBlank()) return;
					cfg.checklistItems.add(checklistInput.text.strip());
					checklistInput.text = "";
					focused = null;
				}));
				for (String it : List.copyOf(cfg.checklistItems)) {
					l.add(button("✘ " + it, "Click removes the entry", () -> cfg.checklistItems.remove(it)));
				}
				// E14: eigene Checkliste zum Abhaken
				{
					var own = BlazeUtils.records().ownChecklist;
					own.ensureDay(java.time.LocalDate.now().toString());
					l.add(header("Custom Checklist" + (own.items.isEmpty() ? "" : "  (" + own.open() + " open)")));
					l.add(feature("E14", "Custom Checklist", "Items to tick off, e.g. \"Gummys bought\", \"Booster Cookie active\""));
					if (cfg.feature("E14")) {
						l.add(cycle("Reset", "When checkmarks reset", () -> own.daily ? "daily" : "per session", () -> {
							own.daily = !own.daily;
							BlazeUtils.records().save();
						}));
						l.add(input("New item", "e.g. \"Booster Cookie active\"", ownCheckInput));
						l.add(button("Add", "", () -> {
							if (own.add(ownCheckInput.text)) BlazeUtils.records().save();
							ownCheckInput.text = "";
							focused = null;
						}));
						for (String it : List.copyOf(own.items)) {
							l.add(toggle(it, "Check/uncheck", () -> own.isChecked(it), v -> {
								own.toggle(it);
								BlazeUtils.records().save();
							}));
						}
						if (!own.items.isEmpty()) {
							l.add(cycle("Remove item", "Removes the first item of the list – click again for more",
									() -> own.items.isEmpty() ? "–" : own.items.get(0), () -> {
										if (!own.items.isEmpty()) own.remove(own.items.get(0));
										BlazeUtils.records().save();
									}));
						}
					}
				}
			}
			case 6 -> {
				l.add(toggle("Show HUD", "All BlazeUtils displays on/off", () -> cfg.hudEnabled, v -> cfg.hudEnabled = v));
				l.add(cycle("Good/bad colors", "For color blindness: splits, deltas, warnings", () -> Theme.PALETTES[Math.floorMod(cfg.palette, 3)], () -> {
					cfg.palette = (cfg.palette + 1) % 3;
					BlazeUtils.applyTheme();
				}));
				l.add(feature("O6", "Sound Subtitles", "Short text line when a mod sound plays (e.g. without headphones)"));
				l.add(toggle("Large Text", "All displays one size larger (×1.25), your own sizes are kept",
						() -> cfg.largeText, v -> cfg.largeText = v));
				l.add(toggle("Reduce Animations", "No fading, nothing flashes", () -> cfg.reduceMotion, v -> cfg.reduceMotion = v));
				l.add(toggle("High Contrast", "Opaque panels with border, brighter secondary text", () -> cfg.highContrast, v -> {
					cfg.highContrast = v;
					BlazeUtils.applyTheme();
				}));
				// N8: Layout-Vorlagen (nur Positionen/Größen)
				l.add(cycle("Layout preset", "Layout presets (centered, streamer, minimal …) – colors/toggles stay",
						() -> cfg.layout, () -> {
							var all = dev.blazeutils.config.Layouts.ALL;
							int i = Math.max(0, all.indexOf(cfg.layout));
							dev.blazeutils.config.Layouts.apply(cfg, all.get((i + 1) % all.size()));
							BlazeUtils.flash("Layout \"" + cfg.layout + "\" – fine-tune in the HUD editor", 2_500);
						}));
				l.add(header("Profile"));
				l.add(cycle("Load profile", "Standard · Minimal (attunement/phase only) · Alles (everything) · Carry · Streamer (big splits). Fire Pillar stays as is",
						() -> cfg.profile, () -> {
							var all = dev.blazeutils.config.Profiles.BUILT_IN;
							int i = all.indexOf(cfg.profile);
							dev.blazeutils.config.Profiles.apply(cfg, all.get((i + 1) % all.size()));
						}));
				l.add(button("Save current toggles as \"Custom\"", "", () -> {
					dev.blazeutils.config.Profiles.saveCustom(cfg);
					BlazeUtils.flash("Custom profile saved", 2_000);
				}));
				if (!cfg.customProfile.isEmpty()) l.add(button("Load \"Custom\"", "", () -> dev.blazeutils.config.Profiles.apply(cfg, dev.blazeutils.config.Profiles.CUSTOM)));
				l.add(button("Open setup wizard", "The three first-start steps again", () -> BlazeUtilsClient.open(new SetupScreen())));
				// Q6: Discord-Webhook
				l.add(header("Discord"));
				l.add(feature("Q6", "Discord Webhook", "Message to your own Discord channel on new PB or rare drop (goes to Discord, not Hypixel)"));
				if (cfg.feature("Q6")) {
					if (webhookInput.text.isEmpty() && !cfg.discordWebhook.isEmpty() && !webhookTouched) webhookInput.text = cfg.discordWebhook;
					l.add(input("Webhook URL", "Discord: channel settings › Integrations › Webhooks › copy URL", webhookInput));
					boolean ok = dev.blazeutils.core.share.DiscordWebhook.validUrl(webhookInput.text);
					l.add(button("Save URL", webhookInput.text.isBlank() ? "empty = off" : ok ? "looks valid" : "no Discord webhook URL", () -> {
						webhookTouched = true;
						cfg.discordWebhook = ok ? webhookInput.text.strip() : "";
						BlazeUtils.flash(ok ? "Webhook saved" : "URL removed", 2_500);
					}));
					l.add(toggle("On new PB", "", () -> cfg.webhookPb, v -> cfg.webhookPb = v));
					l.add(toggle("On rare drop", "Drops ≤ 0.25 % like the Rare Drop Alert", () -> cfg.webhookDrop, v -> cfg.webhookDrop = v));
					String st = dev.blazeutils.mc.Webhook.status();
					l.add(button("Send test message", st.isEmpty() ? "" : "Last try: " + st, () -> dev.blazeutils.mc.Webhook.send("BlazeUtils test ✔", true)));
				}
				l.add(header("Focus Mode"));
				l.add(toggle("Auto focus during boss fight", "During the fight only attunement, pillar, boss panel and warnings – keybind under Controls",
						() -> cfg.focusAuto, v -> cfg.focusAuto = v));
				l.add(header("General"));
				l.add(feature("F11", "Pause Menu Button", "\"BlazeUtils\" top left in the Esc menu opens this menu"));
				l.add(header("Test"));
				l.add(button("Test warning", "Shows \"FIRE PITS!\" with sound – close the menu to see it", () -> {
					onClose();
					BlazeUtils.alert("FIRE PITS!", 0xFFF87171, 2_000);
				}));
				l.add(button("Test rare drop alert", "", () -> {
					onClose();
					BlazeUtils.alert("HIGH CLASS ARCHFIEND DICE!", 0xFFFACC15, 3_500);
					BlazeUtils.flash("after 1,337 bosses", 5_000);
				}));
				l.add(button("Show all displays for 10 s (demo)", "Every HUD element with sample data – no boss needed, also /blazeutils test", () -> {
					onClose();
					dev.blazeutils.hud.HudRenderer.demo(10_000);
				}));
				l.add(button("Simulate fight (T4, 4× speed)", "Plays a whole boss – to try all displays", () -> {
					onClose();
					dev.blazeutils.mc.Simulation.start(Tier.IV, 4);
				}));
				l.add(button("Edit HUD", "Move and scale panels", () -> BlazeUtilsClient.open(new HudEditorScreen(this))));
				l.add(cycle("Panel background", "Minimal style: off. Otherwise dark background with opacity",
						() -> cfg.panelBackgroundAlpha == 0 ? "off" : Math.round(cfg.panelBackgroundAlpha / 2.55) + " %",
						() -> cfg.panelBackgroundAlpha = cfg.panelBackgroundAlpha >= 200 ? 0 : cfg.panelBackgroundAlpha + 50));
				l.add(toggle("German Number Format", "\"1,2 Mio.\" instead of \"1.2M\"", () -> cfg.germanNumbers, v -> cfg.germanNumbers = v));
				l.add(toggle("Welcome Message on SkyBlock", "Once per game start \"BlazeUtils active: SkyBlock detected\" in chat", () -> cfg.greetOnSkyBlock, v -> cfg.greetOnSkyBlock = v));
				l.add(header("HUD Elements"));
				for (var e : BlazeConfig.HUD_ELEMENTS.entrySet()) {
					String id = e.getValue()[0];
					l.add(toggle(e.getValue()[1], "Position, size, color: in the HUD editor", () -> cfg.feature(id), v -> cfg.features.put(id, v)));
				}
			}
			case 7 -> {
				l.add(feature("K1", "Price in Tooltip", "Blaze drops: value per item/stack, T4 chance, bosses since last drop"));
				l.add(feature("K3", "Best Sell Method", "Tooltip: instant sell, sell offer (+X %), NPC or auction house – just a hint"));
				l.add(feature("K10", "Mob Coins", "Purse gain in the spawn phase (coins from normal mobs) – value shown here"));
				if (cfg.feature("K10")) l.add(text("Mob coins this session: " + Fmt.shortNumber(BlazeUtils.MOB_COINS.session(), cfg.germanNumbers)));
				l.add(toggle("Aatrox: Slashed Pricing", "Mayor perk active → quest cost halved (only if the real charge isn't detected in chat)",
						() -> cfg.slashedPricing, v -> cfg.slashedPricing = v));
				l.add(feature("K2", "Inventory Value", "HUD element: value of the Blaze loot in your inventory, most valuable first"));
				if (cfg.feature("K2") && BlazeUtils.INV_WORTH.total() > 0) {
					var w = BlazeUtils.INV_WORTH;
					l.add(text("In inventory now: " + Fmt.shortNumber(w.total(), cfg.germanNumbers)
							+ (w.unknown() > 0 ? "  (" + w.unknown() + " items without price)" : "")));
				}
				// K15: Verkaufsplan – je Item die beste Verkaufsart
				l.add(feature("K15", "Sell Plan", "List of the Blaze loot in your inventory: best sell method per item (instant, offer, AH, NPC) and value – you sell it yourself"));
				if (cfg.feature("K15")) {
					var plan = dev.blazeutils.core.loot.SellAdvice.plan(BlazeUtils.INV_STACKS, n -> dev.blazeutils.core.loot.DropTable.find(n).isPresent(),
							BlazeUtils.PRICES::quote, cfg.sellTaxPercent);
					if (plan.isEmpty()) l.add(text(BlazeUtils.PRICES.known() == 0 ? "No prices loaded." : "No priced Blaze loot in inventory."));
					double sum = 0;
					for (int i = 0; i < plan.size() && i < 10; i++) {
						var r = plan.get(i);
						sum += r.total();
						l.add(rarityText(r.count() + "× " + r.name() + "  →  " + r.advice().text() + "  ·  " + Fmt.shortNumber(r.total(), cfg.germanNumbers), r.name()));
					}
					if (plan.size() > 1) l.add(text("Combined: " + Fmt.shortNumber(sum, cfg.germanNumbers) + " (after tax)"));
				}
				// D4/D12: RNG-Meter
				l.add(feature("D4", "RNG Meter", "Selected item, progress and approx. bosses to guarantee (from the chat line after each kill)"));
				if (cfg.feature("D4")) {
					var rng = BlazeUtils.RNG;
					var keys = new java.util.ArrayList<>(dev.blazeutils.core.loot.RngMeter.TARGETS.keySet());
					l.add(cycle("Selected item", "Detected automatically from \"You set your … RNG Meter to drop …\" – only needed if that was missed",
							() -> rng.item().isEmpty() ? "unknown" : rng.item().replace("Enchanted Book (", "").replace(")", ""),
							() -> {
								int i = keys.indexOf(rng.item());
								rng.onSelected(keys.get((i + 1) % keys.size()));
								BlazeUtils.records().rngItem = rng.item();
							}));
					l.add(feature("K16", "RNG Value per Hour", "Price of the selected item ÷ target XP × your RNG XP per hour – what the meter earns on the side (value shown here)"));
					if (cfg.feature("K16") && !rng.item().isEmpty()) {
						double v = rng.valuePerHour(BlazeUtils.PRICES.price(rng.item()).orElse(Double.NaN), BlazeUtils.SESSION.killsPerHour(), 0);
						if (v > 0) l.add(text("RNG value this session: " + Fmt.shortNumber(v, cfg.germanNumbers) + "/h"));
					}
					if (rng.stored() >= 0) {
						long target = rng.target(0);
						int left = BlazeUtils.rngBossesLeft();
						l.add(text("Stored: " + Fmt.shortNumber(rng.stored(), cfg.germanNumbers)
								+ (target > 0 ? " / " + Fmt.shortNumber(target, cfg.germanNumbers) + String.format(Locale.GERMANY, " (%.0f %%)", rng.progress(0) * 100) : "")
								+ (left >= 0 ? " · approx. " + left + " bosses" : "")
								+ rngHours(left)));
					} else {
						l.add(text("No RNG line seen yet – comes after the next kill."));
					}
					// D12: Planer – Wert pro Boss je Item
					double per = rng.xpPerKill() > 0 ? rng.xpPerKill() : Tier.IV.slayerXp;
					var plan = dev.blazeutils.core.loot.RngMeter.plan(n -> BlazeUtils.PRICES.price(n).orElse(Double.NaN), per);
					if (!plan.isEmpty()) {
						l.add(text(String.format(Locale.GERMANY, "Planner (%.0f XP/kill): best value per boss –", per)));
						for (int i = 0; i < Math.min(4, plan.size()); i++) {
							var pl = plan.get(i);
							l.add(text("  " + (i + 1) + ". " + pl.item().replace("Enchanted Book (", "").replace(")", "") + "  "
									+ Fmt.shortNumber(pl.coinsPerBoss(), cfg.germanNumbers) + "/boss · " + Math.round(pl.bosses()) + " bosses"));
						}
					}
				}
				l.add(feature("D2", "Profit Tracker", "Drop value − quest cost; Bazaar sell offer or Lowest BIN, whole session repriced on every refresh"));
				l.add(cycle("Price refresh interval", "Bazaar + Auction House (Lowest BIN), only on SkyBlock – otherwise every 5 min", () -> cfg.priceRefreshSeconds + " s",
						() -> cfg.priceRefreshSeconds = cfg.priceRefreshSeconds <= 15 ? 30 : cfg.priceRefreshSeconds <= 30 ? 60 : cfg.priceRefreshSeconds <= 60 ? 300 : 15));
				l.add(cycle("Sell Tax", "Subtracted from the sell value", () -> String.format(Locale.GERMANY, "%.2f %%", cfg.sellTaxPercent),
						() -> cfg.sellTaxPercent = cfg.sellTaxPercent < 1 ? 1.25 : cfg.sellTaxPercent < 1.5 ? 2.0 : 0));
				l.add(toggle("Estimate Derelict Ashe", "Never shows in chat – avg amount per tier × Magic Find", () -> cfg.includeDerelict, v -> cfg.includeDerelict = v));
				{
					double pph = dev.blazeutils.core.loot.SessionProfit.perHour(BlazeUtils.sessionProfit, BlazeUtils.SESSION.activeMs());
					long age = BlazeUtils.PRICES.lastUpdateMillis() < 0 ? -1 : (System.currentTimeMillis() - BlazeUtils.PRICES.lastUpdateMillis()) / 1000;
					l.add(text("Session profit: " + Fmt.shortNumber(BlazeUtils.sessionProfit, cfg.germanNumbers)
							+ (Double.isNaN(pph) ? "" : " · " + Fmt.shortNumber(pph, cfg.germanNumbers) + "/h")
							+ (age < 0 ? " · no prices yet" : " · prices " + (age < 120 ? age + " s" : age / 60 + " min"))));
					long tried = BlazeUtils.PRICES.lastAttemptMillis() < 0 ? -1 : (System.currentTimeMillis() - BlazeUtils.PRICES.lastAttemptMillis()) / 1000;
					String err = BlazeUtils.PRICES.lastError();
					l.add(text("Fetching every " + (dev.blazeutils.mc.PriceService.onSkyBlock ? cfg.priceRefreshSeconds + " s" : "5 min (not on SkyBlock)")
							+ (tried < 0 ? "" : " · last try " + tried + " s") + (err.isEmpty() ? " · ok" : " · " + err)));
				}
				// K18: Preis-Watchlist
				l.add(feature("K18", "Price Watchlist", "HUD element: chosen items with current price and 24 h trend (enable in HUD editor)"));
				l.add(feature("K17", "Profit Milestones", "Short celebration + sound when session profit hits the next step"));
				if (cfg.feature("K17")) l.add(cycle("Step", "Celebrate every X coins", () -> Fmt.shortNumber(cfg.profitStep, cfg.germanNumbers),
						() -> cfg.profitStep = cfg.profitStep >= 100_000_000 ? 5_000_000 : cfg.profitStep >= 50_000_000 ? 100_000_000 : cfg.profitStep >= 25_000_000 ? 50_000_000 : cfg.profitStep >= 10_000_000 ? 25_000_000 : 10_000_000));
				l.add(feature("K19", "Sell Reminder", "One chat line when your Blaze loot is worth more than the threshold – again only after selling"));
				if (cfg.feature("K19")) l.add(cycle("Threshold", "Remind from this inventory value", () -> Fmt.shortNumber(cfg.sellReminderAt, cfg.germanNumbers),
						() -> cfg.sellReminderAt = cfg.sellReminderAt >= 100_000_000 ? 5_000_000 : cfg.sellReminderAt >= 50_000_000 ? 100_000_000
								: cfg.sellReminderAt >= 20_000_000 ? 50_000_000 : cfg.sellReminderAt >= 10_000_000 ? 20_000_000 : 10_000_000));
				// K9: Verbrauchskosten pro Stunde
				l.add(feature("K9", "Consumable Costs", "Subtract Gummy (1 per hour, current price) and your own hourly costs from profit/h"));
				if (cfg.feature("K9")) {
					l.add(toggle("Include Gummy", "Re-heated Gummy Polar Bear: 1 per hour", () -> cfg.consumptionIncludeGummy, v -> cfg.consumptionIncludeGummy = v));
					l.add(cycle("Other costs per hour", "Potions, arrows, poison … rough estimate", () -> Fmt.shortNumber(cfg.consumptionPerHour, cfg.germanNumbers), () -> {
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
					l.add(text("Costs " + Fmt.shortNumber(cost, cfg.germanNumbers) + "/h"
							+ (Double.isNaN(net) ? "" : "  ·  Profit/h " + Fmt.shortNumber(pph, cfg.germanNumbers) + " → after costs " + Fmt.shortNumber(net, cfg.germanNumbers))));
				}
				// K4/K5: Preisverlauf und Preis-Alarme
				l.add(feature("K4", "Price History", "Keep Blaze drop prices for 14 days locally → trend ▲▼ in tooltip"));
				l.add(feature("K5", "Price Alert", "Chat message with sound when a drop goes above/below your limit"));
				if (cfg.feature("K5")) {
					var drops = DropTable.DROPS;
					l.add(cycle("Item", "", () -> drops.get(Math.floorMod(alertItem, drops.size())).name(), () -> alertItem = (alertItem + 1) % drops.size()));
					String an = drops.get(Math.floorMod(alertItem, drops.size())).name();
					double cur = BlazeUtils.PRICES.price(an).orElse(Double.NaN);
					int[] pct = {-25, -10, 10, 25, 50};
					int pc = pct[Math.floorMod(alertStep, pct.length)];
					l.add(cycle("Limit", Double.isNaN(cur) ? "Price unknown yet" : "current " + Fmt.shortNumber(cur, cfg.germanNumbers),
							() -> (pc > 0 ? "+" : "") + pc + " %" + (Double.isNaN(cur) ? "" : " = " + Fmt.shortNumber(cur * (1 + pc / 100.0), cfg.germanNumbers)),
							() -> alertStep = (alertStep + 1) % pct.length));
					l.add(button("Add alert", Double.isNaN(cur) ? "Load prices first" : (pc > 0 ? "over " : "under ") + Fmt.shortNumber(cur * (1 + pc / 100.0), cfg.germanNumbers), () -> {
						if (Double.isNaN(cur)) return;
						BlazeUtils.records().priceAlerts.alerts.add(new dev.blazeutils.core.loot.PriceAlerts.Alert(an, pc > 0, Math.round(cur * (1 + pc / 100.0))));
						BlazeUtils.records().save();
					}));
					for (var a : List.copyOf(BlazeUtils.records().priceAlerts.alerts)) {
						l.add(button("✘ " + a.title() + Fmt.shortNumber(a.price, cfg.germanNumbers), "Click removes the alert", () -> {
							BlazeUtils.records().priceAlerts.alerts.remove(a);
							BlazeUtils.records().save();
						}));
					}
				}
				long last = BlazeUtils.PRICES.lastUpdateMillis();
				l.add(text("Prices: " + (last < 0 ? "not loaded yet" : BlazeUtils.PRICES.known() + " items, as of "
						+ Fmt.timeShort(System.currentTimeMillis() - last)) + (BlazeUtils.PRICES.lastError().isEmpty() ? "" : " · " + BlazeUtils.PRICES.lastError())));
				l.add(button("Refresh prices now", "", () -> {
					BlazeUtils.PRICES.start();
					java.util.concurrent.CompletableFuture.runAsync(BlazeUtils.PRICES::refreshNow);
				}));
				l.add(button("Reset session profit", "", () -> {
					BlazeUtils.sessionProfit = 0;
					BlazeUtils.SESSION_PROFIT.clear();
					BlazeUtils.PROFIT_CURVE.clear();
					BlazeUtils.PROFIT_RARE.clear();
				}));
				if (cfg.feature("K18")) {
					l.add(header("Watchlist items (" + cfg.watchItems.size() + " selected)"));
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
				l.add(header("Session Loot"));
				l.add(cycle("Sort by", "", () -> switch (lootSort) {
					case VALUE -> "Value";
					case COUNT -> "Amount";
					case RARITY -> "Rarity";
				}, () -> lootSort = dev.blazeutils.core.loot.SessionLoot.Sort.values()[(lootSort.ordinal() + 1) % 3]));
				if (rows.isEmpty()) l.add(text("No drops this session yet."));
				for (var r : rows) {
					l.add(rarityText(r.amount() + "× " + r.item() + (r.drops() > 1 && r.amount() != r.drops() ? "  (" + r.drops() + " drops)" : "")
							+ (r.value() > 0 ? "   ·   " + Fmt.shortNumber(r.value(), cfg.germanNumbers) : ""), r.item()));
				}
				if (!rows.isEmpty()) l.add(text("Total: " + Fmt.shortNumber(dev.blazeutils.core.loot.SessionLoot.total(rows), cfg.germanNumbers)
						+ "  (prices as in Profit Tracker, before tax)"));
				// K13: Profit-Verlauf
				l.add(feature("K13", "Profit Graph", "Cumulative session profit as a bar line, │ = rare drop"));
				if (cfg.feature("K13") && BlazeUtils.PROFIT_CURVE.size() >= 2) {
					var curve = BlazeUtils.PROFIT_CURVE;
					l.add(text("Profit  " + dev.blazeutils.core.stats.Sparkline.withMarks(curve, BlazeUtils.PROFIT_RARE) + "  → "
							+ Fmt.shortNumber(curve.get(curve.size() - 1), cfg.germanNumbers)));
				}
				// D15: Shards (Session und gesamt laut Historie)
				l.add(feature("D15", "Shard Tracker", "Count Inferno Demonlord Shards and Paragon Shards with value"));
				if (cfg.feature("D15")) {
					List<String> sessionDrops = new java.util.ArrayList<>();
					for (var r : BlazeUtils.SESSION.runs()) for (var d : r.drops()) sessionDrops.add(d.amount() + "x " + d.item());
					List<String> allDrops = new java.util.ArrayList<>();
					for (var e : BlazeUtils.records().history) allDrops.addAll(e.drops);
					var se = dev.blazeutils.core.loot.Shards.count(sessionDrops);
					var all = dev.blazeutils.core.loot.Shards.count(allDrops);
					for (String n : dev.blazeutils.core.loot.Shards.NAMES) {
						var pr = BlazeUtils.PRICES.price(n);
						String val = pr.isPresent() && all.get(n) > 0 ? "  ·  Value " + Fmt.shortNumber(pr.getAsDouble() * all.get(n), cfg.germanNumbers) : "";
						l.add(text(n + ":  session " + se.get(n) + "  ·  History (max. 500 runs) " + all.get(n) + val));
					}
				}
				// K21: Profit-Anteile je Drop (ganze Historie)
				l.add(feature("K21", "Profit Share per Drop", "Share of your total drop value per drop across all runs (current prices)"));
				if (cfg.feature("K21")) {
					List<String> hist = new java.util.ArrayList<>();
					for (var e : BlazeUtils.records().history) hist.addAll(e.drops);
					var share = dev.blazeutils.core.loot.DropShare.of(hist, BlazeUtils.PRICES::price, 8);
					if (share.isEmpty()) l.add(text("No priced drops in history yet."));
					for (var r : share) {
						l.add(rarityText(String.format(java.util.Locale.ROOT, "%3.0f %% ", r.percent()) + dev.blazeutils.core.loot.DropShare.bar(r.percent())
								+ "  " + r.item() + "  ·  " + Fmt.shortNumber(r.value(), cfg.germanNumbers), r.item()));
					}
				}
			}
			case 8 -> {
				// F8: Notiz zum letzten Run
				l.add(input("Note for last run", "e.g. \"new pet\" or \"lag spike\" – saved in the history", noteInput));
				l.add(button("Save note", "", () -> {
					boolean ok = BlazeUtils.records().noteLast(noteInput.text);
					BlazeUtils.flash(ok ? "Note saved" : "No runs yet", 2_500);
					if (ok) noteInput.text = "";
				}));
				// C22: Setup-Tag
				if (cfg.feature("C22")) {
					String cur = BlazeUtils.records().currentTag;
					l.add(input("Setup tag" + (cur.isEmpty() ? "" : " (current: " + cur + ")"),
							"e.g. \"Phoenix\" or \"Aurora\" – applies to all following runs, empty = no tag", tagInput));
					l.add(button("Set tag", "", () -> {
						String t = BlazeUtils.setTag(tagInput.text);
						BlazeUtils.flash(t.isEmpty() ? "Setup tag removed" : "Setup tag: " + t, 2_500);
					}));
				}
				l.add(cycle("Tier", "Which runs are shown", () -> runTierFilter == 0 ? "all" : "T" + runTierFilter,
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
					String desc = (e.wrongHits > 0 ? e.wrongHits + " wrong hits" : "no wrong hits")
							+ (e.lag ? " · LAG" : "") + (e.profit != null ? " · " + Fmt.shortNumber(e.profit, cfg.germanNumbers) : "")
							+ (e.drops.isEmpty() ? "" : " · " + String.join(", ", e.drops))
							+ (e.note == null || e.note.isEmpty() ? "" : " · note: " + e.note)
							+ (e.tag == null || e.tag.isEmpty() ? "" : " · tag: " + e.tag);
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
						l.add(text("      DPS  " + dev.blazeutils.core.stats.Sparkline.withMarks(v, mk) + "  (max " + Fmt.shortNumber(max, cfg.germanNumbers) + "/s, │ = phase)"));
					}
					if (expandedRun == key && tn > 0 && e.segmentEnds != null) {
						Tier t = Tier.fromNumber(tn).orElseThrow();
						long[] d = SplitRecords.durations(e.segmentEnds);
						long[] best = BlazeUtils.records().forTier(t).bestSegments;
						long[] pbD = BlazeUtils.records().forTier(t).pbTotal() > 0 ? SplitRecords.durations(BlazeUtils.records().forTier(t).pbEnds) : new long[0];
						for (int k = 0; k < t.segmentNames().size() && k < d.length; k++) {
							String vs = k < best.length && best[k] > 0 && d[k] >= 0 ? "   (best " + Fmt.time(best[k]) + ", " + Fmt.delta(d[k] - best[k]) + ")" : "";
							// C12: Vergleich mit dem PB-Run, Abschnitt für Abschnitt
							if (k < pbD.length && pbD[k] > 0 && d[k] >= 0) vs += "   vs PB " + Fmt.delta(d[k] - pbD[k]);
							l.add(text("      " + t.segmentNames().get(k) + ":  " + Fmt.time(d[k]) + vs));
						}
					}
				}
				if (shown == 0) l.add(text("No runs yet" + (runTierFilter == 0 ? "." : " for T" + runTierFilter + ".")));
				// L10: persönliche Top 10
				if (runTierFilter != 0) {
					String tn = Tier.fromNumber(runTierFilter).map(Tier::name).orElse("");
					// C22: Ø Kill-Zeit je Setup-Tag
					var tagRows = cfg.feature("C22") ? dev.blazeutils.core.stats.TagStats.of(BlazeUtils.records().facts(), tn) : List.<dev.blazeutils.core.stats.TagStats.Row>of();
					if (tagRows.size() >= 2) {
						l.add(header("Setups T" + runTierFilter + " (avg kill time)"));
						for (var r : tagRows) l.add(text(r.tag() + ":  " + Fmt.time(r.meanMs()) + "  (" + Fmt.delta(r.deltaMs()) + " vs avg, " + r.runs() + " runs)"));
					}
					// E16: dasselbe automatisch nach Ausrüstung (Brustpanzer · Pet)
					var gearRows = cfg.feature("E16") ? dev.blazeutils.core.stats.TagStats.of(BlazeUtils.records().facts(true), tn) : List.<dev.blazeutils.core.stats.TagStats.Row>of();
					if (gearRows.size() >= 2) {
						l.add(header("Gear T" + runTierFilter + " (avg kill time)"));
						for (var r : gearRows) l.add(text((r.tag().equals("ohne Tag") ? "unknown" : r.tag()) + ":  " + Fmt.time(r.meanMs())
								+ "  (" + Fmt.delta(r.deltaMs()) + " vs avg, " + r.runs() + " runs)"));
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
							l.add(header("Kill times T" + runTierFilter + " (" + ks.length + " kills)"));
							for (var b : buckets)
								l.add(text(Fmt.timeShort(b.fromMs()) + "–" + Fmt.timeShort(b.toMs()) + "   " + (b.bar().isEmpty() ? "·" : b.bar()) + "  " + b.count()));
							long last = ks[ks.length - 1];
							int pct = dev.blazeutils.core.stats.KillHistogram.fasterThanPercent(ks, last);
							l.add(text("Median " + Fmt.time(dev.blazeutils.core.stats.KillHistogram.percentile(ks, 0.5))
									+ "  ·  90 % under " + Fmt.time(dev.blazeutils.core.stats.KillHistogram.percentile(ks, 0.9))
									+ (pct >= 0 ? "  ·  last kill " + Fmt.time(last) + " faster than " + pct + " %" : "")));
							long sd = dev.blazeutils.core.stats.KillHistogram.spreadMs(ks);
							if (sd >= 0) l.add(text("Consistency: ±" + String.format(java.util.Locale.GERMANY, "%.1f s", sd / 1000.0) + "  (" + dev.blazeutils.core.stats.KillHistogram.consistency(ks)
									+ ")  ·  middle 50 % between " + Fmt.time(dev.blazeutils.core.stats.KillHistogram.percentile(ks, 0.25))
									+ " and " + Fmt.time(dev.blazeutils.core.stats.KillHistogram.percentile(ks, 0.75))));
						}
					}
					// C34: Fehler-Trend (falsche Treffer der letzten Kills)
					if (cfg.feature("C34")) {
						List<Integer> wh = new java.util.ArrayList<>();
						for (var e : hist) if (tn.equals(e.tier) && "KILLED".equals(e.outcome)) wh.add(e.wrongHits);
						var et = dev.blazeutils.core.stats.ErrorTrend.of(wh);
						if (et != null) {
							l.add(header("Wrong hits T" + runTierFilter + " (last " + et.values().size() + " kills)"));
							l.add(text(dev.blazeutils.core.stats.Sparkline.of(et.values()) + String.format(Locale.GERMANY, "   Avg before %.1f → recent %.1f   ", et.earlier(), et.recent())
									+ (et.dir() < 0 ? "↓ better" : et.dir() > 0 ? "↑ more mistakes" : "→ same")));
						}
					}
				} else {
					l.add(text("Tip: pick a tier → top 10 fastest runs."));
				}
				l.add(header("Stats on/off"));
				l.add(feature("C30", "DPS Graph", "Runs page → expand a run: DPS over the fight as bars, │ = phase border"));
				l.add(feature("C33", "Kill Time Distribution", "Runs page → pick tier: bars per time bucket, median, 90th percentile and how good your last kill was"));
				l.add(feature("C34", "Mistake Trend", "Runs page → pick tier: wrong hits of the last 20 kills as a trend – are you improving?"));
				l.add(feature("C35", "Fatigue Hint", "Chat line when your last 5 kills are ≥ 15 % slower than earlier in the session (from 10 kills, once until you speed up)"));
			}
			case 9 -> {
				l.add(feature("J1", "Auto-count carry bosses", "Boss \"<customer>'s SLAYER BOSS\" dies → +1 for that customer"));
				l.add(feature("J6", "Earnings", "Today / 7 days / total and avg per carry boss"));
				l.add(feature("J7", "Customer Notes", "Free text per customer, also in the carry panel"));
				l.add(feature("J12", "Price Calculator", "Suggested prices per tier with bulk discount"));
				l.add(feature("J13", "Kill Log", "Every kill with time, copyable as proof"));
				l.add(header("Add customer"));
				l.add(input("Name", "Customer's Minecraft name", carryInput));
				l.add(cycle("Tier", "", () -> "T" + carryTier, () -> carryTier = carryTier % 4 + 1));
				l.add(cycle("Boss count", "", () -> Integer.toString(carryCount), () -> {
					int i = 0;
					while (i < CARRY_COUNTS.length && CARRY_COUNTS[i] != carryCount) i++;
					carryCount = CARRY_COUNTS[(i + 1) % CARRY_COUNTS.length];
				}));
				l.add(cycle("Price per boss", "", () -> Fmt.shortNumber(carryPrice, cfg.germanNumbers), () -> {
					int i = 0;
					while (i < CARRY_PRICES.length && CARRY_PRICES[i] != carryPrice) i++;
					carryPrice = CARRY_PRICES[(i + 1) % CARRY_PRICES.length];
				}));
				l.add(button("Add", carryInput.text.isBlank() ? "Enter a name first" : carryInput.text + " · " + carryCount + "× T" + carryTier, () -> {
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
					l.add(header("Carry Earnings"));
					l.add(text("Today " + Fmt.shortNumber(book.earnedSince(dayStart), cfg.germanNumbers)
							+ "  ·  7 days " + Fmt.shortNumber(book.earnedSince(nowMs - 7L * 86_400_000L), cfg.germanNumbers)
							+ "  ·  total " + Fmt.shortNumber(book.totalEarned, cfg.germanNumbers)));
					long avg = book.averagePerBoss();
					l.add(text("Carry bosses today " + book.killsSince(dayStart) + "  ·  overall " + book.totalKills
							+ (avg >= 0 ? "  ·  Ø " + Fmt.shortNumber(avg, cfg.germanNumbers) + " per boss" : "")));
				}
				// J12: Preisrechner
				if (cfg.feature("J12")) {
					l.add(header("Price Calculator"));
					l.add(cycle("Tier", "", () -> "T" + quoteTier, () -> quoteTier = quoteTier % 4 + 1));
					l.add(cycle("Price per boss T" + quoteTier, "Your suggested price – saved",
							() -> Fmt.shortNumber(book.tierPrices[quoteTier - 1], cfg.germanNumbers), () -> {
								int i = 0;
								while (i < CARRY_PRICES.length && CARRY_PRICES[i] != book.tierPrices[quoteTier - 1]) i++;
								book.tierPrices[quoteTier - 1] = CARRY_PRICES[(i + 1) % CARRY_PRICES.length];
								BlazeUtils.saveCarry();
							}));
					l.add(cycle("Boss count", "", () -> Integer.toString(quoteCount), () -> {
						int i = 0;
						while (i < CARRY_COUNTS.length && CARRY_COUNTS[i] != quoteCount) i++;
						quoteCount = CARRY_COUNTS[(i + 1) % CARRY_COUNTS.length];
					}));
					l.add(cycle("Discount", "Bulk discount from " + book.discountFrom + " bosses", () -> book.discountPercent + " % from " + book.discountFrom, () -> {
						book.discountPercent = book.discountPercent >= 25 ? 0 : book.discountPercent + 5;
						BlazeUtils.saveCarry();
					}));
					long q = book.quote(quoteTier, quoteCount);
					l.add(text("Total: " + Fmt.shortNumber(q, cfg.germanNumbers) + "  (" + quoteCount + "× T" + quoteTier + ")"));
					l.add(button("Copy offer", "Text to clipboard – you send it yourself",
							() -> Minecraft.getInstance().keyboardHandler.setClipboard(quoteCount + "x T" + quoteTier + " Blaze: "
									+ Fmt.shortNumber(q, cfg.germanNumbers) + " coins")));
				}
				if (cfg.feature("J7")) l.add(input("Customer note", "Type text first, then \"Save note\" on the customer", carryNoteInput));
				for (var c : BlazeUtils.CARRY.customers) {
					l.add(header(c.name + "  ·  " + c.done + "/" + c.ordered + " T" + c.tier + (c.finished() ? "  ✔" : "")));
					if (cfg.feature("J7") && c.note != null && !c.note.isEmpty()) l.add(text("Note: " + c.note));
					if (cfg.feature("J7")) l.add(button("Save note", carryNoteInput.text.isBlank() ? "Empty field = delete note" : "\"" + carryNoteInput.text.strip() + "\"", () -> {
						c.note = carryNoteInput.text.strip();
						carryNoteInput.text = "";
						BlazeUtils.saveCarry();
					}));
					if (cfg.feature("J13") && !c.killTimes.isEmpty()) l.add(button("Copy kill log", c.killTimes.size() + " kills with time copied to clipboard",
							() -> Minecraft.getInstance().keyboardHandler.setClipboard(dev.blazeutils.core.carry.CarryBook.killLog(c, java.time.ZoneId.systemDefault()))));
					l.add(text("Price " + Fmt.shortNumber(c.pricePerBoss, cfg.germanNumbers) + " per boss  ·  paid "
							+ Fmt.shortNumber(c.paid, cfg.germanNumbers) + "  ·  " + (c.owed() >= 0 ? "open " : "Balance ")
							+ Fmt.shortNumber(Math.abs(c.owed()), cfg.germanNumbers)));
					l.add(button("+1 boss done", "In case auto-counting missed something", () -> {
						BlazeUtils.CARRY.markKill(c.name, System.currentTimeMillis());
						BlazeUtils.saveCarry();
					}));
					l.add(button("−1 boss", "", () -> {
						BlazeUtils.CARRY.undoKill(c.name);
						BlazeUtils.saveCarry();
					}));
					l.add(button("Mark open amount as paid", "", () -> {
						if (c.owed() > 0) BlazeUtils.CARRY.pay(c.name, c.owed());
						BlazeUtils.saveCarry();
					}));
					l.add(button("Copy receipt", "Text to clipboard – you send it yourself",
							() -> Minecraft.getInstance().keyboardHandler.setClipboard(dev.blazeutils.core.carry.CarryBook.receipt(c))));
					l.add(danger("Remove customer", "", "carry-" + c.name, () -> {
						BlazeUtils.CARRY.remove(c.name);
						BlazeUtils.saveCarry();
					}));
				}
				if (BlazeUtils.CARRY.customers.isEmpty()) l.add(text("No customers yet. The carry display appears once someone is added."));
			}
			default -> {
				l.add(header("What the mod may do"));
				l.add(text("BlazeUtils only shows what the game already shows and keeps its own stats."));
				l.add(text("It never clicks, never swaps items, never sends commands and never changes packets."));
				l.add(text("Hypixel officially only allows cosmetic mods – SkyBlock helper mods are at your own risk."));
				l.add(text("Green dot = safe · yellow dot = gray area, off by default. Hover a toggle to see why."));
				l.add(header("Why is this allowed?"));
				for (var r : dev.blazeutils.core.rules.FeatureRules.all().values()) {
					if (r.light() != dev.blazeutils.core.rules.FeatureRules.Light.GREEN) continue;
					l.add(text(r.id() + ":  " + r.why()));
				}
				if (!BlazeUtils.otherMods.isEmpty()) {
					l.add(header("Other Mods"));
					for (var m : BlazeUtils.otherMods) l.add(text(dev.blazeutils.core.rules.ModCompat.hint(m)));
				}
				l.add(header("Troubleshooting"));
				l.add(feature("R1", "Signal Monitor", "Small list top right: the last 15 detected signals (chat, sidebar, nametags)"));
				l.add(feature("R8", "Performance Overlay", "µs per frame for HUD elements, scan time and interval, nametag count"));
				// I5: Warnungs-Verlauf
				var alerts = BlazeUtils.ALERTS.entries();
				if (!alerts.isEmpty()) {
					l.add(header("Recent Warnings"));
					java.time.format.DateTimeFormatter hms = java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss");
					for (int i = 0; i < alerts.size() && i < 30; i++) {
						var a = alerts.get(i);
						l.add(text(java.time.Instant.ofEpochMilli(a.at()).atZone(java.time.ZoneId.systemDefault()).format(hms) + "   " + a.text()
								+ (a.repeats() > 1 ? "  ×" + a.repeats() : "")));
					}
				}
				l.add(header("Pattern Tester"));
				l.add(input("Test line", "Paste chat or nametag text (Ctrl+V) – shows what is detected and filtered", patternInput));
				if (!patternInput.text.isBlank()) {
					for (String line : dev.blazeutils.core.parse.PatternTester.test(patternInput.text, chat)) l.add(text("   " + line));
				}
				// M1: Attunement-Trainer
				l.add(header("Training"));
				l.add(feature("M10", "Beginner Mode", "Explanation above the attunement (\"SPIRIT = Twilight line\"), turns itself off after 25 kills"));
				l.add(text("Wiki: /blazeutils wiki <term> posts a link in chat (opens only on click)."));
				l.add(button("Start pillar trainer", "Offline practice: 8 hits in 7 s on a moving target – " + PillarTrainerScreen.bestText(),
						() -> Minecraft.getInstance().gui.setScreen(new PillarTrainerScreen())));
				l.add(button("Start Attunement Trainer", "Offline practice: pick dagger, switch, hit – " + TrainerScreen.bestText(),
						() -> Minecraft.getInstance().gui.setScreen(new TrainerScreen())));
				// M3: Mechanik-Lexikon
				l.add(header("Mechanics Guide"));
				l.add(cycle("Tier", "Only show abilities of this tier", () -> lexiconTier == 0 ? "all" : "T" + lexiconTier,
						() -> lexiconTier = (lexiconTier + 1) % 5));
				for (var e : dev.blazeutils.core.coach.Lexicon.forTier(lexiconTier)) {
					l.add(text(e.name() + "  (from T" + e.minTier() + ")"));
					l.add(text("• " + e.text()));
					l.add(text("• Tip: " + e.tip()));
				}
				// M4: Tier-Guide
				l.add(header("Tier Guide"));
				l.add(cycle("Tier", "Card for this tier", () -> "T" + guideTier, () -> guideTier = guideTier % 4 + 1));
				for (var sec : dev.blazeutils.core.coach.TierGuide.of(guideTier)) {
					l.add(text(sec.title()));
					for (String line : sec.lines()) l.add(text("• " + line));
				}
				Tier gt = Tier.fromNumber(guideTier).orElse(Tier.IV);
				var rec = BlazeUtils.records().forTier(gt);
				if (rec.pbTotal() > 0) l.add(text("Your PB on T" + guideTier + ": " + Fmt.time(rec.pbTotal())));
				// M8: Glossar
				l.add(header("Glossary"));
				for (String[] gl : dev.blazeutils.core.coach.Lexicon.GLOSSARY) {
					l.add(text(gl[0] + ": " + gl[1]));
				}
				l.add(button("Reset first-time tips", "Shows the one-time tips again next time", () -> {
					BlazeUtils.records().tipsSeen.clear();
					BlazeUtils.records().save();
				}));
				l.add(header("Help"));
				l.add(text("Open menu: key (Controls → BlazeUtils) or /blazeutils · all commands: /blazeutils help"));
				l.add(text("Problems? Settings › Diagnostics › \"Save debug dump\" and share the file."));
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
		l.add(header("Analysis T" + t.number + " – last " + r.runs() + " runs"));
		l.add(text("Ø " + Fmt.time(Math.round(r.meanTotalMs())) + "   ·   Best " + Fmt.time(r.bestTotalMs())
				+ (Double.isNaN(r.meanWrongHits()) ? "" : String.format(Locale.GERMANY, "   ·   Avg wrong hits %.1f", r.meanWrongHits()))));
		// C5: falsche Treffer je Abschnitt (letzte 20) und Verlauf (letzte 10 gegen die 10 davor)
		double[] wrongMean = dev.blazeutils.core.stats.DaggerDiscipline.perSegmentMean(
				wrongBySeg.subList(Math.max(0, wrongBySeg.size() - 20), wrongBySeg.size()), t.segmentNames().size());
		int worst = dev.blazeutils.core.stats.DaggerDiscipline.worstSegment(wrongMean);
		for (int i = 0; i < r.segments().size(); i++) {
			var seg = r.segments().get(i);
			if (seg.samples() == 0) continue;
			String lever = i == r.lever() ? "   ← biggest gain (up to -" + Fmt.timeShort(Math.round(seg.potentialMs())) + ")" : "";
			String wrongTxt = i < wrongMean.length && !Double.isNaN(wrongMean[i]) && wrongMean[i] > 0
					? String.format(Locale.GERMANY, "  ·  ✗ %.1f", wrongMean[i]) + (i == worst ? " (most)" : "") : "";
			l.add(text(seg.name() + ":  Ø " + Fmt.timeShort(Math.round(seg.meanMs())) + "  ·  Best " + Fmt.timeShort(seg.bestMs())
					+ "  ·  ±" + Math.round(seg.stdDevMs() / 1000) + "s" + wrongTxt + lever));
		}
		var trend = dev.blazeutils.core.stats.DaggerDiscipline.trend(wrong, 10);
		if (!Double.isNaN(trend.change())) {
			l.add(text(String.format(Locale.GERMANY, "Dagger discipline: avg %.1f wrong hits (last 10) vs %.1f before  %s",
					trend.recent(), trend.before(), trend.improving() ? "↓ better" : trend.change() > 0.05 ? "↑ worse" : "→ same")));
		}
	}

	private Item input(String label, String desc, TextInput in) {
		Item it = new Item(Kind.INPUT, label, desc, null, null, () -> focused = in,
				() -> in.text.isEmpty() && focused != in ? "click and type" : in.text + (focused == in ? "_" : ""));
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
				l.add(header("Fail Analysis"));
				any = true;
			}
			var reasons = dev.blazeutils.core.stats.RunAnalytics.failReasons(entries, t.name());
			StringBuilder sb = new StringBuilder("T" + t.number + ":  " + Math.round(rate * 100) + " % not killed");
			reasons.forEach((k, v) -> sb.append("  ·  ").append(k).append(" ").append(v));
			l.add(text(sb.toString()));
		}
	}

	/** K7 + D6: Was lohnt sich bei deinem Tempo? */
	private static void addTierCompare(List<Item> l, BlazeConfig cfg) {
		var rates = dev.blazeutils.core.stats.RunAnalytics.tierRates(BlazeUtils.records().analyticsEntries(), 20_000);
		double ev = dev.blazeutils.core.stats.RunAnalytics.expectedRareValueT4(BlazeUtils.PRICES::price);
		if (rates.isEmpty() && ev <= 0) return;
		l.add(header("Tier comparison (your times + 20 s for a new quest)"));
		dev.blazeutils.core.stats.RunAnalytics.TierRates bestXp = null, bestCoins = null;
		for (var r : rates) {
			l.add(text("T" + r.tier().number + ":  " + Fmt.shortNumber(r.xpPerHour(), cfg.germanNumbers) + " XP/h"
					+ (r.hasProfit() ? "  ·  " + Fmt.shortNumber(r.profitPerHour(), cfg.germanNumbers) + " coins/h" : "")
					+ "  ·  Cycle " + Fmt.timeShort(r.avgCycleMs()) + "  ·  " + r.kills() + " kills"));
			if (r.kills() >= 3 && (bestXp == null || r.xpPerHour() > bestXp.xpPerHour())) bestXp = r;
			if (r.kills() >= 3 && r.hasProfit() && (bestCoins == null || r.profitPerHour() > bestCoins.profitPerHour())) bestCoins = r;
		}
		if (bestXp != null) {
			l.add(text("→ XP: T" + bestXp.tier().number + (bestCoins != null ? "   ·   Coins: T" + bestCoins.tier().number : "")));
		}
		if (ev > 0) {
			l.add(text("Expected rare drop value per T4 boss: " + Fmt.shortNumber(ev, cfg.germanNumbers) + " (chance × current price)"));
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
		return "Forecast LVL " + (lvl + 1) + ": " + bosses + "× T" + tier.number + " ≈ " + h + " h playtime"
				+ (date == null ? "" : String.format(Locale.GERMANY, " · at %.1f h/week around %s", perWeek,
				date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))));
	}

	// ------------------------------------------------------------------ C32/F10 Sessions

	private static String sessionRow(String label, dev.blazeutils.core.stats.SessionSummary x, boolean german) {
		if (x == null) return label + ":  –";
		String perH = String.format(Locale.GERMANY, "%.1f", x.killsPerHour());
		String pph = Double.isNaN(x.profitPerHour()) ? "–" : Fmt.shortNumber(x.profitPerHour(), german);
		String wrong = Double.isNaN(x.wrongPerKill()) ? "–" : String.format(Locale.GERMANY, "%.1f", x.wrongPerKill());
		return label + ":  " + x.kills + " bosses · " + perH + "/h · avg kill " + Fmt.time(x.avgKillMs) + " · Profit/h " + pph + " · wrong hits avg " + wrong;
	}

	private void addSessions(List<Item> l, BlazeConfig cfg) {
		var store = BlazeUtils.records();
		if (store.sessions == null) store.sessions = new java.util.ArrayList<>();
		var all = store.sessions;
		l.add(header("Sessions"));
		l.add(feature("D11", "Magic Find Hint", "Once per session when your Magic Find is below 80 % of your usual (forgot pet?)"));
		l.add(feature("C8", "Session Summary Card", "Summary in chat when a session ends (reset or 30 min break)"));
		var current = BlazeUtils.SESSION.hasRuns() ? BlazeUtils.summarize(BlazeUtils.SESSION) : null;
		l.add(text(sessionRow("Now", current, cfg.germanNumbers)));
		l.add(text(sessionRow("Last", all.isEmpty() ? null : all.get(all.size() - 1), cfg.germanNumbers)));
		var best = dev.blazeutils.core.stats.SessionSummary.best(all);
		l.add(text(sessionRow("Best" + (best == null ? "" : " (" + best.name + ")"), best, cfg.germanNumbers)));
		if (all.isEmpty()) {
			l.add(text("No finished session in the archive yet."));
			return;
		}
		l.add(text("Archive (newest first, " + all.size() + " saved):"));
		for (int i = all.size() - 1, shown = 0; i >= 0 && shown < 10; i--, shown++) {
			var x = all.get(i);
			String mf = Double.isNaN(x.avgMagicFind) ? "" : " · MF avg " + Math.round(x.avgMagicFind) + " %";
			String drop = x.bestDrop.isEmpty() ? "" : " · " + x.bestDrop;
			l.add(danger(x.name + "  ·  " + x.kills + " bosses" + (x.mainTier.isEmpty() ? "" : " T" + tierNumber(x.mainTier))
							+ " · " + String.format(Locale.GERMANY, "%.1f", x.killsPerHour()) + "/h" + drop + mf,
					"Click twice to delete this session from the archive", "sess-" + x.startMillis, () -> {
						all.remove(x);
						store.save();
					}));
		}
	}

	// ------------------------------------------------------------------ L3 Ziele

	private static final dev.blazeutils.core.goals.Goals.Type[] GOAL_TYPES = dev.blazeutils.core.goals.Goals.Type.values();
	private static final String[] GOAL_TYPE_NAMES = {"Boss count", "PB under …", "Slayer Level", "Total profit", "Drop item"};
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
		l.add(header("Goals"));
		l.add(feature("L3", "Goals", "Your own goals with progress, message when reached"));
		var facts = BlazeUtils.goalFacts();
		for (var g : new java.util.ArrayList<>(goals.active)) {
			var pr = dev.blazeutils.core.goals.Goals.progress(g, facts);
			l.add(danger(g.title() + "   ·   " + pr.text() + "   ·   " + Math.round(pr.fraction() * 100) + " %", "Click twice to remove the goal",
					"goal-" + System.identityHashCode(g), () -> {
						goals.active.remove(g);
						store.save();
					}));
		}
		if (goals.active.isEmpty()) l.add(text("No goals yet – build one below and add it."));
		// L9: Wochen-Aufgaben
		l.add(feature("L9", "Weekly Challenges", "Up to 3 weekly challenges from your own stats"));
		if (BlazeUtils.config().feature("L9")) {
			store.ensureChallenges(java.time.LocalDate.now(), System.currentTimeMillis());
			for (var c : store.challenges.list) {
				l.add(text((c.done ? "✔ " : "· ") + c.title(Fmt::time) + "   ·   " + Math.min(c.progress, c.target) + "/" + c.target));
			}
		}
		l.add(cycle("New goal: type", "What you want to reach", () -> GOAL_TYPE_NAMES[goalType], () -> {
			goalType = (goalType + 1) % GOAL_TYPES.length;
			goalTarget = 0;
		}));
		var type = GOAL_TYPES[goalType];
		if (type == dev.blazeutils.core.goals.Goals.Type.KILLS || type == dev.blazeutils.core.goals.Goals.Type.PB_UNDER) {
			l.add(cycle("New goal: tier", "", () -> "T" + Tier.values()[goalTier].number, () -> goalTier = (goalTier + 1) % Tier.values().length));
		}
		if (type == dev.blazeutils.core.goals.Goals.Type.DROP) {
			l.add(cycle("New goal: item", "Only rare drops (≤ 1 %)", () -> draftGoal().item, () -> goalItem++));
		} else {
			l.add(cycle("New goal: value", "", () -> draftGoal().title(), () -> goalTarget++));
		}
		l.add(button("Add goal: " + draftGoal().title(), "", () -> {
			boolean ok = goals.add(draftGoal());
			store.save();
			BlazeUtils.flash(ok ? "Goal added" : "This goal already exists", 2_500);
			BlazeUtils.checkGoals();
		}));
		if (!goals.archive.isEmpty()) {
			StringBuilder b = new StringBuilder();
			for (int i = goals.archive.size() - 1; i >= 0 && i >= goals.archive.size() - 5; i--) {
				if (b.length() > 0) b.append(" · ");
				b.append(goals.archive.get(i).title());
			}
			l.add(text("Reached: " + b));
		}
	}

	/** C20: AFK-Schwelle der Session-Uhr. */
	private Item choiceAfk(BlazeConfig cfg) {
		int[] steps = {1, 2, 5, 10};
		return cycle("AFK pause after", "No movement/looking around for this long → session clock pauses, \"PAUSE\" in the session panel",
				() -> cfg.feature("C20") ? cfg.afkMinutes + " min" : "off",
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
		}, () -> armed.equals(key) && System.currentTimeMillis() < armedUntil ? "Click again" : "");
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
		String shown = search.isEmpty() && !searchFocused ? "Search …" : search + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
		Ui.text(g, font, fit(font, shown, sw - 10), sx1 + 5, 9, 1, search.isEmpty() ? Theme.TEXT_3 : Theme.TEXT, false);
		hits.add(new Hit(sx1, 5, sx2, 21, () -> searchFocused = true));
		if (sx2 + 70 < width) Ui.textRight(g, font, "ESC closes", width - 10, 9, 1, Theme.TEXT_3);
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
		if (list.isEmpty()) Ui.text(g, font, search.isEmpty() ? "Nothing here yet." : "Nothing found.", cx1, top + 4, 1, Theme.TEXT_3, false);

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
					int vc = v.startsWith("Click again") ? Theme.BAD : Theme.TEXT_3;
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
