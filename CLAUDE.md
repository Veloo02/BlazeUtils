# BlazeUtils – Anweisungen für Claude Code

Ein clientseitiger Fabric-Mod für **Hypixel SkyBlock**, komplett auf den **Blaze Slayer (Inferno Demonlord)** ausgelegt.

## Stand des Codes (14.12.2026, Nacht) – ZUERST LESEN
- **Build grün gegen echtes MC 26.2** (Fabric Loader 0.20.1, Fabric API 0.161.2+26.2), **281 JUnit-Tests grün**.
- 26.2-Abweichungen, die schon korrigiert sind: `mc.options.hideGui` → `mc.gui.hud.isHidden()`, `mc.screen` → `mc.gui.screen()`, Fabric `Screens.getButtons` → `Screens.getWidgets`. Weitere Namen bei Bedarf per `javap` im Loom-Cache nachsehen (`~/.gradle/caches/fabric-loom/minecraftMaven/.../minecraft-merged-deobf-26.2.jar`).
- **Im Spiel noch nicht getestet** – Nutzer testet mit `/blazeutils sim 4` und `/blazeutils test` (Checkliste in UEBERGABE.md Schritt 2).
- Preis-IDs für Bücher/Runen (`PriceService.ID_OVERRIDES`) weiter ❓.

**Danach testen ohne Hypixel:** `./gradlew runClient` → Einzelspielerwelt → Taste **I** (Menü) → Einstellungen › HUD → „Kampf simulieren“ oder `/blazeutils sim 4`. Die Simulation füttert alle Anzeigen mit einem künstlichen Kampf (inkl. Miniboss, Rare Drop, Level-Zeile).

**Schon umgesetzt:** Liste mit Kürzeln in `docs/UMGESETZT.md`. Vor einem neuen Feature dort nach dem Kürzel suchen; fertige Features dort ergänzen, nicht hier.

**Regeln aus bisherigen Umbauten (gelten weiter):**
- **Menü:** 6 Seiten links (Kampf, Spawn, Chat, Statistik, Einstellungen, Extras), Unter-Tabs oben, Seltenes unter „Mehr …“. Inhalte kommen aus `legacy(OLD_…)`, die Seitenstruktur steht in `items(page, tab)` mit `pick`/`section`/`moreAfter`/`folds`. Neue Schalter in die passende `legacy`-Liste UND ggf. per `pick` in `items(page, tab)` einhängen (sonst unsichtbar!), prüfen mit `python3 tools/check_menu.py`. Nutzer will das Menü **nicht weiter umbauen**.
- **Alle HUD-Panels standardmäßig aus** (`BlazeConfig.panelsOff`). Profil „Standard“ = `Profiles.RECOMMENDED`.
- **Simulierte Runs (`Run.simulated`) zählen nirgends** (`BlazeUtils.finishRun` wird für sie übersprungen). Q6-Webhook nie während der Simulation.
- Töne: Logik in `core/sound/SoundBoard`, Abspielen in `mc/Sounds`. Farben: `gui/ColorPickerScreen`, `core/color/ColorMath`, `Theme.PRESETS`. Actionbar wird in `ChatHook` gelesen (nie gefiltert) → `BlazeUtils.onActionBar`.
- **Bewusst offen:** A9 (Signal-Bus – größerer Umbau, erst mit Nutzer absprechen), D10 (Sack-Meldungen – braucht Dump)
Alles andere aus FEATURES.md ist offen – Reihenfolge laut Meilensteinen.

**Tests:** `src/test/java/dev/blazeutils/core/**` (JUnit 5, 281 Tests).

**Ungeprüft im Spiel (❓) – mit `/blazeutils dump` klären:**
- Carry-Kill-Erkennung (fremder Boss-Tag 0❤ oder Verschwinden bei < 5 % HP)
- Todeszeile `☠ You …` (C26), Sack-Zeile `[Sacks] …`, Level-Zeile `Blaze Slayer LVL 8 - Next LVL in … XP!` (L1)
- Level-Schwellen in `core/goals/SlayerLevel` (wie Wolf/Enderman angenommen)
- Zeitlimit-Erkennung bei FAILED (Timer-Tag ≤ 3 s beim Ende)
- Miniboss-Namensschild mit HP (S20c, H5)
- F7: Klick auf `[Rückgängig]`/`[Details]` führt `/blazeutils …` aus – prüfen, dass Fabric den Client-Befehl abfängt (sonst landet er harmlos als unbekannter Befehl beim Server)
- B24: Säule „zerstört“ vs. „explodiert“ wird aus der Restzeit beim Verschwinden geschlossen (≤ 1 s = explodiert)

Neue Logik immer zuerst in `core/` mit Test, dann anbinden, dann Schalter im GUI.

| Datei | Inhalt |
|---|---|
| `FEATURES.md` | **Was** gebaut wird: alle Features mit Priorität, Ampel, Abnahmekriterien, Meilensteinen |
| `docs/HYPIXEL-SIGNALS.md` | **Woran** der Mod etwas erkennt: Chat-, Sidebar-, Nametag-, Titel- und Item-Texte (Kürzel S1…S40) mit Beleg |
| `docs/BLAZE-MECHANIKEN.md` | Spielfakten: HP, Phasen, Fähigkeiten, Dolche, Drops, Minibosses |
| `docs/REFERENZ-MODS.md` | Andere Mods als Nachschlagewerk: wo welches Problem schon gelöst ist, bestätigte 26.2-APIs, Lizenzen |

## Über den Nutzer
- **Nach jedem Update den Download-Link nennen** (Nutzerwunsch): https://github.com/Veloo02/BlazeUtils/raw/main/download/blazeutils.jar – Jar vorher nach `download/blazeutils.jar` kopieren (alte `blazeutils-0.1.0.jar` vorerst mit aktualisieren, alter Link) und pushen. Zusätzlich Link mit Commit-Hash statt `main` nennen (GitHub-Cache liefert sonst kurz die alte Datei). Version in `gradle.properties` bei jedem Update erhöhen – Nutzer sieht sie in der Start-Meldung.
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
│   ├── stats/         Stats, Dashboard, DaggerDiscipline, …
│   ├── perf/          ScanBudget (P1), SignalWatch (P8), SignalLog (R1)
│   └── rules/         FeatureRules (N15), ModCompat (P7)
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
