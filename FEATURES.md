# BlazeUtils – Feature-Katalog

> **0.2.7: Alle Fire-Pillar-Features sind auf Nutzerwunsch entfernt** (B6, B22, B23, B24, B25, C27, M2 und Pillar-Teile anderer Features). Nicht wieder einbauen. **0.2.9:** B7 (Fire-Pits-Warnung) ebenfalls entfernt. **0.3.0:** außerdem entfernt (Nutzerwunsch): B29, B33, B34, B35, C8, C19, C21, C22, C28, C30, C33, C34, C35, C36, E16, F4, H2, H3, H7, H10, H11, H12, J1–J13, L4, L6, L9, L12, K17, M1, M5, M6, M10, Q3, Q6, Q8 – nicht wieder einbauen.

> **Umsetzungsstand (14.12.2026 Nacht):** rund 155 Features sind schon im Code – Liste in `CLAUDE.md` → „Schon umgesetzte Features“. Alles andere ist offen.

Fabric-Mod für **Minecraft 26.3**, komplett auf den **Blaze Slayer (Inferno Demonlord)** auf Hypixel SkyBlock ausgerichtet.
**298 Features** in 19 Bereichen, davon **40 mit Priorität P1** und **81 ⭐ neue Ideen**, die es so in keinem untersuchten Mod gibt.

Die Details stehen je Bereich in `docs/features/`. Spielfakten: `docs/BLAZE-MECHANIKEN.md` · Erkennungstexte (S1…S53): `docs/HYPIXEL-SIGNALS.md` · Design: `docs/DESIGN.md` + `docs/mockups/` · Vorbilder: `docs/REFERENZ-MODS.md`

## Legende
- **Ampel:** 🟢 unkritisch (nur zeigen, was das Spiel ohnehin zeigt, oder eigene Statistik/Offline-Funktionen) · 🟡 Graubereich → Option, **standardmäßig aus** · 🔴 wird nicht gebaut
- **Prio:** **P1** Muss (erste Version) · **P2** Soll · **P3** Kann
- **⭐** = neu, gibt es so in keinem untersuchten Mod
- **❓** = braucht noch einen Dump aus dem Spiel, bevor man es bauen kann

## Leitlinien
1. **Ultra-minimal:** im HUD keine Kästen, nur Text mit Minecraft-Schrift und -Schatten (DESIGN.md Abschnitt 0).
2. **Ein Blick reicht:** im Kampf zählen Attunement, Phase und Zeit. Alles andere klein am Rand oder nach dem Kill.
3. **Leise, wenn nichts passiert:** Anzeigen erscheinen nur, wenn sie gebraucht werden.
4. **Nie raten, immer belegen:** jede Erkennung nutzt ein Signal aus HYPIXEL-SIGNALS; Muster stehen in der Config.
5. **Alles abschaltbar, alles verschiebbar.**
6. **Keine Automatisierung, keine veränderten Pakete, nichts Unsichtbares** (CLAUDE.md).

## Entscheidungen des Nutzers
- Chat-Filter ist Pflicht (Gruppe G): Slayer-Meldungen weg, Drops nur RNG-/Seltendrops, Schalter pro Drop + „Alle an/aus“.
- Fire-Pillar-Countdown (B6) **standardmäßig aus**.
- Design ultra-minimal mit Minecraft-Schrift.

## Bereiche

| | Bereich | Features | P1 | ⭐ | Inhalt |
|---|---|---:|---:|---:|---|
| **A** | [Fundament](docs/features/A-fundament.md) | 20 | 10 | 0 | Erkennung, Signal-Bus, Daten, Befehle, Assistent |
| **B** | [Kampf](docs/features/B-kampf.md) | 37 | 4 | 15 | Attunement, Dolche, Boss-HP, Phasen, Dämonen, Warnungen, Flare-Timer |
| **C** | [Zeiten & Statistik](docs/features/C-zeiten-statistik.md) | 35 | 2 | 17 | Inferno Splits, Analyse, Historie, Lag, Heatmap, Session-Panel |
| **D** | [Loot & Drops](docs/features/D-loot-drops.md) | 20 | 1 | 7 | Drop-Log, Trockenphasen, Glücks-Index, RNG-Meter |
| **E** | [Vorbereitung](docs/features/E-vorbereitung.md) | 19 | 0 | 5 | Checkliste, Smoldering/Gummy, Pet, Loadout, Effekte |
| **F** | [Komfort](docs/features/F-komfort.md) | 12 | 1 | 1 | Tasten, Fokus-Modus, Updater, Notizen |
| **G** | [Chat-Filter](docs/features/G-chat.md) | 18 | 6 | 5 | Slayer-Meldungen, Drop-Filter pro Item und Preis, andere Slayer, Stapeln, Ausblende-Fenster, ruhiger Bosskampf |
| **H** | [Spawnphase & Minibosses](docs/features/H-spawnphase.md) | 14 | 0 | 4 | Spawn-Panel, ETA, Miniboss-Infos, Gebietsvergleich |
| **I** | [Alerts & Sounds](docs/features/I-alerts-sounds.md) | 12 | 1 | 1 | Alert-System, Sounds, Taskleisten-Blinken |
| **J** | [Party & Carry](docs/features/J-party-carry.md) | 14 | 0 | 1 | Kundenliste, Carry-Zähler, Quittungen |
| **K** | [Wirtschaft](docs/features/K-wirtschaft.md) | 14 | 0 | 3 | Preis-Tooltips, Tier-Vergleich, Preisverlauf |
| **L** | [Progression & Ziele](docs/features/L-progression.md) | 12 | 0 | 5 | Slayer-Level, Ziele, Erfolge, Jahresrückblick |
| **M** | [Training](docs/features/M-training.md) | 10 | 0 | 4 | Offline-Trainer, Lexikon, Fehler-Coach |
| **N** | [Oberfläche](docs/features/N-oberflaeche.md) | 20 | 7 | 1 | Design-System, Menü, HUD-Editor, Layouts |
| **O** | [Barrierefreiheit](docs/features/O-barrierefreiheit.md) | 8 | 0 | 2 | Farbenblind-Modi, Großschrift, Tastatur |
| **P** | [Stabilität](docs/features/P-stabilitaet.md) | 10 | 7 | 4 | Scan-Budget, Fehler-Isolierung, Selbsttest |
| **Q** | [Integrationen & Export](docs/features/Q-integrationen.md) | 10 | 0 | 4 | CSV/HTML, Discord, OBS, LiveSplit |
| **R** | [Entwickler-Tools](docs/features/R-entwickler.md) | 8 | 1 | 2 | Simulation, Muster-Tester, Game-Tests |
| **U** | [Attribute](docs/features/U-attribute.md) | 5 | 0 | 0 | Attribut-Seiten als Textdatei, Rechner `/attributecalc`: fehlende Shards, kaufen oder fusionieren, Bazaar per Klick, Rezepte an der Fusion-Maschine |
| | **Summe** | **298** | **40** | **81** | |

