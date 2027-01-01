# U – Attribute

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md` (S53)
(S und T sind als Kürzel schon vergeben: S = Signale, T = Tier.)

**Ziel des Nutzers (31.12.2026):** wissen, wie viele Shards bis Level 10 fehlen. Am Ende soll die Mod sagen, was man wie fusen kann. Er will es schrittweise: **erst auslesen**, dann rechnen.
**Auftrag vom 01.01.2027:** Attribute-Rechner `/attributecalc` (U2 bis U5 unten). Reihenfolge: Dumps für Hunting Box und Fusion-Menü → Designs als Bilder zeigen → Parser, Rechnung, Menü. Gewählt: **Design 13**.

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
**Fertig (0.3.37):** Attribute Menu mitlesen, Bedarf, Preise, billigster Weg, Zusammenfassung im Tab „Attributes“. **0.3.38:** Insta-Buy/Buy Order umschaltbar, Filter, Shard-Köpfe in jeder Größe, Rezepte frischen sich täglich auf. **0.3.39:** Fenster in Design 13. **0.3.40:** echte Order-Preise, Einkaufsliste, „Show Raw Materials“, Bazaar per Klick (U4), Rezepte an der Fusion-Maschine (U5). **0.3.41:** Limit für zu kleine Ersparnis und zu lange Orders. **Offen:** Hunting Box (wartet auf den Dump).

Liest den Attribut-Stand mit, holt Bazaar-Preise und zeigt in einem eigenen Fenster, was bis Level 10 fehlt und ob Kaufen oder Fusionieren billiger ist. Gelesen wird nur, was der Spieler selbst öffnet. Einziger Befehl: `/bz` nach einem Klick des Spielers (U4).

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
- Bazaar `https://api.hypixel.net/v2/skyblock/bazaar`, alle 5 min, gecacht. Insta-Buy (Standard) oder Buy Order, umschaltbar im Fenster und im Tab „Attributes“ („Shard Prices“). **Kein API-Key in der Mod.**
- **Gerechnet wird mit den echten Angeboten und Orders, nicht mit `quick_status`** (`ShardOffers`, seit 0.3.40). Insta-Buy kauft die billigsten Angebote (`buy_summary`) der Reihe nach leer, bis die Menge reicht. Buy Order nimmt die höchste offene Order (`sell_summary`) + 0,1 Coins, so wie „Top Order +0.1“ im Spiel.
- Grund: Der Nutzer bekam für 240 Bunbun 5.119.008 Coins angezeigt (21.329 je Stück), die Mod sagte 1,3M (5.400 je Stück). `quick_status` ist ein Mittelwert über viele Orders und liegt bei wenig gehandelten Shards weit daneben. Rabbit Cat passte (15.695.448 für 240).
- **Mit der echten Bazaar-Liste geprüft (01.01.2027):** 240 Bunbun 5.118.984 (beim Nutzer 5.119.008), 240 Rabbit Cat 15.695.808 (beim Nutzer 15.695.448). `quick_status` lag bei 60 von 324 Shards mehr als 10 % neben der obersten Order. 628 Anleitungen je Preisart mit einer zweiten, unabhängigen Rechnung nachgespielt, keine falsch.
- **Limit (0.3.41, Nutzer: „mach limit rein wenn es nicht genug spaart, ich will keine 20 wochen warten um 2m zu spaaren“):** Gewählt wird der Weg mit den wenigsten **Coins + Mühe**, angezeigt werden immer die echten Coins. Mühe = Mindestgewinn je Fusion (Standard 3.000) × Fusionen + bei Buy Order Mindestgewinn je Tag (Standard 1.000.000) × Tage jeder Order. Tage = Menge × 7 / `sellMovingWeek`, also frühestens, wenn die eigene Order immer ganz oben liegt. Insta-Buy hat keine Wartezeit. Fusionieren gewinnt nur, wenn es mehr spart als seine zusätzliche Mühe gegenüber dem direkten Kauf. Beide Werte stehen im Tab „Attributes“, 0 = aus.
- **Was das Limit ändert** (alle 325 Shards von 0 auf 10, Buy Order, Preise vom 01.01.2027; alles kaufen: 1.525M):

