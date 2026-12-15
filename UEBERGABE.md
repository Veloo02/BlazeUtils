# Übergabe an Claude Code

Diese Datei ist der Startpunkt für Claude Code. Sie sagt, **was schon da ist**, **was als Nächstes zu tun ist** und **wie man prüft, dass es funktioniert**. Ausführliche Regeln stehen in `CLAUDE.md` (liest Claude Code automatisch), alle Features in `FEATURES.md`.

---

## 1 · So startest du (für den Nutzer)
> Stand 14.12.2026 Nacht: Schritt 1 erledigt, viele Features aus Schritt 4 dazu. Als Nächstes: Schritt 2 (im Spiel testen).

1. Repo klonen (`git clone https://github.com/Veloo02/BlazeUtils`). Das Gradle-Projekt liegt direkt im Repo-Ordner.
2. **JDK 25** installieren (z. B. Temurin 25), falls noch nicht vorhanden.
3. Im Ordner Claude Code starten und diese Nachricht schicken:

> Lies UEBERGABE.md und CLAUDE.md. Arbeite die Schritte in UEBERGABE.md Abschnitt 3 der Reihe nach ab. Fang mit Schritt 1 an (Build reparieren) und sag mir Bescheid, wenn ich im Spiel etwas testen soll.

---

## 2 · Was schon da ist

| Teil | Stand | Geprüft? |
|---|---|---|
| Doku: Features (284), Signale, Mechaniken, Design, Referenz-Mods | fertig | Quellen in den Dateien |
| Mockups `docs/mockups/` (HUD v1 + v2, Menü Chat-Filter, Menü Drops, HUD-Editor) | fertig | – |
| `core/` – Logik ohne Minecraft | fertig | **109 JUnit-Tests grün** (Gradle) |
| Minecraft-Schicht (HUD, Menü, HUD-Editor, Assistent, Chat-Hook, Scanner, Tooltips, Pausenmenü-Knopf, Dump, Simulation, Befehle, Config) | geschrieben | **Build gegen echtes MC 26.2 grün** – im Spiel noch nicht getestet |
| Gradle-Projekt, Wrapper, CI (GitHub Actions) | fertig | Versionen identisch mit Kaiser's Slayers (läuft auf 26.2) |

Rund **155 Features** sind umgesetzt – Liste in `CLAUDE.md` → „Schon umgesetzte Features“.

**Wünsche des Nutzers, die gelten:**
- Alles über ein **GUI** einstellbar (Taste **I**, Knopf im Esc-Menü oder `/blazeutils`), Befehle nur zusätzlich.
- **Jedes HUD-Element** verschiebbar, skalierbar, an/aus schaltbar und anpassbar (Farbe, Schatten, Hintergrund, Anker) – im HUD-Editor.
- Design **ultra-minimal, schwarz, Minecraft-Schrift**, keine Kästen (`docs/DESIGN.md` Abschnitt 0).
- **Chat-Filter**: Slayer-Großbuchstaben-Meldungen weg, Drops nur RNG/Selten (z. B. High Class Archfiend Dice), Schalter pro Drop + „Alle an/aus“.
- **Fire-Pillar-Anzeige standardmäßig aus.**
- Keine Automatisierung, nichts, was Hypixel-Regeln verletzt.

---

## 3 · Aufgaben für Claude Code (in dieser Reihenfolge)

### Schritt 1 – Build reparieren ✅ (erledigt, siehe Offene Punkte)
- `gradlew.bat build` (Windows) bzw. `./gradlew build`.
- Kompilierfehler der Minecraft-Schicht beheben. Die wahrscheinlichsten Stellen stehen in `CLAUDE.md` → „Stand des Codes“ (Tabelle). Richtige Namen im Minecraft-Quellcode (`./gradlew genSources`) oder in Kaiser's Slayers / NoFrills (beide 26.2, siehe `docs/REFERENZ-MODS.md`) nachsehen.
- Gibt es eine API in 26.2 nicht (z. B. Pausenmenü-Knopf, Taskleisten-Blinken): Aufruf auskommentieren, Feature bleibt hinter seinem Schalter, hier unten unter „Offene Punkte“ eintragen. Nicht den ganzen Build daran hängen lassen.
- **Fertig, wenn:** Build grün, alle Tests grün (jetzt 109), Jar in `build/libs/`.

