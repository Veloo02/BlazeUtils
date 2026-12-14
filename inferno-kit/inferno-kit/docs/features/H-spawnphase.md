# H – Spawnphase & Minibosses

Teil des Feature-Katalogs von Inferno Kit · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`

Die Spawnphase (Combat XP sammeln, bis der Boss kommt) macht oft 25–35 % der Zeit aus – hier liegt viel Optimierungspotenzial.

### H1 · Spawn-Panel 🟢 P2
- Ein Panel für die ganze Spawnphase: Fortschrittsbalken (S15), Combat-XP/s, ETA bis Boss (C4), Minibosses dieser Quest, Spawn-Zeit vs. PB.
- Verschwindet beim Boss-Spawn, Werte wandern in die Splits.

### H2 · Mob-Zähler ⭐ 🟢 P3
- Jeder Anstieg der Sidebar-Zahl = ein Kill. Zählt Kills pro Quest und Ø XP pro Kill → „43 Kills bis zum Boss“.

### H3 · Gebiets-Vergleich ⭐ 🟢 P3
- Spawnzeiten je Gebiet (Smoldering Tomb, Stronghold, Wasteland, S30) → „Im Stronghold 12 % schneller“.

### H4 · „Miniboss möglich“-Anzeige ⭐ 🟢 P3
- Wiki-Regel: ab T3, mindestens 19 % Questfortschritt seit dem letzten Miniboss, dann 20 % Chance je XP-Gewinn. Kleines Symbol, sobald wieder ein Miniboss möglich ist.

### H5 · Miniboss-Panel 🟢 P2
- Name, HP (Nametag) und Zeit seit Spawn des aktuellen Minibosses (Flare / Kindleheart / Burningsoul Demon, S20b).

### H6 · Miniboss-Statistik 🟢 P3
- Anzahl je Typ, Ø Killzeit, Anteil an der Spawn-XP (2.857 / 3.420 / 3.915 Combat XP je Miniboss).

### H7 · Spawn-Rate-Trend 🟢 P3
- XP/min der letzten 5 Quests als kleine Balken → wird man schneller oder langsamer?

### H8 · Mob-Namen ausblenden 🟡 P3 (Standard aus)
- Nametags normaler Blazes im Blaze-Gebiet ausblenden (wie SkyHanni „Hide Mob Names“), Minibosses und eigener Boss bleiben sichtbar. Gelb: verändert die Darstellung von Entities.

### H9 · Fremde Slayer-Bosse dimmen 🟡 P3 (Standard aus)
- Bosse anderer Spieler halbtransparent zeichnen (wie SkyHanni „Active Boss Transparency“). Gelb: verändert die Darstellung.

### H10 · Falsche-Mobs-Hinweis 🟢 P3
- Mehrere Kills ohne Fortschritt in der Sidebar → Hinweis „Diese Mobs zählen nicht für deine Blaze-Quest“.

### H11 · Kill-Combo-Anzeige 🟢 P3
- Combo-Zahl und Ablauf aus Chat (`+20 Kill Combo +15☯ Combat Wisdom`, `Your Kill Combo has expired! You reached a 3 Kill Combo!` – S48, SkyHanni-Regex-Tests). Restzeit-Balken, falls die Dauer bekannt ist.

### H12 · Spawnphasen-Zwischenzeiten ⭐ 🟢 P3
- Zwischenzeiten bei 25/50/75/100 % Fortschritt gegen die beste Spawnphase → sieht früh, ob die Spawnphase gut läuft.

### H13 · „Boss gleich da“-Alarm 🟢 P2
- Bei X % Fortschritt (Standard 90 %) kurzer Hinweis + optional Ton, damit man rechtzeitig die Boss-Waffe/Dolche bereit hat.

### H14 · Spawn-Kompaktmodus 🟢 P3
- Nur ein dünner Balken über der Hotbar statt Panel.
