# F – Komfort

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`


### F1 · Themes 🟢 P3
„Inferno“ (Orange/Rot), „Lila“, „Minimal“ (Weiß/Grau) + eigene Farben; Hintergrund-Deckkraft, Schatten, Rahmen.

### F2 · Fokus-Modus ⭐ 🟢 P3
Taste (frei belegbar) oder automatisch im Bosskampf: blendet alle BlazeUtils-Panels außer Attunement, Pillar und Phase aus.

### F3 · Mayor-Badge 🟢 P3
Wenn ein Slayer-XP-Perk aktiv ist (S36, S22): kleines Badge „×1.25“ im Session-Panel und in C6 eingerechnet. Seit 0.3.33 automatisch über die Mayor-API (`Mayor.slayerXp`, Mayor und Minister, `cfg.slayerXpAuto`), sonst fester Wert im Menü. Ohne Preise (D2 aus) wird der Mayor nicht geladen, dann gilt der feste Wert.

### F4 · Teilen per Zwischenablage 🟢 P3
`/blazeutils share` legt z. B. `Inferno T4: 3:05.8 (PB) · 18 Bosse/h · 4,2M/h` in die Zwischenablage. **Der Mod schreibt nie selbst in den Chat.**

### F5 · Update-Hinweis und Auto-Updater 🟢 P3 – gebaut 0.3.33
- Prüft beim Start und alle 3 h `download/version.json` auf GitHub (`main`). Settings › General › Updates: „Ignore“, „Tell me in chat“ (Standard, Zeile mit [Download] und [What's new]) oder „Install automatically“ (Nutzerwunsch: wie SkyHanni). `/blazeutils update`, `/blazeutils update changes`.
- Installieren: Jar laden (höchstens 20 MB), Größe, SHA-256, Mod-ID, Version und Abhängigkeiten prüfen, als `blazeutils-<Version>.jar` in den mods-Ordner legen. Aktiv nach dem Neustart: Fabric nimmt von mehreren Jars derselben Mod die höchste Version, die alte löscht die neue beim Start (nur Dateien, die der Updater selbst notiert hat: `config/blazeutils/updater.txt`).
- Nur aktiv, wenn BlazeUtils als eigene Jar im mods-Ordner liegt – im Gesamt-Mod und im Entwicklerstart aus. `core/update/Release|JarInfo|JarInstaller`, `mc/Updater`, `tools/release.py`.

---

## Weitere Features

### F6 · Tastenbelegungen 🟢 P1
- Frei belegbare Tasten (Minecraft-Steuerungsmenü, Kategorie „BlazeUtils“): Menü öffnen, HUD an/aus, Fokus-Modus, Splits-Vergleich wechseln, HUD-Editor. Nur Mod-Funktionen, keine Spielaktionen.

### F7 · Klickbare Mod-Meldungen 🟢 P2
- Eigene Chatzeilen mit Knöpfen `[Details]` (öffnet Run-Detail), `[Teilen]` (Zwischenablage), `[Rückgängig]` (bei Resets).

### F8 · Notizen 🟢 P3
- Notiz an Run oder Session hängen (`/blazeutils note <text>`), sichtbar in Historie und Export.

### F9 · Rückgängig 🟢 P2
- Resets (PB, Session, Drops) 30 s lang rückgängig machbar; danach endgültig, Backup bleibt (A12).

### F10 · Sessions archivieren 🟢 P3
- Sessions automatisch benennen („Mo 14.12. 14:05–16:40“), umbenennen, archivieren, löschen.

### F11 · Knopf im Pausenmenü 🟢 P2
- Kleiner „BlazeUtils“-Knopf im ESC-Menü öffnet das Menü (abschaltbar).

### F12 · Statuszeile 🟢 P3
- Eine einzige Zeile mit den wichtigsten Werten (`T4 · 2:01.9 +1.2 · 17,8/h · 7,7M/h`) für Minimalisten, frei platzierbar.