| | Coins | Fusionen | längste Order |
|---|---:|---:|---:|
| ohne Limit | 1.176M | 20.662 | 136 Tage |
| mit Limit | 1.205M | 7.184 | 3,5 Tage |

  Crocodile: 7,5M mit 288 Fusionen und einem halben Tag statt 6,7M mit 1.728 Fusionen und 19 Tagen (kaufen: 14,0M). Dive Ghast: kaufen für 1,5M statt 1.152 Fusionen und 12 Tage für 1,0M.
- **Offen:** Die Preisliste wird ungepackt geladen, 3,7 MB je Abruf. Mit `Accept-Encoding: gzip` wären es 0,5 MB. Hypixel erneuert sie alle 20 s.
- Shard → Bazaar-ID nicht raten: Sie steht bei jedem Shard in den Daten von SkyShards (`internal_id`). Geplant war `https://api.hypixel.net/v2/resources/skyblock/items`, dort steht aber nur ein allgemeiner `ATTRIBUTE_SHARD`. Geprüft: Alle 325 `SHARD_…`-Produkte im Bazaar passen, auch Loch Emperor → `SHARD_SEA_EMPEROR` und Seashine → `SHARD_SEA_SHINE`. Nur Rainbug (L49) steht nicht im Bazaar.
- Kein Angebot im Bazaar = kein Preis (Hypixel liefert dann 0), der Shard zählt als nicht kaufbar.

**Fenster `/attributecalc` (gebaut in 0.3.39, Design 13 „Nach Seltenheit“, Vorbild `/dungeonprofit drops`)**
- Bilder 1–5 geschickt, Antwort 01.01.2027: „noch nicht endgültig, 2 und 3 gehen in die richtige Richtung, mach 10“. 2 = Liste + Rezept, 3 = Kachel-Wand. Darauf 6–15 geschickt: 6 Kacheln + Rezept (Empfehlung), 7 Liste + großes Rezept, 8 Kacheln mit Namen, 9 Große Liste mit Balken, 10 Wand oben, Rezept unten, 11 Groß = teuer, 12 Aufklapp-Wand, 13 Nach Seltenheit, 14 Fusionieren | Kaufen, 15 Truhe. Antwort 01.01.2027: **„Design 13“**.
- Öffnen mit `/attributecalc` oder „Open Calculator“ im Tab „Attributes“ (Escape führt dann zurück ins Menü).
- Links eine Reihe je Seltenheit, Legendary bis Common, mit Anzahl und Summe. Jede Kachel zeigt den Kopf des Shards und die Kosten bis Level 10: blau = kaufen, grün = fusionieren (Farbenblind-Palette: gelb und blau). Die Kacheln sind so groß, wie es gerade passt (`TileGrid`), sonst wird gescrollt. Zeigen auf eine Kachel nennt Attribut, Level, Kaufen und Fusion.
- Rechts das gewählte Attribut: Name, Shard, Level, wie viele fehlen, Ersparnis, Rezeptbaum (U3), Balken „Buy“ und „Fuse“. Klick auf einen Balken zeigt den anderen Weg.
- Darunter: Gesamtkosten (billigster Weg), Ersparnis gegenüber „alles kaufen“, Shards gesamt, `x / 325` maxed, Alter der Daten (beim Zeigen einzeln: Attribute Menu, Hunting Box, Bazaar). Die Summen gelten immer für den Filter.
- Reiter: alle, nur gesperrte, nur angefangene. Klick auf eine Überschrift zeigt nur diese Seltenheit. Sortierung Kosten, Ersparnis oder Name, Preisart Insta-Buy oder Buy Order.
- Warnungen: Attribute Menu noch nie oder nur teilweise gelesen, Shards ohne Preis („no price“), keine Verbindung zu Hypixel, unbekannter neuer Shard.
- **Einkaufsliste je Attribut** („1. Click to buy“, 0.3.40): Jeder Shard steht nur einmal mit der ganzen Menge, auch wenn ihn das Rezept an mehreren Stellen braucht. Grund: Drybark stand doppelt im Baum, der Nutzer hat zwei Orders gemacht statt einer. Darunter „2. Fuse from bottom to top“ mit dem Baum.
- **„Show Raw Materials“** (Knopf ganz oben, 0.3.40): alle Shards, die man für alle offenen Attribute zusammen kaufen muss, jeder einmal mit der Gesamtmenge („7,780× Drybark“). Reiter, Sortierung und Preisart gelten auch hier. Der Knopf heißt dann „Show Attributes“ und führt zurück.
- **Haken ✔** (`Shopping`): Wofür der Bazaar schon offen war, bekommt einen Haken, in beiden Listen. Er zählt erst, wenn der Bazaar wirklich aufgegangen ist. Fehlt noch ein Teil, kopiert der nächste Klick nur den Rest.
- **Das Rezept bleibt, sobald man dafür einkauft:** Sonst könnte ein neuer Preis mitten im Einkauf einen anderen Weg billiger machen, und die schon gekauften Shards lägen nutzlos herum. „Recalculate“ gibt es wieder frei. Ändert sich das Limit, gilt das sofort für alles, wofür noch kein Bazaar offen war. Gibt es für ein angefangenes Rezept inzwischen einen mehr als 10 % besseren Weg, wird „Recalculate“ gelb, ein Klick nimmt dann nur diese neu.
- **Wartezeit** (0.3.41, nur Buy Order): „1. Click to buy · 9+ hours“ und „longest order 9+ hours“ zeigen die längste Order, beim Zeigen auf einen Posten steht seine eigene. Immer ein Mindestwert.
- Gespeichert in `config/blazeutils/attributes.json` (Stand je ID und Zeitstempel), Preise in `prices.json`.
- Code: `core/attributes/AttributeParser|AttributeState|AttributeCalc|ShardOffers|Shopping` (mit Tests), `mc/AttributeReader` (liest bei jeder Änderung eines Slots), `mc/AttributeCosts` (rechnet im Hintergrund), `mc/PriceService.shards()`, `hud/ShardIcon` (Köpfe, Bilddaten in `assets/blazeutils/shards.json`), `gui/AttributeCalcScreen` und `core/attributes/TileGrid` (Fenster), `hud/Canvas` und `hud/FusionTree` (Zeichnen, auch für U5).

