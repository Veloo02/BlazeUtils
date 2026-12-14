# Blaze Slayer – Spielmechaniken (Faktenblatt)

Quelle: Hypixel SkyBlock Wiki, Seite „Inferno Demonlord“ (abgerufen Dezember 2026), ergänzt durch Werte aus SkyHanni/Skyblocker. Hypixel ändert Werte öfter – Zahlen deshalb **in der Config** halten, nicht fest im Code.

## Tiers

| Tier | Mob-Lv | Questkosten | Combat XP zum Spawnen | Slayer-XP | Boss-HP | Dämonen-HP (je) |
|---|---|---|---|---|---|---|
| I | 436 | 10.000 | 6.000 | 5 | 2,5 M | 500 k |
| II | 551 | 25.000 | 10.000 | 25 | 10 M | 1,75 M |
| III | 695 | 60.000 | 14.000 | 100 | 45 M | 5 M |
| IV | 825 | 150.000 | 28.000 | 500 | 150 M | 10 M |

- Voraussetzung für T1: Voidgloom Seraph T3 getötet.
- Combat-XP-Anforderung für T2–T4 wurde im Oktober 2026 gesenkt (vorher 14.400 / 18.000 / 36.000).
- Ein Tier V ist im Wiki **nicht** aufgeführt (Skyblocker hat nur vorsorglich einen fünften XP-Wert 1.500).
- Auto-Slayer zieht die Questkosten von der Bank ab (Chat-Meldung, siehe HYPIXEL-SIGNALS S28).
- Slayer-XP pro Level: 10 · 30 · 250 · 1.500 · 5.000 · 20.000 · 100.000 · 400.000 · 1.000.000.
- Mayor-Boni: „Slayer XP Buff“ ×1,25 · „Work Smarter“ ×1,5.

## Gebiete
Crimson Isle: **Smoldering Tomb**, **Stronghold** (SkyHanni zählt auch **The Wasteland** dazu). Dort ist der Effekt **Smoldering** (Re-heated Gummy Polar Bear, 1 h) nötig – SkyHanni warnt, wenn er fehlt.

## Phasen (Demonsplit)
| Tier | Split bei | Ablauf |
|---|---|---|
| I | 50 % HP | Quazii angreifbar, Typhoeus immun und stößt Spieler im 5-Block-Radius weg; stirbt Quazii, wird Typhoeus angreifbar; stirbt Typhoeus, kehrt der Boss zurück |
| II | 50 % HP | Beide Dämonen bekommen einen Schild: **Quazii wechselt Spirit/Crystal**, **Typhoeus wechselt Ashen/Auric**; Immunität wechselt mit dem Schild |
| III | 66,7 % und 33,3 % | zweimal Dämonenphase |
| IV | 66,7 % (100 M) und 33,3 % (50 M) | zweimal Dämonenphase |

→ Für Splits/Phasenbalken: **T1/T2 = 2 Kampfphasen, T3/T4 = 3 Kampfphasen**, dazwischen Dämonenphasen. Während der Dämonenphase ist das Boss-Nametag zeitweise weg.

## Fähigkeiten
- **Immolate (alle):** schnelle Feuerbälle (nur Rückstoß) + True Damage pro Sekunde im Aggro-Radius. Flat-Werte seit Juli 2026 (bei 100 % / 66 % / 33 % HP): T1 45/65/115 · T2 65/130/190 · T3 80/160/320 · T4 385/575/955.
- **Hellion Shield (ab T2):** 99 % Schadensreduktion. Nur direkte Treffer mit Blaze-Slayer-Dolch im **passenden Attunement** gehen durch. **Attunement wechselt nach 8 richtigen Treffern**, Reihenfolge **Ashen → Spirit → Auric → Crystal → Ashen**. Ferocity zählt nicht, Venomous reduziert; Thunderlord, Crimson Swipes, Fire Aspect voll.
- **Fire Pillars:** T2 ab 50 %, T3 ab 66,7 % (30 M), T4 ab 66,7 % (100 M); **alle 20 s**. Feuerball lädt 3,5 s, dann 4 Blöcke hohe Säule. **7 s Zeit, 8 Linksklicks** (alle 2 Treffer –1 Block). Sonst True Damage = 1000 × max HP an alle (Wither Cloak Sword / Mithril Coat blocken). Seit Juli 2026 ohne Wisp-Pet zerstörbar.
- **ROFLcopter (Quazii, ab T3):** rotierender Strahl, 1.500 True Damage (laut Changelog 2.000), heilt Quazii um 20 % (T3 1 M, T4 2 M).
- **Trail of Fire (Typhoeus, T4):** 1.350 True Damage bei Kontakt (Changelog: 1.800).
- **DDR Apocalypse / Fire Pits (T3/T4):** ab 33,3 % HP bis zu 5 Feuergruben nahe dem Spieler, **1,5 s Vorwarnung**; Stehen im Feuer = 3× Phase-3-True-Damage pro Sekunde.
- Zeitlimit: Der Boss trägt ein Nametag mit `mm:ss` (Restzeit) – läuft es ab, scheitert die Quest.

