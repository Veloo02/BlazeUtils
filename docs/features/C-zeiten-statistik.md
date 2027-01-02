# C – Zeit & Leistung

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`


### C1 · Inferno Splits ⭐ 🟢 P1 (Herzstück)
**Idee:** Wie LiveSplit beim Speedrunning – jeder Run wird in Abschnitte geteilt und **live** mit der eigenen Bestzeit (PB) **für genau dieses Tier** verglichen.
**Abschnitte:**
| T1/T2 | T3/T4 |
|---|---|
| Spawn (Quest-Start → Boss da) | Spawn |
| Phase 1 (→ 50 %) | Phase 1 (→ 66,7 %) |
| Dämonen 1 | Dämonen 1 |
| Phase 2 (→ Kill) | Phase 2 (→ 33,3 %) |
| | Dämonen 2 |
| | Phase 3 (→ Kill) |
```
🔥 Inferno Splits · T4               PB 3:12.4
Spawn        0:48.2        −2.1
Phase 1      1:20.5        +0.8
Dämonen 1    1:41.0        −0.4    (gold = bester Abschnitt ever)
Phase 2      2:01.9        +1.2  ← läuft
──────────────────────────────────
Zeit 2:01.9       Sum of Best 2:55.0
```
- Grün = vor PB, Rot = hinter PB, **Gold** = neuer bester Abschnitt.
- Live-Differenz für den laufenden Abschnitt erst zeigen, wenn man hinter der PB liegt.
- Nach dem Kill eine Chat-Zeile: `T4 in 3:05.8 (−6.6 → neue PB!) · bester Abschnitt: Phase 2`.
- Fehlt die HP-Erkennung: Boss-Abschnitte werden zu „Boss“ zusammengefasst, Run zählt trotzdem.
- PB nur bei vollständigen, erfolgreichen Runs. Optional getrennte PB mit/ohne Spawnphase (manche wollen nur Killzeit).
- Gespeichert pro Tier (`runs.json`): PB-Splits, beste Abschnitte, letzte 500 Runs.
- Befehle: `/blazeutils splits`, `/blazeutils pb <tier>`, `/blazeutils pb reset <tier>` (mit Bestätigung).

### C2 · Zeitverlust-Analyse ⭐ 🟢 P2
`/blazeutils analyse [tier] [anzahl]` – für die letzten N Runs (Standard 20) pro Abschnitt: Ø, Bestwert, Streuung, und **„größter Hebel“** = Abschnitt mit dem größten Abstand Ø ↔ Bestwert.
```
T4 – letzte 20 Runs  (Ø 3:21.4 · PB 3:05.8 · Sum of Best 2:55.0)
Spawn      Ø 0:52  Best 0:41  ±6s
Phase 1    Ø 0:37  Best 0:29  ±4s
Dämonen 1  Ø 0:21  Best 0:14  ±5s
Phase 2    Ø 0:49  Best 0:31  ±11s  ← größter Hebel (bis −18s)
…
Falsche Treffer: Ø 6,2 pro Run (Phase 2: 4,1)
```
Ab 3 Runs nutzbar; kombiniert mit C5.

### C3 · Session-Tracker 🟢 P1
Kompaktes Panel: Bosse (✔/✘), Bosse/h, Ø Kill, Ø Spawn, Ø Quest gesamt, Slayer-XP gesamt + XP/h (mit Mayor-Bonus S36), Dauer. Pausiert automatisch nach 5 min ohne Quest. `/blazeutils session reset`.

### C4 · Spawn-Fortschritt & ETA ⭐ 🟢 P2
**Quelle:** S15 (`(1,234/28k) Combat XP`).
Balken + „Boss in ~0:14“ (geglättete Rate der letzten 20 s). Optional Hinweis bei 90 % (wie SH „spawnt gleich“). Minibosses (E5) im selben Panel.

### C5 · Dolch-Disziplin ⭐ 🟢 P2
**Quelle:** S24, S25 (die Chat-Meldungen bei falschem Attunement).
Zählt pro Run und pro Abschnitt, wie oft man mit falschem Attunement geschlagen hat. Zeigt nach dem Kill „Falsche Treffer: 3 (Ø 6,2)“ und in C2 den Verlauf. Macht sichtbar, ob man besser wird. Funktioniert auch, wenn B10 die Meldungen ausblendet.

### C6 · Level-Prognose ⭐ 🟢 P3
**Quelle:** S26 (`Blaze Slayer LVL x - Next LVL in N XP!`), S27, S14, S35, C3.
„LVL 7 → 8: noch 81.500 XP = 163 T4-Bosse ≈ 9,4 h bei deinem Tempo“.

### C7 · Langzeit-Statistik & CSV-Export ⭐ 🟢 P2
- `/blazeutils stats [tier]`: Anzahl Runs, PB, Median, Ø der letzten 7 Tage pro Tag, Erfolgsquote.
- `/blazeutils export` → `config/blazeutils/export/runs-<datum>.csv` (Datum, Tier, Gesamtzeit, alle Abschnitte, falsche Treffer, Drops, Profit) – öffnet direkt in Excel/LibreOffice.

### C8 · Session-Abschlusskarte ⭐ 🟢 P3
Beim Session-Ende (manuell oder nach Pause) eine schöne Zusammenfassung im Chat bzw. als Bildschirm-Overlay: Bosse, Bosse/h, beste Zeit, neue PBs, Profit, bester Drop. Optional als Bild in `config/blazeutils/screenshots/` (Minecraft-Screenshot-Funktion).

---

## Weitere Features

### C9 · Vergleichsmodi für Splits 🟢 P2
- Vergleich wählbar: **PB** (Standard) · **Sum of Best** · **Ø letzte 10** · **eigene Zielzeit** (C14). Umschalten per Taste oder Klick im HUD-Editor.

### C10 · Split-Layouts 🟢 P2
- **Detail** (alle Abschnitte), **Kompakt** (aktueller Abschnitt + Gesamt + Δ), **Mini** (eine Zeile `2:01.9 +1.2`).

### C11 · Run-Historie-Bildschirm ⭐ 🟢 P2
- `/blazeutils runs` öffnet eine Liste aller Runs (Filter: Tier, Zeitraum, nur PB, nur Fails, Setup-Tag).
- Klick → Detail: Splits mit Δ zur damaligen PB, Zeitleiste (B35), DPS-Diagramm (C30), Drops, falsche Treffer, Pillar-Statistik, Notiz (F8).
- Mockup-Vorlage: `docs/mockups/statistik.png` (falls vorhanden), sonst Design-Regeln aus DESIGN.md.

### C12 · Run-Vergleich 🟢 P3
- Zwei Runs nebeneinander (z. B. PB vs. letzter), Abschnitt für Abschnitt mit Differenz und Ursache-Hinweisen (mehr falsche Treffer, Säule explodiert …).

### C13 · Ghost-Vergleich ⭐ 🟢 P2
- Für die PB wird der HP-Verlauf (1 Wert/Sekunde) gespeichert. Live: „PB hatte bei 1:20 noch 58 % – du bist 3 % voraus“.
- Genauer als Splits, weil man auch innerhalb einer Phase sieht, ob man vorne liegt.

### C14 · Zielzeit 🟢 P3
- Pro Tier eine Wunschzeit (z. B. T4 2:45). Fortschritt „noch 13,4 s bis zum Ziel“, Toast beim Erreichen; danach Vorschlag für ein neues Ziel (PB − 3 %).

### C15 · PB-Feier 🟢 P3
- Neue PB → Toast (gold), optional Ton und automatischer Screenshot (lokal, `config/blazeutils/screenshots/`).

### C16 · Lag-Erkennung ⭐ 🟢 P2
- Vergleicht den Fortschritt der Weltzeit (vom Server, nur gelesen) mit der lokalen Uhr → geschätzte Server-TPS je Sekunde.
- Runs mit spürbarem Lag (z. B. Ø < 17 TPS) bekommen das Badge `LAG`; Option „Lag-Runs nicht als PB werten“ (Standard an).

### C17 · Getrennte Bestzeiten 🟢 P2
- PB für **Gesamt** (Quest-Start → Kill), **Kill** (Spawn → Kill) und **Spawn** (Quest-Start → Spawn). Splits-Panel zeigt, welche PB gerade verglichen wird.

### C18 · Leerlaufzeit ⭐ 🟢 P2
- Zeit zwischen Kill und nächstem Quest-Start (XP abholen, neu starten, Laufwege). Ø pro Session; Hinweis, wenn sie > 30 % der Gesamtzeit ausmacht („Auto-Slayer würde X min/h sparen“ – nur Info).

### C19 · Bosse/h mit Trend 🟢 P2
- Gleitender Wert der letzten 30 min plus Pfeil ▲/▼ im Vergleich zur Session-Ø.

### C20 · AFK-/Pausen-Erkennung ⭐ 🟢 P2
- Keine Tastatur-/Maus-Eingabe und keine Bewegung für 2 min (einstellbar) → Session-Uhr pausiert, „PAUSE“-Badge im Session-Panel. Nur lokale Eingaben werden betrachtet.

### C21 · Tagesrückblick 🟢 P3
- Beim ersten SkyBlock-Login des Tages eine Mod-Chatzeile: „Gestern: 54 Bosse · beste T4 2:51.3 · 18,4M Profit“. Klick → Statistik.

### C22 · Setup-Tags ⭐ 🟢 P3
- Runs mit Etiketten versehen (`/blazeutils tag Phoenix`) – gilt für alle folgenden Runs bis zur Änderung. Statistik nach Tag filtern → „mit Phoenix 6 s schneller“.

### C23 · Konsistenz-Wert ⭐ 🟢 P3
- 0–100 aus der Streuung der letzten 20 Runs (100 = jeder Run gleich schnell). Anzeige im Dashboard mit Verlauf.

### C24 · Leistungs-Heatmap ⭐ 🟢 P3
- Ø-Zeit nach Uhrzeit × Wochentag (7 × 24 Raster in Akzent-Abstufungen) → „Du bist abends 8 % schneller“.

### C25 · Fail-Analyse 🟢 P2
- Gründe zählen: Zeitlimit (Timer-Tag lief ab), Tod (C26), Abbruch (S6b), Lobbywechsel (A8), unbekannt. Anteil je Tier.

### C26 · Todes-Tracker 🟢 P2
- Tode pro Run und Phase (Chat-Meldung beim Tod, Signal S45 ❓). Verknüpft mit der Zeitleiste (B35): „2 Tode in Phase 3 (Fire Pits)“.

### C27 · Pillar-Reaktionszeit ⭐ 🟢 P3
- Zeit vom Erscheinen der Säule bis zum ersten Treffer und bis zur Zerstörung; Verlauf über die Runs.

### C28 · Attunement-Reaktionszeit ⭐ 🟢 P3
- Zeit vom Attunement-Wechsel bis zum ersten richtigen Treffer. Zeigt, ob das Umstellen des Dolchs bremst.

### C29 · Dämonenphasen-Statistik 🟢 P2
- Dauer jeder Dämonenphase (Ø, Best, Streuung) je Tier; Grundlage für die Kill-Prognose (B15).

### C30 · DPS-Diagramm 🟢 P3
- Linie der DPS über den Kampf im Run-Detail, Phasengrenzen als senkrechte Linien.

### C31 · Statistik-Dashboard 🟢 P2
- Karten: PB je Tier, Ø der letzten 20, Bosse gesamt, Profit gesamt, längste Serie ohne Fail, häufigster Fehler, Konsistenz (C23). Teil der Menü-Startseite (N14).

### C32 · Session-Vergleich 🟢 P3
- Aktuelle Session neben letzter und bester Session: Bosse/h, Ø Kill, Profit/h, falsche Treffer.

### C33 · Kill-Zeit-Verteilung 🟢 P3 (neu)
- Statistik › Runs, Tier wählen: Balken je Zeitklasse (Breite automatisch 2 s … 5 min, höchstens 8 Balken), Median, 90-%-Wert und „letzter Kill schneller als N % deiner Kills“. Ab 5 Kills.

### C34 · Fehler-Trend 🟢 P3 (neu)
- Statistik › Runs, Tier wählen: falsche Treffer der letzten 20 Kills als Balkenzeile, Ø ältere gegen jüngere Hälfte → „↓ besser“, „→ gleich“, „↑ mehr Fehler“. Ab 6 Kills.

### C35 · Müdigkeits-Hinweis 🟢 P3 (neu)
- Nach jedem Kill: Ø der letzten 5 Kampfzeiten (gleiches Tier, diese Session) gegen den Ø davor. Ab 10 Kills und ≥ 15 % langsamer → einmal „kurze Pause?“ im Chat. Erneut erst, wenn das Tempo wieder auf ≤ 5 % heran ist.

### C36 · Konstanz 🟢 P3 (neu)
- Unter der Kill-Zeit-Verteilung (C33): „Konstanz: ±4,2 s (konstant) · mittlere 50 % zwischen 0:48 und 0:55“. Standardabweichung, Einordnung über Variationskoeffizient (< 5 % sehr konstant, < 10 % konstant, < 20 % schwankend). Ab 5 Kills. `KillHistogram.spreadMs/consistency`.

### C37 · Zeilen im Session-Panel wählen 🟢 P2 (neu) – gebaut 0.3.33
- „Panel Rows“ öffnet eine Liste mit 31 Zeilen (alles, was getrackt wird): an/aus und Reihenfolge per Ziehen. Standard wie bisher (6 Zeilen), der Kokon-Zähler ist eine der neuen Zeilen zum Einschalten. Slayer-XP/h, RNG, RNG-Wert/h und LVL gibt es nur als Auswahl (Standard aus, Nutzerwunsch 0.2.5).
- `core/stats/PanelRow` (Zeilen), `PanelStats` (Zahlen je Ansicht), `hud/SessionPanel` (Zeichnen), `gui/PanelRowsScreen`, Config `sessionRows` (Name → an/aus, Reihenfolge = Anzeige).
- Kokons zählen erst ab dieser Version (Zeile „YOU COCOONED YOUR SLAYER BOSS“, gehört zum laufenden Run: `Run.cocooned()`, `RunEntry.cocoon`).

### C38 · Ansicht „Today“ 🟢 P3 (neu) – gebaut 0.3.33
- Session-Panel umschaltbar Session → Today → Total (Knopf im Inventar oder „Panel Shows“). Today überlebt Reset und Neustart, beginnt um Mitternacht (Ortszeit) neu und wird wie Total nie neu bewertet. `RecordStore.today` (`AllTime`), `BlazeConfig.sessionView()`.

### C39 · Session läuft von selbst weiter 🟢 P3 (neu) – gebaut 0.3.33
- Eine mit „Stop“ angehaltene Session läuft weiter, sobald der Quest-Fortschritt steigt oder ein Boss erscheint; „Quest started“ allein reicht nicht (Auto-Slayer). 10 s Schonzeit nach „Stop“. Schalter „Resume session automatically“ (Standard an). `core/state/AutoResume`, `Session.resume`.

### C40 · Tracker für alle Slayer 🟢 P1 (neu) – gebaut 0.3.42
Zombie, Spider, Wolf, Enderman und Vampire zählen wie Blaze: Bosse, Zeit, Drops, Questkosten, Profit. Jeder Slayer hat eigene Werte (Session, Today, Total), das Panel zeigt den der letzten Quest.
- Sichere Drops ohne Chatzeile (z. B. Wolf Tooth) werden geschätzt.
- Splits gibt es weiter nur für Blaze, Bestzeiten seit C42 und das RNG-Meter seit 0.3.44 für alle.
- SkyHanni-Import (0.3.46): jeder Slayer einmal in Total übernehmbar und wieder entfernbar, ohne doppelt zu zählen.

### C42 · Rekorde je Stufe für alle Slayer 🟢 P2 (neu) – gebaut 0.3.45
Schnellster Spawn, Kill und schnellste ganze Quest je Slayer und Stufe. Blaze behält seine Werte aus C1/C17 (`SplitRecords`), die anderen stehen in `TierStats` (`AllTime.tiers`).
- Zu sehen unter Stats › Personal Bests und im Session-Panel („Best kill T4“, „PB T4“).
- Zählt nur, was genau gemessen ist: Quest von Anfang an gesehen, Stufe bekannt, kein Lag (Schalter wie bei Blaze). Steht der Boss nach einem Kokon ohne Spawnphase da, zählt keine Zeit. War der Fortschritt in der Sidebar verdeckt, zählt nur der Kampf.
- Der alte, über alle Stufen gemischte Wert (`AllTime.bestKillMs`) wird keiner Stufe zugeordnet.

### C41 · Slayer vergleichen 🟢 P2 (neu) – gebaut 0.3.43
Stats › Compare zeigt für jeden Slayer und jede Stufe Bosse, Zeit pro Boss, XP/h und Profit/h. Sortierbar nach jedem der drei Werte.
- Gerechnet wird mit der reinen Questzeit ohne Pausen. Gescheiterte Quests kosten Zeit und Coins.
- Stufen zählen ab 0.3.47. Ältere Bosse stehen nur in der Zeile des Slayers, ihre Zahl wird angezeigt. Blaze wird aus der Historie gefüllt.
- `core/stats/SlayerCompare` (Rechnung), `core/stats/TierStats` (gespeichert in `AllTime.tiers`).
