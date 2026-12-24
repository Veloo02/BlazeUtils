# E – Vorbereitung

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`


### E1 · Vorbereitungs-Checkliste ⭐ 🟢 P2
Erscheint in der Spawnphase (oder auf Wunsch dauerhaft), verschwindet, wenn alles ✔ ist:
- ✔/✘ beide Dolch-Linien in der Hotbar (S10)
- ✔/✘ Smoldering aktiv / Gummy-Restzeit > 5 min (E2)
- ✔/✘ frei definierbare Items (z. B. „Wither Cloak Sword“, „Spirit Mask“, „Twilight Arrow Poison“) – Name als Text in der Config
**Nichts wird automatisch angelegt oder benutzt.**

### E2 · Smoldering-/Gummy-Timer 🟢 P2
**Quelle:** S38 (Chat „You ate a Re-heated Gummy Polar Bear“), Effekt-Anzeige (S19).
Restzeit im Session-Panel, Warnung bei < 5 min und bei Ablauf; Warnung, wenn man im Blaze-Gebiet (S30) ohne Smoldering zuschlägt (wie SH).

### E3 · Quest-Erinnerung 🟢 P3
Nach dem Kill: wenn nach 20 s keine neue Quest läuft (und kein Auto-Slayer), dezenter Hinweis „Neue Quest?“. Startet nichts selbst.

### E4 · Falsches-Gebiet-Hinweis 🟢 P3
Blaze-Quest aktiv, aber Sidebar-Gebiet (S30) ist kein Blaze-Gebiet → Hinweis „Hier spawnen keine Blazes für deine Quest“.

### E5 · Miniboss-Alarm & Zähler 🟢 P2
**Quelle:** S20 (Chat), S20b (Namen).
Titel „MINIBOSS: Burningsoul Demon“ + optional Ton; Zähler pro Run/Session im Spawn-Panel. Nur ab T3 relevant.

---

## Weitere Features

### E6 · Ausrüstungs-Regeln ⭐ 🟢 P3
- Frei definierbare Prüfungen: „Item mit Name *X* (Inventar/Rüstung) muss Lore *Y* enthalten“ → Punkt in der Checkliste (E1). Beispiel: Rüstung mit bestimmtem Enchant, Waffe mit Gemstone.

### E7 · Dolch-Stufen-Anzeige 🟢 P3
- Welche Dolche man besitzt (zuletzt im Inventar gesehen) und welche Stufe der Linie als nächstes kommt (Twilight → Mawdredge → Deathripper, Firedust → Kindlebane → Pyrochaos).

### E8 · Pet-Erinnerung 🟢 P2
- Aktives Pet aus Tab-Liste/Widget (Signal S47 ❓). Wunsch-Pet für Blaze einstellbar (z. B. Phoenix); Hinweis bei Quest-Start, wenn ein anderes aktiv ist.

### E9 · Effekt-Übersicht 🟢 P2
- Restzeiten wichtiger Effekte (Smoldering, Wisp's Ice-Flavored Water, weitere frei wählbar) aus Tab-Footer „Active Effects“ (S19 ❓) bzw. Chat beim Einnehmen. Warnung < 5 min.

### E10 · Wardrobe-Notiz ⭐ 🟢 P3
- Merkzettel „Blaze-Set = Wardrobe-Slot 3“, erscheint beim Quest-Start, wenn aktiviert. Es wird nichts automatisch angezogen.

### E11 · Freie-Slots-Check 🟢 P3
- Vor dem Grind mindestens X freie Inventarplätze (Standard 3) → sonst Punkt in der Checkliste.

### E12 · Munitions-Check 🟢 P3
- Anzahl Twilight Arrow Poison bzw. Pfeile im Inventar; Warnung unter Schwellwert.

### E13 · Coins-Check ⭐ 🟢 P3
- Reicht Purse (S18) bzw. Bank für die nächsten N Quests (Questkosten × N)? Hinweis „Noch Geld für 7 T4-Quests“.

### E14 · Eigene Checkliste 🟢 P3
- Manuelle Punkte zum Abhaken (z. B. „Gummys gekauft“, „Booster Cookie aktiv“), Reset pro Session oder täglich.

### E15 · Smoldering-Eintrittswarnung 🟢 P2
- Beim Betreten von Smoldering Tomb / Stronghold / The Wasteland (S30) ohne aktiven Smoldering-Effekt → Titel „Kein Smoldering!“ (Vorbild SkyHanni Gummy Warning).

### E16 · Ausrüstungs-Snapshot ⭐ 🟢 P3
- Beim Kill werden Name von Waffe, Rüstungsteilen und aktivem Pet am Run gespeichert → Vergleich in C22 ohne manuelle Tags.

### E17 · XP-abholen-Erinnerung 🟢 P3
- „Talk to Maddox …“ (S41) gesehen, aber nach 5 min keine neue Quest → dezenter Hinweis. Nichts wird automatisch angeklickt.

### E18 · Loadout-Anzeige 🟢 P3 (neu, Standard aus) – gebaut 0.3.33
- HUD-Element „loadout“: Nummer des zuletzt angelegten Loadouts, mit eigenem Namen („1 Boss, 6 Mobs“ im Menü eintippen). Quelle S52. **Kein** Hinweis auf ein falsches Loadout (Nutzer: „useless“). `core/prep/Loadout`.

### E19 · Pet-Anzeige 🟢 P3 (neu, Standard aus) – gebaut 0.3.33
- HUD-Element „pet“ mit drei Layouts: Card (Kopf, Name in Seltenheitsfarbe, Level, MAX, Zeit seit dem Wechsel, Fortschrittsbalken), One line, Icon only. Quelle S47: Chatzeilen und, falls eingeblendet, der Pet-Block der Tab-Liste (Fortschritt in %). Stand bleibt über Neustarts. `core/prep/PetCheck`, `hud/GearPanels`, `mc/Heads`, Kopf-Texturen in `assets/blazeutils/pets.json` (NotEnoughUpdates-REPO, MIT).
