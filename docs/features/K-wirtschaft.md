# K – Wirtschaft & Markt

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`

Preise kommen asynchron aus öffentlichen Quellen (Hypixel-Bazaar-API, Lowest-BIN von Moulberry bzw. `lb.tricked.pro`, Item-Namen über die Hypixel-Items-API – Vorbild BlazeOverlay). Keine Minecraft-Server-Kommunikation.

### K1 · Preis-Tooltip 🟢 P2
- Blaze-Drops im Inventar bekommen im Tooltip: Bazaar sofort verkaufen / Verkaufsangebot, Lowest BIN, Wert des Stapels. Nur für Blaze-relevante Items (abschaltbar), damit es sich nicht mit anderen Mods doppelt.

### K2 · Inventarwert 🟢 P3
- „Du trägst Blaze-Loot im Wert von 12,4M“ – Summe aller Blaze-Items in Inventar (und Säcken, falls auslesbar).

### K3 · Beste Verkaufsart 🟢 P3
- Pro Item Hinweis: Bazaar sofort, Bazaar-Angebot (mit Wartezeit-Hinweis), Auktionshaus oder NPC – nur Information.

### K4 · Lokaler Preisverlauf ⭐ 🟢 P3
- Alle 5 min abgerufene Preise werden 14 Tage lokal gespeichert → Trend ▲▼ und Mini-Diagramm im Tooltip.

### K5 · Preis-Alarm 🟢 P3
- Benachrichtigung, wenn ein Blaze-Drop über/unter einen eingestellten Preis fällt.

### K6 · Questkosten mit Mayor-Rabatt 🟢 P3
- Reihenfolge (`core/loot/QuestPrice`): gesehene Abbuchung (Purse in der Sidebar ±4 s um den Quest-Start, dazu die Bank-Zeile S28) → Mayor/Minister aus der API (S22, `core/loot/Mayor`, alle 10 min) → normaler Tier-Preis.
- Menü: Auto (Standard) / On / Off.

### K7 · Tier-Vergleich ⭐ 🟢 P2
- Profit/h und XP/h je Tier aus deiner eigenen Historie → „Bei deinem Tempo lohnt T3 für XP, T4 für Coins“.

### K8 · Steuern 🟢 P2
- Bazaar- und Auktionshaus-Gebühren einstellbar und in alle Profitrechnungen einbezogen (an/aus).

### K9 · Verbrauchskosten ⭐ 🟢 P3
- Gummys, Tränke, Pfeile, Poison als Kosten pro Stunde abziehen (Verbrauch aus E9/E12 oder fest eingestellt).

### K10 · Mob-Coins 🟢 P3
- Purse-Zuwachs in der Spawnphase ohne Drops = Coins von normalen Mobs (Vorbild SkyHanni), getrennt ausgewiesen.

### K11 · Preisquellen-Status 🟢 P2
- Letztes Update, Fehler, „offline“ – im Menü und als kleines Symbol im Profit-Panel, wenn Preise älter als 30 min sind.

### K12 · Coins-Ziel 🟢 P3
- Ziel „X Coins durch Blaze“ mit Fortschritt und Prognose (L3).

### K13 · Profit-Diagramm 🟢 P3
- Kumulierter Profit über die Session als Linie, Seltendrops als Punkte.

### K14 · Wertvollster Drop 🟢 P3
- Wertvollster Drop der Session und aller Zeiten (mit Datum) im Dashboard.

### K15 · Verkaufsplan 🟢 P2 (neu)
- Statistik › Profit: Blaze-Loot im Inventar, je Item beste Verkaufsart (K3-Logik: sofort, Angebot, Auktionshaus, NPC) und Gesamtwert nach Gebühr. Nur Empfehlung.

### K16 · RNG-Wert pro Stunde 🟢 P3 (neu)
- Session-Zeile „RNG-Wert/h“: Preis des gewählten RNG-Items ÷ Ziel-XP × gemessene RNG-XP pro Kill × Kills pro Stunde.

### K17 · Profit-Meilensteine 🟢 P3 (neu)
- Session-Profit erreicht die nächste Stufe (10M, wählbar 5M–100M) → kurze Feier + lokaler Ton.

### K18 · Preis-Watchlist 🟢 P3 (neu)
- HUD-Element: frei gewählte Blaze-Drops mit aktuellem Preis und 24-h-Trend (K4-Verlauf). Auswahl in Statistik › Profit › „Watchlist-Items“.

### K19 · Verkaufs-Erinnerung 🟢 P3 (neu)
- Einmalige Chatzeile + Ton, wenn der Blaze-Loot im Inventar (K2) die Schwelle überschreitet (Standard 20M, einstellbar 5M–100M). Erneut erst, wenn der Wert unter die Hälfte gefallen ist. Verkauft wird vom Spieler.

### K20 · Preis-Schnellcheck 🟢 P3 (neu)
- `/blazeutils price <Teil des Namens>` → „Archfiend Dice: Sofort 1,2M · Angebot 1,3M · 24 h ▲ 3 %“ im Chat (nur lokal, aus dem Preis-Cache).

### K21 · Profit-Anteile je Drop 🟢 P3 (neu)
- Statistik › Profit › „Loot dieser Session“: Top 8 Drops der ganzen Historie nach Wert (aktuelle Preise, ohne Gebühr) mit Prozent-Anteil und Balken („ 42 % ████ Archfiend Dice · 61M“). Logik `core/loot/DropShare`.