### Schritt 2 – Im Einzelspieler testen (ohne Hypixel)
`gradlew.bat runClient` → Welt erstellen → Taste **I** → Oberfläche → „Kampf simulieren (T4, 4× schnell)“ (oder `/blazeutils sim 4`).

Checkliste:
- [ ] Splits oben links laufen; Taste „Splits: Vergleich wechseln“ schaltet PB → SoB → Ø10; Layout im Menü (Detail/Kompakt/Mini)
- [ ] Boss-Zeile oben Mitte: HP, Phase, Ghost, darunter **DPS · Kill ~0:44 · Trefferquote**
- [ ] Attunement unter dem Fadenkreuz wechselt; mit B17 an: vier Striche ums Fadenkreuz
- [ ] Spawnphase: Fortschritt, „1× Miniboss“, rote Checkliste (fehlender Dolch, Smoldering)
- [ ] „DÄMONEN“-Banner, Dämonen-Panel
- [ ] Session unten rechts: Bosse, pro Stunde (Trendpfeil erst ab 40 min), LVL-Zeile nach dem Kill, Session-Ziel (im Menü auf z. B. 10 stellen)
- [ ] Nach dem Kill: Chatzeile mit Zeit, Rare-Drop-Feier
- [ ] Menü → Carry: Kunde anlegen (Namensfeld anklicken, tippen), +1/−1, Quittung kopieren → Carry-Element erscheint
- [ ] Menü → Oberfläche: „Warnung testen“, „Rare-Drop-Feier testen“, Farbpaletten
- [ ] Esc-Menü: Knopf „BlazeUtils“ oben links
- [ ] Tooltip eines Items mit Blaze-Drop-Namen (z. B. umbenannter Gegenstand „Magma Arrows“ per Amboss) zeigt Wert/Chance
- [ ] HUD-Editor (Taste oder Menü → Oberfläche → HUD bearbeiten): jedes Element ziehen, Mausrad, Rechtsklick, Liste rechts (an/aus), Eigenschaften
- [ ] Alle Menüseiten durchklicken, Suche ausprobieren, Einstellungen bleiben nach Neustart (`config/blazeutils.json`)
- Screenshots mit `docs/mockups/hud-kampf-v2.png` vergleichen; Abweichungen ans Design anpassen.
- [ ] Beim allerersten Start: Einrichtungs-Assistent (3 Seiten, Layout-Vorschau auf Seite 2)
- [ ] `/bu test`: alle Anzeigen 10 s mit Beispieldaten (auch Miniboss, Zeitleiste, Signal-Monitor falls an)
- [ ] Boss-Panel: dünne Zeitleiste unten (Dämonen violett, Phasengrenze weiß, Fire Pits rot)
- [ ] Spawnphase der Simulation (T3/T4): Miniboss-Panel „Burningsoul Demon“ mit HP-Balken
- [ ] Splits: unter der Gesamtzeit „PB Kill … · Spawn …“
- [ ] Nach dem Kill: „falsche Treffer: X (Ø Y)“ im Chat; Runs-Seite → Run aufklappen → Zeitleiste
- [ ] Menü: grüner Punkt vor jedem Feature-Schalter, Maus drüber → „Erlaubt: …“ unten
- [ ] Menü → Oberfläche: Profil wechseln (Minimal/Alles/…), Fokus-Modus; Taste „Fokus-Modus“ unter Steuerung
- [ ] Menü → Übersicht: Schnellschalter, Statistik (alle Runs)
- [ ] Boss-Panel in der Simulation: „ᛤ 17s · Dämonen …“ (Poison-Timer B9)
- [ ] Session unten rechts: Zeile „RNG High Class … 61 % ~158“ (D4); Statistik › Profit: RNG-Meter, Verkaufsplan (K15), Inventarwert
- [ ] Einen Mob anschauen (Ziel-Anzeige B19 im HUD an): Name, HP-Balken, Attunement rechts neben dem Fadenkreuz
- [ ] Einstellungen › HUD › Farben: Farbwähler öffnen, Akzent ändern → HUD ändert sich sofort
- [ ] Menü → Regeln & Hilfe: Muster-Tester (Zeile mit Strg+V einfügen), Signal-Monitor an → Liste oben rechts
- [ ] `/bu help`, `/bu share` (Zwischenablage), `/bu regex NICE! SLAYER BOSS SLAIN!`, `/bu profile minimal`
- [ ] Menü → Splits & Session: „Alles exportieren“ → Datei in `config/blazeutils/export/`
- [ ] Menü → Splits & Session → Ziele: Ziel zusammenstellen (Art/Tier/Wert), hinzufügen, Fortschritt sichtbar; nach `/bu sim 4` evtl. „ZIEL ERREICHT“
- [ ] „Session zurücksetzen“ (2× klicken) → Chatzeile mit **[Rückgängig]** anklicken → Session wieder da (auch `/bu undo`)
- [ ] Nach dem simulierten Kill: Chatzeile hat **[Details]** (öffnet Runs-Seite) und **[Teilen]** (Zwischenablage)
- [ ] 2 min nicht bewegen → Session-Element zeigt „PAUSE“, Uhr steht (AFK-Zeit im Menü einstellbar)
- [ ] Oberfläche: Layout-Vorlage durchschalten (Standard/Zentriert/Streamer/Minimal), Großschrift an/aus
- [ ] Kampf → „Boss-Kompaktzeile“ an → eine Zeile oben Mitte
- [ ] Chat-Filter-Seite: Vorschau „✔ sichtbar / ✖ ausgeblendet“ ändert sich sofort mit den Schaltern
- [ ] Übersicht: „Seit Installation“ und „Säulen“, Button „Diagnose kopieren“ (auch `/bu diag`)
- [ ] Regeln & Hilfe → Training: Attunement-Trainer (1/2, R, Leertaste), Ergebnis + Rekord; „Letzte Warnungen“ nach einem Sim-Kampf
- [ ] Splits & Session → Ziele: Wochen-Aufgaben sichtbar (ab 10 T4-Kills mit Zeit-/Treffer-Aufgabe)
- [ ] Splits & Session → Sessions: „Session zurücksetzen“ zeigt eine Abschlusskarte im Chat und legt sie ins Archiv; Vergleich Jetzt/Letzte/Beste
- [ ] Spawnphase (Sim): Zeile „25% … 50% …“ und ggf. „◆ Miniboss möglich“ im Spawn-Panel
- [ ] Kampf → Statuszeile an → unten links eine Zeile; Oberfläche → Untertitel an → „♪ Warnung“ bei Tönen
- [ ] Runs: Tier wählen → Top 10; Run aufklappen → „vs PB“; Notiz speichern (auch `/bu note …`)
- [ ] Drops im Chat: Chance-Rechner; `/bu chance 100 High Class Archfiend Dice`
- [ ] Splits & Session: „PB-Splits für LiveSplit exportieren“ → .lss in export/
- [ ] Regeln & Hilfe: Mechanik-Lexikon mit Tier-Filter; Splits & Session: XP-Rechner unter „Slayer-Level“ (erst nach Level-Zeile)
- [ ] Kampf → Kampf-Helfer: Attunement-Ring (B16), Treffer-Feedback „−1“/„✖“ (B18), Dämonen-Balken „Boss zurück ~0:12“ (B21) in der Sim
- [ ] Säule (Sim): bei zu wenig Zeit „SÄULE NICHT ZU SCHAFFEN“ (B25); Countdown-Ticken (I11, Standard aus) in den letzten 3 s
- [ ] Erstkontakt-Tipps (M5) einmalig im Chat; Regeln & Hilfe → Glossar + „Erstkontakt-Tipps zurücksetzen“
- [ ] Runs: Setup-Tag setzen (auch `/bu tag Phoenix`, `/bu tag aus`), Tier wählen → „Setups“ ab 3 Runs je Tag
- [ ] Übersicht: Drop-Chronik und Jahresrückblick 2026
- [ ] Spawnphase: „17 Kills · ~26 bis Boss“ (H2), Mini-Balken XP/min ↑↓ (H7); Spawn-Kompaktbalken (H14) → dünner Balken über der Hotbar
- [ ] Carry: Einnahmen, Preisrechner mit Rabatt + „Angebot kopieren“, Kunden-Notiz (auch im Carry-Panel), „Kill-Protokoll kopieren“
- [ ] Vorbereitung: eigene Checkliste (Punkte hinzufügen, abhaken, Reset täglich/pro Session)
- [ ] Profit: Shard-Tracker; Regeln & Hilfe: Performance-Overlay (R8) → µs-Werte oben links
- [ ] Splits & Session: Zielzeit je Tier (Klick = PB − 3 %), Reaktionszeiten nach ein paar Runs; Boss-Panel „· Aura 575/s“
- [ ] Runs: Run aufklappen → „DPS ▂▄▆│▃▅“; Profit: Profit-Verlauf, Verbrauchskosten, Preis-Alarm anlegen/entfernen, Tooltip mit „▲ x % (24 h)“ (erst nach 12 h Verlauf)
- [ ] Regeln & Hilfe → Säulen-Trainer (Klicks auf die Säule), Neuling-Modus-Zeile über dem Attunement; `/bu wiki inferno demonlord` → [Öffnen] fragt vor dem Browser
- [ ] `/bu report` (oder Splits & Session → „HTML-Bericht erstellen“) → [Öffnen] im Chat zeigt die Seite im Browser
- [ ] Oberfläche: „Hoher Kontrast“ → deckende Panels mit Rahmen; Kampf: Rand-Puls (Standard aus), Ton je Attunement (Standard aus)
- [ ] Vorbereitung: freie Plätze / Poison erscheinen rot in der Spawn-Checkliste; Purse-Zeile „reicht für T4 7×“
- [ ] Nacht 15.12.: Boss-Panel „Dämonen bei 100M (4s)“ (B41, mit Poison daneben „Dämonen in 4s“); Runs → Tier wählen → „Kill-Zeiten“-Balken + Median (C33) und „Falsche Treffer“-Verlauf (C34); Profit → RNG-Zeile „≈ 3,2 h“ (ab 3 Kills in der Session); Verkaufs-Erinnerung (K19) mit Blaze-Loot über 20M im Inventar; Spawn › Mehr Vorbereitung: Eintrag „Pyrochaos | Smoldering“ → Checkliste zeigt „… ohne „Smoldering““ (E6); Kampf › Boss-Panel: „Poison-Erinnerung“ (Standard aus); Extras › Tier-Guide; Farbwähler zeigt „Kontrast x:1“; Einstellungen › Allgemein › Discord: Webhook eintragen → „Testnachricht senden“ (im Container nicht testbar)
- [ ] Nacht 15.12. (später): `/blazeutils price archfiend` (Preis, Angebot, Trend; ohne Angabe → Hinweis); Statistik › Profit › „Loot dieser Session“: „Profit-Anteile je Drop“ (K21, braucht geladene Preise); Runs → Tier wählen → Zeile „Konstanz: ±… s“ (C36, ab 5 Kills); Profil „Alles“ lässt Boss-Kompaktzeile, Spawn-Kompaktbalken und Discord aus
- **Hinweis:** Das HUD zeigt sich nur auf SkyBlock, während der Simulation oder im Demo-Modus.

