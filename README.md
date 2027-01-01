# BlazeUtils – Blaze-Slayer-Mod

Fabric-Mod für **Minecraft 26.3**, komplett auf den **Blaze Slayer (Inferno Demonlord)** auf Hypixel SkyBlock ausgerichtet.
Hier liegen die fertige Mod (`download/`), der Code und der Bauplan aller Features.

## Installieren
1. **Fabric Loader** 0.20.1 oder neuer für Minecraft 26.3
2. **Fabric API** für 26.3 in den `mods`-Ordner
3. **[blazeutils.jar](https://github.com/Veloo02/BlazeUtils/raw/main/download/blazeutils.jar)** dazu, im Spiel öffnet Taste I das Menü

Noch auf 26.2? Dort läuft die letzte Version davor: [BlazeUtils 0.3.34](https://github.com/Veloo02/BlazeUtils/raw/4d475cf848784e8707327b161884b4bfd242181c/download/blazeutils.jar).

**➜ Für Claude Code: zuerst `UEBERGABE.md` lesen.**

## Was drin ist
| Datei | Für wen | Inhalt |
|---|---|---|
| `UEBERGABE.md` | Claude Code + dich | Startpunkt: was fertig ist, Aufgaben der Reihe nach, erste Nachricht an Claude Code |
| `FEATURES.md` + `docs/features/` | **dich** + Claude Code | 298 Features in 19 Bereichen, mit Priorität, Regel-Ampel und Meilensteinen |
| `docs/DESIGN.md` + `docs/mockups/` | beide | Schwarzes Minimal-Design, Bilder von HUD und Menü |
| `src/` | Claude Code | Code: Logik in `core/` (431 Tests grün), HUD, Menü, HUD-Editor, Chat-Filter |
| `CLAUDE.md` | Claude Code | Versionen, Hypixel-Regeln, Aufbau, Arbeitsweise – Claude Code liest die Datei automatisch |
| `docs/HYPIXEL-SIGNALS.md` | Claude Code | Welche Chat-/Sidebar-/Nametag-Texte Hypixel schickt, belegt aus dem Quellcode anderer Mods |
| `docs/BLAZE-MECHANIKEN.md` | beide | Spielfakten: HP, Phasen, Pillar, Dolche, Drops, Minibosses |
| `docs/REFERENZ-MODS.md` | Claude Code | Was andere Mods schon haben, wo man in deren Code nachschauen kann, Lizenzen |

## Die Highlights (gibt es so in keinem anderen Mod)
- **Inferno Splits:** Live-Zeiten pro Phase gegen deine Bestzeit, wie LiveSplit beim Speedrunning
- **Zeitverlust-Analyse:** zeigt, in welcher Phase du am meisten Zeit liegen lässt
- **Dolch-Disziplin:** zählt falsche Attunement-Treffer pro Run
- **Attunement-Vorschau:** zeigt das nächste Attunement, bevor es wechselt
- **Zeitlimit-Vorwarnung, Level-Prognose, Trockenphasen bei Drops, Checkliste**

## So übergibst du das an Claude Code
1. Repo klonen und JDK 25 installieren.
2. Im Ordner Claude Code starten.
3. Erste Nachricht: *„Lies UEBERGABE.md und CLAUDE.md. Arbeite die Schritte in UEBERGABE.md Abschnitt 3 der Reihe nach ab.“*
4. Wenn Claude Code fragt: im Spiel während eines Blaze-Bosses Menü (Taste I) → Übersicht → „Debug-Dump speichern“ und die Datei weitergeben.

Du brauchst dafür **Java 25 (JDK)** auf dem PC, oder du lässt GitHub Actions die Jar bauen.

## Wichtig zu den Hypixel-Regeln
Offiziell erlaubt Hypixel nur Performance-, Optik-, kosmetische HUD- und Helligkeits-Mods. SkyBlock-Hilfsmods wie SkyHanni sind faktisch „auf eigenes Risiko“. Der Plan hält sich deshalb streng daran: **nur anzeigen, nichts automatisieren, keine Pakete verändern, nichts durch Wände.** Einzige Ausnahme: Ein Klick auf einen Shard im Attribute-Rechner schickt den Befehl `/bz`, als hättest du ihn getippt (abschaltbar). Graubereich-Features (🟡) sind standardmäßig aus.
