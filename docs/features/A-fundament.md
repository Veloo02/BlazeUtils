# A – Fundament

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`


### A1 · Debug-Dump & Live-Log 🟢 P1
**Warum:** Hypixel ändert Texte. Ohne echte Daten wird geraten.
- `/blazeutils dump` → Datei `config/blazeutils/dumps/dump-<zeit>.txt` mit: Sidebar (roh mit `§`-Codes + bereinigt, in Anzeigereihenfolge), Tab-Liste inkl. Header/Footer, alle Entities mit Namen im Umkreis 20 Blöcke (Typ, Name roh/bereinigt, Position, Abstand, Entity-ID), letzte 200 Chat-Zeilen (Ringpuffer), letzte 20 Titel, Hotbar mit Itemnamen + Lore.
- `/blazeutils log on|off` → schreibt während eines Kampfes jede Nametag-Änderung in der Nähe des eigenen Bosses + jede Chat-Zeile mit Zeitstempel mit.
- `/blazeutils scan` → zeigt im Chat, wie der Mod die Entities um einen herum gerade deutet (wie BO `/blaze scan`).
**Abnahme:** Funktioniert auch außerhalb von SkyBlock ohne Crash; Meldung mit Dateipfad (anklickbar).

### A2 · Slayer-Zustand & Boss-Erkennung 🟢 P1
Das Herz – alle anderen Features lesen nur hieraus.
- **Zustände:** `KEIN_QUEST → SPAWNING → BOSS → (GETÖTET | GESCHEITERT) → …`
- **Quelle Nr. 1 = Sidebar** (S3, S4, S5c, S15): Block ab `Slayer Quest`, nächste Zeile `Inferno Demonlord IV` → Tier; Zeile danach: `(x/y) Combat XP` = Spawning, `Slay the boss!` = Boss, `Boss slain!` = getötet.
- **Chat ergänzt** (S1, S5a/b, S6a/b): genaue Zeitpunkte, Scheitern/Abbruch.
- **Grenzfälle:** Boss stirbt so schnell, dass die Sidebar `Slay the boss!` nie zeigt → fehlende Zwischenzustände nachträglich erzeugen (wie SH). Sidebar-Parsefehler erst nach 3 Fehlversuchen melden. Lobbywechsel/Disconnect → Run verwerfen. Auto-Slayer: neue Quest startet sofort nach dem Kill (S28).
- **Eigener Boss** (S7, S8, S31): Stand `<Spielername>'s SLAYER BOSS` (exakter Namensvergleich, S7-Falle!), im Umkreis ~1×3×1 Blöcke: Timer-Stand (`mm:ss`), Namens-Stand (`Inferno Demonlord … ❤`), der Blaze selbst. Dämonen (S11a/b) und Attunement-Stand (S9) im Umkreis ~3 Blöcke um den jeweiligen Mob.
- Entities nur scannen, wenn ein Blaze-Quest aktiv ist; alle 2–5 Ticks reicht.
**Abnahme:** `/blazeutils state` zeigt Zustand, Tier, Boss gefunden ja/nein, HP; JUnit-Tests für alle Übergänge.

### A3 · Einstellungsmenü 🟢 P1
- `/blazeutils` öffnet ein eigenes Menü (ohne Fremd-Bibliothek, Vorbild KS `KsScreen`/`Option`): Kategorien = Fundament, Kampf, Zeit, Loot, Vorbereitung, Komfort.
- Jede Option mit Beschreibung (Tooltip), Standardwert, „Zurücksetzen“-Knopf; Farben mit Farbwähler und Standard.
- Suchfeld (wie SH/FoxxzSky).
- Gespeichert in `config/blazeutils.json`; alle Erkennungsmuster (Regex) dort überschreibbar, mit Knopf „Muster auf Standard“.
- Optional: Mod-Menu-Eintrag, falls es Mod Menu für 26.2 gibt.

### A4 · HUD-System & HUD-Editor 🟢 P1
- Jedes Panel ist ein eigenes Element mit Position (relativ zur Bildschirmgröße), Skalierung, Hintergrund-Deckkraft.
- `/blazeutils hud` (bzw. Knopf im Menü): Panels per Maus verschieben, Mausrad = Größe, Rechtsklick = an/aus. Während des Editors zeigen alle Panels Beispieldaten.
- Panels werden nur gezeichnet, wenn kein Menü offen ist (außer im Editor).

### A5 · Demo-Modus 🟢 P2
`/blazeutils test` zeigt alle HUDs 10 Sekunden lang mit Beispieldaten (ein T4-Kampf in Phase 2, Pillar 3 s, Attunement AURIC 5). Dient zum Ausprobieren ohne Boss und für automatische Screenshot-Tests (Vorbild KS Game-Tests).

---

## Weitere Features

### A6 · Profil-Erkennung 🟢 P2
- Statistiken, PBs und Drops getrennt pro SkyBlock-Profil (z. B. „Banana“ / „Coop“).
- Quelle: Chat beim Profilwechsel bzw. Tab-Liste (Signal S43 ❓ – per Dump klären). Fallback: ein gemeinsames Profil „Standard“.
- Umschaltbar: „Statistik pro Profil trennen“ (Standard an).