### Entscheidungen des Nutzers (15.12. morgens)
- **Pause** bis der Nutzer auf Hypixel getestet hat (ab ca. 18 Uhr). Bis dahin nichts am Mod ändern.
- **G8 (Chat stapeln) und G7/G9 (Zeilen kürzen) gewünscht** – einzeln abschaltbar, Standard aus. Erst nach der Pause bauen.
- **G14 (Boss-Ruhe) nicht gewünscht.**
- **A9 (Signal-Bus) erst nach einem echten Dump.**
- **Alte Simulations-Runs automatisch entfernen:** beim Start erkennen (verdächtig gleichmäßige Runs aus alten Versionen), vorher Backup, PBs neu berechnen. Erst nach der Pause bauen.

### Schritt 3 – Echte Daten vom Nutzer
- Nutzer bitten: auf Hypixel einen Blaze-Boss machen und währenddessen Menü → Übersicht → „Debug-Dump speichern“ (oder `/blazeutils dump`). Datei liegt in `config/blazeutils/dumps/`.
- Mit dem Dump die ❓-Signale in `docs/HYPIXEL-SIGNALS.md` prüfen, Muster korrigieren, Status auf ✅ setzen, JUnit-Tests mit den echten Zeilen ergänzen.
- Besonders prüfen: Besitzer-Tag `Name's SLAYER BOSS`, Boss-HP-Tag, Attunement-Tag (`ASHEN ♨8`), Dämonen-Tags, Zeitlimit-Tag, Drop-Zeilen, Sidebar-Zeilen (Emoji-Reste?).
- Neu dazugekommen und ungeprüft: Todeszeile `☠ You …`, `[Sacks] …`, Level-Zeile `Blaze Slayer LVL …`, Carry-Erkennung (Dump neben dem Boss eines Mitspielers), Level-Schwellen.

