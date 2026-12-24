# B – Kampf

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`


### B1 · Attunement XL + Vorschau ⭐ 🟢 P1
**Was:** Aktuelles Attunement des eigenen Bosses bzw. des Dämons, dem man am nächsten ist – groß unter dem Fadenkreuz.
**Quelle:** S9 (`ASHEN ♨8` usw.), S40.
**Anzeige:**
```
        AURIC  ·  5
   nächstes: CRYSTAL
```
- Farben: Ashen dunkelgrau, Spirit weiß, Crystal türkis, Auric gelb, IMMUNE rot (einstellbar).
- **Vorschau ⭐:** Die Reihenfolge ist fest (Ashen → Spirit → Auric → Crystal → Ashen, Wechsel nach 8 Treffern; BLAZE-MECHANIKEN). Bei ≤ 2 verbleibenden Treffern wird „nächstes: …“ hervorgehoben, damit man den Dolch rechtzeitig umstellen kann. Abschaltbar.
- Kurzes Aufblinken beim Wechsel; optional dezenter Ton (aus).
- Bei Dämonen (ab T2): Quazii nur Spirit/Crystal, Typhoeus nur Ashen/Auric – Vorschau entsprechend.
**Abnahme:** Wechsel wird ≤ 2 Ticks nach der Nametag-Änderung angezeigt; ohne eigenen Boss unsichtbar.

### B2 · Dolch-Helfer ⭐ 🟢 P1
**Quelle:** S10 (Dolch-Linien), S33 (Lore „Attuned:“), S32 (Titel beim Umschalten), eigene Hotbar.
- **Hotbar-Rahmen ⭐:** Slot mit dem passenden Dolch bekommt einen Rahmen in Attunement-Farbe; ist der richtige Dolch in der Hand, aber falsch eingestellt → Rahmen blinkt rot + Text „Rechtsklick: AURIC“.
- **Status-Zeile** (wie SH): beide Dolche nebeneinander, jeweils aktives Attunement, das passende grün markiert.
- Kein Dolch in der Hotbar → Hinweis „Kein Blaze-Dolch“ (nur während Quest).
- **Es wird nie automatisch gewechselt oder geklickt.**

### B3 · Boss-HP & Phasenbalken ⭐ 🟢 P1
**Quelle:** S8 (HP aus Nametag), S12 (Max-HP pro Tier als Fallback), S11 (Phasen).
```
T4  Phase 2/3  ▕███████████░░░░░░░▏ 61.2M / 150M
              Dämonen bei 50M  ·  noch 11.2M
```
- T1/T2: Markierung bei 50 %; T3/T4: bei 66,7 % und 33,3 %.
- **Split-Ankündigung ⭐:** „Dämonen bei … · noch …“ und bei T3/T4 in Phase 3 „Fire Pits aktiv“.
- In der Dämonenphase: „Dämonenphase“ statt Balken (Boss-Tag ist dann teils weg).
- Farbverlauf grün → gelb → rot pro Phase.
- HP-Parser: `2.5M❤`, `150k❤`, `1,234❤`, `45M❤`, mit/ohne Farbcodes, Nametag endet auf ` 0❤` = tot.

### B4 · Dämonen-Panel 🟢 P2
**Quelle:** S11a/b, S12b, S9.
Kleine Liste während der Dämonenphase: `Quazii  3.2M ❤  SPIRIT 4` / `Typhoeus  IMMUNE`. Bei T1 Hinweis „Erst Quazii“, weil Typhoeus erst nach Quazii angreifbar ist.

### B5 · IMMUNE-Warnung 🟢 P2
Wenn Boss/Dämon `IMMUNE` trägt (S9): roter Hinweis „IMMUN – anderes Ziel“. Kurz, nicht nervig (max. alle 3 s).

### B6 · Fire-Pillar-Countdown 🟢 (Ton 🟡) P3 – Standard AUS (Wunsch des Nutzers)
**Quelle:** S13 (`7s 8 hits`), S37 (Startsound).
```
   PILLAR  4s  ·  8 Treffer
