# D – Loot & Profit

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`


### D1 · Drop-Log & Trockenphasen ⭐ 🟢 P2
**Quelle:** S16, S16b.
- Jeder Drop während/kurz nach dem eigenen Kampf: Item, Menge, Zeit, Run-Nr., Magic Find.
- **Trockenphase ⭐:** pro seltenem Item „seit X Bossen nicht gedroppt“ und Vergleich mit der Wiki-Chance (BLAZE-MECHANIKEN), z. B. „Duplex I: 112 Bosse trocken (erwartet alle ~50)“.
- `/blazeutils drops` – Tabelle im Chat, sortiert nach Seltenheit.

### D2 · Profit-Tracker 🟢 P2
- **Kosten:** Questkosten pro Tier (Config) bzw. Auto-Slayer-Abbuchung (S28); optional Gummys/Tränke.
- **Erlös:** Drops × Preis. Preise im Hintergrund alle 5 min: Hypixel-Bazaar-API (Instant-Sell), Lowest BIN (Moulberry `lowestbin.json`, Fallback `lb.tricked.pro`), Item-Namen → IDs über Hypixel-Items-API (Vorbild BO). Bazaar-/AH-Steuern optional abziehen.
- **Derelict Ashe** kommt nicht im Chat → Schätzung (T4 Ø 80 × Magic-Find-Faktor).
- Anzeige: Profit Session, Profit/h, Profit/Boss; `/blazeutils profit` für die Aufschlüsselung.
- Netzwerk nur über normale HTTP-Anfragen, nie über die Minecraft-Verbindung; Fehler still ignorieren.

### D3 · Rare-Drop-Feier 🟢 P3
Konfigurierbare Liste (Standard: High Class Archfiend Dice, Subzero Inverter, Wilson's Engineering Plans, Sharpness VII, Duplex I, Fiery Burst Rune, Smoldering VI): großer Titel + optional Ton + „nach 143 Bossen“. Rein kosmetisch.

### D4 · RNG-Meter-Anzeige 🟢 P3
Nach jedem Kill kommt im Chat `RNG Meter - <XP> Stored XP` (S17); gewähltes Item aus S17b bzw. beim Öffnen des RNG-Meter-Menüs. Ziel-XP pro Item aus dem NEU-Repo (`rngscore`, Vorbild SH `SlayerRngMeterDisplay`). Anzeige im Session-Panel: `RNG: Duplex I 62 % · ~38 Bosse`. Seit 0.3.44 für alle Slayer (`RngMeters`), gewähltes Item auch aus den Slayer-Menüs (`RngMenu`, S17d). Das volle Meter wirkt erst beim nächsten Boss, deshalb ein Boss mehr als zum Füllen.

---

## Weitere Features

### D5 · Drop-Chance-Rechner ⭐ 🟢 P3
- „Chance auf mind. 1 High Class Archfiend Dice in den nächsten 100 T4-Bossen: 22 %“ – aus Wiki-Chance (Config) und optional Magic-Find-Faktor. Befehl `/blazeutils chance <item> [bosse]`.

### D6 · Erwartungswert ⭐ 🟢 P2
- Σ Chance × Preis je Tier → „Erwartet Ø 412k pro T4-Boss“ neben dem tatsächlichen Ø (D2). Zeigt, ob man über oder unter dem Schnitt liegt.

### D7 · Glücks-Index ⭐ 🟢 P3
- Tatsächliche vs. erwartete Anzahl seltener Drops (Poisson) → „1,8× so viel Glück wie erwartet“ bzw. „Pech: 0,4×“. Mit Konfidenz-Hinweis bei wenigen Bossen.

### D8 · Drop-Chronik 🟢 P3
- Zeitstrahl aller seltenen Drops (Datum, Tier, Run-Nr., Bosse seit dem letzten) – Teil der Statistik.

### D9 · Bodendrops beschriften 🟢 P3 (Standard aus)
- Name und Menge über den eigenen Drops auf dem Boden (Item-Entities sind sichtbar). Aus Spoiler-Gründen standardmäßig aus (wie bei Kaiser's Slayers).

### D10 · Sack-Meldungen lesen ⭐ 🟢 P2
- Hypixel fasst eingesammelte Items in Säcken als `[Sacks] +80 items` zusammen; der Hover-Text listet die Items (Signal S46 ❓). Daraus exakte Menge Derelict Ashe statt Schätzung (D20).

### D11 · Magic-Find-Tracker ⭐ 🟢 P3
- Magic Find steht am Ende jeder Drop-Meldung (`(+123% ✯ Magic Find)`, S16). Ø MF je Session; Hinweis, wenn er deutlich unter dem üblichen Wert liegt („Pet vergessen?“).

### D12 · RNG-Meter-Planer ⭐ 🟢 P3
- Welches RNG-Meter-Item bringt bei deinem Tempo am meisten Wert pro Stunde? Aus XP-Ziel (rngscore), Preisen, Bosse/h. Nur Empfehlung, Auswahl macht der Spieler im Menü selbst. Seit 0.3.44 für alle Slayer, mit Stückzahl je Drop und nur, was auf deiner Stufe und deinem Slayer-Level droppt.

### D13 · Seltenheitsfarben 🟢 P2
- Drop-Log und Tooltips nutzen die aufgehellten Seltenheitsfarben aus DESIGN.md (lesbar auf Schwarz).

### D14 · Inventar-voll-Warnung 🟢 P2
- Während einer Blaze-Quest: Inventar voll (keine freien Slots) → Warnung „Inventar voll – Drops gehen verloren?“ (nur Hinweis).

### D15 · Shard-Tracker 🟢 P3
- Inferno Demonlord Shard und Paragon Shard zählen, Wert anzeigen.

### D16 · Drop-Screenshot 🟢 P3
- Bei Seltendrops (Liste aus D3) automatisch Screenshot (lokal). Standard aus.

### D17 · Session-Loot-Tabelle 🟢 P2
- Alle Drops der Session mit Menge und Wert, sortierbar (Wert, Anzahl, Seltenheit), Summe unten.

### D18 · Drops pro Tier 🟢 P3
- Vergleich: welche Drops bei welchem Tier wie oft kamen (pro 100 Bosse), gegen Wiki-Erwartung.

### D19 · Drop-Zuordnung zum Run 🟢 P1
- Drops gehören zum Run, wenn sie zwischen Boss-Spawn und 10 s nach dem Kill kommen; Drops in der Spawnphase (z. B. Distillates von normalen Blazes) werden als „Spawnphase“ markiert. Grundlage für D1/D2/G2.

### D20 · Derelict-Ashe-Schätzung 🟢 P2
- Fallback ohne Sack-Meldung: Ø Menge je Tier (T1 12 · T2 24 · T3 48 · T4 80) × Magic-Find-Faktor (D11), klar als „geschätzt“ markiert.

## D2 – Preise alle 15 s, Session wird neu bewertet (0.2.2, Nutzerwunsch)
- Auf SkyBlock alle 15 s (Menü: 15/30/60/300 s) Bazaar + Lowest BIN abrufen, sonst alle 5 min. Item-Liste (Namen) nur stündlich.
- Bazaar-Preis = **Sell Offer** (niedrigstes Verkaufsangebot, in der API `quick_status.buyPrice`), ohne Angebot Sofortverkauf (`core/loot/PricePick`). Nicht-Bazaar-Items: Lowest BIN (moulberry.codes).
- Jeder Kill merkt sich Drops, Tier, Questkosten und Magic Find (`core/loot/SessionProfit`); nach jedem Abruf werden Session-Profit, Profit/h und Profit-Verlauf (K13) mit aktuellen Preisen komplett neu gerechnet.
- Preis-Cache auf Platte höchstens einmal pro Minute.