### Schritt 4 – Restliche Meilensteine
- Weiter nach `FEATURES.md` → Meilensteine. Bereits umgesetzt: siehe `CLAUDE.md`.
- Gute nächste Kandidaten: P1/P2 (Scan-Budget, Sidebar-Cache), P8–P10 (Robustheit, Netzwerk, Aufräumen), D10 (Sack-Meldungen auswerten → exakte Derelict Ashe), A15 (Erst-Start-Assistent), B35 (Kampf-Zeitleiste), H5 (Miniboss-Panel), J8 (mehrere Carry-Bosse parallel), N15 („Warum erlaubt?“ pro Schalter), Q1 (Export/Import), R1/R2 (Signal-Monitor, Muster-Tester).
- Für jedes neue Feature: Logik zuerst in `core/` mit Test, dann Anbindung, dann Schalter im GUI (`SettingsScreen`) und – falls es ein HUD-Element ist – Eintrag in `BlazeConfig.HUD_ELEMENTS` + Fall in `HudRenderer`, damit es im Editor verschiebbar ist.

### Schritt 5 – Veröffentlichen (optional)
- Auf GitHub pushen; die Action `.github/workflows/build.yml` baut die Jar. Release per Tag.

---

## 4 · Wichtige Dateien

| Datei | Wofür |
|---|---|
| `src/main/java/dev/blazeutils/BlazeUtilsClient.java` | Einstieg: Events, Tasten, Tick (Sidebar, Scanner, Lag, Kampf-Tick) |
| `BlazeUtils.java` | zentrale Objekte, Run-Auswertung nach dem Kill (PB, Coach, Erfolge, Level), Warnungen, `combatTick()` (DPS, Prognose, Trefferquote, Wenig Leben, Inventar voll) |
| `mc/ChatHook.java` | jede Chatzeile: erst Signal, dann Filter (ALLOW_GAME) |
| `mc/EntityScanner.java` | eigener Boss, Attunement, Dämonen, Pillar, Zeitlimit, Carry-Bosse |
| `mc/SidebarReader.java` | Sidebar in Anzeigereihenfolge |
| `mc/Tooltips.java`, `mc/PauseMenuButton.java`, `mc/WindowAttention.java`, `mc/Sounds.java` | Tooltip, Esc-Menü-Knopf, Taskleiste, Töne |
| `mc/Simulation.java` | künstlicher Kampf zum Testen |
| `hud/HudRenderer.java` | alle HUD-Elemente (Minimal-Stil), Bounds für den Editor |
| `hud/Checklist.java` | Hotbar-Checkliste der Spawnphase |
| `gui/SettingsScreen.java` | Einstellungsmenü (alle Schalter, Carry, Runs, Auswertungen, Textfelder) |
| `gui/HudEditorScreen.java` | Elemente verschieben/an-aus/anpassen |
| `config/BlazeConfig.java` | alle Einstellungen + Liste der HUD-Elemente + Standardwerte |
| `config/ConfigManager.java` | Laden/Speichern, Ergänzen neuer Einstellungen nach Updates |
| `config/RecordStore.java` | PBs, Run-Verlauf, Erfolge, Level, Backups |
| `core/**` | getestete Logik |

