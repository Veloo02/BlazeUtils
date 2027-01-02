package dev.blazeutils.config;

import dev.blazeutils.core.chat.ChatFilterSettings;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Alle Einstellungen (config/blazeutils.json). Reines Datenobjekt für Gson; neue Felder immer mit Standardwert.
 * Bei Änderungen am Aufbau {@link #schemaVersion} erhöhen und in {@link ConfigManager#migrate} nachziehen (A11).
 */
public final class BlazeConfig {
	public static final int CURRENT_SCHEMA = 12;

	public int schemaVersion = CURRENT_SCHEMA;

	/** HUD komplett an/aus (Taste). */
	public boolean hudEnabled = true;
	/** Zahlen deutsch formatieren („1,2 Mio.“) statt Hypixel-Stil („1.2M“). */
	public boolean germanNumbers = false;
	/** C9: Vergleich für die Splits. */
	public dev.blazeutils.core.splits.SplitCompare.Mode splitCompare = dev.blazeutils.core.splits.SplitCompare.Mode.PB;
	/** C10: 0 = Detail, 1 = Kompakt, 2 = Mini. */
	public int splitsLayout = 0;
	/** C3: Session-Panel auch im Inventar zeigen (mit Knopf „Reset Session“). */
	public boolean sessionInInventory = true;
	/** C3/D2: Profit im Session-Panel verdecken („Hidden“), wird weiter gezählt. */
	public boolean hideProfit = false;
	/** 0.3.27: Session-Panel zeigt Gesamtwerte seit Installation (nie zurückgesetzt) statt der Session. */
	public boolean sessionTotal = false;
	/** C38: Session-Panel zeigt den heutigen Tag. {@link #sessionTotal} geht vor. */
	public boolean sessionToday = false;
	/** C40: auch die anderen Slayer zählen (Session, heute, gesamt); das Panel zeigt den, den du gerade machst. */
	public boolean trackAllSlayers = true;
	/** C39: angehaltene Session läuft weiter, sobald du wieder Bosse machst. */
	public boolean sessionAutoResume = true;
	/** C37: Zeilen des Session-Panels (ID aus {@code PanelRow} → an/aus), Reihenfolge = Reihenfolge im Panel. Leer = Standard. */
	public Map<String, Boolean> sessionRows = new LinkedHashMap<>();
	/** 0.3.28: Session-Panel zugeklappt – nur Titel und Zeit (Pfeil im Inventar). */
	public boolean sessionCollapsed = false;
	/** D2: wertvoller Drop → kurze Zeile „◆ Inferno Fragment +1.6M“ (zählt sofort zum Profit). */
	public boolean dropValueLine = true;
	/** Kill-Zeile „◆ T4 0:42.7 · +306k · …“ im Chat (Nutzerwunsch 0.3.20). */
	public boolean killSummary = true;
	/** B11: Partikel im Smoldering Tomb während des eigenen Bosskampfs trotzdem zeigen. */
	public boolean particlesInBossFight = false;
	/** E19: Pet-Anzeige 0 = Karte, 1 = eine Zeile, 2 = nur Kopf. */
	public int petLayout = 0;
	/** E18: eigene Namen für Loadouts, z. B. „1 Boss, 6 Mobs“ (leer = nur die Nummer). */
	public String loadoutNames = "";
	/** E1: weitere Items, die in der Hotbar sein sollen (Teil des Namens reicht, z. B. „Wither Cloak“). */
	public java.util.List<String> checklistItems = new java.util.ArrayList<>();
	/** K18: Bazaar-Watchlist (Anzeigenamen aus der DropTable). */
	public java.util.List<String> watchItems = new java.util.ArrayList<>(java.util.List.of("High Class Archfiend Dice", "Kelvin Inverter", "Subzero Inverter", "Enchanted Book (Duplex I)"));
	/** O1: Farbpalette für gut/schlecht (0 Standard, 1 Rot-Grün, 2 Blau-Gelb). */
	public int palette = 0;
	/** B30: Warnung unter diesem Prozentsatz der eigenen HP. */
	public int lowHpPercent = 35;
	/** E11: mindestens so viele freie Inventarplätze; E12: mindestens so viel Twilight Arrow Poison (0 = nicht prüfen). */
	public int minFreeSlots = 3;
	public int minPoison = 0;
	/** C14: Wunschzeit je Tier (Tier-Name → ms). */
	public Map<String, Long> targetTimes = new LinkedHashMap<>();
	/** L3: Session-Ziel in Bossen, 0 = aus. */
	public int sessionGoal = 0;
	/** C20: nach so vielen Minuten ohne Bewegung pausiert die Session-Uhr. */
	public int afkMinutes = 2;
	/** O2: Großschrift (alle HUD-Elemente ×1,25). */
	public boolean largeText;
	/** N8: zuletzt gewählte Layout-Vorlage. */
	public String layout = "Standard";
	/** O4: Animationen reduzieren (kein Ein-/Ausblenden). */
	public boolean reduceMotion;
	/** O3: hoher Kontrast (deckende Panels, hellere Nebentexte). */
	public boolean highContrast;
	/** K9: eigene Verbrauchskosten pro Stunde (Tränke, Pfeile, Poison …), Gummy-Preis kommt automatisch dazu. */
	public long consumptionPerHour = 0;
	public boolean consumptionIncludeGummy = true;
	/** Optionaler Panel-Hintergrund 0–255 (Minimal-Stil: 0). */
	public int panelBackgroundAlpha = 0;

	/** Feature-Schalter nach ID aus FEATURES.md (z. B. "B1" → true). Fehlende IDs = Standard aus {@link #defaults()}. */
	public Map<String, Boolean> features = new LinkedHashMap<>();
	/** HUD-Positionen: Anker + Versatz je Panel. */
	public Map<String, HudPos> hud = new LinkedHashMap<>();

	public ChatFilterSettings chat = ChatFilterSettings.defaults();

	/** Bestzeiten nicht aus Runs mit Lag übernehmen (C16). */
	public boolean ignoreLagRunsForPb = true;
	/** I2/I4: lokale Töne. */
	public boolean soundsEnabled = true;
	/** Gesamtlautstärke 0.25–5.0 (über 1.0 werden Töne gestapelt, siehe {@code mc.Sounds}). */
	public float soundVolume = 2.0f;
	public Map<String, String> soundIds = new LinkedHashMap<>(Map.of(
			"warn", "minecraft:block.note_block.bass",
			"info", "minecraft:block.note_block.pling",
			"rare", "minecraft:ui.toast.challenge_complete"));
	public Map<String, Float> soundPitch = new LinkedHashMap<>(Map.of("warn", 0.8f, "info", 1.6f, "rare", 1.0f));
	/** Lautstärke je Ereignis (× {@link #soundVolume}). */
	public Map<String, Float> soundVolumes = new LinkedHashMap<>();
	/** Eigene HUD-Farben (Schlüssel aus Theme.CUSTOM), fehlend = Standard. */
	public Map<String, Integer> hudColors = new LinkedHashMap<>();
	/** K6: halben Questpreis (Aatrox „SLASHED Pricing“) selbst erkennen; aus = {@link #slashedPricing} gilt fest. */
	public boolean slashedAuto = true;
	/** K6: von Hand – Questkosten halb (nur ohne {@link #slashedAuto}). */
	public boolean slashedPricing;
	/** E8: Wunsch-Pet für Blaze (Teil des Namens, leer = keine Prüfung). */
	public String wishPet = "";
	/** E10: Merkzettel beim Quest-Start, z. B. „Blaze-Set = Wardrobe 3“ (leer = aus). */
	public String questNote = "";
	/** K19: ab diesem Inventarwert (Blaze-Loot) an das Verkaufen erinnern. */
	public long sellReminderAt = 20_000_000;
	/** B3: Boss-HP als 0 = Zahl, 1 = Prozent, 2 = beides. */
	public int bossHpMode = 0;
	/** Beim ersten SkyBlock-Betreten kurz bestätigen, dass die Mod läuft. */
	public boolean greetOnSkyBlock = true;
	/** B9: Ton + Hinweis, wenn das Poison nur noch 3 s hält (Standard aus). */
	public boolean poisonWarn;
	/** F5: neue Versionen 0 = nicht suchen, 1 = im Chat melden, 2 = von selbst installieren. */
	public int updateMode = 1;
	/** Zuletzt gezeigte Neuigkeiten ({@code SettingsScreen.CHANGES_ID}). */
	public int seenChanges = 0;
	/** Name der gewählten Farb-Vorlage („Eigene“ nach Änderungen). */
	public String hudColorPreset = "Standard";
	/** Zuletzt gewählte Ton-Vorlage, „Eigene“ nach Änderungen. */
	public String soundPreset = "Standard";
	/** K8: Verkaufsgebühr in Prozent (Bazaar Standard 1,25). */
	public double sellTaxPercent = 1.25;
	/** D2: Preisabruf (Bazaar + Lowest BIN) alle so viele Sekunden, solange man auf SkyBlock ist. */
	public int priceRefreshSeconds = 15;
	/** U2: Shard-Preise im Attribut-Rechner, false = Insta-Buy, true = Buy Order. */
	public boolean shardBuyOrders = false;
	/** U3: So viele Coins muss jede Fusion mindestens sparen, 0 = egal. */
	public long shardMinPerFusion = 3_000;
	/** U3: So viele Coins muss jeder Tag sparen, den man auf eine Buy Order für Shards wartet, 0 = egal. */
	public long shardMinPerDay = 1_000_000;
	/** G9: Schlüsselwörter, die im Chat markiert werden. */
	public java.util.List<String> highlightWords = new java.util.ArrayList<>(java.util.List.of("Inferno"));
	/** G9: eigenen Namen mit markieren. */
	public boolean highlightOwnName = true;
	/** D20: geschätzte Derelict Ashe einrechnen. */
	public boolean includeDerelict = true;
	/** A16: zuletzt gewähltes Profil (nur Anzeige) und das eigene Profil. */
	public String profile = "Standard";
	public Map<String, Boolean> customProfile = new LinkedHashMap<>();
	/** A15: Erst-Start-Assistent abgeschlossen. */
	public boolean setupDone = false;
	/** F2: Fokus-Modus automatisch im Bosskampf. */
	public boolean focusAuto = false;
	/** P7: Für welche Kombination anderer Mods der Hinweis schon gezeigt wurde. */
	public String compatHintKey = "";
	/** F3: Mayor-Bonus auf Slayer-XP selbst erkennen. */
	public boolean slayerXpAuto = true;
	/** Bonus von Hand (S36), 1.0 = keiner. Gilt ohne {@link #slayerXpAuto} und solange der Mayor nicht geladen ist. */
	public double slayerXpMultiplier = 1.0;

	public static BlazeConfig defaults() {
		BlazeConfig c = new BlazeConfig();
		c.features.put("G7", false);  // kompakte Drop-Zeilen (Nutzerwunsch: Standard aus)
		c.features.put("G8", true);   // gleiche Chatzeilen stapeln
		c.features.put("G9", false);  // Schlüsselwörter markieren
		c.features.put("G14", false); // ruhiger Chat im Bosskampf
		c.features.put("G16", true);  // im Chatfenster gewählte Zeilen ausblenden
		c.features.put("B1", true);   // Attunement XL + Vorschau
		c.features.put("B3", true);   // Boss-HP & Phase
		c.features.put("C1", true);   // Inferno Splits
		c.features.put("C3", true);   // Session
		c.features.put("G0", true);   // Chat-Filter
		c.features.put("B2", true);   // Dolch-Hinweis
		c.features.put("B31", true);  // Phasenwechsel-Banner
		c.features.put("C16", true);  // Lag-Erkennung
		c.features.put("E2", true);   // Gummy-Timer
		c.features.put("E15", true);  // Smoldering-Warnung
		c.features.put("H13", true);  // Boss gleich da
		c.features.put("D2", true);   // Profit (lädt Preise aus dem Netz)
		c.hud.put("splits", new HudPos(Anchor.TOP_LEFT, 5, 5, 1.0f));
		c.hud.put("boss", new HudPos(Anchor.TOP_CENTER, 0, 26, 1.0f));
		c.hud.put("attunement", new HudPos(Anchor.CENTER, 0, 16, 2.0f));
		c.hud.put("session", new HudPos(Anchor.BOTTOM_RIGHT, -6, -6, 1.0f));
		c.hud.put("spawn", new HudPos(Anchor.TOP_CENTER, 0, 26, 1.0f));
		c.hud.put("demons", new HudPos(Anchor.TOP_LEFT, 5, 125, 1.0f));
		c.features.put("B4", true);   // Dämonen-Panel
		c.features.put("C13", true);  // Ghost-Vergleich
		c.features.put("D3", true);   // Rare-Drop-Feier
		c.features.put("C20", true);  // AFK-Pause der Session-Uhr
		c.features.put("L3", true);   // eigene Ziele
		c.features.put("F11", true);  // Knopf im Pausenmenü
		c.features.put("B30", true);  // eigene HP niedrig
		c.features.put("D14", true);  // Inventar voll
		c.features.put("L1", true);   // Slayer-Level im Session-Element
		c.features.put("E5", true);   // Miniboss-Alarm + Zähler
		c.features.put("E1", true);   // Vorbereitungs-Checkliste in der Spawnphase
		c.features.put("B11", false); // Partikel im Smoldering Tomb ausblenden (gelb → Standard aus)
		c.features.put("B17", false); // Fadenkreuz-Markierung (Standard aus, Geschmackssache)
		c.features.put("B14", true);  // Live-DPS im Boss-Panel
		c.features.put("B15", true);  // Kill-Prognose
		c.features.put("B16", false); // Attunement-Ring
		c.features.put("B18", false); // Treffer-Feedback
		c.features.put("B21", true);  // Dämonen-Fortschritt + Prognose
		c.features.put("B32", true);  // Boss nicht sichtbar
		c.features.put("I11", false); // Countdown-Ticken
		c.features.put("D8", true);   // Drop-Chronik
		c.features.put("E14", true);  // eigene Checkliste
		c.features.put("H14", false); // Spawn-Kompaktbalken
		c.features.put("D15", true);  // Shard-Tracker
		c.features.put("R8", false);  // Performance-Overlay
		c.features.put("C14", true);  // Zielzeit
		c.features.put("O5", false);  // Ton je Attunement
		c.features.put("I6", false);  // Bildschirmrand-Puls
		c.features.put("E13", true);  // Coins-Check
		c.features.put("K13", true);  // Profit-Verlauf
		c.features.put("B9", true);   // Poison-Timer am Boss
		c.features.put("E10", true);  // Wardrobe-Notiz (nur mit Text)
		c.features.put("K15", true);  // Verkaufsplan
		c.features.put("K18", true);  // Preis-Watchlist (Panel standardmäßig aus)
		c.features.put("B40", true);  // Hotbar-Markierung passender Dolch
		c.features.put("K16", true);  // RNG-Wert pro Stunde
		c.features.put("B39", true);  // PB-Tempo (Panel standardmäßig aus)
		c.features.put("B38", true);  // Zeitlimit-Warnung
		c.features.put("E7", true);   // Dolch-Stufen
		c.features.put("B41", true);  // Dämonen-Countdown
		c.features.put("K19", true);  // Verkaufs-Erinnerung
		c.features.put("E6", true);   // Ausrüstungs-Regeln (nur mit „Name | Lore“-Einträgen)
		c.features.put("F3", true);   // Mayor-Badge (nur mit XP-Bonus)
		c.features.put("E8", true);   // Pet-Erinnerung (nur mit eingetragenem Wunsch-Pet)
		c.features.put("D16", false); // Drop-Screenshot (Standard aus laut FEATURES)
		c.features.put("D13", true);  // Seltenheitsfarben
		c.features.put("D4", true);   // RNG-Meter in der Session
		c.features.put("B19", true);  // Ziel-Anzeige (Panel standardmäßig aus)
		c.features.put("E4", true);   // Falsches-Gebiet-Hinweis
		c.features.put("E11", true);  // freie Plätze
		c.features.put("E12", false); // Poison-Check
		c.features.put("K4", true);   // Preisverlauf
		c.features.put("K5", true);   // Preis-Alarm
		c.features.put("K9", true);   // Verbrauchskosten
		c.features.put("I8", true);   // Taskleiste blinkt bei Boss-Spawn, wenn das Fenster nicht aktiv ist
		c.features.put("K1", true);   // Preis/Chance im Tooltip von Blaze-Drops
		c.hud.put("hint", new HudPos(Anchor.TOP_RIGHT, -6, 30, 1.0f));
		c.hud.put("alert", new HudPos(Anchor.CENTER, 0, -70, 3.0f));
		c.features.put("H1", true);   // Spawn-Anzeige
		c.features.put("I1", true);   // große Warnungen
		c.features.put("I1b", true);  // kleine Hinweise oben rechts
		c.features.put("R1", false);  // Signal-Monitor (Fehlersuche, Standard aus)
		c.hud.put("signals", new HudPos(Anchor.TOP_RIGHT, -6, 60, 1.0f));
		c.features.put("H5", true);   // Miniboss-Panel in der Spawnphase
		c.hud.put("miniboss", new HudPos(Anchor.TOP_CENTER, 0, 78, 1.0f));
		c.features.put("C17", true);  // getrennte Bestzeiten Kill/Spawn im Splits-Panel
		c.features.put("D11", true);
		c.features.put("K21", true); // Profit-Anteile je Drop
		c.features.put("E3", false);  // „Neue Quest?“ 20 s nach dem Kill
		c.features.put("E17", true);  // Maddox-Erinnerung nach 5 min
		c.features.put("C15", true);
		c.features.put("H4", true);   // „Miniboss möglich“
		c.features.put("F12", false); // Statuszeile
		c.hud.put("status", new HudPos(Anchor.BOTTOM_LEFT, 6, -6, 1.0f));
		c.hud.put("perf", new HudPos(Anchor.BOTTOM_LEFT, 6, -20, 0.75f));   // Meilenstein-Feiern
		c.features.put("O6", false);  // Untertitel für Töne
		c.hud.put("subtitle", new HudPos(Anchor.BOTTOM_CENTER, 0, -62, 1.0f));  // Hinweis bei ungewöhnlich wenig Magic Find
		c.features.put("F7", true);   // Knöpfe in eigenen Chatzeilen
		c.features.put("B13", false); // Boss-Kompaktzeile (Alternative zum Boss-Panel)
		c.hud.put("bossline", new HudPos(Anchor.TOP_CENTER, 0, 4, 1.0f));
		c.features.put("K3", true);   // Beste Verkaufsart im Tooltip
		c.features.put("K6", true);   // Questkosten mit Mayor-Rabatt (Schalter im Menü)
		c.hud.put("target", new HudPos(Anchor.CENTER, 100, 0, 1.0f));
		c.hud.put("pace", new HudPos(Anchor.TOP_CENTER, 0, 92, 1.0f));
		c.hud.put("watch", new HudPos(Anchor.TOP_RIGHT, -6, 110, 1.0f));
		c.features.put("B42", false); // Flare-Timer
		c.features.put("E18", false); // Loadout
		c.features.put("E19", false); // Pet
		c.features.put("U2", true);   // Attribut-Stand mitlesen
		c.features.put("U4", true);   // Klick auf einen Shard öffnet den Bazaar
		c.features.put("U5", true);   // Rezepte neben der Fusion-Maschine
		// untereinander direkt über dem Chat (der reicht höchstens bis 130 px über den unteren Rand)
		c.hud.put("flare", new HudPos(Anchor.BOTTOM_LEFT, 6, -177, 1.0f));
		c.hud.put("pet", new HudPos(Anchor.BOTTOM_LEFT, 6, -151, 1.0f));
		c.hud.put("loadout", new HudPos(Anchor.BOTTOM_LEFT, 6, -134, 1.0f));
		panelsOff(c);
		return c;
	}

	/** Große Warnungen und Hinweise sind keine Panels: sie erscheinen nur, wenn eine Warnung eingeschaltet ist. */
	public static final java.util.Set<String> ALWAYS_ON = java.util.Set.of("I1", "I1b");

	/** Wunsch des Nutzers: alle HUD-Panels standardmäßig aus – man schaltet einzeln ein, was man sehen will. */
	public static void panelsOff(BlazeConfig c) {
		for (String[] e : HUD_ELEMENTS.values()) {
			if (!ALWAYS_ON.contains(e[0])) c.features.put(e[0], false);
		}
	}

	/** C38: welche Zahlen das Session-Panel zeigt. */
	public dev.blazeutils.core.stats.PanelStats.View sessionView() {
		return sessionTotal ? dev.blazeutils.core.stats.PanelStats.View.TOTAL
				: sessionToday ? dev.blazeutils.core.stats.PanelStats.View.TODAY : dev.blazeutils.core.stats.PanelStats.View.SESSION;
	}

	public void sessionView(dev.blazeutils.core.stats.PanelStats.View v) {
		sessionTotal = v == dev.blazeutils.core.stats.PanelStats.View.TOTAL;
		sessionToday = v == dev.blazeutils.core.stats.PanelStats.View.TODAY;
	}

	public boolean feature(String id) {
		Boolean v = features.get(id);
		if (v != null) return v;
		Boolean d = cachedDefaults().features.get(id);
		return d != null && d;
	}

	private static BlazeConfig defaultsCache;

	/** Einmal erzeugte Standardwerte (feature()/pos() laufen pro Frame – keine Neuanlage jedes Mal). */
	private static BlazeConfig cachedDefaults() {
		BlazeConfig d = defaultsCache;
		if (d == null) defaultsCache = d = defaults();
		return d;
	}

	/** Alle HUD-Elemente: Name → {Feature-ID, Anzeigename}. Reihenfolge = Liste im HUD-Editor. */
	public static final java.util.LinkedHashMap<String, String[]> HUD_ELEMENTS = new java.util.LinkedHashMap<>();

	static {
		HUD_ELEMENTS.put("splits", new String[]{"C1", "Splits"});
		HUD_ELEMENTS.put("boss", new String[]{"B3", "Boss HP & Phase"});
		HUD_ELEMENTS.put("spawn", new String[]{"H1", "Spawn Progress"});
		HUD_ELEMENTS.put("miniboss", new String[]{"H5", "Miniboss"});
		HUD_ELEMENTS.put("bossline", new String[]{"B13", "Compact Boss Line"});
		HUD_ELEMENTS.put("attunement", new String[]{"B1", "Attunement"});
		HUD_ELEMENTS.put("demons", new String[]{"B4", "Demons"});
		HUD_ELEMENTS.put("session", new String[]{"C3", "Session"});
		HUD_ELEMENTS.put("flare", new String[]{"B42", "Flare Timer"});
		HUD_ELEMENTS.put("pet", new String[]{"E19", "Pet"});
		HUD_ELEMENTS.put("loadout", new String[]{"E18", "Loadout"});
		HUD_ELEMENTS.put("hint", new String[]{"I1b", "Hints"});
		HUD_ELEMENTS.put("alert", new String[]{"I1", "Big Warnings"});
		HUD_ELEMENTS.put("status", new String[]{"F12", "Status Line"});
		HUD_ELEMENTS.put("perf", new String[]{"R8", "Performance Overlay"});
		HUD_ELEMENTS.put("target", new String[]{"B19", "Target Info"});
		HUD_ELEMENTS.put("pace", new String[]{"B39", "PB Pace"});
		HUD_ELEMENTS.put("watch", new String[]{"K18", "Price Watchlist"});
		HUD_ELEMENTS.put("subtitle", new String[]{"O6", "Sound Subtitles"});
		HUD_ELEMENTS.put("signals", new String[]{"R1", "Signal Monitor"});
	}

	public HudPos pos(String panel) {
		HudPos p = hud.get(panel);
		if (p == null) {
			HudPos d = defaults().hud.get(panel);   // frische Kopie, damit der Editor sie verändern darf
			if (d != null) hud.put(panel, d);
			p = d;
		}
		return p != null ? p : hud.computeIfAbsent(panel, k -> new HudPos(Anchor.TOP_LEFT, 5, 5, 1.0f));
	}

	public enum Anchor { TOP_LEFT, TOP_CENTER, TOP_RIGHT, CENTER_LEFT, CENTER, CENTER_RIGHT, BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT }

	/** Position relativ zum Anker in GUI-Pixeln (N6). */
	public static final class HudPos {
		public Anchor anchor = Anchor.TOP_LEFT;
		public int dx;
		public int dy;
		public float scale = 1.0f;
		/** Minecraft-Textschatten (Minimal-Stil: an). */
		public boolean shadow = true;
		/** Hauptfarbe für Werte (ARGB), 0 = Standard aus dem Theme. */
		public int color;
		/** Hintergrund-Deckkraft 0–255 nur für dieses Element, -1 = globale Einstellung. */
		public int bgAlpha = -1;

		public HudPos() {
		}

		public HudPos(Anchor anchor, int dx, int dy, float scale) {
			this.anchor = anchor;
			this.dx = dx;
			this.dy = dy;
			this.scale = scale;
		}

		/** Kopie mit neuer Position, Stil bleibt erhalten. */
		public HudPos moved(int ndx, int ndy) {
			HudPos p = copy();
			p.dx = ndx;
			p.dy = ndy;
			return p;
		}

		public HudPos copy() {
			HudPos p = new HudPos(anchor, dx, dy, scale);
			p.shadow = shadow;
			p.color = color;
			p.bgAlpha = bgAlpha;
			return p;
		}
	}
}