## Dolche
| Linie | Stufen | Attunements |
|---|---|---|
| Twilight | Twilight Dagger → Mawdredge Dagger → Deathripper Dagger | **Spirit + Crystal** |
| Firedust | Firedust Dagger → Kindlebane Dagger → Pyrochaos Dagger | **Ashen + Auric** |
- Rechtsklick wechselt das Attunement des Dolchs, Hypixel zeigt dazu einen Titel. Aktives Attunement steht in der Lore („Attuned: …“).
- **Twilight Arrow Poison:** Symbol `ᛤ` (U+16E4) erscheint am Boss-Nametag, sichtbar ca. 20 s (Beobachtung aus BlazeOverlay).

## Minibosses (ab T3, 20 % Chance pro passender Combat-XP, mind. 19 % Questfortschritt seit dem letzten)
| Name | Lv | HP | ab Tier | Belohnung |
|---|---|---|---|---|
| Flare Demon | 381 | 8,75 M | III | 1 Derelict Ashe, +2.857 Combat XP |
| Kindleheart Demon | 456 | 17,5 M | IV | 2 Derelict Ashe, +3.420 Combat XP |
| Burningsoul Demon | 522 | 35 M | IV | 5 Derelict Ashe, +3.915 Combat XP |
Ab T4 können zwei Minibosses auftauchen; der stärkere mit 1:5 Chance.

## Drops (T4, Chance pro Roll, Klammer = benötigtes Blaze-Slayer-Level)
Derelict Ashe 64–96 (100 %, **erscheint nie im Chat**) · Enchanted Blaze Powder 16 (5 %, LVL 1) · Bundle of Magma Arrows (5 %, 1) · Wisp's Ice-Flavored Water I Splash Potion (2,5 %, 1) · Lavatears Rune (2,5 %, 2) · Mana Disintegrator (2,5 %, 2) · Scorched Books (1 %, 2) · Gabagool Distillate 32 (5 %, 3) · Kelvin Inverter (2,5 %, 3) · Inferno Demonlord Shard (2 %, 3) · Scorched Power Crystal (2,5 %, 4) · Archfiend Dice (1 %, 4) · Enchanted Book Smoldering VI (0,25 %, 4) · Fine Opal Gemstone 1–2 (2,5 %, 5) · Paragon Shard (0,1 %, 5) · Enchanted Book Duplex I (2 %, 6) · Fiery Burst Rune (0,25 %, 6) · **High Class Archfiend Dice** (0,25 %, 7) · **Subzero Inverter** (0,1 %, 7) · **Wilson's Engineering Plans** (0,1 %, 7) · **Enchanted Book Sharpness VII** (0,05 %, 7, neu seit 7.12.2026) · Flame Dye (0,0004 %)
- T1–T3 haben eine Teilmenge davon mit kleineren Mengen (Details im Wiki).
- **Magic Find** wirkt seit SkyBlock 0.27.3 auch auf garantierte Drops (laut BlazeOverlay); Drop-Meldungen enden auf `(+123% ✯ Magic Find)`.
- Smoldering VI hat im Oktober 2026 Fire Aspect III ersetzt.

## Nützliche Ausrüstung (laut Wiki-Tipps)
Spirit Mask oder Phoenix-Pet (Schutz bei Fehlern), One For All, Opal-Gemstones gegen True Damage, Wither Cloak Sword / Mithril Coat gegen Pillar, Wisp's Ice-Flavored Water.