## 5 · Gespeicherte Dateien im Spielordner
`config/blazeutils.json` (Einstellungen) · `config/blazeutils/runs.json` (PBs, Verlauf) · `config/blazeutils/carry.json` (Carry-Kunden) · `config/blazeutils/backups/` (7 Tage) · `config/blazeutils/dumps/` · `config/blazeutils/export/` (CSV)

## 6 · Offene Punkte

- **Simulation zählte früher mit (behoben 15.12.):** Bis zu diesem Stand landeten `/blazeutils sim`-Runs in der echten Historie (PB, Erfolge, All-Time). Wer vorher simuliert hat, sollte unter Statistik › Splits & Session „Bestzeiten zurücksetzen“ prüfen (Sim-Runs: T4, ca. 0:54, Drop „Bundle of Magma Arrows“). Jetzt sind Sim-Runs markiert (`Run.simulated`) und zählen nirgends.
- **Neu im Spiel zu prüfen (15.12.):** E8 Pet-Zeilen (`You summoned your …!`, Autopet) und H10 Actionbar-Combat-XP (`+28.5 Combat (…)`) sind ❓ – mit `/blazeutils dump` bestätigen. Poison-Symbol ᛤ (S39) und RNG-Meter-Zeile (S17) ebenfalls einmal im echten Kampf ansehen. RNG-Ziel-XP stammen aus dem NEU-Repo (Stand 12/2026).
- **HUD auf Hypixel (Nutzer meldet: zeigt nichts):** Erkennung robuster gemacht, Ursache aber unbestätigt. Nutzer soll auf SkyBlock mit aktiver Blaze-Quest Menü › Einstellungen › Diagnose ansehen und `/blazeutils dump` schicken. Wichtig: Kampf-Panels erscheinen nur mit aktiver Blaze-Quest; und seit dem Umbau sind alle Panels standardmäßig aus (Assistent bzw. Einstellungen › HUD).
_(Claude Code trägt hier ein, was beim echten Build nicht ging oder später zu klären ist.)_

