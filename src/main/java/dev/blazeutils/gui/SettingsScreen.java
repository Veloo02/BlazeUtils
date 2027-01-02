package dev.blazeutils.gui;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.BlazeUtilsClient;
import dev.blazeutils.RngMeters;
import dev.blazeutils.Slayers;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.config.BlazeConfig;
import dev.blazeutils.core.attributes.AttributeCalc;
import dev.blazeutils.core.chat.ChatFilter;
import dev.blazeutils.core.chat.ChatFilterSettings;
import dev.blazeutils.core.chat.ChatFilterSettings.Keys;
import dev.blazeutils.core.loot.DropTable;
import dev.blazeutils.core.loot.RngItem;
import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.splits.SplitRecords;
import dev.blazeutils.core.stats.SlayerCompare;
import dev.blazeutils.core.text.Fmt;
import dev.blazeutils.core.text.Numbers;
import dev.blazeutils.hud.Theme;
import dev.blazeutils.hud.Ui;
import dev.blazeutils.mc.AttributeCosts;
import dev.blazeutils.mc.AttributeReader;
import dev.blazeutils.mc.AttributeRecorder;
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

	private enum Kind { HEADER, FOLD, TOGGLE, BUTTON, CYCLE, TEXT, INPUT, ROW }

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
			OLD_PROFIT = 7, OLD_RUNS = 8, OLD_HELP = 10;

	/** Hauptseiten links, je Seite optionale Unter-Tabs oben. */
	private static final String[] PAGES = {"Fight", "Spawn", "Chat", "Stats", "Settings", "Extras", "Attributes"};
	private static final String[] PAGE_ICONS = {"⚔", "⌛", "✉", "☰", "⚙", "★", "◆"};
	private static final String[][] TABS = {
			{},
			{},
			{"Messages", "Drops"},
			{"Overview", "Splits & Session", "Profit", "Runs", "Compare"},
			{"General", "Sounds", "HUD", "Diagnostics", "Rules & Help"},
			{},
			{},
	};
	public static final int PAGE_KAMPF = 0, PAGE_SPAWN = 1, PAGE_CHAT = 2, PAGE_STATS = 3, PAGE_SETTINGS = 4, PAGE_EXTRAS = 5,
			PAGE_ATTRIBUTES = 6;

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
	/** E14: eigener Checklisten-Punkt. */
	private final TextInput ownCheckInput = new TextInput(40, "[^§]");
	/** G12: neue eigene Filterregel. */
	private final TextInput customRuleInput = new TextInput(120, "[^§]");
	/** G15: getippter Mindestwert und der Wert, den das Feld gerade darstellt. */
	private final AmountInput dropMinInput = new AmountInput(), otherDropMinInput = new AmountInput();
	private final AmountInput perFusionInput = new AmountInput(), perDayInput = new AmountInput();
	/** E18: eigene Loadout-Namen und der Stand, den das Feld gerade darstellt. */
	private final TextInput loadoutNamesInput = new TextInput(80, "[^§]");
	private String loadoutNamesShown = "";
	/** G9: neues Schlüsselwort. */
	private final TextInput highlightInput = new TextInput(30, "[^§]");
	/** K5: Auswahl im Preis-Alarm. */
	private int alertItem;
	private int alertStep = 3;
	private TextInput focused;
	private final java.util.Map<Item, TextInput> inputs = new java.util.IdentityHashMap<>();
	private String search = "";
	private boolean searchFocused;
	/** 26.3: eigene Textfelder beim Spiel anmelden, sonst kommt kein getippter Text an. */
	private boolean textInput;

	private void textInput(boolean on) {
		if (on == textInput) return;
		textInput = on;
		net.minecraft.client.Minecraft.getInstance().onTextInputFocusChange(this, on);
	}

	@Override
	public void removed() {
		textInput(false);
		super.removed();
	}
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
				l.addAll(pick(f, "Attunement Display", "Boss HP & Phase", "Demon Panel", "Dagger Hint"));
				l.add(more("More Displays"));
				l.addAll(pick(f, "Hotbar Dagger Highlight", "Status Line", "Compact Boss Line"));
				l.addAll(section(f, "Smoldering Tomb"));
				l.addAll(section(f, "Flare, Pet & Loadout"));
				l.add(header("Warnings"));
				l.addAll(pick(f, "Phase Change Banner", "Low Health", "Low health limit"));
				l.add(more("More Warnings"));
				l.addAll(pick(f, "Rare Drop Alert", "Inventory Full", "Crosshair Marker", "Screen Edge Pulse"));
				l.addAll(section(f, "Boss Panel"));
				l.addAll(section(f, "Fight Helpers"));
				return folds(l, key, "Boss Panel", "Fight Helpers");
			}
			case PAGE_SPAWN -> {
				List<Item> f = legacy(OLD_FIGHT);
				l.add(header("Displays"));
				l.addAll(pick(f, "Boss Spawning Soon", "Miniboss Possible"));
				l.add(more("More Displays"));
				l.addAll(pick(f, "Compact Spawn Bar"));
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
								"Drops per 100", "Drop History", "Dry Streaks"}) l.addAll(section(o, h));
						return folds(l, key, "Stats (all", "Since install", "When you", "Drops per 100", "Drop History", "Dry Streaks");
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
					case 4 -> {
						addSlayerCompare(l, cfg);
						return l;
					}
					default -> {
						return folds(legacy(OLD_RUNS), key, "Top 10", "Stats on/off");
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
						l.add(toggle("Show HUD", "Show all BlazeUtils displays.", () -> cfg.hudEnabled, v -> cfg.hudEnabled = v));
						l.add(toggle("Chat Filter", "Hide Slayer messages and common drops.", () -> chat.enabled, v -> chat.enabled = v));
						l.addAll(pick(f, "Sounds"));
						l.add(button("Customize sounds …", "Change sound, pitch and volume.", () -> {
							tab = 1;
							scroll = 0;
						}));
						l.add(header("Appearance"));
						l.addAll(pick(ui, "Good/bad colors", "German Number Format", "Pause Menu Button", "Welcome Message on SkyBlock"));
						if (dev.blazeutils.mc.Updater.supported()) addUpdates(l, cfg);
						l.add(more("Accessibility"));
						l.addAll(pick(ui, "Large Text", "High Contrast", "Reduce Animations", "Sound Subtitles"));
						l.addAll(section(ui, "Profile"));
						l.addAll(section(ui, "Focus Mode"));
						return folds(l, key, "Focus Mode");
					}
					case 2 -> {
						List<Item> ui = legacy(OLD_UI);
						l.add(header("HUD"));
						l.add(button("Edit HUD", "Move and resize HUD elements.", () -> BlazeUtilsClient.open(new HudEditorScreen(this))));
						l.addAll(pick(ui, "Layout preset", "Panel background"));
						l.add(button("All HUD elements off", "Turn off every HUD element.", () -> {
							for (var e : BlazeConfig.HUD_ELEMENTS.values()) cfg.features.put(e[0], false);
						}));
						l.add(header("Colors"));
						var themeNames = new ArrayList<>(Theme.PRESETS.keySet());
						Item themeItem = cycle("Color preset", "Pick a color preset. Right-click to go back.",
								() -> cfg.hudColorPreset, () -> stepTheme(cfg, themeNames, 1));
						ALT.put(themeItem, () -> stepTheme(cfg, themeNames, -1));
						l.add(themeItem);
						for (String[] c : Theme.CUSTOM) {
							String ck = c[0];
							Item ci = button(c[1], "Click opens the color picker", () -> BlazeUtilsClient.open(new ColorPickerScreen(this, c[1],
									Theme.current(ck), Theme.defaultColor(ck), col -> {
								cfg.hudColors.put(ck, col);
								cfg.hudColorPreset = "Custom";
								BlazeUtils.applyTheme();
							}).withContrastAgainst("panel".equals(ck) ? Theme.TEXT : 0xFF000000 | Theme.PANEL_RGB)));
							SWATCH.put(ci, Theme.current(ck));
							l.add(ci);
						}
						l.add(button("Reset all colors", "Reset all colors to default.", () -> {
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
			case PAGE_ATTRIBUTES -> {
				addAttributes(l);
				return l;
			}
			default -> {
				List<Item> h = legacy(OLD_HELP);
				for (String s : new String[]{"Wiki", "Mechanics Guide", "Tier Guide", "Glossary"}) l.addAll(section(h, s));
				return folds(l, key, "Mechanics Guide", "Tier Guide", "Glossary");
			}
		}
	}

	/** Farbfeld rechts neben einer Zeile (Farb-Einstellungen). */
	/** Neuigkeiten mit Fundort (Einstellungen › Regeln & Hilfe). Bei neuen Punkten {@link #CHANGES_ID} erhöhen. */
	public static final int CHANGES_ID = 51;
	public static final List<String> CHANGES = List.of(
			"Chat: the counter on repeated messages is now just \"(10)\", without the x",
			"New tab Stats > Compare: profit per hour, XP per hour and time per boss for every Slayer and tier",
			"Every Slayer now has its own best times per tier: spawn, kill and whole quest (Stats, Personal Bests)",
			"Session panel: \"Best kill\" and \"PB\" show the tier you are doing for Zombie, Spider, Wolf, Enderman and Vampire too",
			"RNG Meter: now for every Slayer, shows how many bosses are left until your selected item (Stats, Profit)",
			"RNG Meter: shows which items are worth the most per boss at your tier and Slayer level",
			"RNG Meter: reads your selected item when you open a Slayer menu",
			"Fixed: the RNG Meter was one boss short, the item drops on the boss after the meter is full",
			"SkyHanni import: now also takes your Zombie, Spider, Wolf, Enderman and Vampire trackers into Total",
			"SkyHanni import: each Slayer can be imported once and removed on its own, a Blaze import you already did stays as it is",
			"Session panel: now also tracks Zombie, Spider, Wolf, Enderman and Vampire Slayer, it switches to the one you are doing",
			"Every Slayer has its own session, today and total with bosses, profit and quest costs",
			"Miniboss alert and \"Boss spawning soon\" now work for every Slayer",
			"Calculator: skips fusions that save too little, at least 3k coins per fusion (Attributes tab, 0 = off)",
			"Calculator: skips buy orders that take too long, at least 1M coins saved per day of waiting (Attributes tab, 0 = off)",
			"Calculator: shows how long your buy orders take at least",
			"Calculator: click a shard to open it on the Bazaar right away, the amount you need is copied for you",
			"Fixed: Buy Order prices were far too low for some shards, the calculator now uses the real orders and offers",
			"Calculator: each shard you have to buy is listed once with the full amount, a check mark shows what you already opened",
			"Calculator: new button \"Show Raw Materials\" adds up everything you still need for all attributes",
			"Calculator: a recipe stays the same once you start buying for it",
			"Fusion Machine: pick a shard next to the menu and see what to fuse",
			"Fixed: clicking a session button no longer drops the item on your cursor",
			"New window /attributecalc: all your missing attributes by rarity, with the cheapest way to max them and the fusion recipe",
			"Prices refresh right after you join SkyBlock, no more waiting up to 5 minutes",
			"Attributes: new switch \"Shard Prices\", pick Insta-Buy or Buy Order",
			"Attributes: new fusion recipes load by themselves, at most once a day",
			"Tab Attributes: open your Attribute Menu and flip through all pages to see how many shards you still need",
			"Attributes also shows the cheapest way to max them, bought or fused, with live Bazaar prices",
			"Chat: cheap drops are hidden at every other slayer too, only items worth 25M or more each stay (Chat › Drops › Other Slayers)",
			"Hidden: the RNG meter line at every slayer and \"This enemy is currently immune to magic damage!\"",
			"Hidden slayer lines still reach other mods, so SkyHanni keeps counting bosses and RNG meter XP",
			"Attribute dump: also saves the Fusion Box and both fusion menus",
			"New tab Attributes: save all your attribute pages to a text file (or type /dumpattributes start and stop)",
			"BlazeUtils needs Minecraft 26.3 now, 0.3.34 was the last version for 26.2",
			"Chat window: type /bu hide and click the lines you never want to see again (Chat › Messages › Chat Display)",
			"Quiet boss fights: other chat waits until the boss is dead, nothing gets lost (Chat › Messages › Chat Display)",
			"Fixed: leaving the server ends the open boss run, your session stays",
			"Fixed: a boss killed right before you close the game counts in Total",
			"Updates: get a chat message when a new version is out, or install it automatically (Settings › General › Updates)",
			"Chat: repeated messages stack without a limit, e.g. \"hallo (300)\" (Chat › Messages)",
			"Session panel: pick and sort 31 rows, new cocoon counter (Stats › Splits & Session › Panel Rows)",
			"Session panel: new view \"Today\" next to Session and Total",
			"Session: a stopped session continues by itself on your next quest",
			"New displays: flare timer, pet and loadout, each with its own switch (Fight › Flare, Pet & Loadout)",
			"New: hide all particles in the Smoldering Tomb (Fight › Smoldering Tomb)",
			"Drops: only show drops worth X coins or more (Chat › Drops › Minimum Drop Value)",
			"Mayor: the Slayer XP bonus is detected automatically",
			"Fixed: your area is detected again, so \"No Smoldering\" and \"Wrong Area\" warnings work",
			"Fixed: nine Boss Panel switches were missing in the menu (Fight › Boss Panel)",
			"Fixed: a simulated fight no longer counts as a boss in your session",
			"HUD editor: the element list scrolls on small screens",
			"Aatrox: the half quest price (SLASHED Pricing) is detected automatically and used in your profit",
			"Fixed: the Slayer block and your purse in the sidebar are read again – real spawn progress, \"Boss spawning soon\" works",
			"Now runs on Minecraft 26.2 and 26.3",
			"Performance: fewer checks per frame (SkyBlock detection, top-5 list, entity scan)",
			"Total: drops that arrive after the kill now also count in the top 5",
			"Session panel: hover over Profit in your inventory to see the top 5 items",
			"Total: import your SkyHanni Blaze profit tracker (Statistics › Session)",
			"Session panel: click the ▼ arrow in your inventory to collapse it to title + time",
			"Session panel: switch between Session and Total (all-time, never reset) – button in your inventory",
			"Hidden: \"Hoppity's Hunt has begun! …\" (any spelling of Hoppity's Hunt)",
			"Hidden: all \"HOPPITY'S HUNT …\" messages",
			"Failed quests count in profit: minus quest cost, plus drops before the death",
			"Fixed prices: Wisp potion 10k, runes 1 coin, Inferno Demonlord Shard 50k",
			"Sack messages are hidden only from your chat – other mods (SkyHanni …) still read them",
			"Hidden: \"Your previous SOS Flare was removed!\" and the Netherrack-Looking Sunshade drop line",
			"Hidden: Fire Aspect 3 book drop line (still counted in profit)",
			"Hidden: \"RNG METER! Reselected the …\" message",
			"Kill summary line can be turned off (Chat › Messages › Debug), tracking keeps running",
			"Hidden: \"You equipped Loadout N!\" and the Millennia-Old Blaze Ashes drop line",
			"Kill line without wrong hits; Fine Opal Gemstone hidden + priced; holiday reminders hidden right after joining",
			"Hidden by default: boss/miniboss spawn lines, holiday reminders, radio, immune-to-magic, Event EXP, mob cocoons (Chat › Hide other)",
			"Drops count towards profit right away; drops worth 100k+ show their price in chat",
			"Cocooned bosses are counted again (auto-slayer without quest line)",
			"Books priced correctly (Duplex, Fire Aspect 3 …), Fire Aspect book in the drop list",
			"Profit fixes: tier detected from chat (kill summary + quest cost), backup sources for lowest BIN prices",
			"Millennia-Old Blaze Ashes added to the drop list and profit",
			"Inferno Fragments count towards profit (chat line can be hidden in the drop filter)",
			"Hide profit: session panel shows Hidden but keeps tracking (button in inventory)",
			"Auto-slayer fix: a new quest is no longer counted as killed right away – profit counts every real kill",
			"Session panel also in your inventory, with Stop/Resume and Reset buttons (profit uses prices refreshed every 15 s)",
			"Drop names with Magic Find stars fixed – rare drop lines are filtered again, Blaze Ashes hidden by default",
			"Quest timer starts with your first Blaze kill; spawn panel shows as soon as the quest is detected",
			"No more double-counted boss right after a kill",
			"Leaner mod: removed fight analysis, coach & tips, achievements/challenges, extra stats, session cards, spawn extras, carry, export & share, trainer",
			"Mob coins removed",
			"Drop filter: known Blaze drops are hidden even if the quest wasn't detected",
			"Sounds louder: volume up to 500 % (Fight › Warnings, right-click goes back)",
			"Fire Pits warning removed",
			"Everything is in English now: menu, HUD, chat messages, help",
			"All Fire Pillar features removed");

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
		Item preset = cycle("Preset", "Pick a preset. Right-click to go back.",
				() -> cfg.soundPreset, presetNext);
		ALT.put(preset, () -> stepPreset(cfg, presets, -1));
		l.add(preset);
		l.add(button("Play all sounds of the preset", "Play all sounds of this preset in a row.", () -> {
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
		Item evItem = cycle("Event", "The event to edit.", () -> ev.label, () -> soundEvent = (soundEvent + 1) % events.length);
		ALT.put(evItem, () -> soundEvent = Math.floorMod(soundEvent - 1, events.length));
		l.add(evItem);
		Item sound = cycle("Sound", "Click for next, right-click for previous.",
				() -> dev.blazeutils.core.sound.SoundBoard.nameOf(dev.blazeutils.mc.Sounds.id(cfg, k)), () -> stepSound(cfg, k, 1));
		ALT.put(sound, () -> stepSound(cfg, k, -1));
		l.add(sound);
		Item pitch = cycle("Pitch", "0.5 is low, 2.0 is high.", () -> String.format(java.util.Locale.ROOT, "%.1f", cfg.soundPitch.getOrDefault(k, 1.0f)), () -> {
			cfg.soundPitch.put(k, dev.blazeutils.core.sound.SoundBoard.stepPitch(cfg.soundPitch.getOrDefault(k, 1.0f), 1));
			changed(cfg, k);
		});
		ALT.put(pitch, () -> {
			cfg.soundPitch.put(k, dev.blazeutils.core.sound.SoundBoard.stepPitch(cfg.soundPitch.getOrDefault(k, 1.0f), -1));
			changed(cfg, k);
		});
		l.add(pitch);
		Item vol = cycle("Volume of this sound", "Volume of this sound.", () -> Math.round(cfg.soundVolumes.getOrDefault(k, 1.0f) * 100) + " %", () -> {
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
		l.add(input("Sound ID", "Paste with Ctrl+V.", soundIdInput));
		String typed = dev.blazeutils.core.sound.SoundBoard.normalize(soundIdInput.text);
		boolean valid = !typed.isEmpty() && dev.blazeutils.core.sound.SoundBoard.validId(typed);
		l.add(button("Use for \"" + ev.label + "\"", soundIdInput.text.isBlank() ? "Enter an ID first" : valid ? typed : "Invalid ID (only a–z, 0–9, _ . / :)", () -> {
			if (!valid) return;
			cfg.soundIds.put(k, typed);
			cfg.soundPreset = "Custom";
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
		cfg.soundPreset = "Custom";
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
		l.add(text("   Note: fight displays only appear with an active Blaze quest, the session panel with every Slayer (sidebar \"Slayer Quest\")."));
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
		var otherRun = dev.blazeutils.Slayers.quest();
		if (otherRun != null) l.add(text(ok(true) + " Other Slayers: " + otherRun.slayer().label + " T" + otherRun.tierNumber() + "  " + dev.blazeutils.Slayers.TRACKER.state()));
		l.add(text("Area: " + info.area().orElse("–") + "   ·   Sidebar lines: " + lines.size()));
		l.add(more("Sidebar lines (cleaned)"));
		for (String line : lines) {
			String c = dev.blazeutils.core.text.Text.clean(line);
			if (!c.isEmpty()) l.add(text("   " + c));
		}
		l.add(header("For bug reports"));
		l.add(button("Save debug dump", "Save debug info to a file.", () -> {
			var file = DumpWriter.write(Minecraft.getInstance());
			BlazeUtils.flash(file != null ? "Dump saved" : "Dump failed", 3_000);
		}));
		l.add(button("Copy diagnostics", "Copy debug info to the clipboard.", () -> {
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
				l.add(toggle("Chat Filter", "Hide Slayer messages and common drops.", () -> chat.enabled, v -> chat.enabled = v));
				l.add(toggle("Sounds", "Play sounds on warnings and rare drops.", () -> cfg.soundsEnabled, v -> cfg.soundsEnabled = v));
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
					l.add(text("Blaze T" + t.number + "   PB " + pb + "   ·   Sum of Best " + sob + "   ·   Kill " + kill + "   ·   Spawn " + spawn));
				}
				// C42: die anderen Slayer, nur Stufen mit Rekord
				for (var s : dev.blazeutils.core.model.Slayer.values()) {
					var o = BlazeUtils.records().otherAllTime == null ? null : BlazeUtils.records().otherAllTime.get(s.name());
					for (int t = 1; o != null && t <= 5; t++) {
						var best = o.tierOrEmpty(t);
						if (best.hasBest()) l.add(text(s.label + " T" + t + "   PB " + Fmt.time(best.bestTotalMs)
								+ "   ·   Kill " + Fmt.time(best.bestKillMs) + "   ·   Spawn " + Fmt.time(best.bestSpawnMs)));
					}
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
							+ "   ·   Drops " + at.drops + "   ·   Deaths " + at.deaths));
				}
				var others = BlazeUtils.records().otherAllTime;
				if (others != null) {
					for (var s : dev.blazeutils.core.model.Slayer.values()) {
						var o = others.get(s.name());
						if (o == null || o.totalKills() + o.totalFails() == 0) continue;
						l.add(text(s.label + ": Bosses " + o.totalKills() + "   ·   Not killed " + o.totalFails()
								+ "   ·   Quest time " + Fmt.duration(o.questMillis)
								+ (o.profit != 0 ? "   ·   Profit " + Fmt.shortNumber(o.profit, cfg.germanNumbers) : "")));
					}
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
								.append(mean > 0 ? " (avg " + Fmt.timeShort(mean) + ")" : "");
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
							l.add(rarityText(String.format(Locale.ROOT, "%s:  %.1f / %s", d.name(), n * 100.0 / kills4, Fmt.percent(d.chancePercentT4())), d.name()));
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
					if (!Double.isNaN(luck)) l.add(text(String.format(Locale.ROOT, "Luck index rare drops (T4, %d bosses): %.2f×  (1 = normal)", t4Kills, luck)));
				}
				l.add(header("Quick Actions"));
				l.add(button("Edit HUD", "Move panels (drag) and scale (scroll)", () -> BlazeUtilsClient.open(new HudEditorScreen(this))));
				l.add(button("Simulate fight (T4)", "Try all displays without Hypixel.", () -> {
					Simulation.start(Tier.IV, 3);
					onClose();
				}));
				l.add(button("Save debug dump", "Save debug info to a file.", () -> {
					var file = DumpWriter.write(Minecraft.getInstance());
					BlazeUtils.flash(file != null ? "Dump saved" : "Dump failed", 3_000);
				}));
				l.add(button("Copy diagnostics", "Copy debug info to the clipboard.", () -> {
					Minecraft.getInstance().keyboardHandler.setClipboard(BlazeUtils.diagnoseText());
					BlazeUtils.flash("Diagnostics copied", 3_000);
				}));
			}
			case 1 -> {
				l.add(header("Fight Displays"));
				l.add(feature("B1", "Attunement Display", "Show the boss attunement and the next one."));
				l.add(feature("B3", "Boss HP & Phase", "Show boss phase and HP."));
				l.add(feature("F12", "Status Line", "Show your key stats in one line."));
				l.add(feature("H14", "Compact Spawn Bar", "Show spawn progress as a thin bar."));
				l.add(feature("H4", "Miniboss Possible", "Show when a miniboss can spawn."));
				l.add(feature("B13", "Compact Boss Line", "Show all boss info in one line."));
				l.add(feature("B4", "Demon Panel", "Show HP and attunement of the demons."));
				l.add(feature("B40", "Hotbar Dagger Highlight", "Highlight the right dagger in your hotbar."));
				l.add(feature("B2", "Dagger Hint", "Show if your dagger matches the attunement."));
				l.add(header("Warnings"));
				l.add(toggle("Sounds", "Short local sounds on warnings and rare drops", () -> cfg.soundsEnabled, v -> cfg.soundsEnabled = v));
				Item masterVol = cycle("Volume", "Up to 500 %. Right-click goes back.", () -> Math.round(cfg.soundVolume * 100) + " %",
						() -> cfg.soundVolume = dev.blazeutils.core.sound.SoundBoard.stepMasterVolume(cfg.soundVolume, 1));
				ALT.put(masterVol, () -> cfg.soundVolume = dev.blazeutils.core.sound.SoundBoard.stepMasterVolume(cfg.soundVolume, -1));
				l.add(masterVol);
				l.add(button("Test sounds", "Play the warning, hint and rare drop sounds.", () -> {
					dev.blazeutils.mc.Sounds.play("warn");
					BlazeUtils.alert("TEST", 0xFFFACC15, 1_500);
				}));
				l.add(feature("D3", "Rare Drop Alert", "Show a title on rare drops."));
				l.add(feature("B31", "Phase Change Banner", "Show a title when the phase changes."));
				l.add(feature("H13", "Boss Spawning Soon", "Warn when the boss is about to spawn."));
				l.add(feature("B17", "Crosshair Marker", "Color the crosshair by dagger match."));
				l.add(feature("B30", "Low Health", "Warn when your health is low."));
				l.add(feature("I6", "Screen Edge Pulse", "Pulse the screen edge when your health is low."));
				l.add(cycle("Low health limit", "", () -> cfg.lowHpPercent + " %", () -> cfg.lowHpPercent = cfg.lowHpPercent >= 50 ? 20 : cfg.lowHpPercent + 5));
				l.add(feature("D14", "Inventory Full", "Warn when your inventory is full."));
				l.add(header("Boss Panel"));
				l.add(feature("B14", "Live DPS", "Show your live DPS."));
				l.add(feature("B15", "Kill ETA", "Show the estimated kill time."));
				l.add(feature("B39", "PB Pace", "Show the DPS needed to beat your PB."));
				l.add(feature("B38", "Time Limit Warning", "Warn when the time limit is at risk."));
				l.add(feature("B19", "Target Info", "Show info about the mob you look at."));
				l.add(feature("B9", "Poison Timer", "Show how long your poison lasts."));
				if (cfg.feature("B9")) l.add(toggle("Poison Reminder", "Play a sound when your poison runs out.", () -> cfg.poisonWarn, v -> cfg.poisonWarn = v));
				l.add(cycle("Show boss HP as", "Show the boss HP as number, percent or both.",
						() -> switch (cfg.bossHpMode) { case 1 -> "Percent"; case 2 -> "both"; default -> "Number"; },
						() -> cfg.bossHpMode = (cfg.bossHpMode + 1) % 3));
				l.add(feature("B41", "Demon Countdown", "Show the time until the next demon phase."));
				l.add(header("Smoldering Tomb"));
				l.add(feature("B11", "Hide Particles", "Hide all particles in the Smoldering Tomb."));
				if (cfg.feature("B11")) l.add(toggle("Particles in Boss Fight", "Show them while your boss is alive.",
						() -> cfg.particlesInBossFight, v -> cfg.particlesInBossFight = v));
				l.add(header("Flare, Pet & Loadout"));
				l.add(feature("B42", "Flare Timer", "Show how long your flare lasts."));
				l.add(feature("E19", "Pet Display", "Show your active pet."));
				if (cfg.feature("E19")) l.add(cycle("Pet Layout", "Pick how your pet is shown.",
						() -> switch (cfg.petLayout) { case 1 -> "One line"; case 2 -> "Icon only"; default -> "Card"; },
						() -> cfg.petLayout = (cfg.petLayout + 1) % 3));
				l.add(feature("E18", "Loadout Display", "Show your active loadout."));
				if (cfg.feature("E18")) addLoadoutNames(l, cfg);
				l.add(header("Fight Helpers"));
				l.add(feature("B16", "Attunement Ring", "Show all attunements as a ring."));
				l.add(feature("B18", "Hit Feedback", "Show feedback on correct and wrong hits."));
				l.add(feature("B21", "Demon Progress", "Show demon HP bars."));
				l.add(feature("B32", "Boss Not Visible", "Warn when your boss disappears."));
				l.add(feature("I11", "Countdown Ticks", "Tick in the last seconds of the time limit."));
				l.add(feature("O5", "Sound per Attunement", "Play a sound for each attunement."));
			}
			case 2 -> {
				l.add(header("Splits"));
				l.add(feature("C1", "Inferno Splits", "Show live splits compared to your PB."));
				l.add(cycle("Compare with", "What your splits are compared to.",
						() -> switch (cfg.splitCompare) {
							case PB -> "Personal Best";
							case SUM_OF_BEST -> "Sum of Best";
							case AVERAGE_10 -> "Avg last 10";
						}, () -> cfg.splitCompare = cfg.splitCompare.next()));
				l.add(cycle("Layout", "Choose how many splits are shown.",
						() -> new String[]{"Detail", "Compact", "Mini"}[Math.floorMod(cfg.splitsLayout, 3)], () -> cfg.splitsLayout = (cfg.splitsLayout + 1) % 3));
				l.add(feature("C17", "Separate PBs", "Show best kill and spawn time separately."));
				// C14: Zielzeit je Tier
				l.add(feature("C14", "Target Time", "Set a target kill time per tier."));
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
				l.add(feature("C13", "Ghost Comparison", "Show how far ahead of your PB you are."));
				l.add(feature("C16", "Lag Detection", "Mark runs with server lag."));
				l.add(toggle("Don't count lag runs as PB", "Lag runs don't count as PB.",
						() -> cfg.ignoreLagRunsForPb, v -> cfg.ignoreLagRunsForPb = v));
				l.add(header("Session"));
				l.add(feature("C3", "Session Panel", "Show your session stats."));
				l.add(new Item(Kind.BUTTON, "Panel Rows", "Choose and sort the rows of the panel.", null, null,
						() -> BlazeUtilsClient.open(new PanelRowsScreen(this)), () -> PanelRowsScreen.summary(cfg) + "  ›"));
				l.add(cycle("Panel Shows", "Your session, today or everything ever tracked.", () -> cfg.sessionView().label,
						() -> cfg.sessionView(cfg.sessionView().next())));
				l.add(toggle("Track All Slayers", "Also track Zombie, Spider, Wolf, Enderman and Vampire.",
						() -> cfg.trackAllSlayers, v -> cfg.trackAllSlayers = v));
				l.add(toggle("Resume session automatically", "Continue a stopped session on your next quest.",
						() -> cfg.sessionAutoResume, v -> cfg.sessionAutoResume = v));
				l.add(toggle("Session panel in inventory", "Show it with a reset button in your inventory.", () -> cfg.sessionInInventory, v -> cfg.sessionInInventory = v));
				l.add(toggle("Hide profit", "Show Hidden instead of profit, still tracked.", () -> cfg.hideProfit, v -> cfg.hideProfit = v));
				l.add(toggle("Collapse session panel", "Show only the title and time.", () -> cfg.sessionCollapsed, v -> cfg.sessionCollapsed = v));
				l.add(cycle("SkyHanni Slayer", "Which Slayer the two buttons below are for.",
						() -> skyHanniSlayer == null ? "All" : skyHanniSlayer.label, () -> {
							var all = dev.blazeutils.core.model.Slayer.values();
							int next = skyHanniSlayer == null ? 0 : skyHanniSlayer.ordinal() + 1;
							skyHanniSlayer = next < all.length ? all[next] : null;
						}));
				l.add(button("Import from SkyHanni", "Add your SkyHanni Slayer trackers to Total.",
						() -> dev.blazeutils.mc.SkyHanniImporter.run(skyHanniSlayer).forEach(dev.blazeutils.Messages::info)));
				l.add(button("Remove SkyHanni import", "Take the imported numbers out of Total.",
						() -> dev.blazeutils.mc.SkyHanniImporter.remove(skyHanniSlayer).forEach(dev.blazeutils.Messages::info)));
				l.add(toggle("Drop value in chat", "Show the price of drops worth 100k+.", () -> cfg.dropValueLine, v -> cfg.dropValueLine = v));
				l.add(cycle("Session Goal", "Boss goal for the session.", () -> cfg.sessionGoal == 0 ? "off" : cfg.sessionGoal + " bosses", () -> {
					int[] goals = {0, 10, 25, 50, 75, 100, 150, 200};
					int i = 0;
					while (i < goals.length && goals[i] != cfg.sessionGoal) i++;
					cfg.sessionGoal = goals[(i + 1) % goals.length];
				}));
				l.add(feature("L1", "Slayer Level", "Show your Slayer level progress."));
				// L7: XP-Rechner – Bosse je Tier bis zu jedem Level
				int lvl = BlazeUtils.records().slayerLevel;
				if (lvl >= 0 && lvl < dev.blazeutils.core.goals.SlayerLevel.MAX_LEVEL) {
					l.add(text("XP Calculator (LVL " + lvl + ", bonus " + times(BlazeUtils.slayerXpMultiplier()) + "):"));
					for (int target = lvl + 1; target <= dev.blazeutils.core.goals.SlayerLevel.MAX_LEVEL; target++) {
						StringBuilder row = new StringBuilder("  to LVL " + target + ":");
						for (Tier t : Tier.values()) {
							int n = dev.blazeutils.core.goals.SlayerLevel.bossesToLevel(lvl, BlazeUtils.records().xpToNext, target, t.slayerXp, BlazeUtils.slayerXpMultiplier());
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
				l.add(feature("I8", "Flash Taskbar", "Flash the taskbar when your boss spawns."));
				l.add(feature("E3", "New Quest Reminder", "Remind you to start a new quest."));
				l.add(feature("E17", "Maddox Reminder", "Remind you to claim your Slayer XP."));
				l.add(feature("C15", "PB Celebration", "Show a title on a new PB."));
				l.add(feature("F7", "Chat Buttons", "Add buttons to BlazeUtils chat messages."));
				l.add(feature("D16", "Drop Screenshot", "Take a screenshot on rare drops."));
				l.add(feature("D13", "Rarity Colors", "Color drops by drop chance."));
				l.add(feature("D8", "Drop History", "List all your rare drops."));
				l.add(button("Export runs as CSV (Excel)", "Export your runs per tier as CSV files.", () -> {
					int files = dev.blazeutils.config.Exporter.exportCsv(true);
					BlazeUtils.flash(files > 0 ? files + " CSV file(s) saved" : "No runs to export yet", 4_000);
				}));
				l.add(header("Backup"));
				l.add(button("Export everything (backup/move)", "Export all data into one file.", () -> {
					var f = dev.blazeutils.config.Exporter.exportAll("blazeutils-backup");
					BlazeUtils.flash(f != null ? "Stored: " + f.getFileName() : "Export failed", 5_000);
				}));
				l.add(danger("Restore newest backup", "Reads the newest blazeutils-backup-*.json from export/ – current state is backed up first", "import", () -> {
					String err = dev.blazeutils.config.Exporter.importLatest();
					BlazeUtils.flash(err.isEmpty() ? "Backup restored" : err, 5_000);
				}));
				l.add(feature("F3", "Mayor Badge", "Show the mayor's Slayer XP bonus."));
				// F3: Auto erkennt den Bonus am Mayor, sonst fester Wert
				l.add(cycle("Slayer XP Bonus", "Detect the mayor's Slayer XP bonus automatically.",
						() -> cfg.slayerXpAuto ? "Auto (" + times(BlazeUtils.slayerXpMultiplier()) + ")" : times(cfg.slayerXpMultiplier), () -> {
							if (cfg.slayerXpAuto) {
								cfg.slayerXpAuto = false;
								cfg.slayerXpMultiplier = 1.0;
							} else if (cfg.slayerXpMultiplier < 1.2) cfg.slayerXpMultiplier = 1.25;
							else if (cfg.slayerXpMultiplier < 1.4) cfg.slayerXpMultiplier = 1.5;
							else cfg.slayerXpAuto = true;
						}));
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
				for (var s : dev.blazeutils.core.model.Slayer.values()) {
					var o = BlazeUtils.records().otherAllTime == null ? null : BlazeUtils.records().otherAllTime.get(s.name());
					if (o == null || o.highestBestTier() == 0) continue;
					l.add(danger(s.label + " PBs delete", "Best times of all tiers (undo within 30 s)", "pb" + s.name(), () -> Slayers.resetBest(s)));
				}
			}
			case 3 -> {
				l.add(toggle("Chat Filter", "Turn the chat filter on or off.",
						() -> chat.enabled, v -> chat.enabled = v));
				l.add(button("Hide all", "Hide all Slayer messages and all drops.", () -> chat.setAll(true)));
				l.add(button("Show all", "Show all messages.", () -> chat.setAll(false)));
				l.add(button("Standard", "Hide Slayer messages, only show rare drops.", () -> cfg.chat = chat.reset()));
				// G10: Vorschau reagiert sofort auf die Schalter
				l.add(header("Preview"));
				for (var pv : dev.blazeutils.core.parse.PatternTester.preview(chat, BlazeUtils.CHAT_FILTER.fresh())) {
					l.add(text((pv.shown() ? "✔ visible     " : "✖ hidden      ") + pv.line()));
				}
				l.add(header("Hide slayer messages"));
				l.add(group(chat, Keys.QUEST_STARTED, "SLAYER QUEST STARTED!", "Big message at quest start"));
				l.add(group(chat, Keys.QUEST_GOAL, "» Slay … Combat XP worth of Blazes", "Quest goal"));
				l.add(group(chat, Keys.BOSS_SLAIN, "NICE! SLAYER BOSS SLAIN!", "Boss killed"));
				l.add(group(chat, Keys.QUEST_COMPLETE, "SLAYER QUEST COMPLETE!", "Quest completed"));
				l.add(group(chat, Keys.LEVEL_LINE, "Blaze Slayer LVL … Next LVL in …", "Level line after the kill"));
				l.add(group(chat, Keys.MADDOX_TALK, "» Talk to Maddox …", "XP Claim Reminder"));
				l.add(group(chat, Keys.RNG_METER, "RNG Meter - … Stored XP", "RNG meter line, at every slayer"));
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
				l.add(group(chat, Keys.HOLIDAY_REMINDER, "Holiday Reminders", "\"You haven't claimed your Holidays Rewards yet!\" – everywhere"));
				l.add(group(chat, Keys.RADIO, "Radio Messages", "\"Your radio is weak. …\" – everywhere"));
				l.add(group(chat, Keys.IMMUNE_MAGIC, "Immune To Magic", "\"This enemy is currently immune to magic damage!\" – at every slayer"));
				l.add(group(chat, Keys.EVENT_EXP, "Event EXP", "\"You earned 489 Event EXP from playing SkyBlock!\""));
				l.add(group(chat, Keys.MOB_COCOON, "Mob Cocoons", "\"CAUGHT! You cocooned a Smoldering Blaze!\" – boss cocoon stays"));
				l.add(group(chat, Keys.LOADOUT, "Loadout Messages", "\"You equipped Loadout 6!\" – everywhere"));
				l.add(group(chat, Keys.RNG_RESELECT, "RNG Meter Reselected", "\"RNG METER! Reselected the … for Blaze Slayer!\""));
				l.add(group(chat, Keys.FLARE, "Flare Removed", "\"Your previous SOS Flare was removed!\""));
				l.add(group(chat, Keys.HOPPITY, "Hoppity Messages", "Every \"Hoppity's Hunt …\" line (eggs, hunt start) – everywhere"));
				l.add(group(chat, Keys.AUTO_SLAYER_COST, "Auto-Slayer Cost", "\"Took … coins from your bank …\""));
				l.add(group(chat, Keys.MINIBOSS_SPAWN, "Miniboss spawned", "\"MINIBOSS! The … spawned!\""));
				l.add(header("Options"));
				l.add(toggle("Only during Blaze quests", "Only during Blaze quests.", () -> chat.onlyDuringBlazeQuest, v -> chat.onlyDuringBlazeQuest = v));
				l.add(toggle("Also hide blank lines", "Hide leftover separator lines.", () -> chat.hideAdjacentSeparators, v -> chat.hideAdjacentSeparators = v));
				l.add(text("Hidden today: " + BlazeUtils.CHAT_FILTER.hiddenCount() + " messages"));
				// G7/G8/G9: Anzeige umgestalten (nur lokal)
				l.add(header("Chat Display"));
				l.add(new Item(Kind.BUTTON, "Hide Chat Lines", "Pick lines you never want to see (/blazeutils hide).", null, null,
						() -> BlazeUtilsClient.open(new ChatHideScreen(this)), () -> chat.hideLines.size() + " hidden  ›"));
				l.add(feature("G16", "Hidden Chat Lines", "Keep the lines you picked hidden."));
				l.add(feature("G14", "Quiet Boss Fight", "Hold back other chat until the boss dies."));
				if (cfg.feature("G14")) {
					l.add(toggle("Party & Guild in Boss Fight", "Still show party, guild and co-op chat.", () -> chat.quietFriends, v -> chat.quietFriends = v));
				}
				l.add(feature("G8", "Stack Repeated Lines", "Stack every repeated chat message, no limit."));
				l.add(feature("G7", "Compact Drop Lines", "Compact drop messages."));
				l.add(feature("G9", "Highlight Keywords", "Highlight messages with your keywords."));
				if (cfg.feature("G9")) {
					l.add(toggle("Highlight my name", "Highlight your name too.", () -> cfg.highlightOwnName, v -> cfg.highlightOwnName = v));
					l.add(input("New word", "Whole words, not case-sensitive.", highlightInput));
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
				l.add(input("New rule", "Hide chat messages matching this pattern.", customRuleInput));
				boolean valid = ChatFilter.compile(customRuleInput.text) != null;
				l.add(button("Add rule", customRuleInput.text.isBlank() ? "" : valid ? "\"" + customRuleInput.text.strip() + "\"" : "invalid regex", () -> {
					if (!valid) return;
					chat.customHide.add(customRuleInput.text.strip());
					customRuleInput.text = "";
					focused = null;
				}));
				for (String r : List.copyOf(chat.customHide))
					l.add(button("✘ " + r, ChatFilter.compile(r) == null ? "invalid – ignored · click removes" : "Click removes the rule", () -> chat.customHide.remove(r)));
				// Nutzerwunsch 0.3.20: Kill-Zeile „◆ T4 0:42.7 · +306k · …“ abschaltbar, Tracking läuft weiter
				l.add(header("Debug"));
				l.add(toggle("Kill summary", "Show the kill line with time, profit and drops.", () -> cfg.killSummary, v -> cfg.killSummary = v));
			}
			case 4 -> {
				l.add(toggle("Drop Filter", "Hide drop messages for the items you choose.",
						() -> chat.isHidden(Keys.DROPS), v -> chat.hide.put(Keys.DROPS, v)));
				addDropMinimum(l, chat);
				l.add(button("Only show RNG drops (≤ 0.25 %)", "Only show drops with 0.25 % chance or rarer.", () -> ChatFilter.applyThreshold(chat, 0.25)));
				l.add(button("Show everything 1 % and rarer", "", () -> ChatFilter.applyThreshold(chat, 1.0)));
				l.add(button("Show all drops", "", () -> DropTable.DROPS.forEach(d -> chat.showDrop.put(d.name(), true))));
				l.add(button("Hide all drops", "", () -> DropTable.DROPS.forEach(d -> chat.showDrop.put(d.name(), false))));
				addOtherSlayers(l, chat);
				// D5: Drop-Chance-Rechner (T4-Chancen aus dem Wiki, ohne Magic Find)
				l.add(header("Chance for at least 1 drop (T4)"));
				l.add(cycle("Boss count", "Number of T4 bosses.", () -> Integer.toString(CHANCE_BOSSES[chanceIdx]),
						() -> chanceIdx = (chanceIdx + 1) % CHANCE_BOSSES.length));
				for (var d : DropTable.DROPS) {
					if (d.chancePercentT4() > 1.0) continue;
					double p = dev.blazeutils.core.loot.LuckMath.atLeastOne(d.chancePercentT4() / 100.0, CHANCE_BOSSES[chanceIdx]);
					l.add(text(String.format(Locale.ROOT, "%s:  %.1f %%  (chance per boss %s %%)", d.name(), p * 100,
							Fmt.percent(d.chancePercentT4()))));
				}
				l.add(header("Individual (on = show in chat)"));
				for (DropTable.BlazeDrop d : DropTable.DROPS) {
					if (d.chancePercentT4() >= 100) continue; // Derelict Ashe erscheint nie im Chat
					String info = d.spawnPhase() ? "Spawn Phase" : Fmt.percent(d.chancePercentT4()) + " %";
					var price = chat.dropMinCoins > 0 ? BlazeUtils.PRICES.price(d.name()) : java.util.OptionalDouble.empty();
					if (price.isPresent()) info += "  ·  " + Fmt.shortNumber(price.getAsDouble(), cfg.germanNumbers);
					// An, aber zu billig: sonst sähe es aus, als ginge der Schalter nicht
					if (price.isPresent() && price.getAsDouble() < chat.dropMinCoins && !Boolean.FALSE.equals(chat.showDrop.get(d.name()))) info += "  (below your minimum)";
					l.add(toggle(d.name(), info, () -> ChatFilter.visible(d.name(), price, chat), v -> chat.showDrop.put(d.name(), v)));
				}
				l.add(toggle("Show unknown drops", "Show drops that aren't in the list yet.", () -> chat.showUnknownDrops, v -> chat.showUnknownDrops = v));
				l.add(toggle("Only filter during Blaze quests", "Only hide unknown drops while you have a Blaze quest.", () -> chat.dropsOnlyInBlazeContext, v -> chat.dropsOnlyInBlazeContext = v));
			}
			case 5 -> {
				l.add(header("Smoldering"));
				l.add(feature("E2", "Gummy Timer", "Show the time left on your Gummy."));
				l.add(feature("E15", "No Smoldering Warning", "Warn when Smoldering is missing."));
				l.add(feature("E13", "Coins Check", "Warn when your purse is low."));
				l.add(feature("E4", "Wrong Area", "Warn when you're in the wrong area."));
				l.add(feature("E11", "Free Inventory Slots", "Warn when you have few free slots."));
				l.add(cycle("Minimum free", "", () -> Integer.toString(cfg.minFreeSlots), () -> cfg.minFreeSlots = cfg.minFreeSlots >= 10 ? 1 : cfg.minFreeSlots + 1));
				l.add(feature("E12", "Twilight Arrow Poison", "Warn when your poison is low."));
				l.add(cycle("Minimum poison", "", () -> Integer.toString(cfg.minPoison), () -> cfg.minPoison = cfg.minPoison >= 256 ? 0 : cfg.minPoison + 32));
				if (BlazeUtils.lastPurse >= 0) {
					StringBuilder cb = new StringBuilder("Purse covers: ");
					for (Tier t : Tier.values()) cb.append("T").append(t.number).append(" ")
							.append(dev.blazeutils.core.prep.CoinsCheck.questsLeft(BlazeUtils.lastPurse, BlazeUtils.questCost(t))).append("×  ");
					l.add(text(cb.toString().strip()));
				}
				l.add(button("Start Gummy timer (60 min)", "Start the timer by hand.", () -> BlazeUtils.GUMMY.add(BlazeUtils.now(), BlazeUtils.GUMMY_MS)));
				l.add(button("Stop Gummy timer", "", BlazeUtils.GUMMY::clear));
				// E7: Dolch-Stufen
				l.add(feature("E7", "Dagger Tiers", "Show your dagger tiers."));
				if (cfg.feature("E7")) {
					var dt = BlazeUtils.records().daggerTiers;
					for (var line : dev.blazeutils.core.model.DaggerLine.values()) {
						l.add(text(dev.blazeutils.core.prep.DaggerTiers.describe(line, dt == null ? 0 : dt.getOrDefault(line.name(), 0))));
					}
				}
				l.add(feature("E10", "Note at Quest Start", "Show a note when a quest starts."));
				if (cfg.feature("E10")) {
					if (questNoteInput.text.isEmpty() && !cfg.questNote.isEmpty() && !questNoteTouched) questNoteInput.text = cfg.questNote;
					l.add(input("Quest Note", "Shown at quest start. Empty = off.", questNoteInput));
					l.add(button("Save note", questNoteInput.text.isBlank() ? "off" : "\"" + questNoteInput.text.strip() + "\"", () -> {
						questNoteTouched = true;
						cfg.questNote = questNoteInput.text.strip();
					}));
				}
				// E8: Pet-Erinnerung
				l.add(feature("E8", "Pet Reminder", "Remind you to summon your pet."));
				if (cfg.feature("E8")) {
					if (petInput.text.isEmpty() && !cfg.wishPet.isEmpty() && !petInputTouched) petInput.text = cfg.wishPet;
					l.add(input("Preferred pet", "Your pet, e.g. \"Phoenix\". Empty = off.", petInput));
					l.add(button("Save preferred pet", petInput.text.isBlank() ? "Check off" : "\"" + petInput.text.strip() + "\"", () -> {
						petInputTouched = true;
						cfg.wishPet = petInput.text.strip();
					}));
					var pets = BlazeUtils.PETS;
					l.add(text("Active now: " + (!pets.known() ? "unknown yet (re-summon your pet once)" : pets.active().isEmpty() ? "no pet" : pets.active())));
				}
				l.add(header("Spawn Checklist"));
				l.add(feature("E1", "Checklist", "Show what you're missing for the fight."));
				l.add(feature("H5", "Miniboss Panel", "Show the current miniboss."));
				l.add(feature("E5", "Miniboss Alert", "Warn when a miniboss spawns."));
				l.add(feature("E6", "Gear Rules", "Check item lore, e.g. \"Pyrochaos | Smoldering V\"."));
				l.add(input("Custom item", "Item for your hotbar, e.g. \"Wither Cloak\".", checklistInput));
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
					l.add(feature("E14", "Custom Checklist", "Your own checklist."));
					if (cfg.feature("E14")) {
						l.add(cycle("Reset", "When the checkmarks reset.", () -> own.daily ? "daily" : "per session", () -> {
							own.daily = !own.daily;
							BlazeUtils.records().save();
						}));
						l.add(input("New item", "For example \"Booster Cookie active\".", ownCheckInput));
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
							l.add(cycle("Remove item", "Remove the first item of the list.",
									() -> own.items.isEmpty() ? "–" : own.items.get(0), () -> {
										if (!own.items.isEmpty()) own.remove(own.items.get(0));
										BlazeUtils.records().save();
									}));
						}
					}
				}
			}
			case 6 -> {
				l.add(toggle("Show HUD", "Show all BlazeUtils displays.", () -> cfg.hudEnabled, v -> cfg.hudEnabled = v));
				l.add(cycle("Good/bad colors", "Colors for color blindness.", () -> Theme.PALETTES[Math.floorMod(cfg.palette, 3)], () -> {
					cfg.palette = (cfg.palette + 1) % 3;
					BlazeUtils.applyTheme();
				}));
				l.add(feature("O6", "Sound Subtitles", "Show text when a sound plays."));
				l.add(toggle("Large Text", "Make all displays one size larger.",
						() -> cfg.largeText, v -> cfg.largeText = v));
				l.add(toggle("Reduce Animations", "Turn off fading and flashing.", () -> cfg.reduceMotion, v -> cfg.reduceMotion = v));
				l.add(toggle("High Contrast", "Easier to read panels.", () -> cfg.highContrast, v -> {
					cfg.highContrast = v;
					BlazeUtils.applyTheme();
				}));
				// N8: Layout-Vorlagen (nur Positionen/Größen)
				l.add(cycle("Layout preset", "Move HUD elements to a preset layout.",
						() -> cfg.layout, () -> {
							var all = dev.blazeutils.config.Layouts.ALL;
							int i = Math.max(0, all.indexOf(cfg.layout));
							dev.blazeutils.config.Layouts.apply(cfg, all.get((i + 1) % all.size()));
							BlazeUtils.flash("Layout \"" + cfg.layout + "\" – fine-tune in the HUD editor", 2_500);
						}));
				l.add(header("Profile"));
				l.add(cycle("Load profile", "Load a feature preset.",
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
				l.add(button("Open setup wizard", "Open the first-start setup again.", () -> BlazeUtilsClient.open(new SetupScreen())));
				l.add(header("Focus Mode"));
				l.add(toggle("Auto focus during boss fight", "Hide extra displays during the boss fight.",
						() -> cfg.focusAuto, v -> cfg.focusAuto = v));
				l.add(header("General"));
				l.add(feature("F11", "Pause Menu Button", "Add a button to the pause menu."));
				l.add(header("Test"));
				l.add(button("Test warning", "Close the menu to see it.", () -> {
					onClose();
					BlazeUtils.alert("BOSS SPAWNED!", 0xFFF87171, 2_000);
				}));
				l.add(button("Test rare drop alert", "", () -> {
					onClose();
					BlazeUtils.alert("HIGH CLASS ARCHFIEND DICE!", 0xFFFACC15, 3_500);
					BlazeUtils.flash("after 1,337 bosses", 5_000);
				}));
				l.add(button("Show all displays for 10 s (demo)", "Show every display for 10 seconds.", () -> {
					onClose();
					dev.blazeutils.hud.HudRenderer.demo(10_000);
				}));
				l.add(button("Simulate fight (T4, 4× speed)", "Try all displays at 4× speed.", () -> {
					onClose();
					dev.blazeutils.mc.Simulation.start(Tier.IV, 4);
				}));
				l.add(button("Edit HUD", "Move and scale panels", () -> BlazeUtilsClient.open(new HudEditorScreen(this))));
				l.add(cycle("Panel background", "Show a dark background behind the panels.",
						() -> cfg.panelBackgroundAlpha == 0 ? "off" : Math.round(cfg.panelBackgroundAlpha / 2.55) + " %",
						() -> cfg.panelBackgroundAlpha = cfg.panelBackgroundAlpha >= 200 ? 0 : cfg.panelBackgroundAlpha + 50));
				l.add(toggle("German Number Format", "Show \"1,2 Mio.\" instead of \"1.2M\".", () -> cfg.germanNumbers, v -> cfg.germanNumbers = v));
				l.add(toggle("Welcome Message on SkyBlock", "Say hi when you join SkyBlock.", () -> cfg.greetOnSkyBlock, v -> cfg.greetOnSkyBlock = v));
				l.add(header("HUD Elements"));
				for (var e : BlazeConfig.HUD_ELEMENTS.entrySet()) {
					String id = e.getValue()[0];
					l.add(toggle(e.getValue()[1], "Position, size, color: in the HUD editor", () -> cfg.feature(id), v -> cfg.features.put(id, v)));
				}
			}
			case 7 -> {
				l.add(feature("K1", "Price in Tooltip", "Show price and drop chance in tooltips."));
				l.add(feature("K3", "Best Sell Method", "Show the best way to sell in tooltips."));
				// K6: Auto erkennt den Mayor selbst, An/Aus legt den halben Preis fest
				l.add(cycle("Aatrox: Slashed Pricing", "Detect the half quest price automatically.",
						() -> cfg.slashedAuto ? "Auto" : cfg.slashedPricing ? "On" : "Off", () -> {
							if (cfg.slashedAuto) {
								cfg.slashedAuto = false;
								cfg.slashedPricing = true;
							} else if (cfg.slashedPricing) cfg.slashedPricing = false;
							else cfg.slashedAuto = true;
						}));
				{
					var mayor = BlazeUtils.PRICES.mayor();
					l.add(text((mayor.known() ? "Mayor " + mayor.name() + (mayor.minister().isEmpty() ? "" : ", minister " + mayor.minister()) : "Mayor not loaded yet")
							+ "  ·  T4 quest " + Fmt.shortNumber(BlazeUtils.questCost(Tier.IV), cfg.germanNumbers) + (BlazeUtils.halfPrice() ? " (half price)" : "")));
				}
				// K15: Verkaufsplan – je Item die beste Verkaufsart
				l.add(feature("K15", "Sell Plan", "Show how to sell your Blaze loot."));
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
				l.add(feature("D4", "RNG Meter", "Show your RNG Meter progress."));
				if (cfg.feature("D4")) {
					addRngMeter(l, cfg);
				}
				l.add(feature("D2", "Profit Tracker", "Track your profit."));
				l.add(cycle("Price refresh interval", "How often prices refresh.", () -> cfg.priceRefreshSeconds + " s",
						() -> cfg.priceRefreshSeconds = cfg.priceRefreshSeconds <= 15 ? 30 : cfg.priceRefreshSeconds <= 30 ? 60 : cfg.priceRefreshSeconds <= 60 ? 300 : 15));
				l.add(cycle("Sell Tax", "Subtracted from the sell value.", () -> String.format(Locale.ROOT, "%.2f %%", cfg.sellTaxPercent),
						() -> cfg.sellTaxPercent = cfg.sellTaxPercent < 1 ? 1.25 : cfg.sellTaxPercent < 1.5 ? 2.0 : 0));
				l.add(toggle("Estimate Derelict Ashe", "Add Derelict Ashe to the profit.", () -> cfg.includeDerelict, v -> cfg.includeDerelict = v));
				{
					double pph = dev.blazeutils.core.loot.SessionProfit.perHour(BlazeUtils.displayedProfit(), BlazeUtils.SESSION.activeMs());
					long age = BlazeUtils.PRICES.lastUpdateMillis() < 0 ? -1 : (System.currentTimeMillis() - BlazeUtils.PRICES.lastUpdateMillis()) / 1000;
					l.add(text("Session profit: " + Fmt.shortNumber(BlazeUtils.displayedProfit(), cfg.germanNumbers)
							+ (Double.isNaN(pph) ? "" : " · " + Fmt.shortNumber(pph, cfg.germanNumbers) + "/h")
							+ (age < 0 ? " · no prices yet" : " · prices " + (age < 120 ? age + " s" : age / 60 + " min"))));
					long tried = BlazeUtils.PRICES.lastAttemptMillis() < 0 ? -1 : (System.currentTimeMillis() - BlazeUtils.PRICES.lastAttemptMillis()) / 1000;
					String err = BlazeUtils.PRICES.lastError();
					l.add(text("Fetching every " + (dev.blazeutils.mc.PriceService.onSkyBlock ? cfg.priceRefreshSeconds + " s" : "5 min (not on SkyBlock)")
							+ (tried < 0 ? "" : " · last try " + tried + " s") + (err.isEmpty() ? " · ok" : " · " + err)));
				}
				// K18: Preis-Watchlist
				l.add(feature("K18", "Price Watchlist", "Show prices of chosen items."));
				l.add(feature("K19", "Sell Reminder", "Remind you to sell your loot."));
				if (cfg.feature("K19")) l.add(cycle("Threshold", "Remind you from this inventory value.", () -> Fmt.shortNumber(cfg.sellReminderAt, cfg.germanNumbers),
						() -> cfg.sellReminderAt = cfg.sellReminderAt >= 100_000_000 ? 5_000_000 : cfg.sellReminderAt >= 50_000_000 ? 100_000_000
								: cfg.sellReminderAt >= 20_000_000 ? 50_000_000 : cfg.sellReminderAt >= 10_000_000 ? 20_000_000 : 10_000_000));
				// K9: Verbrauchskosten pro Stunde
				l.add(feature("K9", "Consumable Costs", "Subtract costs from profit per hour."));
				if (cfg.feature("K9")) {
					l.add(toggle("Include Gummy", "Subtract one Gummy per hour.", () -> cfg.consumptionIncludeGummy, v -> cfg.consumptionIncludeGummy = v));
					l.add(cycle("Other costs per hour", "Other costs per hour.", () -> Fmt.shortNumber(cfg.consumptionPerHour, cfg.germanNumbers), () -> {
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
				l.add(feature("K4", "Price History", "Show price trends in tooltips."));
				l.add(feature("K5", "Price Alert", "Alert when a price hits your limit."));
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
				l.add(feature("K13", "Profit Graph", "Show your profit as a graph."));
				if (cfg.feature("K13") && BlazeUtils.PROFIT_CURVE.size() >= 2) {
					var curve = BlazeUtils.PROFIT_CURVE;
					l.add(text("Profit  " + dev.blazeutils.core.stats.Sparkline.withMarks(curve, BlazeUtils.PROFIT_RARE) + "  → "
							+ Fmt.shortNumber(curve.get(curve.size() - 1), cfg.germanNumbers)));
				}
				// D15: Shards (Session und gesamt laut Historie)
				l.add(feature("D15", "Shard Tracker", "Count your shards."));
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
				l.add(feature("K21", "Profit Share per Drop", "Show profit share per drop."));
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
				l.add(input("Note for last run", "Note for your last run.", noteInput));
				l.add(button("Save note", "", () -> {
					boolean ok = BlazeUtils.records().noteLast(noteInput.text);
					BlazeUtils.flash(ok ? "Note saved" : "No runs yet", 2_500);
					if (ok) noteInput.text = "";
				}));
				l.add(cycle("Tier", "Which runs are shown.", () -> runTierFilter == 0 ? "all" : "T" + runTierFilter,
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
							+ (e.note == null || e.note.isEmpty() ? "" : " · note: " + e.note);
					final long key = e.dateMillis;
					l.add(new Item(Kind.BUTTON, "T" + tn + "   " + res + "   ·   " + when, desc, null, null,
							() -> expandedRun = expandedRun == key ? -1 : key, () -> expandedRun == key ? "▾" : "▸"));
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
				} else {
					l.add(text("Tip: pick a tier → top 10 fastest runs."));
				}
				l.add(header("Stats on/off"));
			}
			default -> {
				l.add(header("What the mod may do"));
				l.add(text("BlazeUtils only shows what the game already shows and keeps its own stats."));
				l.add(text("It never clicks, never swaps items, never changes packets and never sends anything by itself."));
				l.add(text("The only command it sends is /bz, once per click on a shard in the attribute calculator."));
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
				l.add(feature("R1", "Signal Monitor", "Show detected signals. For debugging."));
				l.add(feature("R8", "Performance Overlay", "Show performance. For debugging."));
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
				l.add(input("Test line", "Test what the mod detects.", patternInput));
				if (!patternInput.text.isBlank()) {
					for (String line : dev.blazeutils.core.parse.PatternTester.test(patternInput.text, chat, BlazeUtils.CHAT_FILTER.fresh())) l.add(text("   " + line));
				}
				l.add(header("Wiki"));
				l.add(text("Wiki: /blazeutils wiki <term> posts a link in chat (opens only on click)."));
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
		l.add(text("Avg " + Fmt.time(Math.round(r.meanTotalMs())) + "   ·   Best " + Fmt.time(r.bestTotalMs())
				+ (Double.isNaN(r.meanWrongHits()) ? "" : String.format(Locale.ROOT, "   ·   Avg wrong hits %.1f", r.meanWrongHits()))));
		// C5: falsche Treffer je Abschnitt (letzte 20) und Verlauf (letzte 10 gegen die 10 davor)
		double[] wrongMean = dev.blazeutils.core.stats.DaggerDiscipline.perSegmentMean(
				wrongBySeg.subList(Math.max(0, wrongBySeg.size() - 20), wrongBySeg.size()), t.segmentNames().size());
		int worst = dev.blazeutils.core.stats.DaggerDiscipline.worstSegment(wrongMean);
		for (int i = 0; i < r.segments().size(); i++) {
			var seg = r.segments().get(i);
			if (seg.samples() == 0) continue;
			String lever = i == r.lever() ? "   ← biggest gain (up to -" + Fmt.timeShort(Math.round(seg.potentialMs())) + ")" : "";
			String wrongTxt = i < wrongMean.length && !Double.isNaN(wrongMean[i]) && wrongMean[i] > 0
					? String.format(Locale.ROOT, "  ·  ✗ %.1f", wrongMean[i]) + (i == worst ? " (most)" : "") : "";
			l.add(text(seg.name() + ":  avg " + Fmt.timeShort(Math.round(seg.meanMs())) + "  ·  Best " + Fmt.timeShort(seg.bestMs())
					+ "  ·  ±" + Math.round(seg.stdDevMs() / 1000) + "s" + wrongTxt + lever));
		}
		var trend = dev.blazeutils.core.stats.DaggerDiscipline.trend(wrong, 10);
		if (!Double.isNaN(trend.change())) {
			l.add(text(String.format(Locale.ROOT, "Dagger discipline: avg %.1f wrong hits (last 10) vs %.1f before  %s",
					trend.recent(), trend.before(), trend.improving() ? "↓ better" : trend.change() > 0.05 ? "↑ worse" : "→ same")));
		}
	}

	private Item input(String label, String desc, TextInput in) {
		Item it = new Item(Kind.INPUT, label, desc, null, null, () -> focused = in,
				() -> in.text.isEmpty() && focused != in ? "click and type" : in.text + (focused == in ? "_" : ""));
		inputs.put(it, in);
		return it;
	}

	/** F5: Updates suchen, melden, installieren. */
	private void addUpdates(List<Item> l, BlazeConfig cfg) {
		l.add(header("Updates"));
		l.add(cycle("New Versions", "Choose what happens with updates.",
				() -> switch (cfg.updateMode) { case dev.blazeutils.mc.Updater.OFF -> "Ignore"; case dev.blazeutils.mc.Updater.AUTO -> "Install automatically"; default -> "Tell me in chat"; },
				() -> cfg.updateMode = (cfg.updateMode + 1) % 3));
		var release = dev.blazeutils.mc.Updater.release();
		String have = "You have " + BlazeUtilsClient.modVersion() + ".";
		switch (dev.blazeutils.mc.Updater.state()) {
			case READY -> l.add(text(release.version() + " is installed. Restart Minecraft to use it."));
			case AVAILABLE -> l.add(button("Download " + release.version(), have, dev.blazeutils.mc.Updater::next));
			case CHECKING, DOWNLOADING -> l.add(text(have + " Working on it …"));
			default -> l.add(button("Check for Updates", have, dev.blazeutils.mc.Updater::next));
		}
		if (!dev.blazeutils.mc.Updater.note().isEmpty()) l.add(text(dev.blazeutils.mc.Updater.note()));
	}

	/** U2: gelesener Attribut-Stand. U1: Attribut-Dump. */
	private void addAttributes(List<Item> l) {
		l.add(header("Your Attributes"));
		l.add(button("Open Calculator", "See what to buy or fuse (or type /attributecalc).", () -> BlazeUtilsClient.open(new AttributeCalcScreen(this))));
		l.add(feature("U2", "Read Attribute Menu", "Track your missing shards while you flip pages."));
		BlazeConfig cfg = BlazeUtils.config();
		l.add(cycle("Shard Prices", "Buy shards instantly or with buy orders.", () -> cfg.shardBuyOrders ? "Buy Order" : "Insta-Buy",
				() -> cfg.shardBuyOrders = !cfg.shardBuyOrders));
		addShardLimits(l, cfg);
		l.add(feature("U4", "Open Bazaar on Click", "Send /bz when you click a shard."));
		l.add(feature("U5", "Recipes in the Fusion Machine", "Pick a shard and see what to fuse."));
		boolean german = cfg.germanNumbers;
		for (String line : AttributeReader.state().status(System.currentTimeMillis(), german)) l.add(text(line));
		if (!AttributeReader.state().open().isEmpty()) {
			AttributeCalc calc = AttributeCosts.get();
			if (calc == null) l.add(text("Waiting for Bazaar prices …"));
			else for (String line : calc.summary(german)) l.add(text(line));
			l.add(text("Shards in your Hunting Box aren't counted yet."));
		}
		l.add(header("Attribute Dump"));
		l.add(toggle("Record Attribute Pages", "Save every attribute and fusion page you open.", AttributeRecorder::recording,
				on -> {
					if (on) AttributeRecorder.start();
					else AttributeRecorder.stop();
				}));
		for (String line : AttributeRecorder.status()) l.add(text(line));
		l.add(button("Open Folder", "Show your saved files.", AttributeRecorder::openFolder));
		l.add(header("How It Works"));
		l.add(text("1. Turn on recording (or type /dumpattributes start)."));
		l.add(text("2. Open your Attribute Menu, Hunting Box or Fusion Box. Flip through all pages yourself."));
		l.add(text("3. Turn it off (or type /dumpattributes stop). The file lists every shard with its amount and lore."));
	}

	/** U3: ab wann sich Fusionieren und Warten lohnt. Wirkt sofort beim Tippen. */
	private void addShardLimits(List<Item> l, BlazeConfig cfg) {
		boolean valid = perFusionInput.apply(cfg.shardMinPerFusion, v -> cfg.shardMinPerFusion = v);
		l.add(input("Minimum Savings per Fusion", "Skip fusions that save less, e.g. 3k.", perFusionInput.input));
		l.add(text(!valid ? AmountInput.HELP : cfg.shardMinPerFusion == 0 ? "Off. Fuses even to save a few coins."
				: String.format(Locale.ROOT, "Every fusion has to save %,d coins or more.", cfg.shardMinPerFusion)));
		valid = perDayInput.apply(cfg.shardMinPerDay, v -> cfg.shardMinPerDay = v);
		l.add(input("Minimum Savings per Day", "Skip buy orders that take too long, e.g. 1M.", perDayInput.input));
		l.add(text(!valid ? AmountInput.HELP : cfg.shardMinPerDay == 0 ? "Off. Waits for weeks to save a few coins."
				: String.format(Locale.ROOT, "Every day you wait for a buy order has to save %,d coins or more.", cfg.shardMinPerDay)));
	}

	/** E18: Namen für Loadouts. Wirkt sofort beim Tippen; die Zeile darunter zeigt, was verstanden wurde. */
	private void addLoadoutNames(List<Item> l, BlazeConfig cfg) {
		if (!loadoutNamesShown.equals(cfg.loadoutNames)) loadoutNamesInput.text = cfg.loadoutNames; // von woanders geändert
		cfg.loadoutNames = loadoutNamesShown = loadoutNamesInput.text;
		l.add(input("Loadout Names", "Name them: 1 Boss, 6 Mobs.", loadoutNamesInput));
		var names = dev.blazeutils.core.prep.Loadout.names(cfg.loadoutNames);
		List<String> shown = new ArrayList<>();
		names.forEach((n, name) -> shown.add(n + " = " + name));
		if (!shown.isEmpty()) l.add(text("Loadout " + String.join("  ·  ", shown)));
	}

	/** G15: Drops im Chat erst ab einem Wert. Wirkt sofort beim Tippen; die Zeile darunter zeigt, wie der Betrag verstanden wurde. */
	private void addDropMinimum(List<Item> l, ChatFilterSettings chat) {
		boolean valid = dropMinInput.apply(chat.dropMinCoins, v -> chat.dropMinCoins = v);
		l.add(input("Minimum Drop Value", "Hide cheaper drops, e.g. 100k.", dropMinInput.input));
		if (!valid) l.add(text(AmountInput.HELP));
		else if (chat.dropMinCoins > 0) l.add(text(String.format(Locale.ROOT, "Shows drops worth %,d coins or more. ", chat.dropMinCoins)
				+ priceNote(chat, "Without a price, the list below decides.")));
	}

	/** G17: Drops der anderen Slayer erst ab einem Stückpreis. */
	private void addOtherSlayers(List<Item> l, ChatFilterSettings chat) {
		l.add(header("Other Slayers"));
		l.add(toggle("Hide Other Slayer Drops", "Hide cheap drops at every other slayer.",
				() -> chat.hideOtherSlayerDrops, v -> chat.hideOtherSlayerDrops = v));
		if (!chat.hideOtherSlayerDrops) return;
		boolean valid = otherDropMinInput.apply(chat.otherSlayerMinCoins, v -> chat.otherSlayerMinCoins = v);
		l.add(input("Minimum Item Price", "Show items worth this much each.", otherDropMinInput.input));
		if (!valid) l.add(text(AmountInput.HELP));
		else if (chat.otherSlayerMinCoins > 0) l.add(text(String.format(Locale.ROOT, "Shows items worth %,d coins or more each. ", chat.otherSlayerMinCoins)
				+ priceNote(chat, "Without a price, only CRAZY RARE drops and better stay.")));
	}

	/** G15, G17: Was einem Mindestwert gerade fehlt, sonst {@code otherwise}. */
	private static String priceNote(ChatFilterSettings chat, String otherwise) {
		if (!chat.isHidden(Keys.DROPS)) return "Turn on the Drop Filter first.";
		return BlazeUtils.PRICES.known() == 0 ? "No prices loaded yet." : otherwise;
	}

	/** Betrag wie „250k“, gilt sofort beim Tippen. Leer = 0. */
	private static final class AmountInput {
		static final String HELP = "Type an amount like 250k or 1.5M.";
		final TextInput input = new TextInput(12, "[0-9.,kKmMbB ]");
		private long shown;

		/** @return false, wenn der Text kein Betrag ist – dann bleibt der alte Wert */
		boolean apply(long now, java.util.function.LongConsumer set) {
			if (shown != now) { // von woanders geändert (Standard, Backup)
				shown = now;
				input.text = now > 0 ? Numbers.exact(now) : "";
			}
			var typed = input.text.isBlank() ? java.util.OptionalDouble.of(0) : Numbers.parseInput(input.text);
			if (typed.isPresent()) set.accept(shown = Math.round(typed.getAsDouble()));
			return typed.isPresent();
		}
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

	private static SlayerCompare.Sort compareSort = SlayerCompare.Sort.PROFIT;

	/** Spalten einer Tabellenzeile (Kind.ROW): der Name ist das Label, hier die Werte rechts davon mit ihren Farben. */
	private record Cells(int nameColor, String[] values, int[] colors) {
	}

	private static final java.util.Map<Item, Cells> CELLS = new java.util.IdentityHashMap<>();
	/** Rechter Rand der Spalten als Anteil der Breite: Bosse, Zeit, XP/h, Profit/h. */
	private static final double[] COLUMNS = {0.40, 0.55, 0.74, 1};

	private static Item row(String name, String desc, int nameColor, String[] values, int... colors) {
		Item it = new Item(Kind.ROW, name, desc, null, null, null, null);
		CELLS.put(it, new Cells(nameColor, values, colors));
		return it;
	}

	/** C41: alle Slayer und Stufen nebeneinander. */
	private void addSlayerCompare(List<Item> l, BlazeConfig cfg) {
		var records = BlazeUtils.records();
		var groups = SlayerCompare.of(s -> s == Slayer.BLAZE ? records.allTime
				: records.otherAllTime == null ? null : records.otherAllTime.get(s.name()), compareSort);
		l.add(cycle("Sort Slayers by", "Best Slayer first.", () -> compareSort.label, () -> compareSort = compareSort.next()));
		l.add(header("Compare Slayers"));
		if (groups.isEmpty()) {
			l.add(text("No bosses tracked yet."));
			return;
		}
		int gray = Theme.TEXT_3;
		l.add(row("", "", gray, new String[]{"Bosses", "Time", "XP/h", "Profit/h"}, gray, gray, gray, gray));
		var bestTime = SlayerCompare.best(groups, SlayerCompare.Sort.TIME);
		var bestXp = SlayerCompare.best(groups, SlayerCompare.Sort.XP);
		var bestProfit = SlayerCompare.best(groups, SlayerCompare.Sort.PROFIT);
		for (var g : groups) {
			l.add(compareRow(g.all(), g.all().slayer().label, Theme.TEXT, cfg, null, null, null));
			for (var r : g.tiers()) l.add(compareRow(r, "   T" + r.tier(), Theme.TEXT_2, cfg, bestTime, bestXp, bestProfit));
			if (g.unsplit() > 0) {
				Item note = text("   " + g.unsplit() + (g.unsplit() == 1 ? " boss" : " bosses") + " without tier data, only in the " + g.all().slayer().label + " line");
				TEXT_COLOR.put(note, gray);
				l.add(note);
			}
		}
		l.add(header("How it's counted"));
		l.add(text("Time = quest time per killed boss. Breaks between quests don't count. Failed quests cost time and coins too."));
		l.add(text("Green = best tier with at least " + SlayerCompare.MIN_KILLS + " bosses. Tiers are tracked since 0.3.47, older bosses can't be split"
				+ " (Blaze: filled from your saved runs)."));
		boolean imported = records.allTime != null && records.allTime.importedAt > 0
				|| records.otherAllTime != null && records.otherAllTime.values().stream().anyMatch(a -> a != null && a.importedAt > 0);
		if (imported) l.add(text("Your SkyHanni import is not included."));
	}

	/** In schmalen Fenstern kürzere Zahlen, sonst laufen die Spalten ineinander. */
	private String rate(double v, BlazeConfig cfg) {
		if (width >= 400) return Fmt.shortNumber(v, cfg.germanNumbers);
		return (v < 0 ? "-" : "") + Fmt.tiny(Math.abs(v), cfg.germanNumbers);
	}

	private Item compareRow(SlayerCompare.Row r, String name, int color, BlazeConfig cfg,
			SlayerCompare.Row bestTime, SlayerCompare.Row bestXp, SlayerCompare.Row bestProfit) {
		// Wenige Bosse: grau, die Zahl kann noch stark schwanken
		int c = r.kills() < SlayerCompare.MIN_KILLS ? Theme.TEXT_3 : color;
		String profit = cfg.hideProfit ? "Hidden" : Double.isNaN(r.profitPerHour()) ? "–" : rate(r.profitPerHour(), cfg);
		String desc = r.slayer().label + (r.tier() > 0 ? " T" + r.tier() : "") + ": " + r.kills() + " killed, " + r.fails() + " failed, "
				+ Fmt.duration(r.questMs()) + " quest time";
		return row(name, desc, color, new String[]{Integer.toString(r.kills()), r.bossMs() < 0 ? "–" : Fmt.timeShort(r.bossMs()),
				Double.isNaN(r.xpPerHour()) ? "–" : rate(r.xpPerHour(), cfg), profit},
				c, r == bestTime ? Theme.GOOD : c, r == bestXp ? Theme.GOOD : c,
				r == bestProfit && !cfg.hideProfit ? Theme.GOOD : !cfg.hideProfit && r.profitPerHour() < 0 ? Theme.BAD : c);
	}

	/** D4: Slayer, dessen RNG-Meter das Menü zeigt; null = der zuletzt gespielte. */
	private Slayer rngSlayer;

	/** D4/D12/K16: Stand, Auswahl und bestes Item je Slayer. */
	private void addRngMeter(List<Item> l, BlazeConfig cfg) {
		Slayer s = rngSlayer == null ? dev.blazeutils.Slayers.active() : rngSlayer;
		var rng = RngMeters.of(s);
		var all = RngItem.of(s);
		l.add(cycle("RNG Meter of", "Choose which Slayer to show here.", () -> s.label, () -> rngSlayer = Slayer.values()[(s.ordinal() + 1) % Slayer.values().length]));
		l.add(cycle("Selected item", "Read from your menu, or set it here.",
				() -> rng.item().isEmpty() ? "none" : RngItem.shortName(rng.item()),
				() -> {
					int i = all.indexOf(RngItem.find(s, rng.item()).orElse(null));
					rng.onSelected(all.get((i + 1) % all.size()).name());
					RngMeters.keep(s);
				}));
		l.add(feature("K16", "RNG Value per Hour", "Show your RNG Meter value per hour."));
		if (cfg.feature("K16")) {
			double v = RngMeters.valuePerHour(s, RngMeters.killsPerHour(s));
			if (v > 0) l.add(text("RNG value this session: " + Fmt.shortNumber(v, cfg.germanNumbers) + "/h"));
		}
		if (rng.stored() >= 0) {
			long target = rng.target(0);
			int left = RngMeters.bossesLeft(s);
			l.add(text("Stored: " + Fmt.shortNumber(rng.stored(), cfg.germanNumbers)
					+ (target > 0 ? " / " + Fmt.shortNumber(target, cfg.germanNumbers) + String.format(Locale.ROOT, " (%.0f %%)", rng.progress(0) * 100) : "")
					+ (left >= 0 ? " · approx. " + left + (left == 1 ? " boss" : " bosses") : "")
					+ rngHours(s, left)));
		} else {
			l.add(text("No RNG XP seen yet – open the " + s.label + " RNG Meter once or kill a T3+ boss."));
		}
		int tier = rng.planTier();
		RngItem.find(s, rng.item()).filter(i -> i.minTier() > tier).ifPresent(i -> l.add(text("This item only drops from T" + i.minTier() + " bosses.")));
		// D12: Planer – Wert pro Boss je Item
		var plan = RngMeters.plan(s);
		if (plan.isEmpty()) return;
		l.add(text(String.format(Locale.ROOT, "Best items for T%d (%.0f XP per boss):", tier, rng.planXp())));
		for (int i = 0; i < Math.min(5, plan.size()); i++) {
			var p = plan.get(i);
			l.add(text("  " + (i + 1) + ". " + RngItem.shortName(p.item()) + "  " + Fmt.shortNumber(p.coinsPerBoss(), cfg.germanNumbers) + "/boss · "
					+ String.format(Locale.US, "%,d", Math.round(p.bosses())) + " bosses" + (p.item().equals(rng.item()) ? " ✔" : "")));
		}
	}

	/** D4: Spielzeit bis zur RNG-Garantie bei deinem Session-Tempo (ab 3 Kills). */
	private static String rngHours(Slayer s, int bossesLeft) {
		var se = s == Slayer.BLAZE ? BlazeUtils.SESSION : dev.blazeutils.Slayers.book(s).session;
		if (bossesLeft <= 0 || se.kills() < 3) return "";
		double h = dev.blazeutils.core.stats.Stats.hoursUntil(bossesLeft, se.killsPerHour());
		if (Double.isInfinite(h)) return "";
		return h < 1 ? " · ≈ " + Math.max(1, Math.round(h * 60)) + " min" : String.format(Locale.ROOT, " · ≈ %.1f h", h);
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

	/** Für welchen Slayer Import und Entfernen gelten, null = alle. */
	private static dev.blazeutils.core.model.Slayer skyHanniSlayer;

	private static Item button(String label, String desc, Runnable action) {
		return new Item(Kind.BUTTON, label, desc, null, null, action, null);
	}

	/** 1.25 → „×1.25“ */
	private static String times(double factor) {
		return "×" + String.format(Locale.ROOT, "%.2f", factor);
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
		int bosses = dev.blazeutils.core.goals.SlayerLevel.bossesToLevel(lvl, store.xpToNext, lvl + 1, tier.slayerXp, BlazeUtils.slayerXpMultiplier());
		double hours = dev.blazeutils.core.goals.LevelForecast.hours(bosses, perHour);
		if (Double.isNaN(hours)) return null;
		long[] act = new long[sessions.size()], when = new long[sessions.size()];
		for (int i = 0; i < sessions.size(); i++) {
			act[i] = sessions.get(i).activeMs;
			when[i] = sessions.get(i).endMillis;
		}
		double perWeek = dev.blazeutils.core.goals.LevelForecast.hoursPerWeek(act, when, System.currentTimeMillis());
		var date = dev.blazeutils.core.goals.LevelForecast.date(hours, perWeek, java.time.LocalDate.now());
		String h = String.format(Locale.ROOT, "%.1f", hours);
		return "Forecast LVL " + (lvl + 1) + ": " + bosses + "× T" + tier.number + " ≈ " + h + " h playtime"
				+ (date == null ? "" : String.format(Locale.ROOT, " · at %.1f h/week around %s", perWeek,
				date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))));
	}

	// ------------------------------------------------------------------ C32/F10 Sessions

	private static String sessionRow(String label, dev.blazeutils.core.stats.SessionSummary x, boolean german) {
		if (x == null) return label + ":  –";
		String perH = String.format(Locale.ROOT, "%.1f", x.killsPerHour());
		String pph = Double.isNaN(x.profitPerHour()) ? "–" : Fmt.shortNumber(x.profitPerHour(), german);
		String wrong = Double.isNaN(x.wrongPerKill()) ? "–" : String.format(Locale.ROOT, "%.1f", x.wrongPerKill());
		return label + ":  " + x.kills + " bosses · " + perH + "/h · avg kill " + Fmt.time(x.avgKillMs) + " · Profit/h " + pph + " · wrong hits avg " + wrong;
	}

	private void addSessions(List<Item> l, BlazeConfig cfg) {
		var store = BlazeUtils.records();
		if (store.sessions == null) store.sessions = new java.util.ArrayList<>();
		var all = store.sessions;
		l.add(header("Sessions"));
		l.add(feature("D11", "Magic Find Hint", "Warn when your Magic Find is low."));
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
							+ " · " + String.format(Locale.ROOT, "%.1f", x.killsPerHour()) + "/h" + drop + mf,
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
		l.add(feature("L3", "Goals", "Set your own goals."));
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
		l.add(cycle("New goal: type", "What you want to reach.", () -> GOAL_TYPE_NAMES[goalType], () -> {
			goalType = (goalType + 1) % GOAL_TYPES.length;
			goalTarget = 0;
		}));
		var type = GOAL_TYPES[goalType];
		if (type == dev.blazeutils.core.goals.Goals.Type.KILLS || type == dev.blazeutils.core.goals.Goals.Type.PB_UNDER) {
			l.add(cycle("New goal: tier", "", () -> "T" + Tier.values()[goalTier].number, () -> goalTier = (goalTier + 1) % Tier.values().length));
		}
		if (type == dev.blazeutils.core.goals.Goals.Type.DROP) {
			l.add(cycle("New goal: item", "Only rare drops (1 % or rarer).", () -> draftGoal().item, () -> goalItem++));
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
		return cycle("AFK pause after", "Pause the session when you're AFK.",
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
		textInput(focused != null || searchFocused);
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
				if (tx > cx1 && tx + w > width) { // passt nicht mehr daneben → zweite Zeile
					tx = cx1;
					top += 18;
				}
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
				case ROW -> 13;
				default -> ROW_H;
			};
			if (cy + h >= top && cy <= height) drawItem(g, font, it, wrapped, cx1, cy, cx2, h, mx, my);
			cy += h + (it.kind == Kind.HEADER || it.kind == Kind.TEXT || it.kind == Kind.ROW ? 0 : 3);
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
	static List<String> wrap(Font font, String s, int w) {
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
			case ROW -> {
				Cells c = CELLS.get(it);
				if (hover && !it.desc.isEmpty()) {
					g.fill(x1, y, x2, y + h, Theme.BG_HOVER);
					hoveredDesc = it.desc;
				}
				Ui.text(g, font, it.label, x1 + 2, y + 3, 1, c.nameColor, false);
				for (int i = 0; i < c.values.length; i++) {
					Ui.textRight(g, font, c.values[i], x1 + (float) ((x2 - x1 - 2) * COLUMNS[i]), y + 3, 1, c.colors[i]);
				}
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
		CELLS.clear();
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
						if (it.kind == Kind.HEADER || it.kind == Kind.TEXT || it.kind == Kind.ROW || it.kind == Kind.FOLD) continue;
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
		if (event.button() == dev.blazeutils.mc.KeyCodes.MOUSE_RIGHT) {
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
			// Strg+V: Zwischenablage einfügen, unerlaubte Zeichen weglassen
			if (key == dev.blazeutils.mc.KeyCodes.V && event.hasControlDown()) {
				String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
				StringBuilder b = new StringBuilder(focused.text);
				clip.codePoints().forEach(cp -> {
					String c = new String(Character.toChars(cp));
					if (b.length() < focused.max && c.matches(focused.allowed) && cp >= 0x20) b.append(c);
				});
				focused.text = b.toString();
				return true;
			}
			if (key == dev.blazeutils.mc.KeyCodes.BACKSPACE && !focused.text.isEmpty()) {
				focused.text = focused.text.substring(0, focused.text.length() - 1);
				return true;
			}
			if (key == dev.blazeutils.mc.KeyCodes.ENTER || key == dev.blazeutils.mc.KeyCodes.KP_ENTER || key == dev.blazeutils.mc.KeyCodes.ESCAPE) {
				focused = null;
				return true;
			}
		}
		if (searchFocused) {
			int key = event.key();
			if (key == dev.blazeutils.mc.KeyCodes.BACKSPACE && !search.isEmpty()) { // Backspace
				search = search.substring(0, search.length() - 1);
				return true;
			}
			if (key == dev.blazeutils.mc.KeyCodes.ENTER || key == dev.blazeutils.mc.KeyCodes.KP_ENTER) { // Enter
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
