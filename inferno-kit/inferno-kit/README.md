# Inferno Kit – Blaze-Slayer-Mod (in Arbeit)

Fabric-Mod für **Minecraft 26.2**, komplett auf den **Blaze Slayer (Inferno Demonlord)** auf Hypixel SkyBlock ausgerichtet.
Enthält: kompletten Bauplan (284 Features), Design + Mockups und einen ersten Code-Stand (getestete Logik + Minecraft-Teil, der noch einmal echt gebaut werden muss).

**➜ Für Claude Code: zuerst `UEBERGABE.md` lesen.**

## Was drin ist
| Datei | Für wen | Inhalt |
|---|---|---|
| `UEBERGABE.md` | Claude Code + dich | Startpunkt: was fertig ist, Aufgaben der Reihe nach, erste Nachricht an Claude Code |
| `FEATURES.md` + `docs/features/` | **dich** + Claude Code | 284 Features in 18 Bereichen, mit Priorität, Regel-Ampel und Meilensteinen |
| `docs/DESIGN.md` + `docs/mockups/` | beide | Schwarzes Minimal-Design, Bilder von HUD und Menü |
| `src/` | Claude Code | Code: Logik in `core/` (46 Tests grün), HUD, Menü, HUD-Editor, Chat-Filter |
| `CLAUDE.md` | Claude Code | Versionen, Hypixel-Regeln, Aufbau, Arbeitsweise – Claude Code liest die Datei automatisch |
| `docs/HYPIXEL-SIGNALS.md` | Claude Code | Welche Chat-/Sidebar-/Nametag-Texte Hypixel schickt, belegt aus dem Quellcode anderer Mods |
| `docs/BLAZE-MECHANIKEN.md` | beide | Spielfakten: HP, Phasen, Pillar, Dolche, Drops, Minibosses |
| `docs/REFERENZ-MODS.md` | Claude Code | Was andere Mods schon haben, wo man in deren Code nachschauen kann, Lizenzen |

## Die Highlights (gibt es so in keinem anderen Mod)
- **Inferno Splits:** Live-Zeiten pro Phase gegen deine Bestzeit, wie LiveSplit beim Speedrunning
- **Zeitverlust-Analyse:** zeigt, in welcher Phase du am meisten Zeit liegen lässt
- **Dolch-Disziplin:** zählt falsche Attunement-Treffer pro Run
- **Attunement-Vorschau:** zeigt das nächste Attunement, bevor es wechselt
- **Zeitlimit-, Fire-Pits-Vorwarnung, Level-Prognose, Trockenphasen bei Drops, Checkliste**

## So übergibst du das an Claude Code
1. ZIP entpacken (Ordnerstruktur beibehalten) und JDK 25 installieren.
2. Im Ordner Claude Code starten.
3. Erste Nachricht: *„Lies UEBERGABE.md und CLAUDE.md. Arbeite die Schritte in UEBERGABE.md Abschnitt 3 der Reihe nach ab.“*
4. Wenn Claude Code fragt: im Spiel während eines Blaze-Bosses Menü (Taste I) → Übersicht → „Debug-Dump speichern“ und die Datei weitergeben.

Du brauchst dafür **Java 25 (JDK)** auf dem PC, oder du lässt GitHub Actions die Jar bauen.

## Wichtig zu den Hypixel-Regeln
Offiziell erlaubt Hypixel nur Performance-, Optik-, kosmetische HUD- und Helligkeits-Mods. SkyBlock-Hilfsmods wie SkyHanni sind faktisch „auf eigenes Risiko“. Der Plan hält sich deshalb streng daran: **nur anzeigen, nichts automatisieren, keine Pakete verändern, nichts durch Wände.** Graubereich-Features (🟡) sind standardmäßig aus.