**Schritt 1 erledigt (14.12.2026):** Der erste echte Build gegen MC 26.2 ist grün, alle 64 Tests auch, die Jar liegt in `build/libs/`. Gegenüber der Platzhalter-Version wurde nur angepasst:
- `mc.options.hideGui` gibt es in 26.2 nicht mehr. F1 (HUD ausblenden) steckt jetzt in der neuen Klasse `Hud`: `mc.gui.hud.isHidden()` (HudRenderer, 2 Stellen; belegt per `javap` auf `Gui`/`Hud`).
- Fabric `Screens.getButtons` heißt jetzt `Screens.getWidgets` (PauseMenuButton; belegt per `javap` auf fabric-screen-api-v1 5.2.2).
- Alle übrigen Aufrufe aus der Tabelle in CLAUDE.md kompilieren unverändert. Ob sie **zur Laufzeit** das Richtige tun, zeigt erst der Test in Schritt 2.

**Offen:**
- [ ] Schritt 2 (`runClient`) muss auf dem PC des Nutzers laufen, weil der Cloud-Container kein Spielfenster hat.
- [ ] Preis-IDs in `PriceService.ID_OVERRIDES` sind weiter ungeprüft (❓).
- [ ] A9 Signal-Bus: größerer Umbau (alle Leser auf einen zentralen Verteiler) – erst mit dem Nutzer absprechen. R1 nutzt vorerst ein einfaches `SignalLog`.
- [ ] D10 Sack-Meldungen: Hover-Text von `[Sacks] +80 items` noch unbekannt (S46 ❓) – braucht Dump.
- [ ] H5 Miniboss-Namensschild (S20c ❓): angenommen „Name + HP❤“ – mit Dump prüfen.
- [ ] P7: Mod-IDs aus den fabric.mod.json der Projekte (skyhanni, skyblocker, nofrills, kaisers_slayers, blazeslayerhelper).
- [ ] F7: ob ein Klick auf `[Rückgängig]` den Client-Befehl auslöst (Fabric fängt `/blazeutils` ab) – im Spiel prüfen.
- [ ] B24/L11: Säulen- und All-Time-Werte entstehen erst mit neuen Runs; vorhandene Historie füllt die All-Time-Zähler einmalig (ohne Säulen/Kampfzeit).
- [ ] P10: Verlassen von SkyBlock bricht den laufenden Run ab („SkyBlock verlassen“/„Server verlassen“). Kurzes Fehlen der Sidebar (Inselwechsel) zählt nicht.
- [ ] H2 Mob-Zähler: angenommen, dass jeder Anstieg der Sidebar-XP genau ein Kill ist (bei Mehrfach-Kills in einem Tick zählt er zu wenig).
- [ ] B32 „Boss nicht sichtbar“: verlässt sich darauf, dass das Boss-Namensschild sonst durchgehend sichtbar ist – im Spiel prüfen, ob es Fehlalarme gibt.
- [ ] B25 Säulen-Rettung: Tempo = eigene Treffer/s an der aktuellen Säule (Start 2/s) – Schwelle evtl. nachjustieren.
- [ ] G8 (gleiche Chatmeldungen stapeln) bewusst nicht gebaut: dafür müsste der Mod bereits angezeigte Chatzeilen verändern – erst mit dem Nutzer absprechen.
- [ ] E4 „Falsches Gebiet“ nutzt die Gebietsliste aus `SidebarParser.isBlazeArea` – fehlt ein Blaze-Gebiet, kommt ein Fehlalarm.
- [ ] K9: Gummy-Preis über den Namen „Re-heated Gummy Polar Bear“ – falls die Preis-ID anders heißt, in `PriceService.ID_OVERRIDES` ergänzen.
- [ ] Q3/M9: Klick auf [Öffnen] (Datei/URL) – prüfen, dass Minecraft die Rückfrage zeigt und der Browser aufgeht.
- [x] Umbenennung in **BlazeUtils** komplett erledigt: Paket `dev.blazeutils`, Mod-ID `blazeutils`, Befehle `/blazeutils` + `/bu`, Config `config/blazeutils.json` + `config/blazeutils/`. Alte `infernokit`-Einstellungen werden nicht übernommen. Die Mockups in `docs/mockups/` zeigen noch den alten Namen.