### A7 · SkyBlock- & Insel-Erkennung 🟢 P1
- Mod nur aktiv auf Hypixel (Serveradresse endet auf `hypixel.net`) **und** in SkyBlock (Sidebar-Titel enthält `SKYBLOCK`).
- Gebiet aus Sidebar-Zeile `⏣ …` (S30), Insel optional aus der Tab-Liste (`Area: Crimson Isle` ❓).
- Alle Entity-Scans/Panels aus, solange nicht in SkyBlock → keine Last und keine Fehlalarme.

### A8 · Lobby-Wechsel-Erkennung 🟢 P1
- Die Sidebar zeigt eine Server-Kennung (z. B. `12/14/26 m42AB`). Ändert sie sich oder kommt ein neuer Login → laufender Boss gilt als verloren, Run wird als „abgebrochen (Lobbywechsel)“ gespeichert, nicht als Fail.
- Grenzfall: Quest läuft weiter (Spawnphase) → Run nicht verwerfen, nur Boss-Zustand zurücksetzen.

### A9 · Signal-Bus 🟢 P1
- Zentraler Verteiler: `ChatSignal`, `SidebarSnapshot`, `NametagSeen/Changed/Removed`, `TitleSignal`, `InventorySnapshot`, `TickSignal`, `ActionbarSignal`.
- Jedes Feature abonniert Signale, statt selbst Chat oder Entities zu lesen → eine Stelle zum Testen, Loggen und Simulieren (R3).
- Jedes Signal trägt Zeitstempel (monotone Uhr, A20) und Tick-Nummer.

### A10 · Muster-Updates aus dem Netz 🟢 P3 (Standard aus)
- Optional: `patterns.json` aus dem eigenen GitHub-Repo laden (raw-Link, versioniert, mit Prüfsumme). Lokale Overrides in der Config haben Vorrang.
- So lassen sich Hypixel-Textänderungen ohne neue Mod-Version beheben (wie SkyHannis Repo-Patterns).

### A11 · Config-Migration 🟢 P1
- Jede Datei hat `schemaVersion`. Beim Laden: Migrationsschritte nacheinander, vorher Backup `*.bak`.
- Unbekannte Felder bleiben erhalten (vorwärtskompatibel), kaputte Datei → Backup laden + Toast.

### A12 · Rotierende Backups 🟢 P2
- Beim Spielstart Kopie von `runs.json`, `drops.json`, `blazeutils.json` nach `config/blazeutils/backups/<datum>/`, die letzten 7 behalten.
- `/blazeutils backup` erstellt sofort eines, `/blazeutils restore <datum>` stellt wieder her (mit Bestätigung).

### A13 · Hilfe-Befehl 🟢 P2
- `/blazeutils help` listet alle Befehle gruppiert; Klick auf einen Befehl schreibt ihn ins Chatfeld (nur BlazeUtils-Befehle, die lokal laufen).
- `/blazeutils help <befehl>` zeigt Details und Beispiele.

### A14 · Kurzbefehl 🟢 P3
- `/bu` als Alias für `/blazeutils` (abschaltbar, falls ein anderer Mod `/bu` nutzt).

### A15 · Erst-Start-Assistent 🟢 P2
- Drei Seiten im Obsidian-Design: (1) Willkommen + kurzer Regel-Hinweis „nur Anzeige, keine Automatisierung“, (2) Layout wählen (Standard/Minimal/Alles, Vorschau), (3) Chat-Filter an/aus + Sprache.
- Später über `/blazeutils setup` erneut aufrufbar.

### A16 · Einstellungs-Profile 🟢 P2
- Vorlagen: **Minimal** (Attunement, Pillar, Phase), **Standard**, **Alles**, **Carry** (J-Funktionen), **Streamer** (große Splits).
- Eigene Profile speichern/laden/umbenennen; Wechsel per Befehl `/blazeutils profile <name>`.

### A17 · Einstellungen teilen 🟢 P3
- Export als Text (Base64-JSON) in die Zwischenablage, Import per Einfügen – zum Teilen mit Freunden. Vor dem Import Vorschau der Änderungen.

### A18 · Mehrsprachigkeit 🟢 P2
- Alle Texte über Sprachdateien `assets/blazeutils/lang/de_de.json` und `en_us.json`. Standard: Minecraft-Spracheinstellung, überschreibbar.
- Fachbegriffe (Attunement, Fire Pillar …) bleiben in beiden Sprachen englisch.

### A19 · Spieler-Identität 🟢 P1
- Eigener Name + UUID aus der Session; wird für S7 (`<Name>'s SLAYER BOSS`) und Carry-Erkennung benutzt. Exakter Vergleich, Groß-/Kleinschreibung beachten wie Hypixel.

### A20 · Zeitbasis 🟢 P1
- Alle Dauer-Messungen mit monotoner Uhr (`System.nanoTime`), Datum/Uhrzeit nur für Anzeige/Speicherung.
- Paralleler Client-Tick-Zähler und Weltzeit (vom Server gesetzt, nur gelesen) für Lag-Erkennung (C16).
