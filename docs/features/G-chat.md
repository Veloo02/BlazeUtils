# G – Chat-Filter

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`


**Warum 🟢:** Nachrichten nur im **eigenen** Chat ausblenden ändert nichts am Spiel und verschafft keinen Vorteil – rein kosmetisch. SkyHanni, Skyblocker und NoFrills machen das seit Jahren. (Vorher als 🟡 eingestuft, nach nochmaliger Prüfung korrigiert.)

**Technik-Pflicht für Claude Code:** Ausblenden über `ClientReceiveMessageEvents.ALLOW_GAME` (gibt `false` zurück). Ausgeblendete Nachrichten lösen **nicht** mehr `GAME` aus, sondern `GAME_CANCELED` → der Zustandsautomat (A2), Drop-Log (D1), Profit (D2), Dolch-Disziplin (C5) und RNG-Meter (D4) müssen die Nachricht **trotzdem** bekommen. Lösung: alle Signale an **einer** Stelle lesen, bevor der Filter entscheidet (z. B. in `ALLOW_GAME` zuerst an den Signal-Verteiler geben, dann filtern). Filter blendet nur aus – er verändert keine Pakete und schickt nichts.

### G0 · Chat-Filter-Menü 🟢 P1
- Eigene Seite im Einstellungsmenü „Chat-Filter“ mit **Haupt-Schalter „Chat-Filter an/aus“** (aus = alles wird normal angezeigt).
- Darunter die Gruppen G1–G5, jede mit eigenem Schalter.
- Knöpfe: **„Alle ausblenden“**, **„Alle anzeigen“**, **„Standard“** – für die ganze Seite und je Gruppe.
- Befehle: `/blazeutils chat` (öffnet die Seite), `/blazeutils chat on|off` (Haupt-Schalter), `/blazeutils chat drops all on|off`.
- Option „Nur während einer Blaze-Quest filtern“ (Standard: aus = immer filtern, weil die Slayer-Meldungen bei allen Slayern gleich aussehen).
- Zähler „heute X Meldungen ausgeblendet“ unten auf der Seite (zur Kontrolle, dass der Filter greift).

### G1 · Slayer-Meldungen ausblenden 🟢 P1 (Standard: an)
Einzeln schaltbar, alle standardmäßig **ausgeblendet** (Quelle S1, S1b, S5a, S5b, S26, S41, S17):
| Meldung (bereinigt) | Schalter |
|---|---|
| `SLAYER QUEST STARTED!` | Quest gestartet |
| `» Slay 28,000 Combat XP worth of Blazes.` | Quest-Ziel |
| `NICE! SLAYER BOSS SLAIN!` | Boss getötet |
| `SLAYER QUEST COMPLETE!` | Quest abgeschlossen |
| `Blaze Slayer LVL 7 - Next LVL in 81,500 XP!` / `… LVL MAXED OUT!` | Level-Zeile |
| `» Talk to Maddox to claim your Blaze Slayer XP!` | Maddox-Hinweis |
| `RNG Meter - 123,456 Stored XP` | RNG-Meter-Zeile (Standard: **anzeigen**, weil nützlich) |
| `SLAYER QUEST FAILED!` / `Your Slayer Quest has been cancelled!` | Fehlschlag (Standard: **anzeigen**, damit man es merkt) |
| `LVL UP! ➜ Blaze Slayer LVL 8` | Level-Up (Standard: **anzeigen**) |
- Hypixel schickt den Quest-Block mit Leerzeilen/Trennlinien drumherum → leere oder reine Strich-Zeilen, die **direkt** vor/nach einer ausgeblendeten Meldung kommen (gleicher Tick), mit ausblenden, damit keine Lücken im Chat bleiben. Genaues Aussehen per Dump prüfen.

### G2 · Drop-Filter mit Schalter pro Item ⭐ 🟢 P1
**Was:** Jede Blaze-Drop-Meldung hat einen eigenen Schalter „anzeigen / ausblenden“. Standard: **nur die RNG-/Seltendrops anzeigen**, alles andere ausblenden.
**Erkennung:** S16 – Präfix (`RARE DROP!`, `VERY RARE DROP!`, `CRAZY RARE DROP!`, `INSANE DROP!`, `PRAY TO RNGESUS DROP!`, …), danach Item in Klammern, evtl. mit Menge `(5x Item)`, am Ende `(+123% ✯ Magic Find)`. Zuordnung **über den Itemnamen**, nicht über das Präfix (das Präfix kann sich je nach Item ändern).

| Item | Chance (T4) | Standard |
|---|---|---|
| Enchanted Blaze Powder | 5 % | ausblenden |
| Bundle of Magma Arrows | 5 % | ausblenden |
| Wisp's Ice-Flavored Water I Splash Potion | 2,5 % | ausblenden |
| Lavatears Rune I | 2,5 % | ausblenden |
| Mana Disintegrator | 2,5 % | ausblenden |
| Scorched Books | 1 % | ausblenden |
| Gabagool Distillate | 5 % | ausblenden |
| Glowstone / Blaze Rod / Magma Cream / Nether Wart Distillate | (Spawnphase) | ausblenden |
| Kelvin Inverter | 2,5 % | ausblenden |
| Inferno Demonlord Shard | 2 % | ausblenden |
| Scorched Power Crystal | 2,5 % | ausblenden |
| Archfiend Dice | 1 % | ausblenden |
| Fine Opal Gemstone | 2,5 % | ausblenden |
| Enchanted Book (Duplex I) | 2 % | ausblenden |
| Enchanted Book (Smoldering VI) | 0,25 % | **anzeigen** |
| Fiery Burst Rune I | 0,25 % | **anzeigen** |
| **High Class Archfiend Dice** | 0,25 % | **anzeigen** |
| Subzero Inverter | 0,1 % | **anzeigen** |
| Wilson's Engineering Plans | 0,1 % | **anzeigen** |
| Paragon Shard | 0,1 % | **anzeigen** |
| Enchanted Book (Sharpness VII) | 0,05 % | **anzeigen** |
| Flame Dye | 0,0004 % | **anzeigen** |
| Miniboss-Drops (Derelict Ashe von Minibosses) | – | ausblenden |
| **Unbekannter Drop** (nicht in der Liste) | – | **anzeigen** (sicherer Standard, falls Hypixel neue Drops hinzufügt) |

- Schwelle als Schnellwahl: „Alles unter X % anzeigen“ (Standard 0,25 %) – setzt die Schalter automatisch, einzelne Items bleiben danach trotzdem umschaltbar.
- Die Liste steht in der Config (Itemname, Chance, Standard), damit neue Drops ohne Neubau ergänzt werden können.
- Wichtig: Auch ausgeblendete Drops zählen weiter für Drop-Log (D1), Trockenphasen und Profit (D2).
- Gilt nur für Drop-Meldungen, die während/kurz nach einer **Blaze**-Quest kommen (sonst würden gleichnamige Drops anderer Inhalte mitgefiltert) – Ausnahme abschaltbar.

### G3 · Hellion-Shield-Spam ausblenden 🟢 P1 (Standard: an)
`Strike using the … attunement on your dagger!` (S24) und `Your hit was reduced by Hellion Shield!` (S25). Werden trotzdem für C5 gezählt; optional stattdessen kleiner Zähler im Attunement-HUD (B1).

### G4 · Sonstiger Slayer-Kram 🟢 P2 (Standard: an)
- `You received kill credit for assisting on a slayer miniboss!` (S23)
- `✆ RING... ` – Maddox-Anruf (S42)
- `Took 1.9k coins from your bank for auto-slayer...` (S28) – Standard: anzeigen
- Miniboss-Spawn im Chat (S20) – Standard: anzeigen (E5 zeigt ihn sowieso groß)

### G5 · Kompakt-Zusammenfassung ⭐ 🟢 P2 (Standard: aus)
Statt vieler Einzelzeilen nach dem Kill **eine** eigene Zeile:
`✔ T4 · 2:58.4 · Drops: 2× Magma Arrows, Kelvin Inverter · RNG 62 %`
Hover über die Zeile zeigt die ausgeblendeten Original-Meldungen. Damit verliert man keine Info, hat aber einen ruhigen Chat. Wird als **lokale** Client-Nachricht angezeigt, nicht gesendet.

---

## Weitere Features

### G6 · Einheitliche Mod-Meldungen 🟢 P1
- Alle eigenen Chatzeilen mit Präfix `◆ Inferno` (Akzentfarbe), Rest in `text.secondary`; Werte hervorgehoben. Immer lokale Client-Nachrichten, nie gesendet.

### G7 · Drop-Zeilen verschönern ⭐ 🟢 P2 (Standard aus)
- Originale Drop-Meldung durch kompakte Zeile ersetzen: `◆ VERY RARE · Kelvin Inverter · 1,2M · nach 38 Bossen` (Hover: Original-Text). Ausgeblendete Drops (G2) bleiben ausgeblendet.

### G8 · Gleiche Meldungen stapeln 🟢 P3 (Standard an seit 0.3.33)
- Jede wiederholte Chatzeile wird zu einer Zeile mit `(×300)` zusammengefasst (Nutzerwunsch: alle Zeilen, ohne Limit, auch wenn andere dazwischen stehen, auch über einen Serverwechsel). Die Zeile rutscht dabei nach unten. Geändert wird nur die Anzeige, andere Mods lesen jede Zeile.

### G9 · Schlüsselwörter hervorheben 🟢 P3
- Eigener Name, „Inferno“, Carry-Kunden (J1) in Akzentfarbe hervorheben; Liste editierbar.

### G10 · Filter-Vorschau 🟢 P2
- Im Chat-Filter-Menü Beispielzeilen mit Markierung „wird angezeigt“ / „wird ausgeblendet“ – reagiert sofort auf Schalter.

### G11 · Verlauf ausgeblendeter Meldungen ⭐ 🟢 P1
- `/blazeutils chat log` zeigt die letzten 200 ausgeblendeten Zeilen mit Uhrzeit und Grund (Regel). Sicherheitsnetz, damit nie etwas Wichtiges verschwindet.

### G12 · Eigene Filterregeln 🟢 P3
- Regex + Aktion (ausblenden / hervorheben / in Kompakt-Zeile sammeln), Testfeld im Menü (R2).

### G13 · Andere Slayer mitfiltern 🟢 P3
- Option: Quest-Meldungen auch bei Revenant, Tarantula, Sven, Voidgloom, Vampire ausblenden (die Texte sind identisch). Standard: nur Blaze-Quests.

### G14 · Ruhiger Chat im Bosskampf ⭐ 🟢 P3 (Standard aus) – gebaut 0.3.34
- Chat › Messages › Chat Display › „Quiet Boss Fight“. Vom Spawn bis zum Kill (oder Tod, Abbruch, Serverwechsel, spätestens 4 min) stehen nur Boss-Zeilen, Drops, Schaden/Cooldown/„You …“, Neustart-Warnungen, Einladungen und private Nachrichten im Chat. Alles andere wartet und erscheint danach direkt über den Kill- und Drop-Zeilen, gestapelt wie sonst auch (G8).
- Option „Party & Guild in Boss Fight“ (`ChatFilterSettings.quietFriends`, Standard aus) lässt Party, Gilde und Co-op sofort durch.
- Chat öffnen zeigt sofort alles; bis 3 s nach dem Schließen wird nichts zurückgehalten (Antwort auf die eigene Zeile oder einen Befehl).
- Welche Zeile wichtig ist, entscheidet `core/chat/QuietChat.important` – geprüft gegen 17 echte Kämpfe aus den Nutzer-Logs. Unbekannte Zeilen warten.

### G15 · Drops erst ab X Coins 🟢 P3 (neu) – gebaut 0.3.33
- Chat › Drops › „Minimum Drop Value“ (Eingabe wie `250k`, `1.5M`, leer = aus). Mit Mindestwert entscheidet Preis × Menge statt der Standard-Liste; einzeln ausgeschaltete Items bleiben aus, ohne Preis gilt die Liste. Config `ChatFilterSettings.dropMinCoins`.

### G16 · Chatfenster zum Ausblenden 🟢 P2 (neu) – gebaut 0.3.34
- `/blazeutils hide` (`/bu hide`) oder Chat › Messages › Chat Display › „Hide Chat Lines“ öffnet ein eigenes Fenster mit den letzten 200 verschiedenen Zeilen und [Hide] dahinter. **Kein Knopf hinter normalen Chatzeilen** (Nutzerwunsch).
- Zahlen dürfen immer abweichen. Wörter, die wechseln (Spielername …), klickt man in der ausgeblendeten Zeile an; ein Rang davor geht mit. Reiter „Hidden“: alle Regeln mit Zähler und [Show].
- Geklickte Zeilen bleiben im Fenster an ihrem Platz und neue kommen erst per Knopf dazu, damit unter der Maus nichts springt. Undo setzt die Zeile auch im Chat an ihre alte Stelle zurück.
- `core/chat/HideRule|RecentLines`, `gui/ChatHideScreen`, Config `ChatFilterSettings.hideLines`. Ausgeblendetes steht im Verlauf (G11) als „Hidden by you“.

### G17 · Drops anderer Slayer 🟢 P2 (neu, Standard an) – gebaut 0.3.36
- Chat › Drops › „Other Slayers“: Bei Zombie, Spinne, Wolf, Enderman und Vampir verschwindet jede Drop-Zeile, außer das Item ist mindestens 25M **pro Stück** wert (Betrag einstellbar). Blaze behält seine eigene Drop-Liste.
- Erkannt über Sidebar (Fortschritt steigt oder Boss da) und Quest-Zeilen, bis 15 s nach dem Kill (`core/state/OtherSlayer`). Eine offene Quest allein reicht nicht, sonst wären beim Farmen alle Drops weg.
- Ist der Slayer gerade nicht erkennbar, zählt die Schreibweise: Slayer-Bosse setzen ihr Item in Klammern, normale Mobs nicht (S55).
- Preis = Markt (Bazaar, sonst Lowest BIN). Ohne bekannten Preis bleiben CRAZY RARE, INSANE und PRAY TO RNGESUS stehen, der Rest verschwindet. Lieber eine Zeile zu viel als einen Core übersehen.

## Umsetzung 0.3.36
- RNG-Meter-, Quest-, Auto-Slayer-, Combo- und Sack-Zeilen werden nur noch „weich“ ausgeblendet (`ChatHook.SOFT`): Sie kommen an und verschwinden vor dem nächsten Bild aus der Anzeige. Blockiert kämen sie bei SkyHanni nie an, Boss-Zähler und RNG-Anzeige blieben dort stehen.

## Umsetzung 0.2.3
- G7, G8, G9 gebaut, damals Standard aus (Chat › Filter › „Chat-Anzeige“). Ausgeblendete Zeilen (Filter) werden nie umgestaltet.
- G8 ersetzt die vorherige Zeile; klappt die Reflection nicht, bleiben die Zeilen einfach stehen (einmal geloggt).
- Test ohne Hypixel: `/blazeutils chatprobe <Zeile>`.

## Umsetzung 0.3.34
- G8, G14 und G16 laufen in einem Durchgang in `mc/ChatDisplay.update` (vor jedem Bild und jeden Tick): neue Zeile → G16 ausblenden → G14 zurückhalten → G8 stapeln. Die Zeile ist da schon im Chat angekommen, andere Mods haben sie also gelesen.
- Zurückgehaltene Zeilen kommen wie neu angekommene zurück (neue Uhrzeit, sonst wären sie schon verblasst). Rahmen, deren Inhalt schon im Kampf zu sehen war, fallen weg.
- Nach einer einzelnen ausgeblendeten Zeile (Sacks, Loadout, Autopet …) bleibt eine Trennlinie stehen: Sie gehört zum Rahmen der nächsten Meldung (`ChatFilter.SINGLE_LINES`).
- Beim Verlassen des Servers werden zurückgehaltene Zeilen vergessen, Minecraft leert den Chat dann auch.
- Abgelehnt vom Nutzer: [Hide] hinter normalen Chatzeilen, eigener Preis je Item, neue Items von selbst in der Drop-Liste.
