# U – Attribute

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md` (S53)
(S und T sind als Kürzel schon vergeben: S = Signale, T = Tier.)

**Ziel des Nutzers (31.12.2026):** wissen, wie viele Shards bis Level 10 fehlen. Am Ende soll die Mod sagen, was man wie fusen kann. Er will es schrittweise: **erst auslesen**, dann rechnen.
**Auftrag vom 01.01.2027:** Attribute-Rechner `/attributecalc` (U2 und U3 unten). Reihenfolge: Dumps für Hunting Box und Fusion-Menü → 5 Designs als Bilder zeigen → Parser, Rechnung, Menü.

### U1 · Attribute-Dump 🟢 P2 – gebaut (0.3.35)
- Tab „Attributes“ (Schalter „Record Attribute Pages“, „Open Folder“) oder `/dumpattributes start` und `/dumpattributes stop`.
- Läuft die Aufnahme, kommt jede geöffnete Seite, deren Titel „Attribute“, „Hunting Box“ oder „Fusion“ enthält (seit 0.3.36 auch `Fusion Box`, `Shard Fusion`, `Confirm Fusion`), in `config/blazeutils/dumps/attributes-<datum>-<uhrzeit>.txt`: Slot, Name, Anzahl, ganze Lore, ohne Farbcodes, Leerzeilen bleiben. Trennzeile `=== <GUI-Titel> | Seite X ===`.
- **Kein Klick, kein Paket:** Der Spieler blättert selbst, gelesen wird nur das offene Menü. Das eigene Inventar bleibt draußen, leere Glasscheiben auch.
- Hypixel schickt die Slots einzeln. Eine Seite gilt als geladen, wenn sich 10 Ticks nichts ändert. Wer schneller weiterblättert, bekommt sie trotzdem, solange sie fertig aussah. Sonst fehlt sie sichtbar.
- Gleicher Inhalt wird nicht nochmal geschrieben, geänderter schon (z. B. nach dem Umsortieren).
- Chat (Deutsch, Format vom Nutzer): `[Dump] Seite X gespeichert (N Items)`, `[Dump] Attribute Menu komplett (13 Seiten)`, am Ende der Pfad zum Anklicken und die fehlenden Seiten.
- Titel **aller** geöffneten Menüs stehen während der Aufnahme im Log (`[Dump] Menü geöffnet: "…"`), die nicht gespeicherten auch am Ende der Datei.
- Code: `core/attributes/*` (mit Tests), `mc/AttributeRecorder`.

**Noch offen:** Lore von Hunting Box und Fusion-Menüs aus einem echten Dump (Attribute Menu ist bestätigt, siehe U2).

### U2 · Attribute-Rechner `/attributecalc` 🟢 P2 – in Arbeit
**Fertig (0.3.37):** Attribute Menu mitlesen, Bedarf, Preise, billigster Weg, Zusammenfassung im Tab „Attributes“. **0.3.38:** Insta-Buy/Buy Order umschaltbar, Filter, Shard-Köpfe in jeder Größe, Rezepte frischen sich täglich auf. **Offen:** Fenster (Design wählt der Nutzer), Hunting Box (wartet auf den Dump).

Liest den Attribut-Stand mit, holt Bazaar-Preise und zeigt in einem eigenen Fenster, was bis Level 10 fehlt und ob Kaufen oder Fusionieren billiger ist. Nur lesen: kein Klick, kein Paket.

**Auslesen (bei jedem Öffnen und Blättern, Stand je Shard-ID überschreiben, nie alles löschen)**
- Attribute Menu (12 Seiten, „Advanced Mode“ zeigt alle 325). Lore bestätigt:

| Zeile | Bedeutung |
|---|---|
| `Source: Grove Shard (C1)` | Shard-Name und ID (C/U/R/E/L + Nummer) |
| `Rarity: COMMON` | Seltenheit |
| `Attribute Level: 10 (MAX!)` | fertig |
| `Attribute Level: 4` + `Syphon 54 shards to max!` | Level 4, es fehlen 54 |
| `Syphon 1 shard to unlock!` + `Syphon 96 more to max!` | gesperrt, es fehlen 96 (die Zahl enthält das Freischalten schon) |
| `This Shard cannot be Syphoned!` | überspringen (Chameleon) |
| Slot 4: `Attributes Found: 299/325`, `Attributes Maxed: 280/325` | Gegenprobe |

- Hunting Box: liegende Shards je Sorte, werden vom Bedarf abgezogen. Lore erst aus dem Dump bestätigen (SkyHanni: `Owned: 1,729 Shards`).
- Shards bis Level 10 (für die Rechnung ab einem bekannten Level):

| Seltenheit | je Level | zusammen |
|---|---|---:|
| Common | 1, 3, 5, 6, 7, 8, 10, 14, 18, 24 | 96 |
| Uncommon | 1, 2, 3, 4, 5, 6, 7, 8, 12, 16 | 64 |
| Rare | 1, 2, 3, 3, 4, 4, 5, 6, 8, 12 | 48 |
| Epic | 1, 1, 2, 2, 3, 3, 4, 4, 5, 7 | 32 |
| Legendary | 1, 1, 1, 2, 2, 2, 3, 3, 4, 5 | 24 |

**Preise**
- Bazaar `https://api.hypixel.net/v2/skyblock/bazaar`, alle 5 min, gecacht. Insta-Buy = `quick_status.buyPrice` (Standard), Buy Order = `quick_status.sellPrice`, umschaltbar im Tab „Attributes“ („Shard Prices“), später auch im Fenster. **Kein API-Key in der Mod.**
- Shard → Bazaar-ID nicht raten: Sie steht bei jedem Shard in den Daten von SkyShards (`internal_id`). Geplant war `https://api.hypixel.net/v2/resources/skyblock/items`, dort steht aber nur ein allgemeiner `ATTRIBUTE_SHARD`. Geprüft: Alle 325 `SHARD_…`-Produkte im Bazaar passen, auch Loch Emperor → `SHARD_SEA_EMPEROR` und Seashine → `SHARD_SEA_SHINE`. Nur Rainbug (L49) steht nicht im Bazaar.
- Kein Angebot im Bazaar = kein Preis (Hypixel liefert dann 0), der Shard zählt als nicht kaufbar.

**Fenster (Design wählt der Nutzer, Vorbild `/dungeonprofit drops`)**
- Bilder 1–5 geschickt, Antwort 01.01.2027: „noch nicht endgültig, 2 und 3 gehen in die richtige Richtung, mach 10“. 2 = Liste + Rezept, 3 = Kachel-Wand. Darauf 6–15 geschickt: 6 Kacheln + Rezept (Empfehlung), 7 Liste + großes Rezept, 8 Kacheln mit Namen, 9 Große Liste mit Balken, 10 Wand oben, Rezept unten, 11 Groß = teuer, 12 Aufklapp-Wand, 13 Nach Seltenheit, 14 Fusionieren | Kaufen, 15 Truhe.
- Oben: Gesamtkosten (billigster Weg), Ersparnis gegenüber „alles kaufen“, Shards gesamt, `x/325 maxed`, Alter der Daten (Attribute Menu, Hunting Box, Bazaar).
- Liste aller offenen Attribute, sortiert nach Kosten (umschaltbar: Name, Seltenheit, Ersparnis): Attribut, Shard, Level, fehlt, Kaufen, Fusion, billiger (farbig).
- Filter: nur gesperrte, nur angefangene, Seltenheit. Warnung, wenn ein Preis fehlt oder das Attribute Menu noch nie gelesen wurde.
- Klick auf eine Zeile → Details (U3). Klick auf Zutaten → Bazaar-Seite dieses Shards (❓ Nutzer bestätigt noch: ein Klick = ein `/bz`-Befehl, Ausnahme von Regel 1 „keine Befehle senden“).
- Gespeichert in `config/blazeutils/attributes.json` (Stand je ID und Zeitstempel), Preise in `prices.json`.
- Code: `core/attributes/AttributeParser|AttributeState|AttributeCalc` (mit Tests), `mc/AttributeReader` (liest bei jeder Änderung eines Slots), `mc/AttributeCosts` (rechnet im Hintergrund), `mc/PriceService.shards()`, `hud/ShardIcon` (Köpfe, Bilddaten in `assets/blazeutils/shards.json`).

**Abnahme:** Dump vom 01.01.2027 ergibt 45 offene Attribute und 2.120 fehlende Shards (ohne Hunting Box). Mit nachgebauten Menüs erfüllt, mit dem echten Menü vergleicht der Nutzer die Zahlen im Tab „Attributes“.

### U3 · Fusion: billigster Weg und Anleitung 🟢 P2 – in Arbeit
- Rezepte aus [SkyShards](https://github.com/Campionnn/SkyShards) (MIT, Copyright (c) 2026 Campion, Stand 30.12.2026): 326 Shards, 132.314 Rezepte für 314 Shards, dazu wie viele Stück jede Zutat kostet. Kompakt in `assets/blazeutils/fusions.txt`, neu erzeugen mit `python3 tools/fusion_data.py <fusion-data.json>`. Seit 0.3.38 holt sich die Mod höchstens einmal am Tag den neuesten Stand (`config/blazeutils/fusion-recipes.json`), wenn jemand den Rechner ansieht. **Nie Rezepte erfinden.**
- Es gibt normale ID-Fusion (1 Shard), Chameleon-Fusion (1) und Special Fusions (2). Molthorn = **5 Jormung + 5 Etherdrake → 2 Molthorn**, 24 Molthorn brauchen also 12 Fusionen, zusammen 60 Jormung und 60 Etherdrake.
- Oft sind für ein Paar bis zu drei Ergebnisse möglich, das Spiel lässt den Spieler wählen.
- Keine Münzgebühr bekannt. Falls das Menü eine zeigt (Dump), in `FusionCosts` eintragen (`fee`).
- Nicht fusionierbar: Bitbug, Chameleon, Doomspiral, Macaw, Shinyfish, Primordial, Rainbug, Packmaster, Flora, Paragon, Timestalk Clone, Wumpa.
- Das zusätzliche Glück durch „PURE REPTILE“ zählt nicht mit, das Ergebnis ist also eher zu teuer als zu billig.
- Gerechnet wird in ganzen Fusionen. Bleibt ein Rest, wird er gekauft, wenn das billiger ist als eine Fusion mehr.
- `cost(s) = min(Bazaar(s), min über alle Rezepte (Σ Menge × cost(Zutat) + Fusionskosten) / Ergebnismenge)`, jedes Ergebnis merken, Kreise abfangen, höchstens 4 Ebenen tief. Gegenprobe mit einer zweiten, unabhängigen Rechnung für alle 314 Shards: gleich bis auf Flash, weil „Flash kaufen, um Flash zu machen“ ausgeschlossen ist.
- Details je Attribut: Rezeptbaum Schritt für Schritt („Kaufe 60× Etherdrake, 60× Jormung → fusioniere 12× → 24× Molthorn“), Einkaufsliste, Kosten je Schritt.
- Nur Anzeige: im Fusion-Menü wird nie geklickt.
