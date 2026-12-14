# R – Entwickler- & Debug-Tools

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`

Für Claude Code und für Fehlerberichte. Standardmäßig versteckt (Menü → Entwickler, oder `/blazeutils dev on`).

### R1 · Signal-Monitor 🟢 P2
- Overlay mit den letzten 15 Signalen (A9): Typ, Inhalt, Zeit. Zeigt sofort, ob z. B. die Pillar-Erkennung greift.

### R2 · Muster-Tester ⭐ 🟢 P2
- `/blazeutils regex "<text>"` → welches Signal/welche Filterregel greift, mit Gruppen. Auch im Menü als Testfeld.

### R3 · Kampf-Simulation ⭐ 🟢 P1
- `/blazeutils sim t4 [schnell]` spielt einen kompletten T4-Kampf als künstliche Signale ab (Quest-Start, Spawnphase, Boss, Attunement-Wechsel, Säulen, Dämonen, Kill, Drops). So lassen sich alle HUDs, Splits und der Chat-Filter **ohne Hypixel** testen – auch in Game-Tests (R6).

### R4 · Diagnose-Bericht 🟢 P2
- `/blazeutils diag` legt Mod-Version, MC-/Fabric-Version, aktive Features, andere SkyBlock-Mods, letzte Fehler in die Zwischenablage (ohne persönliche Daten).

### R5 · Feature-Flags 🟢 P3
- Experimentelle Features hinter Schaltern („Labs“), standardmäßig aus.

### R6 · Game-Tests mit Screenshots 🟢 P2
- Fabric-Game-Tests starten das Spiel in CI, laufen R3 ab und speichern Screenshots der HUDs (Vorbild Kaiser's Slayers `runClientGameTest`). Vergleich mit den Mockups.

### R7 · Dumps → Testfälle ⭐ 🟢 P3
- Skript, das aus einem `/blazeutils dump` automatisch JUnit-Testfälle für die Parser erzeugt (echte Zeilen → erwartete Signale zum Bestätigen).

### R8 · Performance-Overlay 🟢 P3
- Millisekunden pro Feature und Frame/Tick, Anzahl gescannter Entities.

### R9 · Log-Stufen 🟢 P3
- `/blazeutils log level debug|info|warn` – ausführliches Logging nur bei Bedarf.