```
- Farbe: grün (≥ 5 s) → gelb (3–4 s) → rot blinkend (≤ 2 s).
- Nur Säulen ≤ 22 Blöcke vom eigenen Boss (Fallback: vom Spieler, wenn der Boss in der Dämonenphase weg ist) – sonst sieht man fremde Säulen (Vorbild SB).
- Treffer runterzählen, sobald sich der Nametag ändert.
- Ton 🟡: optional bei einstellbarer Sekunde (Standard aus).
- Option 🟡 „nächste Säule in ~Xs“ (Pillars kommen alle 20 s) – Prognose, daher standardmäßig aus.

### B7 · Fire-Pits-Warnung ⭐ 🟢 P2
**Quelle:** S34 (T3/T4 ab 33 % HP), B3.
- **Vorwarnung ⭐:** ab 36 % HP „Fire Pits gleich“ (Schwelle einstellbar).
- Beim Unterschreiten von 33 %: Titel „FIRE PITS!“ für 2 s (wie SH), optional Ton.

### B8 · Zeitlimit-Warnung ⭐ 🟢 P2
**Quelle:** S31 (Timer-Stand `mm:ss` am eigenen Boss).
Restzeit klein im Boss-Panel; bei < 30 s gelb, < 10 s rot + optional Ton. Verhindert „Quest failed“ durch Zeitablauf.

### B9 · Twilight-Arrow-Poison 🟢 P3
**Quelle:** S39 (`ᛤ` am Boss-Tag).
Kleines Symbol im Boss-Panel mit Restzeit (ca. 20 s) – damit man weiß, wann man neu vergiften muss.
- Optional (Standard aus): Ton + Hinweis „Poison läuft ab“, wenn nur noch 3 s übrig sind – einmal je Auftragen.

### B10 · → siehe G3

### B11 · Partikel ausblenden 🟡 P3 (Standard aus) – gebaut 0.3.33
Alle Partikel im Smoldering Tomb ausblenden (Nutzerwunsch), sobald die Sidebar dieses Gebiet zeigt. Option „Particles in Boss Fight“ zeigt sie, solange der eigene Boss lebt. Andere Mods machen das; gelb, weil es die Sicht verändert. `core/prep/ParticleRule` (wann), `mc/ParticleHider` (leert nur die eigene Partikel-Anzeige, keine Pakete). Feuerbälle und Sounds bleiben, wie sie sind.

### B12 · Boss einfärben 🟡 P3 (Standard aus)
Boss/Dämonen in Attunement-Farbe tönen – **nur wenn sichtbar, niemals durch Wände** (kein Glow-Umriss durch Blöcke). Wenn unklar, ob erlaubt: weglassen.

---

## Weitere Features

### B13 · Boss-Kompaktzeile 🟢 P2
- Eine Zeile statt mehrerer Panels: `T4 · P2/3 · 61.2M · AURIC 5 · ⌛2:41`. Für Spieler mit wenig Platz oder im Fokus-Modus (F2).

### B14 · Live-DPS ⭐ 🟢 P2
- Aus HP-Änderungen des eigenen Bosses (S8): gleitendes Fenster 3 s → „DPS 1.4M/s“; Ø-DPS je Phase.
- Dämonenphasen werden separat gerechnet (Boss-HP steht dann still), Heilung durch ROFLcopter wird als negative Spitze ignoriert.

### B15 · Kill-Prognose ⭐ 🟢 P2
- „Kill in ~0:44“ = Rest-HP ÷ aktuelle DPS + erwartete Dauer der noch kommenden Dämonenphasen (Ø aus eigener Historie, C29).
- Erst nach 5 s Kampf anzeigen, geglättet, nie springen lassen (max. ±2 s pro Sekunde ändern).

### B16 · Attunement-Ring ⭐ 🟢 P3
- Kompakte Darstellung des ganzen Zyklus `ASHEN → SPIRIT → AURIC → CRYSTAL` als vier Punkte, aktueller hervorgehoben. Hilft, die Reihenfolge zu lernen.

### B17 · Fadenkreuz-Färbung ⭐ 🟢 P2
- Das eigene Fadenkreuz wird in der Attunement-Farbe gezeichnet, wenn der gehaltene Dolch passend eingestellt ist; rot, wenn falsch; normal, wenn kein Dolch. Ändert nur die Farbe des eigenen Fadenkreuzes.

### B18 · Treffer-Feedback ⭐ 🟢 P3
- Kleines „−1“ neben dem Fadenkreuz, wenn die Trefferzahl am Attunement-Tag sinkt (richtiger Treffer); rotes „✖“, wenn S24 kommt. Dauer 300 ms, abschaltbar.

### B19 · Ziel-Anzeige 🟢 P2
- Name, HP und Attunement des Mobs unter dem Fadenkreuz (Minecraft-Trefferziel, nur sichtbare Mobs in Nahkampfreichweite). Besonders nützlich in Dämonenphasen.

### B20 · Dämonen-Angreifbarkeit 🟢 P2
- Im Dämonen-Panel je Dämon `ANGREIFBAR` (good) oder `IMMUN` (bad) aus dem IMMUNE-Tag (S9).
- T1: Hinweis „Erst Quazii – Typhoeus wird danach angreifbar“ (BLAZE-MECHANIKEN).
- T2+: Schild-Paar je Dämon anzeigen (Quazii Spirit/Crystal, Typhoeus Ashen/Auric).

### B21 · Dämonen-Fortschritt ⭐ 🟢 P3
- Gemeinsamer Balken beider Dämonen-HP → „Boss kommt zurück in ~0:12“ (Prognose aus Dämonen-DPS).

### B22 · Pillar-Trefferbalken 🟢 P3 (nur wenn B6 an)
- 8 Segmente unter dem Pillar-Countdown, je Treffer eines weniger (aus `x hits`, S13). Bei 0 grüner Haken für 0,5 s.

### B23 · Pillar-Richtungspfeil 🟡 P3 (Standard aus)
- Kleiner Pfeil am Bildschirmrand, wenn die eigene Säule (≤ 22 Blöcke) außerhalb des Sichtfelds steht. Gelb, weil er die Richtung eines Objekts zeigt, das man gerade nicht sieht. Nie durch Wände zeichnen, nie Linien in die Welt.

### B24 · Pillar-Statistik ⭐ 🟢 P2
- Pro Run: Anzahl Säulen, Zerstörungszeit je Säule, Anzahl explodiert (Säule verschwindet bei 0 s mit Resttreffern > 0).
- In C2/C11: „Ø Säule in 3,1 s zerstört · 1 Explosion in 20 Runs“.

### B25 · Pillar-Rettungshinweis ⭐ 🟢 P3
- Wenn die Säule rechnerisch nicht mehr zu schaffen ist (Resttreffer ÷ eigene Ø-Trefferrate > Restzeit) → Hinweis „Nicht zu schaffen – Wither Cloak / Mithril Coat!“. Nur Hinweis, keine Aktion.

### B26 · Fire-Pits-Grubenwarnung 🟢 P3 (Forschung)
- Jede Grube hat 1,5 s Vorwarnung. Wie sie sichtbar wird (Partikel, Blöcke, Entities), ist unbekannt (❓) → per `/blazeutils log` während Phase 3 bei T3/T4 aufzeichnen, dann entscheiden. Nur umsetzen, wenn die Vorwarnung ohnehin sichtbar ist.

### B27 · ROFLcopter-Warnung 🟢 P3 (Forschung)
- Quazii-Strahl ab T3 (1.500–2.000 True Damage, heilt Quazii). Erkennung ❓ – erst nach Dump. Ziel: kurzer Hinweis „ROFLcopter!“ + Zähler, wie oft er Quazii geheilt hat.

### B28 · Trail-of-Fire-Hinweis 🟢 P3 (Forschung)
- Typhoeus-Feuerspur bei T4. Erkennung ❓ – nur wenn die Spur sichtbar ist (Blöcke/Partikel) und sauber erkennbar.

### B29 · Aura-Schaden-Info 🟢 P3
- Im Boss-Panel die aktuelle Immolate-Stufe: „Aura 575 True DMG/s“ (Werte je Tier/Phase aus BLAZE-MECHANIKEN, in der Config).

### B30 · Eigene-HP-Warnung 🟢 P2
- Liest die eigene HP aus der Actionbar (`❤ 1234/5000`, Signal S44 ❓, `overlay == true`). Unter X % (Standard 30 %) → Rand-Puls (I6) + optional Ton.

### B31 · Phasenwechsel-Banner 🟢 P2
- Beim Erreichen einer Phasengrenze kurz „PHASE 2“ bzw. „DÄMONEN“ in der Mitte (0,8 s, Größe L). Abschaltbar.

### B32 · Boss-verschwunden-Erkennung 🟢 P3
- Boss-Tags weg ohne Kill-Meldung und ohne Dämonenphase für > 5 s → Hinweis „Boss nicht mehr sichtbar (Lag/Despawn?)“; Run wird nicht beendet, bis die Sidebar es bestätigt.

### B33 · Hellion-Effizienz live ⭐ 🟢 P2
- Anteil richtiger Treffer im laufenden Kampf: richtige = Abnahmen des ♨-Zählers, falsche = S24 + S25. Anzeige „Treffer 94 %“ im Boss-Panel, Verlauf in C5.

### B34 · Phasen-Tipps 🟢 P3
- Kurze Hinweise je Tier/Phase, z. B. „T4 Phase 3: Fire Pits – in Bewegung bleiben“, „T2: Dämonen haben Schilde – Dolch umstellen“. Einmal pro Kampf, abschaltbar (für Einsteiger, siehe M10).

### B35 · Kampf-Zeitleiste ⭐ 🟢 P2
- Dünne Leiste unter dem Boss-Panel: Marker für Spawn, Säulen (orange), Phasengrenzen (weiß), Dämonen (violett), Fire Pits (rot), Tod (✖), falsche Treffer (kleine rote Striche).
- Nach dem Kill groß im Run-Detail (C11) und als Grundlage für den Fehler-Coach (M6).

### B36 · Fremde-Objekte-Filter 🟢 P1
- Säulen, Dämonen und Attunement-Tags werden nur ausgewertet, wenn sie zum eigenen Boss gehören (Abstand zum eigenen Spawner-Stand S7, Fallback Spielerposition). Verhindert Fehlalarme in vollen Lobbys.

### B37 · Boss-Nametag aufräumen 🟡 P3 (Standard aus)
- Den Hypixel-Nametag-Stapel über dem eigenen Boss ausblenden und durch eine saubere Zeile im Obsidian-Stil ersetzen (wie SkyHanni). Gelb, weil die Darstellung von Entities verändert wird.

### B38 · Zeitlimit-Warnung 🟢 P2 (neu)
- Kill-Prognose (B15) passt 3 s lang nicht mehr in den sichtbaren Boss-Timer (S8) → Warnung „ZEITLIMIT IN GEFAHR“ + nötige DPS („Brauchst ~2,1M/s, jetzt 1,6M/s“). Einmal, erneut erst nachdem die Prognose wieder gepasst hat.

### B39 · PB-Tempo 🟢 P2 (neu)
- HUD-Element: nötige DPS, um die eigene Bestzeit noch zu schlagen (Rest-HP ÷ (PB − bisherige Zeit − kommende Dämonenphasen)), daneben die aktuellen DPS. Grün = schnell genug, rot = zu langsam, „PB nicht mehr drin“.

### B40 · Hotbar-Markierung 🟢 P2 (neu)
- Rahmen in Attunement-Farbe um den Hotbar-Slot, in dem der passende Dolch liegt (nur im eigenen Bosskampf, nur wenn er nicht schon gewählt ist). Der B2-Hinweis nennt zusätzlich „(Slot 3)“. Gewechselt wird vom Spieler.

### B41 · Dämonen-Countdown 🟢 P3 (neu)
- Boss-Panel: „Dämonen bei 100M (4s)“ – Sekunden bis zur nächsten Dämonen-Schwelle aus Rest-HP und aktuellen DPS (B14). Über 99 s oder ohne DPS wird nichts gezeigt.

### B42 · Flare-Timer 🟢 P2 (neu, Standard aus) – gebaut 0.3.33
- HUD-Element „flare“: Typ und Restzeit der stärksten Flare in Reichweite (3 min, 40 Blöcke), „out of range“ bei mehr Abstand, „expired“/„too far away“ für 8 s nach dem Ende.
- **Quelle:** S51 – Kopf-Textur des Rüstungsständers (die Uhr startet, wenn er auftaucht) und zwei Chatzeilen. Fremde Flares zählen mit, ihr Buff gilt für alle in Reichweite. Bleibt ein Ständer liegen, verschwindet die Anzeige 30 s nach Ablauf. `core/prep/FlareTimer`, `mc/GearReader`.