## Die Highlights
| Feature | Warum |
|---|---|
| **C1 Inferno Splits** + C13 Ghost-Vergleich | Live gegen die eigene Bestzeit, pro Phase und sogar innerhalb der Phase |
| **C2 Zeitverlust-Analyse** + M6 Fehler-Coach | zeigt nach dem Kill konkret, wo man Zeit verliert und was man ändern kann |
| **B1 Attunement mit Vorschau** + B17 Fadenkreuz-Färbung | man sieht, welches Attunement als Nächstes kommt, und ob der Dolch passt |
| **C5/B33 Dolch-Disziplin** | zählt falsche Treffer – macht Fortschritt messbar |
| **G Chat-Filter** | ruhiger Chat, nur die Drops, die zählen |
| **D7 Glücks-Index** + D1 Trockenphasen | „bin ich unglücklich oder normal?“ |
| **C16 Lag-Erkennung** | faire Bestzeiten, Lag-Runs werden markiert |
| **J Carry-Modus** | Buchhaltung für Carries ohne Excel |
| **L4 Erfolge** + L12 Jahresrückblick | Motivation beim Grinden |
| **R3 Kampf-Simulation** | alles testbar ohne Hypixel |

## Meilensteine für Claude Code

| Meilenstein | Features | Ergebnis |
|---|---|---|
| **M0 – Fundament** | Projekt + CI, A1, A7, A9, A19, A20, P3, R3 | Mod lädt, Dump funktioniert, Simulation läuft; Nutzer schickt Dump aus echtem Kampf |
| **M1 – Erster spielbarer Stand** | A2, A8, A11, A3/N4 (Grundmenü), A4/N6, N1, N2, N9, N11, N12, B1, B3, B36, C3, D19, G0–G3, G6, G11, P1, P2, P4, P9, P10 | Attunement, Phase, Session, Chat-Filter im Spiel |
| **M2 – Alleinstellung** | B2, B5, B8, B14, B15, B17, B20, B31, B33, B35, C1, C4, C5, C9, C10, C17, C18, E5, F6, G4, G5, H1, H13, I1 | Splits & Kampf-Komfort komplett |
| **M3 – Auswertung & Loot** | B4, C2, C7, C11, C13, C16, C25, C29, C31, D1, D2, D6, D10, D17, D20, E1, E2, E15, K1, K7, K8, K11, L1, L3, M6, N14, N15 | Statistik, Profit, Ziele |
| **M4 – Ausbau** | alle übrigen P2, danach P3 nach Lust und Laune | Release 1.0 und Updates |

Nach jedem Meilenstein: `./gradlew build` grün, Nutzer testet im Spiel, Muster in HYPIXEL-SIGNALS auf ✅ setzen.

## 🔴 Wird nicht gebaut
| Idee | Grund |
|---|---|
| Dolch/Attunement automatisch wechseln | Automatisierung |
| Automatisch auf die Säule schlagen | Automatisierung |
| Boss/Dämonen durch Wände sehen (ESP, Glow durch Blöcke, Tracer) | zeigt sonst unsichtbare Infos |
| Quest automatisch bei Maddox starten / Menüs bedienen | Automatisierung |
| Pakete abfangen, verzögern, verändern | Client-Server-Kommunikation |
| Automatisch trinken, essen, ausrüsten | Automatisierung |
| Feuer-Overlay/Feuerblöcke entfernen für bessere Sicht | Sicht-Vorteil |
| Chat-Nachrichten automatisch senden (z. B. Party-Splits) | Automatisierung → nur Zwischenablage (F4) |

---

## Datenablage
- `config/blazeutils.json` – Einstellungen + Muster
- `config/blazeutils/runs.json` – Runs, PBs, beste Abschnitte (mit Schema-Version für spätere Migration)
- `config/blazeutils/drops.json` – Drop-Log
- `config/blazeutils/dumps/`, `export/`, `screenshots/`
- Speichern beim Run-Ende und beim Beenden des Spiels; Schreiben über temporäre Datei + Umbenennen, damit nichts kaputtgeht.