## 7 · Lokaler Testlauf ohne Gradle (nur zur Info)
Die Kern-Tests wurden ohne Maven-Zugang mit einem kleinen JUnit-Ersatz ausgeführt. Mit Gradle laufen sie ganz normal über `./gradlew test` – der Ersatz wird nicht gebraucht und liegt nicht im Projekt.

### Erster Hypixel-Test (15.12. abends, Spiel-Log des Nutzers)
- Nutzer hat 160 Mods (SkyHanni, Skyblocker, NoFrills, Odin, NoammAddons …). Symptome: Dolch-Anzeige nur im ersten Drittel, Session zählt keine Bosse/Kill-Zeiten, Mob-Coins falsch, andere Features ohne Wirkung.
- Im Log fehlen „SLAYER QUEST STARTED/COMPLETE!“ (von einer Mod oder unserem Filter ausgeblendet). Echte Zeilen: `SLAYER BOSS! The Inferno Demonlord IV spawned!`, `VERY RARE DROP! (Duplex I) (+140 Magic Find)`, `   RNG Meter - 24,750 Stored XP`, ` ☠ You died.`, `CAUGHT! You cocooned a Smoldering Blaze!` (Cocoon = Fang-Mechanik, nicht der Boss).
- Fixes: ChatHook liest in einer eigenen Fabric-Phase vor allen anderen Mods; Tracker startet einen Run bei „SLAYER BOSS! … spawned!“ und zählt den Kill bei der RNG-Meter-Zeile, falls die Quest-Zeilen fehlen.
- Noch offen (braucht `/blazeutils dump` in Phase 2 und nach dem Kill): Dolch-Anzeige ab Phase 2, Mob-Coins.
- 2. Log (19:35): „T4 abgebrochen (Quest nicht mehr sichtbar)“ 13 s nach dem Spawn – der Slayer-Abschnitt fällt im Kampf aus der (15-Zeilen-)Sidebar (Holiday-Event). Fix: im Bosskampf beendet fehlende Sidebar den Run nicht mehr (nur Chat/RNG-Zeile, sonst nach 4 min), Spawnphase wartet 90 s.
- 3. Log (19:41): wieder Abbruch nach 13 s → Nutzer hatte noch die alte Jar (GitHub-Cache). Ab 0.2.0 steht die Version in der Start-Meldung und im Log („BlazeUtils geladen (0.2.0)“). Kill-Zeit bei RNG-Fallback = letzter Blick auf den Boss mit ≤ 10 % HP (≤ 8 s alt).
