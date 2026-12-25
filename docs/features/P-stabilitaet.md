# P – Stabilität & Performance

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`

### P1 · Scan-Budget ⭐ 🟢 P1
- Entity-Scans nur bei aktiver Blaze-Quest, max. alle 2–5 Ticks, nur im Umkreis (z. B. 30 Blöcke). Zeit pro Scan wird gemessen; über 1 ms → Intervall automatisch erhöhen.

### P2 · Sidebar-Cache 🟢 P1
- Sidebar nur neu auswerten, wenn sich der Inhalt geändert hat (Hash der Zeilen), nicht jeden Frame.

### P3 · Fehler-Isolierung ⭐ 🟢 P1
- Jedes Feature läuft in try/catch. Wirft ein Feature 3× hintereinander, wird es für die Sitzung deaktiviert + Toast „Feature X wegen Fehler pausiert“ + Eintrag im Log. Das Spiel crasht nie wegen BlazeUtils.

### P4 · Sicheres Speichern 🟢 P1
- Schreiben in temporäre Datei + atomares Umbenennen; Speichern im Hintergrund-Thread; beim Beenden synchron.

### P5 · Speicher-sparsame Historie 🟢 P2
- Detaildaten (HP-Verläufe, Zeitleisten) nur für die letzten 200 Runs + alle PBs; ältere Runs nur mit Kernwerten.

### P6 · Schneller Start 🟢 P2
- Initialisierung < 50 ms; Preise, Backups, Muster-Updates erst nach dem Laden der Welt im Hintergrund.

### P7 · Kompatibilität mit anderen Mods ⭐ 🟢 P2
- Erkennt SkyHanni, Skyblocker, NoFrills, Kaiser's Slayers, BlazeOverlay (Fabric Loader `isModLoaded`) und weist auf doppelte Funktionen hin („SkyHannis Pillar-Anzeige ist auch an“). Chat-Filter kompatibel, auch wenn ein anderer Mod schon filtert.

### P8 · Robust gegen Hypixel-Änderungen ⭐ 🟢 P1
- Beim Start Selbsttest: alle Muster gegen die Beispielzeilen aus HYPIXEL-SIGNALS. Erkennt ein Feature 20 Runs lang nichts, obwohl es sollte → Hinweis „Hypixel hat vermutlich etwas geändert – /blazeutils dump schicken“.

### P9 · Netzwerk sicher 🟢 P1
- Alle Webabrufe asynchron mit Timeout (5 s), Cache auf Platte, Offline-Modus ohne Fehlerspam, nie im Render-/Tick-Thread warten.

### P10 · Aufräumen beim Verlassen 🟢 P1
- Verlässt man SkyBlock/den Server: Scans aus, Zustände zurücksetzen, offene Runs als abgebrochen speichern.
- Die Session läuft dabei weiter; ins Archiv kommt sie erst beim Beenden, beim Reset oder nach langer Pause.
- Kill und Spielende innerhalb der 2,5 s Wartezeit auf späte Drop-Zeilen: `BlazeUtils.saveAll` wertet wartende Runs sofort aus, sonst fehlte der letzte Boss in „Total“.
- Umsetzung (0.3.34): Das Trennen wird nur gemerkt und verarbeitet, sobald der Spieler weg ist (vorher begänne aus der alten Sidebar gleich ein neuer Run). Eine Aufgabe über `client.execute` ging bis 0.3.33 verloren, weil Minecraft beim Trennen über das Pausenmenü alle wartenden Aufgaben wegwirft.
