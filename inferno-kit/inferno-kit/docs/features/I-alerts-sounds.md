# I – Alerts, Titel & Sounds

Teil des Feature-Katalogs von Inferno Kit · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`

### I1 · Alert-System 🟢 P1
- Eigene Titel im Obsidian-Design (DESIGN.md → Alert-Titel), Warteschlange, Prioritäten (Pillar > Fire Pits > IMMUNE > Miniboss > Info), nie zwei gleichzeitig.
- Jeder Alert einzeln an/aus, Dauer einstellbar.

### I2 · Sound-Auswahl 🟢 P2
- Pro Alert: Vanilla-Sound aus Liste (mit Suchfeld), Lautstärke, Tonhöhe, „Vorhören“-Knopf. Abspielen nur lokal (SimpleSoundInstance.forUI, Vorbild NoFrills).

### I3 · Eigene Sounddateien 🟢 P3
- `.ogg`-Dateien in `config/infernokit/sounds/` werden als zusätzliche Auswahl angeboten.

### I4 · Ruhemodus 🟢 P2
- Ein Schalter: alle Töne aus / nur kritische (Pillar ≤ 2 s, eigene HP niedrig). Per Taste (F6) umschaltbar.

### I5 · Alert-Verlauf 🟢 P3
- Letzte 30 Alerts mit Uhrzeit im Menü (Kontrolle, ob ein Alert ausgelöst hat).

### I6 · Bildschirmrand-Puls 🟢 P3
- Rote Vignette (max. 25 % Deckkraft, 2 Hz) bei Pillar ≤ 2 s oder eigener HP unter Schwelle. Aus bei „Animationen reduzieren“.

### I7 · Hypixel-Titel ersetzen 🟢 P2
- Den Attunement-Wechsel-Titel des Dolchs (S32) ausblenden und durch einen kleinen Hinweis am Fadenkreuz ersetzen (BlazeOverlay macht das). Nur Darstellung.

### I8 · Fenster-Aufmerksamkeit ⭐ 🟢 P2
- Ist Minecraft nicht im Vordergrund und der Boss spawnt / die Quest wird fertig / ein Seltendrop kommt → Taskleisten-Symbol blinkt (GLFW „request window attention“). Praktisch beim Alt-Tab.

### I9 · Desktop-Benachrichtigung 🟢 P3
- Optional Windows-Benachrichtigung bei Seltendrop oder PB, wenn das Spiel minimiert ist.

### I10 · Test-Knöpfe 🟢 P2
- Jeder Alert hat im Menü „Testen“ → wird mit Beispielwerten angezeigt/abgespielt.

### I11 · Countdown-Ticken 🟢 P3
- Leises Ticken in den letzten 3 s (Pillar, Zeitlimit), Tonhöhe steigt.

### I12 · Eigene Lautstärke 🟢 P3
- Lautstärkeregler „Inferno Kit“ unabhängig von Minecraft, optional an die Master-Lautstärke gekoppelt.