**Abnahme:** Dump vom 01.01.2027 ergibt 45 offene Attribute und 2.120 fehlende Shards (ohne Hunting Box). Mit nachgebauten Menüs erfüllt, mit dem echten Menü vergleicht der Nutzer die Zahlen im Fenster oder im Tab „Attributes“.

### U3 · Fusion: billigster Weg und Anleitung 🟢 P2 – gebaut (0.3.39)
- Rezepte aus [SkyShards](https://github.com/Campionnn/SkyShards) (MIT, Copyright (c) 2026 Campion, Stand 30.12.2026): 326 Shards, 132.314 Rezepte für 314 Shards, dazu wie viele Stück jede Zutat kostet. Kompakt in `assets/blazeutils/fusions.txt`, neu erzeugen mit `python3 tools/fusion_data.py <fusion-data.json>`. Seit 0.3.38 holt sich die Mod höchstens einmal am Tag den neuesten Stand (`config/blazeutils/fusion-recipes.json`), wenn jemand den Rechner ansieht. **Nie Rezepte erfinden.**
- Es gibt normale ID-Fusion (1 Shard), Chameleon-Fusion (1) und Special Fusions (2). Molthorn = **5 Jormung + 5 Etherdrake → 2 Molthorn**, 24 Molthorn brauchen also 12 Fusionen, zusammen 60 Jormung und 60 Etherdrake.
- Oft sind für ein Paar bis zu drei Ergebnisse möglich, das Spiel lässt den Spieler wählen.
- Keine Münzgebühr bekannt. Falls das Menü eine zeigt (Dump), in `FusionCosts` eintragen (`fee`).
- Nicht fusionierbar: Bitbug, Chameleon, Doomspiral, Macaw, Shinyfish, Primordial, Rainbug, Packmaster, Flora, Paragon, Timestalk Clone, Wumpa.
- Das zusätzliche Glück durch „PURE REPTILE“ zählt nicht mit, das Ergebnis ist also eher zu teuer als zu billig.
- Gerechnet wird in ganzen Fusionen. Bleibt ein Rest, wird er gekauft, wenn das billiger ist als eine Fusion mehr.
- `cost(s) = min(Bazaar(s), min über alle Rezepte (Σ Menge × cost(Zutat) + Fusionskosten) / Ergebnismenge)`, jedes Ergebnis merken, Kreise abfangen. Gesucht wird in vier Runden und für mehrere Mengen (1 bis 10.000), weil große Mengen im Bazaar je Stück teurer werden; fertige Wege können dadurch auch länger als vier Fusionen sein. Gegenprobe mit einer zweiten, unabhängigen Rechnung für alle 314 Shards: gleich bis auf Flash, weil „Flash kaufen, um Flash zu machen“ ausgeschlossen ist.
- Im Fenster steht das Rezept als Baum (`FusionPlan.tree`): oben das Ergebnis, darunter eingerückt die Zutaten. Dunkle Zeilen kauft man (mit Kosten), die anderen fusioniert man („fuse 12×“), von unten nach oben. Zeigen auf eine Zeile nennt Stückpreis oder Rezept.
- Braucht man dieselbe Fusion an mehreren Stellen, steht sie einmal ganz unten mit der ganzen Menge, weiter oben nur „see below“.
- Nur Anzeige: im Fusion-Menü wird nie geklickt.

### U4 · Bazaar per Klick 🟢 P2 – gebaut (0.3.40)
- **Ausnahme von Regel 1, vom Nutzer am 01.01.2027 ausdrücklich so gewünscht** („Click direkt senden und die anzahl an shards ins clipboard“). Gilt nur hier, auf nichts anderes übertragen.
- Ein echter Linksklick auf einen Shard in `/attributecalc` schickt genau einen Befehl `/bz <Shard> Shard`, auf demselben Weg wie ein getippter, und legt die Anzahl in die Zwischenablage. Im Bazaar fügt der Spieler sie selbst ins Schild ein und bestätigt selbst.
- Danach nimmt das Fenster 3 s lang keinen Klick an (`BazaarClick`). Ein Doppelklick schickt also nicht zwei Befehle. Geht der Bazaar nicht auf (z. B. ohne Cookie), steht dort „Nothing opened? Look in the chat.“, und es gibt keinen Haken.
- Abschaltbar im Tab „Attributes“ („Open Bazaar on Click“). Dann steht der Befehl wie in 0.3.39 nur fertig im Chat, und der Spieler drückt Enter.

### U5 · Rezepte an der Fusion-Maschine 🟢 P2 – gebaut (0.3.40)
- Nutzerwunsch vom 01.01.2027: „das GUI (in kleiner nur zum craften nicht zum kaufen) soll es auch in der fusing maschine geben das man da nen shard auswaehlt und den crafting tree sieht“.
- Steht neben jedem Menü, dessen Titel „Fusion“ enthält (`Fusion Box`, `Shard Fusion`, `Confirm Fusion`): oben die Köpfe aller Shards, für die Fusionieren billiger ist, darunter der Rezeptbaum des gewählten. Keine Preise, kein Bazaar.
- Zuerst kommen die, für die man schon einkauft (grüner Strich). Gewählt ist derselbe Shard wie in `/attributecalc`.
- Links neben der Kiste, rechts nur, wenn links das Session-Panel steht. Reicht der Platz nicht, wird es kleiner, lange Listen und Bäume scrollen mit dem Mausrad.
- Legt nichts ein und fusioniert nichts. Klicks auf die Ansicht bekommt das Spiel nicht, alle anderen gehen unverändert durch (`mc/PanelClicks`).
- Abschaltbar im Tab „Attributes“ („Recipes in the Fusion Machine“). Code: `gui/FusionPanel`.
