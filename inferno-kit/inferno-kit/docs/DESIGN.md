# Design-System „Obsidian“

Cleanes, schwarzes Design für alle Oberflächen von Inferno Kit: HUD-Panels, Warnungen, Menü, HUD-Editor, Statistik-Bildschirme.
Mockups: `docs/mockups/` (gerendert mit einer Ersatz-Pixelschrift – im Spiel wird die Minecraft-Schrift benutzt).

## 0 · Entscheidung des Nutzers (14.12.2026) – gilt vor allem anderen
- **Ultra-minimal:** im HUD **keine Kästen/Panels**. Nur Text mit Minecraft-Schatten, dünne Haarlinien (1 px, Weiß 14 %) und kleine Punkte. Panel-Hintergrund gibt es nur als Option (Standard 0 %).
- **Minecraft-Schrift** überall (HUD und Menü), mit dem normalen Minecraft-Textschatten.
- **Kein Fire-Pillar-Countdown** im Standard-HUD (Feature B6 bleibt als Option, Standard aus).
- Referenz: `docs/mockups/hud-kampf.png`. Wo die Abschnitte unten noch Kästen/Pillen beschreiben, gilt das nur für die optionale Variante „Karten“ und für das Menü.

## 1 · Leitidee
- **Schwarz und ruhig.** Flächen sind fast schwarz, Rahmen kaum sichtbar, Text hellgrau. Nichts glänzt, nichts hat Verläufe.
- **Ein einziger Akzent:** Ember-Orange (#FF6A1A) – für „aktiv“, Fokus, eingeschaltete Schalter, die Marke. Sonst nirgends.
- **Farbe heißt Bedeutung.** Bunt sind nur Dinge, die etwas sagen: Attunement, schneller/langsamer als PB, Warnung, Seltenheit.
- **Lesbarkeit vor Stil.** Jeder Text hat auf dem Panel-Hintergrund mindestens 4,5 : 1 Kontrast (Ausnahme: bewusst gedämpfte Hilfstexte, 3,6 : 1).
- **Leise, bis es wichtig wird.** Panels blenden sich nur ein, wenn sie gebraucht werden. Nur Warnungen dürfen pulsieren.

## 2 · Farben (Tokens)

Alle Farben als Konstanten in **einer** Klasse (`hud/Theme.java`), nie verstreut im Code. Java erwartet ARGB – Alpha zuerst.

### Flächen & Linien
| Token | Hex | ARGB | Verwendung |
|---|---|---|---|
| `bg.void` | #000000 | `0xFF000000` | OLED-Variante, Vollbild-Hintergrund |
| `bg.base` | #0A0A0B | `0xF20A0A0B` (95 %) | Menü-Hintergrund über der Spielwelt |
| `bg.panel` | #0F0F11 | `0x000F0F11` (0 %, Standard) | HUD-Hintergrund – im Minimal-Stil aus, als Option 0–100 % |
| `bg.raised` | #17171A | `0xFF17171A` | Karten im Menü, Zeilen-Hover |
| `bg.hover` | #1E1E22 | `0xFF1E1E22` | Hover-Zustand |
| `bg.input` | #0C0C0E | `0xFF0C0C0E` | Eingabefelder, Balken-Spur |
| `line.subtle` | #222226 | `0xFF222226` | Panel-Rahmen, Trennlinien |
| `line.strong` | #2F2F35 | `0xFF2F2F35` | Fokus-Rahmen (ohne Akzent), Tabellenkopf |

### Text (Kontrast auf `bg.panel`)
| Token | Hex | Kontrast | Verwendung |
|---|---|---|---|
| `text.primary` | #F4F4F5 | 17,4 : 1 | Werte, Titel |
| `text.secondary` | #A1A1AA | 7,5 : 1 | Beschriftungen, Beschreibungen |
| `text.muted` | #6B6B74 | 3,6 : 1 | Abschnittslabels (GROSSBUCHSTABEN), Einheiten, Fußnoten |
| `text.disabled` | #45454C | 2,0 : 1 | nur für deaktivierte Elemente |

### Akzent & Status
| Token | Hex | Kontrast | Bedeutung |
|---|---|---|---|
| `accent` | #FF6A1A | 6,7 : 1 | Marke, aktiv, Fokus, Schalter an |
| `accent.hover` | #FF8240 | | Hover auf Akzent |
| `accent.dim` | #3A1A0A | | Spur eines eingeschalteten Schalters, Akzent-Hintergrund |
| `good` | #4ADE80 | 11,0 : 1 | vor PB, erledigt, ✔ |
| `bad` | #F87171 | 6,9 : 1 | hinter PB, Fehler, ✖ |
| `warn` | #FBBF24 | 11,5 : 1 | Achtung, bald |
| `gold` | #FACC15 | 12,5 : 1 | bester Abschnitt aller Zeiten, Seltendrop |
| `info` | #60A5FA | 7,5 : 1 | neutrale Hinweise, Links |

### Attunement (bewusst nah an Hypixel, aber auf Schwarz lesbar)
| Attunement | Hypixel | Obsidian | Kontrast | Kürzel (Farbenblind-Modus) |
|---|---|---|---|---|
| ASHEN | §8 #555555 (2,6 : 1 – zu dunkel!) | **#A8A29E** warmes Aschgrau | ~7,6 : 1 | **A** + Muster ▤ |
| SPIRIT | §f #FFFFFF | #FFFFFF | 19,2 : 1 | **S** + Muster ○ |
| CRYSTAL | §b #55FFFF | #67E8F9 | 13,2 : 1 | **C** + Muster ◆ |
| AURIC | §e #FFFF55 | #FFD84D | 13,8 : 1 | **U** + Muster ★ |
| IMMUNE | – | #FF4D4D | 5,9 : 1 | **✖** |

### Seltenheiten (für Drops, aufgehellt für Schwarz)
Common #FFFFFF · Uncommon #55FF55 · Rare #8080FF (statt §9 #5555FF, 3,8 : 1) · Epic #C94DC9 (statt §5 #AA00AA, 3,0 : 1) · Legendary #FFAA00 · Mythic #FF55FF · Divine #55FFFF · Special #FF5555.

### Varianten (Menü → Oberfläche → Theme)
| Variante | Unterschied |
|---|---|
| **Minimal** (Standard) | kein Hintergrund, Textschatten, Haarlinien – siehe Abschnitt 0 |
| **Karten** | wie unten beschrieben mit Panels (`bg.panel` 82 %) |
| **OLED** | `bg.panel` = #000000 ohne Transparenz, Rahmen aus |
| **Graphit** | alle Flächen +6 % heller (für helle Texturepacks/Shader) |
| Akzent wählbar | Ember (Standard), Violett #A78BFA, Cyan #22D3EE, Weiß #F4F4F5 |

## 3 · Schrift
- Nur die **Minecraft-Schrift** (keine eigene TTF – passt zu Texturepacks und bleibt scharf).
- Nur vier Größen, immer ganzzahlige Vielfache der GUI-Skalierung, damit nichts verschwimmt:

| Stufe | Skalierung | Zeilenhöhe | Verwendung |
|---|---|---|---|
| S | 1,0 | 11 px | Standard in Panels |
| M | 1,5* | 15 px | Panel-Hauptwert (z. B. Gesamtzeit) |
| L | 2,0 | 20 px | Attunement XL, Pillar-Countdown |
| XL | 3,0 | 29 px | Alert-Titel (FIRE PITS!, PB!) |
\* 1,5 nur, wenn die GUI-Skalierung gerade ist (2, 4, 6), sonst auf 1,0 oder 2,0 runden.
- **Immer Minecraft-Textschatten** (`graphics.text(..., true)`), weil es im Minimal-Stil keinen Hintergrund gibt. Nur in der Variante „Karten“ ohne Schatten.
- Zahlen rechtsbündig; Spaltenbreite einmal pro Panel aus `font.width()` des breitesten Werts berechnen und cachen → Zahlen springen nicht.
- Abschnittslabels in GROSSBUCHSTABEN mit `text.muted` (z. B. `SPLITS`, `SESSION`). Sonst normale Schreibweise.
- Zahlenformat einstellbar: `1.2M / 450k` (Standard, wie Hypixel) oder deutsch `1,2 Mio. / 450 Tsd.`; Zeiten `m:ss.d` (Splits) und `m:ss` (Rest).

## 4 · Raster & Maße (in GUI-Pixeln)
| Maß | Wert |
|---|---|
| Grundraster | 2 px (HUD-Editor rastet auf 2 px ein) |
| Panel-Innenabstand | 6 px links/rechts, 5 px oben/unten |
| Zeilenhöhe | 11 px (S) |
| Abstand Label → Wert | mind. 12 px |
| Abstand zwischen Panels | 4 px |
| Abstand zum Bildschirmrand | 4 px |
| Rahmen | 1 px `line.subtle` (abschaltbar) |
| Ecken | „pixel-rund“: die 4 Eckpixel werden ausgespart (wirkt wie 1 px Radius) |
| Akzentstreifen | 2 px links am Panel, `accent`, nur wenn das Panel „live“ ist (Kampf läuft) |
| Mindestbreite Panel | 96 px |

## 5 · Komponenten

### Panel
```
┃ SPLITS · T4                 PB 3:12.4 │  ← Kopf: Label (muted) + Badge/Info rechts (secondary)
┃──────────────────────────────────────│  ← Trennlinie 1 px line.subtle, volle Innenbreite
┃ Spawn            0:48.2        −2.1  │  ← Label (secondary) · Wert (primary) · Delta (good/bad/gold)
┃ Phase 1          1:20.5        +0.8  │
┃ Phase 2          2:01.9  ▸     +1.2  │  ← laufende Zeile: Wert in primary, Pfeil ▸ in accent
```
- Kopf optional (Kompakt-Modus ohne Kopf).
- Delta-Spalte nur, wenn es etwas zu vergleichen gibt.

### Fortschrittsbalken
- **Minimal-Stil:** Haarlinie 1 px (Spur Weiß 18 %, Füllung Weiß bzw. Bedeutungsfarbe), Phasen-Marker 1 × 3 px.
- Höhe 3 px (Standard) oder 5 px (Boss-HP); Spur `bg.input`; Füllung je nach Bedeutung (`accent`, `good`, Attunement-Farbe …).
- Marker (z. B. Phasengrenzen 66 % / 33 %): 1 px breit, volle Höhe +1 px oben/unten, `text.secondary`.
- Kein Verlauf, keine Rundung.

### Segmentbalken (Attunement-Treffer)
- **Minimal-Stil:** 8 Striche à 3 × 1 px, 2 px Abstand, erledigte in Attunement-Farbe.
- 8 Segmente à 5 × 3 px, 1 px Abstand. Erledigt = Attunement-Farbe, offen = `bg.input`, Rahmen keiner.
- Bei ≤ 2 Resttreffern blinken die offenen Segmente in der Farbe des **nächsten** Attunements (Vorschau).

### Badge
- Pille mit 1 px Innenabstand oben/unten, 3 px seitlich, Text S.
- Varianten: `T4` (bg.raised + text.primary), `PB` (gold-Hintergrund 20 % + gold Text), `LAG` (warn), `🟡` (warn-Rand), `NEU` (accent).

### Countdown (Pillar, Zeitlimit)
- Zahl in L, Einheit `s` in S `text.secondary`, darunter Zusatz („8 Treffer“) in S.
- Farbe: ≥ 5 s `text.primary`, 3–4 s `warn`, ≤ 2 s `bad` + Puls (Alpha 100 ↔ 55 %, 2 Hz; bei „Animationen reduzieren“ statisch).

### Alert-Titel
- Mitte oberes Drittel, XL, Farbe je Bedeutung, Untertitel S `text.secondary`.
- Rein 150 ms (Alpha + 4 px nach oben), stehen bleiben (Standard 1,5 s), raus 200 ms.
- Warteschlange: nie zwei Alerts gleichzeitig; höhere Priorität verdrängt niedrigere.

### Toast
- Oben rechts unter den Statuseffekten, max. 3 übereinander, 180 px breit.
- Aufbau: farbiger 2-px-Streifen links + Titel (primary) + eine Zeile (secondary). Bleibt 4 s.
- Für: neue PB, Seltendrop, Ziel erreicht, Fehler im Mod.

### Schalter (Menü)
- 16 × 8 px. Aus: Spur `line.strong`, Knopf `text.muted` links. An: Spur `accent.dim`, Knopf `accent` rechts. Übergang 120 ms.

### Slider
- Spur 2 px `line.strong`, Füllung `accent`, Knopf 4 × 8 px `text.primary`; Wert rechts daneben in S.

### Button
| Art | Aussehen |
|---|---|
| Primär | Fläche `accent`, Text #0A0A0B |
| Normal | Fläche `bg.raised`, Rahmen `line.strong`, Text primary |
| Ghost | nur Text secondary, Hover → primary + bg.hover |
| Gefährlich | Rahmen `bad`, Text `bad`; immer mit Bestätigung („Nochmal klicken zum Bestätigen“, 3 s) |

### Feature-Karte (Menü)
```
┌──────────────────────────────────────────────┐
│ Attunement XL                    🟢   [■■ ●] │  ← Titel · Ampel · Schalter
│ Zeigt das aktuelle Attunement groß unter     │  ← Beschreibung, max. 2 Zeilen, secondary
│ dem Fadenkreuz.                              │
│ Einstellungen ▾                               │  ← klappt Optionen auf (Ghost-Button)
└──────────────────────────────────────────────┘
```

### Weitere
Eingabefeld/Suche (bg.input, Fokus = 1 px accent), Dropdown, Farbwähler (Vorgabefarben + Hex-Feld + „Standard“), Tabelle (Kopf `text.muted` GROSS, Zeilen abwechselnd bg.panel/bg.raised), Tooltip (bg.raised, Rahmen line.strong, max. 200 px breit), Leerzustand (Icon + ein Satz + Aktions-Button), Diagramme (1-px-Linien in accent, Achsen line.subtle, Beschriftung muted).

## 6 · Bewegung
| Was | Dauer | Kurve |
|---|---|---|
| Panel einblenden | 150 ms | ease-out (Alpha 0→1, 2 px Versatz) |
| Panel ausblenden | 120 ms | linear |
| Zahl ändert sich | 200 ms | hochzählen (nur große Werte wie Profit) |
| Schalter | 120 ms | ease-out |
| Warn-Puls | 2 Hz | Sinus |
| Bildschirmrand-Puls (Pillar ≤ 2 s) | 2 Hz | Vignette `bad` 0–25 % Alpha |
- Option **„Animationen reduzieren“**: alles sofort, kein Puls (Barrierefreiheit, siehe Kategorie O).
- Nie schneller als 3 Hz blinken.

## 7 · HUD-Standardlayout
Minecraft belegt: Boss-Leisten oben Mitte, Statuseffekte oben rechts, Sidebar rechts Mitte, Chat unten links, Hotbar + Actionbar unten Mitte. Inferno Kit nutzt die freien Flächen:
```
┌──────────────────────────────────────────────────────────────────────┐
│ [SPLITS]                 (Boss-Leisten)                     (Effekte)│
│ [DÄMONEN]               [BOSS-PANEL]                        [TOASTS] │
│                                                                      │
│                                                            ┌───────┐ │
│                                                            │Sidebar│ │
│                                 +                          │Hypixel│ │
│                              AURIC 5                       └───────┘ │
│                           ---·····  dann CRYSTAL                     │
│                                                                      │
│ (Chat)                                                    [SESSION]  │
│                      [Hotbar – Dolch-Slot umrahmt]        [SPAWN %]  │
└──────────────────────────────────────────────────────────────────────┘
```
| Panel | Anker | Standard-Versatz |
|---|---|---|
| Splits | oben links | 4, 4 |
| Dämonen | oben links | unter Splits |
| Boss-Panel | oben Mitte | y = 24 (unter Hypixel-Boss-Leisten) |
| Fire-Pillar (nur wenn B6 eingeschaltet) | Mitte | y = −44 |
| Attunement XL | Mitte | y = +14 |
| Toasts | oben rechts | 4, 30 (unter Effekt-Icons) |
| Session | unten rechts | 4, 4 |
| Spawn-Fortschritt | unten rechts | über Session |
| Alert-Titel | Mitte | y = −70 |
- Positionen relativ zum Anker speichern, damit sie bei jeder Auflösung/GUI-Skalierung passen. Panels werden nie aus dem Bildschirm geschoben (einklemmen).

## 8 · Menü
- Vollbild, `bg.base` über der abgedunkelten Spielwelt.
- **Kopfzeile (24 px):** links Wortmarke `INFERNO` (accent) `KIT` (primary), Mitte Suchfeld (filtert alle Features nach Name/Beschreibung), rechts Version + „HUD bearbeiten“.
- **Seitenleiste (128 px):** Kategorien mit Icon: Übersicht · Kampf · Splits & Zeiten · Loot & Drops · Profit · Chat-Filter · Spawnphase · Vorbereitung · Party & Carry · Ziele · Training · Alerts & Sounds · Oberfläche · Barrierefreiheit · Daten & Export · Entwickler. Aktive Kategorie: `bg.raised` + 2-px-Akzentstreifen links.
- **Inhalt:** Feature-Karten, ab 860 px Breite zweispaltig. Oben in jeder Kategorie: „Alle an“ / „Alle aus“ / „Standard“.
- **Übersicht-Seite (Dashboard):** aktuelle Session (Bosse, Bosse/h, Profit), PB je Tier, letzte 5 Runs, Schnellschalter (Chat-Filter, Sounds, Fokus-Modus).
- Tastatur: Tab/Shift+Tab, Pfeiltasten, Enter, Leertaste (Schalter), ESC schließt, Strg+F Suche.
- Jede Karte zeigt die **Ampel** (🟢/🟡) und hat im Tooltip „Warum ist das erlaubt?“ (ein Satz).

## 9 · Icons
- Eigener 8×8-Pixel-Icon-Atlas (`assets/infernokit/textures/gui/icons.png`), weiß, beim Zeichnen eingefärbt.
- Benötigt: Flamme (Marke), Schwert (Kampf), Uhr (Zeiten), Truhe (Loot), Münze (Profit), Sprechblase (Chat), Blaze-Kopf (Spawnphase), Rucksack (Vorbereitung), Personen (Party), Fahne (Ziele), Hantel (Training), Glocke (Alerts), Pinsel (Oberfläche), Auge (Barrierefreiheit), Diskette (Daten), Schraubenschlüssel (Entwickler), ✔, ✖, ⚠, Pfeile, Schloss, Stern, Säule (Pillar), Schild (Hellion), Totenkopf (Boss).
- Unicode-Zeichen (♨ ❤ ✔ ✖ ★) nur, wo sie nachweislich in der Minecraft-Schrift vorhanden sind; im Zweifel Atlas.

## 10 · Texte in der Oberfläche
- Kurz, sachlich, Deutsch; SkyBlock-Begriffe englisch (Attunement, Fire Pillar, Slayer Quest, Bazaar).
- Keine Ausrufezeichen außer in Alerts. Keine Emojis im HUD.
- Mod-Chatmeldungen mit Präfix `◆ Inferno` (accent) und dann `text.secondary`.

## 11 · Umsetzungshinweise für Claude Code
- `Theme` (Tokens) + `Ui` (Zeichenhelfer: `panel()`, `pixelRect()`, `bar()`, `segments()`, `badge()`, `pill()`, `toggle()`) zuerst bauen; alle Features benutzen nur diese Helfer → Design an einer Stelle änderbar.
- Zeichnen über `GuiGraphicsExtractor` (`fill`, `text`, `pose()` für Skalierung). Pixel-runde Ecken = Rechteck ohne die 4 Eckpixel (2 Hilfs-Fills).
- Alpha der Panel-Fläche aus der Config multiplizieren (Deckkraft-Regler).
- Textbreiten und Layouts pro Frame nicht neu berechnen, nur wenn sich Inhalt ändert.
- Mockups in `docs/mockups/` sind die Referenz – bei Abweichungen gilt dieses Dokument.
