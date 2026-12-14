# N – Oberfläche & Design-System

Teil des Feature-Katalogs von Inferno Kit · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`

Umsetzung von `docs/DESIGN.md` („Obsidian“). Mockups: `docs/mockups/`.

### N1 · Theme & Tokens 🟢 P1
- Eine Klasse `Theme` mit allen Farben/Maßen aus DESIGN.md; Varianten (N13) tauschen nur Werte.

### N2 · UI-Bausteine 🟢 P1
- Zeichenhelfer `Ui`: `panel()`, `pixelRect()` (pixel-runde Ecken), `divider()`, `row()`, `bar()`, `segments()`, `badge()`, `pill()`, `toggle()`, `slider()`, `button()`. Alle Features zeichnen nur hierüber.

### N3 · Animationen 🟢 P2
- Ein-/Ausblenden, Hochzählen, Puls nach DESIGN.md (Abschnitt 6); global abschaltbar (O4).

### N4 · Einstellungsmenü 🟢 P1
- Vollbild-Menü mit Kopfzeile, Seitenleiste (Kategorien mit Icons), Feature-Karten, Suche (N20). Ohne Fremd-Bibliothek (Vorbild KS `KsScreen`).

### N5 · Ausrichtungshilfen im HUD-Editor 🟢 P2
- Raster (2 px), Mittellinien, Einrasten an Kanten anderer Panels und am Bildschirmrand, Abstand-Anzeige beim Ziehen.

### N6 · Anker-System 🟢 P1
- Jedes Panel hat einen Anker (9 Positionen) + Versatz; bleibt bei jeder Auflösung und GUI-Skalierung an der richtigen Stelle.

### N7 · Panel-Gruppen 🟢 P3
- Mehrere Panels verbinden und zusammen verschieben/skalieren (z. B. Splits + Dämonen).

### N8 · Layout-Vorlagen 🟢 P2
- **Standard** (DESIGN.md Abschnitt 7), **Zentriert** (alles nahe am Fadenkreuz), **Streamer** (große Splits, Platz für Facecam), **Minimal**. Ein Klick im HUD-Editor.

### N9 · Deckkraft & Größe 🟢 P1
- Global und pro Panel: Skalierung (S/M/L-Stufen), Hintergrund-Deckkraft 0–100 %, Rahmen an/aus.

### N10 · Icon-Atlas 🟢 P2
- 8×8-Pixel-Icons (Liste in DESIGN.md), weiß, beim Zeichnen eingefärbt.

### N11 · Zahlen- & Zeitformate 🟢 P1
- `1.2M` (Hypixel-Stil) oder `1,2 Mio.` (deutsch); Zeiten `m:ss.d` oder `m:ss`; 24-h-Uhrzeit.

### N12 · Bildschirmränder 🟢 P1
- Panels werden in den sichtbaren Bereich geklemmt; bei sehr kleinen Fenstern automatisch eine Stufe kleiner.

### N13 · Theme-Varianten 🟢 P2
- Obsidian (Standard), OLED, Graphit; Akzent Ember/Violett/Cyan/Weiß (DESIGN.md).

### N14 · Dashboard-Startseite 🟢 P2
- Erste Seite des Menüs: laufende Session, PB je Tier, letzte 5 Runs, Schnellschalter (Chat-Filter, Sounds, Fokus-Modus), Hinweise (z. B. „Preise veraltet“).

### N15 · Ampel & „Warum erlaubt?“ ⭐ 🟢 P2
- Jede Feature-Karte zeigt 🟢/🟡; Tooltip mit einem Satz, warum das Feature regelkonform ist (z. B. „liest nur den sichtbaren Nametag“). Gelbe Features mit Hinweis „auf eigenes Risiko, standardmäßig aus“.

### N16 · Leerzustände 🟢 P3
- Schöne Platzhalter: „Noch keine Runs – starte eine Blaze-Quest“, „Keine Drops in dieser Session“.

### N17 · Tastaturbedienung 🟢 P2
- Tab/Shift+Tab, Pfeiltasten, Enter, Leertaste, ESC, Strg+F im ganzen Menü (O7).

### N18 · HUD kurz ausblenden 🟢 P3
- Taste blendet alle Inferno-Kit-Panels aus (z. B. für Screenshots), erneutes Drücken zeigt sie wieder.

### N19 · Live-Vorschau im Menü 🟢 P2
- Beim Ändern einer Option rechts eine Vorschau des betroffenen Panels mit Beispieldaten.

### N20 · Suche über alle Einstellungen 🟢 P2
- Findet Features und einzelne Optionen nach Name, Beschreibung und Stichwörtern (deutsch + englisch, z. B. „pillar“ findet „Fire-Pillar-Countdown“).
