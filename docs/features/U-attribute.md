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
- Bazaar `https://api.hypixel.net/v2/skyblock/bazaar`, alle 5 min, gecacht. Insta-Buy = `quick_status.buyPrice` (Standard), Buy Order = `quick_status.sellPrice`, im Fenster umschaltbar. **Kein API-Key in der Mod.**
- Shard-Name → Bazaar-ID nicht raten, sondern aus `https://api.hypixel.net/v2/resources/skyblock/items`. Gegenprobe: Loch Emperor → `SHARD_SEA_EMPEROR`, Seashine → `SHARD_SEA_SHINE`.

**Fenster (Design wählt der Nutzer aus 5 Bildern, Vorbild `/dungeonprofit drops`)**
- Oben: Gesamtkosten (billigster Weg), Ersparnis gegenüber „alles kaufen“, Shards gesamt, `x/325 maxed`, Alter der Daten (Attribute Menu, Hunting Box, Bazaar).
- Liste aller offenen Attribute, sortiert nach Kosten (umschaltbar: Name, Seltenheit, Ersparnis): Attribut, Shard, Level, fehlt, Kaufen, Fusion, billiger (farbig).
- Filter: nur gesperrte, nur angefangene, Seltenheit. Warnung, wenn ein Preis fehlt oder das Attribute Menu noch nie gelesen wurde.
- Klick auf eine Zeile → Details (U3). Klick auf Zutaten → Bazaar-Seite dieses Shards (❓ Nutzer bestätigt noch: ein Klick = ein `/bz`-Befehl, Ausnahme von Regel 1 „keine Befehle senden“).
- Gespeichert in `config/blazeutils/attributes.json` (Stand je ID und Zeitstempel).

**Abnahme:** Dump vom 01.01.2027 ergibt 45 offene Attribute und 2.120 fehlende Shards (ohne Hunting Box).

### U3 · Fusion: billigster Weg und Anleitung 🟢 P2 – in Arbeit
- Rezepte nur aus einer verlässlichen Quelle (❓ wird geprüft), sonst aus dem Fusion-Menü lesen und lokal merken. **Nie Rezepte erfinden.** Es gibt normale ID-Fusion, Chameleon-Fusion und Special Fusions (z. B. Molthorn = Etherdrake + Jormung). Fusionskosten übernehmen, falls das Menü welche zeigt.
- `cost(s) = min(Bazaar(s), min über alle Rezepte (Σ Menge × cost(Zutat) + Fusionskosten) / Ergebnismenge)`, jedes Ergebnis merken, Kreise abfangen, höchstens 4 Ebenen tief.
- Details je Attribut: Rezeptbaum Schritt für Schritt („Kaufe 24× Etherdrake, 24× Jormung → fusioniere → 24× Molthorn“), Einkaufsliste, Kosten je Schritt.
- Nur Anzeige: im Fusion-Menü wird nie geklickt.
