# J – Party & Carry

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md`

Blaze-Carries sind auf Hypixel ein großes Geschäft. Alles hier ist **nur Anzeige und Buchhaltung** – der Mod schreibt nie in den Chat, nimmt keine Trades an und lädt niemanden ein.

### J1 · Carry-Kundenliste ⭐ 🟢 P2
- `/blazeutils carry add <Name> <Anzahl> <Tier> [Preis]`, `… remove`, `… list`. Oder im Menü (Party & Carry).
- Pro Kunde: bestellte Bosse, erledigt, bezahlt, Preis pro Boss, Notiz.

### J2 · Kunden-Bosse erkennen 🟢 P2
- Boss mit Spawner-Tag `<Kunde>'s SLAYER BOSS` (S7, exakter Namensvergleich) → Kill zählt für diesen Kunden (Kill = Boss-Tag verschwindet mit `0❤` bzw. Kunde bekommt „Boss slain“ – genaue Erkennung per Dump klären).

### J3 · Carry-Panel 🟢 P2
- Aktueller Kunde, „Boss 4/10“, Ø Zeit pro Boss, offener Betrag, nächster Kunde.

### J4 · Zahlungen erfassen 🟢 P3
- Manuell (`/blazeutils carry paid <Name> <Betrag>`) oder aus der Trade-Bestätigung im Chat (Signal S49 ❓) als Vorschlag zum Bestätigen.

### J5 · Quittung 🟢 P3
- `/blazeutils carry receipt <Name>` legt einen Text wie „10/10 T4 erledigt · 15M erhalten · danke!“ in die Zwischenablage. Senden macht der Spieler selbst.

### J6 · Carry-Einnahmen 🟢 P3
- Einnahmen pro Tag/Woche, Ø pro Boss, Carry-Bosse/h – getrennt von der eigenen Profit-Statistik.

### J7 · Kunden-Notizen 🟢 P3
- Freitext pro Kunde (z. B. „zahlt vorab“, „Stammkunde“), sichtbar im Panel.

### J8 · Mehrere Bosse parallel 🟢 P2
- Eigener Boss und Kunden-Boss(e) gleichzeitig verfolgen; Boss-Panel zeigt Reiter bzw. kompakte Liste mit HP/Phase je Boss.

### J9 · Party-Mitglieder erkennen 🟢 P3
- Wenn der Spieler selbst `/p list` eingibt, wird die Antwort gelesen (`Party Members (3)` …, S50 ❓) und die Mitglieder als mögliche Kunden vorgeschlagen.

### J10 · Owner-Label 🟢 P2
- Bei fremden Bossen in der Nähe zeigt das Boss-Panel „Boss von <Name>“, damit klar ist, wessen Boss gerade verfolgt wird.

### J11 · Warteschlange 🟢 P3
- Reihenfolge der Kunden, Drag & Drop im Menü; nach Abschluss eines Kunden Toast „Nächster: <Name>“.

### J12 · Preisrechner 🟢 P3
- Vorschlagspreise je Tier (editierbar) und Rabatt ab X Bossen → Gesamtpreis für eine Anfrage.

### J13 · Kill-Protokoll 🟢 P3
- Pro Kunde jeder Kill mit Uhrzeit, Tier, Dauer – als Nachweis bei Unstimmigkeiten, exportierbar (Q).

### J14 · Carry-Layout 🟢 P3
- Eigenes HUD-Profil (A16), das Splits ausblendet und Carry-Panel + Boss-Liste zeigt.
