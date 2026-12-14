# BlazeUtils – Anweisungen für Claude Code

Ein clientseitiger Fabric-Mod für **Hypixel SkyBlock**, komplett auf den **Blaze Slayer (Inferno Demonlord)** ausgelegt.

## Stand des Codes (14.12.2026, Abend) – ZUERST LESEN
Der Code wurde in einer Umgebung **ohne Zugriff auf Minecraft/Fabric-Maven** geschrieben:
- **`dev.blazeutils.core.*`** (reines Java, keine Minecraft-Imports): vollständig, **64 JUnit-Tests grün** (lokal mit einem JUnit-Ersatz ausgeführt). Parser, Zustandsautomat, Splits (+ Vergleichsmodi), Session, Chat-Filter, Drop-Tabelle, Statistik, Auswertungen, DPS/Kill-Prognose, Carry-Buchhaltung, Level, Ziele, Backups.
- **Minecraft-Schicht** (`BlazeUtilsClient`, `BlazeUtils`, `mc/`, `hud/`, `gui/`, `command/`, `config/`): geschrieben nach dem Vorbild von Kaiser's Slayers und NoFrills (beide MC 26.2), **nur gegen Platzhalter-Klassen kompiliert** – noch nie gegen das echte Minecraft gebaut.

**Deine erste Aufgabe:** `./gradlew build` ausführen und Kompilierfehler der Minecraft-Schicht beheben. Wahrscheinlichste Stellen (Signatur nicht 100 % sicher):
| Aufruf | Datei | Vorbild/Beleg |
|---|---|---|
| `mc.options.hideGui`, `mc.getUser().getName()`, `mc.gui.setScreen(…)` | HudRenderer, EntityScanner, BlazeUtilsClient | KS / NF nutzen getUser/gui.setScreen |
| `Component.literal(..).withColor(int)`, `withStyle(ChatFormatting)` | Messages, Tooltips | – |
| `player.sendSystemMessage(Component)` für lokale Meldungen | Messages | KS |
| `KeyMapping.Category.register`, `KeyMappingHelper.registerKeyMapping` | BlazeUtilsClient | KS |
| `Screen.extractBackground/extractRenderState`, `mouseClicked(MouseButtonEvent, boolean)`, `charTyped(CharacterEvent)` + `codepointAsString()`, `keyPressed(KeyEvent)` + `key()` | gui/* | KS `KsScreen` |
| `GuiGraphicsExtractor.enableScissor/disableScissor`, `text(Font, Component, …)`, `pose()` | gui/*, hud/Ui | Fabric-Doku 26.2, KS `Ui` |
| `ItemLore.lines()`, `DataComponents.LORE`, `getMainHandItem()` | DumpWriter, HeldItem | NF `Utils.getLoreLines` |
| `player.getInventory().getItem(i)`, `player.getHealth()/getMaxHealth()` | hud/Checklist, BlazeUtils.combatTick | Vanilla |
| `PlayerScoreEntry.isHidden/value/owner`, `PlayerTeam.formatNameForTeam` | SidebarReader | KS `ScoreboardReader` |
| `ClientReceiveMessageEvents.ALLOW_GAME` (Rückgabe false = ausblenden) | ChatHook | Fabric-API-Quellen |
| `ItemTooltipCallback.EVENT` (stack, context, flag, lines) | mc/Tooltips | Fabric API |
| `ScreenEvents.AFTER_INIT`, `Screens.getButtons(screen)` (evtl. `getWidgets`), `Button.builder(..).bounds(..).build()`, `PauseScreen` | mc/PauseMenuButton | Fabric API |
| `mc.getWindow().handle()` + `GLFW.glfwRequestWindowAttention`, `mc.isWindowActive()` | mc/WindowAttention | LWJGL |
| `mc.keyboardHandler.setClipboard(String)` | gui/SettingsScreen (Carry-Quittung) | Vanilla |
| `mc.level.getGameTime()` | BlazeUtilsClient (Lag) | KS `WorldRender` |
| Preis-IDs für Bücher/Runen (`PriceService.ID_OVERRIDES`) | PriceService | ❓ geraten – im Spiel prüfen |
Bei Abweichungen: im Minecraft-Quellcode (`./gradlew genSources`) oder in Kaiser's Slayers/NoFrills nachsehen – **nicht raten**. Wenn eine API in 26.2 gar nicht existiert: Feature hinter seinem Schalter lassen, Aufruf auskommentieren, in `UEBERGABE.md` notieren – nicht den ganzen Mod blockieren.

**Danach testen ohne Hypixel:** `./gradlew runClient` → Einzelspielerwelt → Taste **I** (Menü) → Oberfläche → „Kampf simulieren“ oder `/blazeutils sim 4`. Die Simulation füttert alle Anzeigen mit einem künstlichen Kampf (inkl. Miniboss, Rare Drop, Level-Zeile).

**Schon umgesetzte Features (Kürzel aus FEATURES.md):**
- **Basis:** A1 (Dump), A2 (Zustand + Boss-Erkennung), A3/N4 (Einstellungsmenü mit Suche), A4/N5 (HUD-Editor: jedes Element verschieben, skalieren, an/aus, Farbe, Schatten, Hintergrund, Anker, Pfeiltasten), A7, A8, A11 (Config-Ergänzung bei Updates, teilweise), A12 (tägliche Backups von runs.json, 7 Tage), A19, A20, F6 (Tasten: Menü, HUD, Chat-Filter, Split-Vergleich, HUD-Editor), F11 (Knopf im Pausenmenü), I10 (Test-Knöpfe), R3 (Simulation)
- **Kampf:** B1 (Attunement + Vorschau), B2 (Dolch-Hinweis), B3 (Boss-HP/Phase), B4/B20 (Dämonen mit IMMUN), B5, B6 (Pillar, Standard aus), B7 (Fire Pits), B8 (Zeitlimit-Farbe), B14 (Live-DPS), B15 (Kill-Prognose, geglättet), B17 (Fadenkreuz-Markierung, Standard aus), B30 (Wenig Leben), B31 (Phasen-Banner), B33 (Trefferquote), B36
- **Splits/Session:** C1 (Splits mit PB/Gold/Live-Delta), C2 (Zeitverlust-Analyse), C3 (Session), C4/H1 (Spawn-ETA), C7 (CSV), C9 (Vergleich PB / Sum of Best / Ø10), C10 (Layouts Detail/Kompakt/Mini), C11 (Run-Verlauf), C13 (Ghost), C16 (Lag), C18, C19 (Trendpfeil Bosse/h), C21 (Tagesrückblick), C25 (Fail-Analyse), C26 (Tode), C29 (Dämonen-Abschnitte in der Analyse)
- **Loot/Profit:** D1 (Trockenphasen), D2 (Profit, Bazaar/Lowest-BIN), D3 (Rare-Drop-Feier), D6 (Erwartungswert seltene Drops), D7 (Glücks-Index), D14 (Inventar voll), D17 (Session-Loot-Tabelle, sortierbar), D19, K1 (Preis/Chance/Trockenphase im Item-Tooltip), K7 (Tier-Vergleich XP/h + Coins/h), K8 (Gebühr), K11 (Preis-Status)
- **Vorbereitung:** E1 (Checkliste Hotbar + Smoldering + eigene Items), E2 (Gummy-Timer), E5 (Miniboss-Alarm + Zähler), E15 (Smoldering-Warnung)
- **Chat:** G0–G4 (Chat-Filter + Drop-Filter pro Item), G5 (Zusammenfassung nach dem Kill), G6, G11 (`/blazeutils chatlog`), dazu Gruppen für Kill-Combo- und Sack-Meldungen (Standard sichtbar)
- **Hinweise:** H13 (Boss gleich da), I1 (große Warnung + Hinweise), I2/I4 (Sounds), I8 (Taskleiste blinkt bei Spawn)
- **Carry:** J1–J5/J11 (Kunden im Menü, Kills automatisch zählen, offener Betrag, Quittung in Zwischenablage, Carry-HUD-Element)
- **Ziele:** L1 (Slayer-Level + Bosse bis Level-Up), L3 (Session-Ziel mit Balken + Restzeit), L4 (12 Erfolge), L5 (Serie ohne Fail), M6 (Fehler-Coach)
- **Oberfläche/Technik:** N1, N2, N6, N9, N11, N12, O1 (Farbenblind-Paletten), P3, P4
Alles andere aus FEATURES.md ist offen – Reihenfolge laut Meilensteinen.

**Tests:** `src/test/java/dev/blazeutils/core/**` (JUnit 5, 64 Tests).

**Ungeprüft im Spiel (❓) – mit `/blazeutils dump` klären:**
- Carry-Kill-Erkennung (fremder Boss-Tag 0❤ oder Verschwinden bei < 5 % HP)
- Todeszeile `☠ You …` (C26), Sack-Zeile `[Sacks] …`, Level-Zeile `Blaze Slayer LVL 8 - Next LVL in … XP!` (L1)
- Level-Schwellen in `core/goals/SlayerLevel` (wie Wolf/Enderman angenommen)
- Zeitlimit-Erkennung bei FAILED (Timer-Tag ≤ 3 s beim Ende)

Neue Logik immer zuerst in `core/` mit Test, dann anbinden, dann Schalter im GUI.

| Datei | Inhalt |
|---|---|
| `FEATURES.md` | **Was** gebaut wird: alle Features mit Priorität, Ampel, Abnahmekriterien, Meilensteinen |
| `docs/HYPIXEL-SIGNALS.md` | **Woran** der Mod etwas erkennt: Chat-, Sidebar-, Nametag-, Titel- und Item-Texte (Kürzel S1…S40) mit Beleg |
| `docs/BLAZE-MECHANIKEN.md` | Spielfakten: HP, Phasen, Fähigkeiten, Dolche, Drops, Minibosses |
| `docs/REFERENZ-MODS.md` | Andere Mods als Nachschlagewerk: wo welches Problem schon gelöst ist, bestätigte 26.2-APIs, Lizenzen |

## Über den Nutzer
- Azubi Fachinformatiker für Systemintegration, spielt Hypixel SkyBlock auf **Minecraft Java 26.2**.
- Kommunikation auf **Deutsch**, kurz und praktisch.
- Er testet im Spiel und liefert Dumps (`/blazeutils dump`) – bei Unklarheiten ihn fragen statt raten.

## Sprache im Projekt
- Spieler-Texte (Menü, HUD, Chat-Meldungen): **Deutsch**; SkyBlock-Fachbegriffe bleiben englisch (Attunement, Fire Pillar, Slayer Quest, Bazaar …).
- Code, Klassen, Variablen: Englisch. Kommentare und Doku: Deutsch.

## Technik
| Was | Version | Beleg |
|---|---|---|
| Minecraft | **26.2** | – |
| Java | **25** | Pflicht seit MC 26.1 |
| Fabric Loader | 0.20.1 | so in Kaiser's Slayers (26.2) |
| Fabric Loom | 1.19-SNAPSHOT, Plugin-ID **`net.fabricmc.fabric-loom`** | Kaiser's Slayers, Fabric-Template |
| Fabric API | 0.161.2+26.2 (neueste für 26.2, Stand 14.12.2026) | Fabric-API-Git-Tags |
| Gradle | 9.8.2 (Wrapper) | Kaiser's Slayers, Fabric-Template |

**Projekt:** liegt bereits vor (Gradle-Wrapper 9.8.2, `build.gradle`, `fabric.mod.json`, Mod-ID `blazeutils`, `"environment": "client"`).

**MC 26.x ist nicht mehr obfuskiert:**
- Keine `mappings`-Zeile, keine Yarn-Namen – alles heißt wie bei Mojang (`Minecraft`, `LocalPlayer`, `Component`, `ArmorStand` …).
- `implementation` statt `modImplementation`, `jar` statt `remapJar`.
- Mods für 1.21.x oder älter funktionieren nicht, nicht mal als compileOnly.
- Die HUD-Zeichenklasse heißt **`GuiGraphicsExtractor`** (nicht `GuiGraphics`), Ressourcen-IDs heißen **`Identifier`** (nicht `ResourceLocation`).
- Farben in `graphics.text(...)`/`fill(...)` sind ARGB → **Alpha `0xFF…` nicht vergessen**, sonst unsichtbar.

**Bestätigte APIs und Code-Stellen:** siehe `docs/REFERENZ-MODS.md` → „Bestätigte 26.2-APIs“ und „Wo genau nachschauen“. Bei Zweifeln: NoFrills oder Kaiser's Slayers klonen (beide 26.2) bzw. `./gradlew genSources` und im Minecraft-Code nachsehen.

**Abhängigkeiten:** Nur Fabric API. Kein Kotlin, keine Config-Bibliothek (Menü ist selbst gebaut, Vorbild KS). Gson ist in Minecraft enthalten. JUnit 5 für Tests.

**Wichtig – Nutzerwunsch:** Alles muss im **GUI** einstellbar sein (Taste I bzw. `/blazeutils` öffnet das Menü). Befehle sind nur Zusatz. Jedes neue Feature bekommt seinen Schalter/seine Optionen in `gui/SettingsScreen`.

## Hypixel-Regeln (hart, nicht verhandelbar)
Grundlage: Hypixel-Seite „Allowed Modifications“. Erlaubt sind dort nur Performance-, Optik-, kosmetische HUD- und Helligkeits-Mods; alles, was nicht klar hineinpasst, gilt offiziell als nicht erlaubt. SkyBlock-Hilfsmods wie SkyHanni laufen faktisch „auf eigenes Risiko“. Deshalb:
1. **Keine Automatisierung.** Nie Tasten drücken, klicken, Slots wechseln, Items benutzen, Befehle oder Chat senden, Menüs bedienen.
2. **Keine Server-Kommunikation verändern.** Keine eigenen Pakete, nichts abfangen/verzögern/unterdrücken. Mixins nur **lesend** (z. B. Titel mitlesen).
3. **Nichts Unsichtbares zeigen.** Kein ESP, kein Glow/Tracer durch Wände.
4. **Keine Spielmechanik ändern** (Bewegung, Kamera, Blöcke, Vanilla-Aktionen).
5. Erlaubt: Infos, die das Spiel sowieso zeigt (Chat, Sidebar, Tab-Liste, sichtbare Nametags, eigenes Inventar, Titel) anders/größer darstellen, eigene Statistik, lokale Töne.
6. Jedes Feature einzeln abschaltbar; 🟡-Features standardmäßig **aus**; 🔴-Ideen aus `FEATURES.md` nie bauen, auch nicht „zum Testen“.

## Architektur
```
dev.blazeutils
├── BlazeUtilsClient   Einstieg: registriert Events, HUDs, Befehle
├── BlazeUtils         zentrale Objekte (Tracker, Session, Filter, Scan, Config, Records)
├── Messages           eigene Chatzeilen (nur lokal)
├── core/              REINES JAVA, mit JUnit getestet
│   ├── text/          Text (Formatcodes), Numbers (61.2M), Fmt (Anzeigeformate)
│   ├── model/         Attunement, DaggerLine (+ Dolch-Check), Tier
│   ├── parse/         ChatParser, SidebarParser, NameplateParser
│   ├── state/         SlayerTracker (Automat), Run, Session, SpawnEta, Countdown
│   ├── splits/        SplitRecords (PB, Gold, Sum of Best, Live-Delta)
│   ├── chat/          ChatFilter, ChatFilterSettings
│   ├── loot/          DropTable, DropStats, LuckMath
│   └── stats/         Stats
├── mc/                Minecraft lesen: SidebarReader, EntityScanner, ChatHook, DumpWriter, Simulation, ScanState
├── hud/               Theme, Ui, HudRenderer, HeldItem
├── gui/               SettingsScreen (Menü), HudEditorScreen
├── config/            BlazeConfig, ConfigManager (Gson, atomar), RecordStore (runs.json)
└── command/           BlazeCommand (/blazeutils, /bu)
```
**Regeln:**
- Alles, was Text zerlegt, in `parse/` mit Beispielzeilen aus `HYPIXEL-SIGNALS.md` als JUnit-Test (Vorbild KS `ParserTest`).
- Zustandsautomat ohne Minecraft-Code mit simulierter Uhr testen (Vorbild KS `SlayerTrackerTest`).
- Keine ungeprüften Spieltexte hart im Code: Muster mit Standardwert in die Config.
- `§`-Codes entfernen, dann trimmen, dann vergleichen. Chat-Trigger mit `startsWith`/`equals`, nie `contains` (sonst löst Spielerchat sie aus). Spielernamen exakt vergleichen (`Steve2's SLAYER BOSS` ≠ `Steve`).
- Sidebar-Zeilen nach Score sortieren, bevor man „die Zeile danach“ liest.
- Entity-Scans nur bei aktivem Blaze-Quest und höchstens alle 2–5 Ticks.
- Nichts darf crashen: Reader in try/catch, Fehler einmalig loggen; Mixins mit `"defaultRequire": 0`.
- Netzwerk (Preise, Update-Check) nur asynchron, nie im Render-/Tick-Thread warten.

## Arbeitsweise
1. **Build reparieren** (siehe „Stand des Codes“ oben), dann mit `/blazeutils sim 4` testen, dann den Nutzer um einen Dump (`/blazeutils dump` bzw. Menü → Übersicht → Debug-Dump) aus einem echten Kampf bitten.
2. Muster aus dem Dump gegen `HYPIXEL-SIGNALS.md` prüfen, Status auf ✅ setzen, Abweichungen dort eintragen.
3. Meilenstein für Meilenstein; nach jedem Schritt `./gradlew build` inkl. Tests grün.
4. `/blazeutils test` (A5) früh bauen – damit lassen sich HUDs ohne Boss prüfen.
5. Code aus GPL/LGPL-Mods (NoFrills, SkyHanni, Skyblocker) nur lesen, nicht kopieren; aus MIT-Mods (Kaiser's Slayers, BlazeOverlay) nur mit Namensnennung.

## Bauen
- `./gradlew build` (Windows `gradlew.bat build`) → Jar in `build/libs/`, zusammen mit Fabric API (26.2) in den `mods`-Ordner.
- `./gradlew runClient` – Testspiel; Hypixel-Tests macht der Nutzer selbst.
- Ohne lokales JDK 25: auf GitHub pushen, Actions baut die Jar als Artefakt.
