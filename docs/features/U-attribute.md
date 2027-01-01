# U – Attribute

Teil des Feature-Katalogs von BlazeUtils · Übersicht: `FEATURES.md` · Signale `Sx`: `docs/HYPIXEL-SIGNALS.md` (S53)
(S und T sind als Kürzel schon vergeben: S = Signale, T = Tier.)

**Ziel des Nutzers (31.12.2026):** wissen, wie viele Shards bis Level 10 fehlen. Am Ende soll die Mod sagen, was man wie fusen kann. Er will es schrittweise: **erst auslesen**, dann rechnen.

### U1 · Attribute-Dump 🟢 P2 – gebaut (0.3.35)
- Tab „Attributes“ (Schalter „Record Attribute Pages“, „Open Folder“) oder `/dumpattributes start` und `/dumpattributes stop`.
- Läuft die Aufnahme, kommt jede geöffnete Seite, deren Titel „Attribute“ oder „Hunting Box“ enthält, in `config/blazeutils/dumps/attributes-<datum>-<uhrzeit>.txt`: Slot, Name, Anzahl, ganze Lore, ohne Farbcodes, Leerzeilen bleiben. Trennzeile `=== <GUI-Titel> | Seite X ===`.
- **Kein Klick, kein Paket:** Der Spieler blättert selbst, gelesen wird nur das offene Menü. Das eigene Inventar bleibt draußen, leere Glasscheiben auch.
- Hypixel schickt die Slots einzeln. Eine Seite gilt als geladen, wenn sich 10 Ticks nichts ändert. Wer schneller weiterblättert, bekommt sie trotzdem, solange sie fertig aussah. Sonst fehlt sie sichtbar.
- Gleicher Inhalt wird nicht nochmal geschrieben, geänderter schon (z. B. nach dem Umsortieren).
- Chat (Deutsch, Format vom Nutzer): `[Dump] Seite X gespeichert (N Items)`, `[Dump] Attribute Menu komplett (13 Seiten)`, am Ende der Pfad zum Anklicken und die fehlenden Seiten.
- Titel **aller** geöffneten Menüs stehen während der Aufnahme im Log (`[Dump] Menü geöffnet: "…"`), die nicht gespeicherten auch am Ende der Datei.
- Code: `core/attributes/*` (mit Tests), `mc/AttributeRecorder`.

**Abnahme:** Datei eines echten Durchlaufs vom Nutzer – danach S53 auf ✅ setzen und U2 bauen.

### U2 · Fehlende Shards bis Level 10 🟢 P2 – offen, als Nächstes
- Je Attribut: Level jetzt, schon eingesetzte Shards, in der Hunting Box liegende Shards, fehlende Shards bis Level 10. Summe je Seltenheit.
- Grundlage: NEU-Repo `constants/attribute_shards.json` (326 Attribute, Seltenheit, Shard-ID). Shards je Level 1–10:

| Seltenheit | je Level | bis Level 10 |
|---|---|---:|
| Common | 1, 3, 5, 6, 7, 8, 10, 14, 18, 24 | 96 |
| Uncommon | 1, 2, 3, 4, 5, 6, 7, 8, 12, 16 | 64 |
| Rare | 1, 2, 3, 3, 4, 4, 5, 6, 8, 12 | 48 |
| Epic | 1, 1, 2, 2, 3, 3, 4, 4, 5, 7 | 32 |
| Legendary | 1, 1, 1, 2, 2, 2, 3, 3, 4, 5 | 24 |

- Mitten in einem Level: eingesetzt = Summe der ersten (Level + 1) Schritte − N aus „Syphon N shards to level up!“.

### U3 · Fusion-Helfer 🟢 P3 – offen, Nutzerwunsch für später
- Zeigt, welche Shards man fusen kann, um die fehlenden zu bekommen, mit Kosten. Nur Anzeige, nie im Fusion-Menü klicken.
- Braucht die Fusionsregeln (❓ Quelle klären) und U2.
