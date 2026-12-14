# Q – Integrationen & Export

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`

Nichts davon spricht mit dem Minecraft-Server. Externe Dienste nur, wenn der Spieler sie selbst einrichtet.

### Q1 · Komplett-Export/-Import 🟢 P2
- Alle Daten (Runs, Drops, Einstellungen) als eine JSON-Datei – für Backup oder Umzug auf einen anderen PC.

### Q2 · CSV im Excel-Format 🟢 P2
- Trennzeichen Komma oder Semikolon, Dezimal Punkt oder Komma (deutsches Excel braucht Semikolon + Komma). Getrennte Dateien für Runs, Splits, Drops.

### Q3 · HTML-Bericht ⭐ 🟢 P3
- `/blazeutils report` erzeugt eine lokale HTML-Datei im Obsidian-Design mit Diagrammen (PB-Verlauf, Heatmap, Drops) und öffnet sie nach Klick im Browser.

### Q4 · Bild-Export 🟢 P3
- Session-Karte (C8), Run-Detail oder Jahresrückblick (L12) als PNG speichern.

### Q5 · Discord Rich Presence ⭐ 🟢 P3
- Status in Discord: „Inferno Demonlord IV · Phase 2 · 14 Bosse heute“. Läuft über die lokale Discord-Schnittstelle (braucht eine kleine Bibliothek, die mit in die Jar gepackt wird).

### Q6 · Discord-Webhook 🟢 P3 (Standard aus)
- Eigene Webhook-URL eintragen → Nachricht in den eigenen Discord-Kanal bei PB oder Seltendrop. Geht an Discord, nicht an Hypixel; der Spieler richtet es selbst ein.

### Q7 · OBS-Overlay ⭐ 🟢 P3
- Lokaler Mini-Webserver (nur `localhost`) liefert Splits und Session als Webseite → in OBS als Browserquelle einbinden (für Streamer).

### Q8 · LiveSplit-Export ⭐ 🟢 P3
- PB-Splits je Tier als `.lss`-Datei, die LiveSplit öffnen kann.

### Q9 · Daten-Import aus anderen Mods 🟢 P3 (Forschung)
- Prüfen, ob sich vorhandene Profit-/Slayer-Daten (z. B. SkyHanni-Tracker) lesen lassen ❓ – nur lesen, nie fremde Dateien ändern.

### Q10 · Hypixel-API (optional) 🟢 P3
- Mit eigenem API-Key: Slayer-XP/Level und Boss-Kills des Profils abgleichen (Startwerte für L1/L11). Key wird lokal gespeichert, nie geteilt.
