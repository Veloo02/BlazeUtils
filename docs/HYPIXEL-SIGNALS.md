# Hypixel-Signale für den Blaze Slayer

Alle Texte und Formate, an denen der Mod Spielzustände erkennt. Quellen sind die offenen Quelltexte anderer SkyBlock-Mods (Stand Dezember 2026), dort meist mit Regex-Tests belegt.

**Status:**
- ✅ **belegt** – in mindestens einem aktuellen Mod-Quelltext als echtes Beispiel/Test vorhanden
- 🟨 **wahrscheinlich** – aus Code abgeleitet, aber ohne konkretes Textbeispiel
- ❓ **unbekannt** – Vermutung, per `/blazeutils dump` im Spiel prüfen

Quellen-Kürzel: **SH** = SkyHanni (`hannibal002/SkyHanni`), **SB** = Skyblocker (`SkyblockerMod/Skyblocker`, MC 26.3), **NF** = NoFrills (`WhatYouThing/NoFrills`, **MC 26.2**), **KS** = Kaiser's Slayers (`Kaiserlingo/Kaisers-Slayers`, **MC 26.2**, JUnit-Tests mit echten Beispielen), **BO** = BlazeOverlay (`catxna/BlazeOverlay`, MC 26.3, reiner Blaze-Mod).

> Grundregel aus allen drei Mods: Text erst von `§`-Codes befreien (`ChatFormatting.stripFormatting(...)` bzw. Regex `(?i)§[0-9A-Z]`) und trimmen, dann vergleichen. Hypixel rückt Chat-Überschriften mit Leerzeichen ein.

---

## Chat (System-Nachrichten, `overlay == false`)

| ID | Bedeutung | Text (bereinigt, getrimmt) | Status | Quelle |
|---|---|---|---|---|
| S1 | Quest gestartet | `SLAYER QUEST STARTED!` (Original mit 2 Leerzeichen davor) | ✅ | SH Regex-Test, SB, NF |
| S1b | Quest-Ziel | `» Slay 28,000 Combat XP worth of Blazes.` (roh `   §5§l» §7Slay §c(.*) Combat XP §7worth of (.*)§7.`) | ✅ | SH ChatFilter |
| S5a | Quest abgeschlossen | `SLAYER QUEST COMPLETE!` | ✅ | SH Regex-Test, SB, NF |
| S5b | Boss getötet | `NICE! SLAYER BOSS SLAIN!` | ✅ | SH ChatFilter, SB |
| S6a | Quest gescheitert | `SLAYER QUEST FAILED!` | ✅ | SH Regex-Test, SB, NF |
| S6b | Quest abgebrochen | `Your Slayer Quest has been cancelled!` | ✅ | SB, NF |
| S4b | Boss gespawnt (Chat) | Regex `SLAYER BOSS! The .* spawned!` | 🟨 | NF (`isSpawnedMessage`) |
| S20 | Miniboss gespawnt | NF: Regex `MINIBOSS! (?:The\|A\|An) (?<name>.*) spawned!` · SB: beginnt mit `SLAYER MINI-BOSS` (ältere Form?) – beide abfangen | ✅ | NF, SB |
| S41 | Maddox-Hinweis | `» Talk to Maddox to claim your Blaze Slayer XP!` (roh `   §r§5§l» §r§7Talk to Maddox to claim your (.*) Slayer XP!`) | ✅ | SH ChatFilter |
| S42 | Maddox-Anruf | beginnt mit `✆ RING... ` (roh `§e✆ RING... `) | ✅ | SH ChatFilter |
| S23 | Kill-Credit für fremden Miniboss | `You received kill credit for assisting on a slayer miniboss!` | ✅ | SH ChatFilter |
| S24 | Falsches Attunement getroffen | `Strike using the <TYP> attunement on your dagger!` – Regex `^Strike using the (\w+) attunement on your dagger!$` | ✅ | SH Regex-Test, SB |
| S25 | Treffer vom Schild reduziert | `Your hit was reduced by Hellion Shield!` | ✅ | SH, SB |
| S26 | Slayer-Level-Info | Regex `\s*Blaze Slayer LVL ([0-9]) - (?:Next LVL in ([\d,]+) XP!\|LVL MAXED OUT!)\s*` | ✅ | SB |
| S27 | Level-Up | Regex `\s*LVL UP! ➜ Blaze Slayer LVL [1-9]\s*` | ✅ | SB |
| S28 | Auto-Slayer-Kosten | `Took 1.9k coins from your bank for auto-slayer...` – Regex `Took (?<coins>.+) coins from your bank for auto-slayer\.\.\.` | ✅ | SH Regex-Test |
| S17 | RNG-Meter nach dem Kill | Zeile (3 Leerzeichen eingerückt) `RNG Meter - <XP> Stored XP` (roh `   §dRNG Meter §f- §d(?<exp>.*) Stored XP`) | ✅ | SH (`SlayerRngMeterDisplay`) |
| S17b | RNG-Item gewählt | roh `§aYou set your §r.* RNG Meter §r§ato drop §r.*§a!`; im Namen steht der Boss („Sven Packmaster“) oder der Slayer („Wolf Slayer“), wir nehmen beides. Abgewählt: `You reset your selected drop for your … RNG Meter!` ❓ | ✅ | SH, Tyche |
| S17d | RNG-Stand aus den Menüs | „<Boss> RNG Meter“: gewähltes Item hat `SELECTED` und einen Balken `Progress: 13.2%` / `26,500/200k`. „Slayer“, „Slayer RNG Meters“ und das Menü des Bosses: Item „RNG Meter“ mit `Selected Drop` + Name bzw. `You don't have an RNG drop`, dazu `Slayer XP: a/b` oder `Stored Slayer XP: n` | ❓ | SH, SkyBlockAPI, Tyche |
| S29 | Cocoon (nicht Blaze-relevant, aber Zustand) | `YOU COCOONED YOUR SLAYER BOSS` | ✅ | SH, SB, NF |
| S16 | Seltene Drops | Regex `^(PRAY TO RNGESUS\|INSANE\|CRAZY RARE\|VERY RARE\|UNCOMMON\|RARE\|SLAYER RARE)\s+DROP!?\s*(.+)$`; Menge als `5x Item` oder `Item (5x)`; Ende `(+123% ✯ Magic Find)` | 🟨 | BO |
| S16a | Blaze-Drops roh (Beispiele) | `§9§lVERY RARE DROP!  §r§7(§r§f§r§fWisp's Ice-Flavored Water I Splash Potion§r§7) …` · `§b§lRARE DROP! §r§7(§r§f§r§5Bundle of Magma Arrows§r§7) …` · `§9§lVERY RARE DROP!  §r§7(§r§f§r§7<n>x §r§f§r§9Glowstone Distillate§r§7) …` – Item in Klammern, nach `VERY RARE DROP!` **zwei** Leerzeichen | ✅ | SH ChatFilter |
| S16b | Garantierter Drop | **Derelict Ashe(s) erscheint nie im Chat** → Menge schätzen (T4 Ø 80, mal Magic-Find-Faktor) | 🟨 | BO |
| S38 | Gummy gegessen | beginnt mit `You ate a Re-heated Gummy Polar Bear` (nur Zeilen, die mit „You ate“ beginnen – Bazaar/AH-Zeilen ignorieren) → Smoldering 1 h | 🟨 | BO |

**Wichtig:** Ein „SLAY THE BOSS!“ im Chat ist **nicht** belegt. Der verlässliche Boss-Spawn-Trigger ist die **Sidebar** (S4).

## Sidebar (Scoreboard)

| ID | Bedeutung | Format | Status | Quelle |
|---|---|---|---|---|
| S3a | Codes in jeder Zeile | Hypixel setzt in jede Sidebar-Zeile einen eindeutigen Code ohne Wirkung, oft mitten ins Wort: `§4Inferno Demonl§j§4ord IV`, `Purse: §653,776,§t§6313` → vor dem Lesen **alle** `§x` entfernen (`Text.clean`) | ✅ | Nutzer-Dumps 16.12.2026 |
| S3b | Gebiets-Symbol | Statt `⏣` steht ein eigenes Zeichen aus Hypixels Ressourcenpaket (Private Use Area, von `SidebarReader.removeJunk` entfernt): ` §7 §5Stronghold`. Das Gebiet steht immer direkt unter der Uhrzeit | ✅ (Zeichen ❓) | Nutzer-Dumps 16.12.2026 |
| S3 | Quest-Block | Zeile `Slayer Quest`, direkt darunter `Inferno Demonlord IV` (römische Stufe I–IV, evtl. V) | ✅ | SH (`dropWhile { it != "Slayer Quest" }`), SB, NF |
| S15 | Spawn-Fortschritt | Zeile nach dem Boss-Namen: `(0/4.8k) Combat XP` – Regex `\((?<cur>[\d.,]+k?)/(?<max>[\d.,]+k?)\) Combat XP` | ✅ | SH Regex-Test |
| S4 | Boss lebt | Fortschrittszeile ist genau `Slay the boss!` | ✅ | SH, NF |
| S5c | Boss tot | Fortschrittszeile ist genau `Boss slain!` | ✅ | SH |
| S18 | Purse | `Purse: §6423,085,776 §e(+5)` oder `Piggy: §6423,085,766` – Regex (roh) `(?:§.)*(?:Piggy\|Purse): §6(?<coins>[\d,.]+)(?: ?(?:§.)*\([+-](?<earned>[\d,.]+)\)?\|.*)?$` | ✅ | SH Regex-Test (`PurseApi`) |
| S30 | Gebiet | Zeile direkt unter der Uhr (`4:00pm`), beginnt mit `⏣ ` – beim Nutzer mit einem eigenen Symbolzeichen statt `⏣`, deshalb zählt die Position. Blaze-Gebiete: `Smoldering Tomb`, `Stronghold`, (`The Wasteland`) | ✅ | Nutzer-Dumps, SH (`SlayerApi`, `GummyWarning`), NF |

**Achtung Reihenfolge:** `scoreboard.getTrackedPlayers()` liefert die Einträge **ungeordnet**. Für „Zeile nach `Slayer Quest`“ nach Score-Wert absteigend sortieren (so zeigt Minecraft die Sidebar an).
**Fallback:** In manchen Gebieten (z. B. The Park) fehlt der Quest-Block in der Sidebar; dann steht er im Tab-Listen-Widget „Slayer“ (SH ab Dezember 2025). Für Blaze selten relevant, aber Fallback einplanen.

## Nametags (Armor Stands mit Custom-Name)

| ID | Bedeutung | Format | Status | Quelle |
|---|---|---|---|---|
| S7 | Eigener Boss (Spawner) | `<Spielername>'s SLAYER BOSS` – Regex `(?<name>.*)'(?:s \| )SLAYER BOSS` | ✅ | NF (26.2) |
| S7-alt | ältere Variante | Stand enthält den Spielernamen (SB prüft nur `contains(username)`) | ✅ | SB |
| S8 | Boss-Name + HP | enthält `Inferno Demonlord` (+ evtl. römische Stufe) und HP mit `❤`; tot wenn Name auf ` 0❤` endet | ✅ | SB (`isValidBossArmorStand`), NF |
| S31 | Boss-Zeitlimit | Stand mit `mm:ss` – Regex `.*[0-9][0-9]:[0-9][0-9].*` | ✅ | NF |
| S9 | Attunement | Stand ≤ 2,5–3 Blöcke um Boss/Dämon, enthält `ASHEN`, `SPIRIT`, `CRYSTAL`, `AURIC` oder `IMMUNE` (= gerade kein Schaden möglich); Trefferzahl nach ` ♨`, z. B. `ASHEN ♨8` | ✅ | SH (`split(" ♨")`), SB (`AttunementColors`), KS |
| S11a | Dämon Quazii | Name enthält `ⓆⓊⒶⓏⒾⒾ` (Wither-Skelett) | ✅ | SH, NF |
| S11b | Dämon Typhoeus | Name enthält `ⓉⓎⓅⒽⓄⒺⓊⓈ` (Zombified Piglin) | ✅ | SH, NF |
| S13 | Fire Pillar | `2s 8 hits` (formatiert `§6§l2s §c§l8 hits`) – Regex `(\d+)s (\d+) hits` | ✅ | SH Regex-Test, SB, NF |
| S39 | Twilight Arrow Poison | Symbol `ᛤ` (U+16E4) irgendwo im Nametag-Stapel des Bosses, ca. 20 s sichtbar | 🟨 | BO |
| S40 | Beispiel kompletter Boss-Tag | `☠ Inferno Demonlord 45M❤ ASHEN ♨8` (Attunement kann im selben Tag stehen) · Dämon: `ⓉⓎⓅⒽⓄⒺⓊⓈ 2M❤` | ✅ | KS Tests |
| S7-Falle | Namensvergleich | `Kaiserlingo2's SLAYER BOSS` und `xKaiserlingo's SLAYER BOSS` dürfen **nicht** als „Kaiserlingo“ zählen → exakter Vergleich, nicht `contains` | ✅ | KS Tests |
| S20b | Minibosses | `Flare Demon`, `Kindleheart Demon`, `Burningsoul Demon` | ✅ | SH (`SlayerMiniBossType.INFERNAL`), SB |
| S20c | Miniboss-Namensschild mit HP (H5) | angenommen: `[Lv…] Flare Demon 1.5M❤` – Name + Zahl vor ❤ | ❓ | Dump nötig |

Suche im Umkreis: SB nimmt die Bounding Box des Entities, vergrößert um `0.1, 1.5, 0.1`; NF sucht `1 × 3 × 1` Blöcke um den Spawner-Stand. Säulen anderer Spieler ausfiltern: SB akzeptiert nur Säulen ≤ 22 Blöcke vom eigenen Boss-Stand (Fallback: Spieler, falls der Boss in der Dämonenphase kurz weg ist).

## Titel (Bildschirmtitel)

| ID | Bedeutung | Format | Status | Quelle |
|---|---|---|---|---|
| S32 | Dolch-Attunement gewechselt | Titel enthält `§e§lAURIC`, `§8§lASHEN`, `§f§lSPIRIT` oder `§b§lCRYSTAL` | ✅ | SH (`onTitleReceived`) |

Titel-Empfang braucht einen Hook (Fabric hat kein fertiges Event) → kleiner Mixin auf `Gui#setTitle` oder Paket-Listener **nur lesend**. Alternativ Attunement aus der Item-Lore lesen (S33).

## Items (eigenes Inventar)

| ID | Bedeutung | Format | Status | Quelle |
|---|---|---|---|---|
| S10 | Dolch-Linien | **Twilight-Linie** (`Twilight Dagger`, `Mawdredge Dagger`, `Deathripper Dagger`) = **Spirit + Crystal** · **Firedust-Linie** (`Firedust Dagger`, `Kindlebane Dagger`, `Pyrochaos Dagger`) = **Ashen + Auric** | ✅ | SH (`BlazeSlayerDaggerHelper.Dagger`) |
| S33 | Aktives Attunement im Dolch | Lore-Zeile enthält `§7Attuned: ` + Typ | ✅ | SH |
| S19 | Smoldering-Effekt nötig | Effekt „Smoldering“ (Reheated Gummy Polar Bear) im Smoldering Tomb / Wasteland bzw. mit Habanero Tactics | ✅ | SH (`GummyWarning`) |

## Spielwerte (Zahlen)

| ID | Wert | Status | Quelle |
|---|---|---|---|
| S12 | Max-HP Boss: T1 2.5M · T2 10M · T3 45M · T4 150M | ✅ | SB (`SlayerType.DEMONLORD`) |
| S12b | Max-HP Dämonen: T1 500k · T2 1.75M · T3 5M · T4 10M | ✅ | SH (`MobFinder`) |
| S11 | Phasen: **T1/T2 = 2 Phasen (Wechsel bei 50 %)**, **T3/T4 = 3 Phasen (Wechsel bei 66,7 % und 33,3 %)** | ✅ | SH (`checkBlazeSlayer`) |
| S34 | **Fire Pits** starten bei T3/T4, wenn die Boss-HP unter 33 % fallen | ✅ | SH (`BlazeSlayerFirePitsWarning`) |
| S14 | Slayer-XP pro Kill: T1 5 · T2 25 · T3 100 · T4 500 (· T5 1500, falls es T5 gibt) | ✅ | SB |
| S35 | XP pro Level: 10 · 30 · 250 · 1.5k · 5k · 20k · 100k · 400k · 1M | ✅ | SB |
| S36 | Mayor-Boni auf Slayer-XP: Perk „Slayer XP Buff“ ×1,25, „Work Smarter“ ×1,5 | ✅ | SB |
| S37 | Pillar-Timing (NF): Säule startet mit `CHICKEN_EGG`-Sound ≤ 2 Blöcke um den Spawner, Warnung 90–110 Ticks danach | ✅ | NF (`PillarAlert`) |


## Neue Signale aus dem erweiterten Katalog (alle ❓ – per Dump klären, außer S48)

| ID | Bedeutung | Vermutung / Format | Status | Quelle |
|---|---|---|---|---|
| S43 | Profil | Chat beim Profilwechsel (`You are playing on profile: …`) oder Tab-Liste `Profile: …` | ❓ | – |
| S44 | Eigene HP | Actionbar (`overlay == true`), z. B. `❤ 1234/5000` vor weiteren Werten | ❓ | – |
| S45 | Eigener Tod | Chat beim Tod (enthält „You died“ bzw. „killed by“) | ❓ | – |
| S46 | Sack-Zusammenfassung | Chat `[Sacks] +80 items. (Last 5s.)`, Hover-Text listet die Items | ❓ | – |
| S47 | Aktives Pet | Chat `Autopet equipped your §7[Lvl 200] §6Golden Dragon! VIEW RULE` ✅ (Nutzer-Log; Farbe des Namens = Seltenheit, E19 und E8). ❓ `You summoned your <Pet>!`, `You despawned your <Pet>!`, `Your <Pet> leveled up to level N!` und der Block `Pet:` der Tab-Liste (`[Lvl N] <Pet>`, darunter `… (45.2%)`) – Dump zeigt ihn unter `== Gear ==` | 🟨 | Nutzer-Log |
| S44b | Combat-XP-Gewinn | Actionbar: `+28.5 Combat (45.2%)` bzw. `+28.5 Combat (1,234/5,000)` zwischen HP und Defense (H10). Gelesen über `Hud.overlayMessageString` (`mc/ActionBarReader`, deckt System-Chat-Overlay UND Actionbar-Paket ab); `/blazeutils dump` zeigt die letzte Actionbar | ❓ | – |
| S17c | RNG-Ziel-XP je Item | NEU-Repo `constants/rngscore.json` → `slayer` › alle sechs Bosse (in `core/loot/RngItem` übernommen, Stand 02.01.2027) | 🟨 | NEU |
| S48 | Kill-Combo | `+20 Kill Combo +15☯ Combat Wisdom` · `Your Kill Combo has expired! You reached a 3 Kill Combo!` | ✅ | SH Regex-Tests (`RemainingSlayerKills`) |
| S49 | Trade abgeschlossen | Chat nach einem Handel (z. B. `Trade completed with …`) | ❓ | – |
| S50 | Party-Liste | Antwort auf `/p list`: `Party Members (3)` + Zeilen mit Namen | ❓ | – |
| S51 | Flare (B42) | Rüstungsständer mit Flare-Kopf, erkannt am Textur-Hash (`FlareTimer.Type`: Warning `22e2bf6c…`, Alert `9d2bf986…`, SOS `c0062cc9…`). Chat: `Your previous SOS Flare was removed!` (kommt beim Aufstellen einer neuen), `Your flare disappeared because you were too far away!`. Laut Item 3 min, 40 Blöcke | 🟨 Chat ✅ (Nutzer-Log), Texturen ❓ | Nutzer-Log, NEU |
| S52 | Loadout (E18) | `You equipped Loadout 6!`, `Loadout 6 is already equipped!` | ✅ | Nutzer-Log |
| S53 | Attribut-Menüs (U1) | Titel `Attribute Menu` · `(1/3) Attribute Menu` · `(11/13) Attribute Menu` · `Hunting Box` · `(10/13) Hunting Box`, daneben `Fusion Box`, `Shard Fusion`, `Confirm Fusion`. Jede Seite ist ein neues Menü, die Slots kommen einzeln. Namen `Nature Elemental` (Level 0), `Berry Eater IX`. Lore `Enabled: Yes/No`, `Syphon 1 shard to unlock!`, `Syphon 3 shards to level up!`, `Owned: 1,729 Shards`, `Required to fuse: 5`, Suche `Query: …` | 🟨 Attribute Menu ✅ (Nutzer-Dump 01.01.2027), Hunting Box und Fusion-Menüs noch ungeprüft | SH Regex-Tests (`AttributeShardsData`), Nutzer |
| S54 | Magie-Immunität (Sven-Boss) | `This enemy is currently immune to magic damage!`, daneben weiter `This creature is immune to this kind of magic!` | ✅ | Nutzer 01.01.2027 |
| S55 | Drops anderer Slayer (G17) | Slayer-Boss mit Klammern: `RARE DROP! (Nx Foul Flesh) (+179 ✯ Magic Find)`, `VERY RARE DROP!  (◆ Pestilence Rune I)`, `CRAZY RARE DROP!  (Pocket Espresso Machine)`. Normale Mobs ohne: `RARE DROP! Enchanted Ender Pearl`, `RARE DROP! You dug out a Griffin Feather!`. Nach T5 steht in der Sidebar auch `Atoned Horror`, `Conjoined Brood`, `Packmaster Soul` | 🟨 | SH Regex-Tests |

## Noch komplett offen (❓) – per Dump klären
- S16 Drop-Regex ist nur aus BO abgeleitet → mit echten Drop-Zeilen bestätigen
- S17 RNG-Meter: XP-Ziel pro Item kommt bei SH aus dem NEU-Repo (`rngscore`), Menü heißt `<Boss> RNG Meter` bzw. `Slayer` – beim Öffnen auslesen
- S21 Wann genau `IMMUNE` erscheint (vermutlich Dämonenphase / Typhoeus bei T1)
- S22 Mayor: gelöst über die öffentliche API `https://api.hypixel.net/v2/resources/skyblock/election` (`mayor.perks[].name`, `mayor.minister.perk.name`; Aatrox = `SLASHED Pricing`, `Slayer XP Buff`, `Pathfinder`), Format nach SkyHanni/Skyblocker. Wechsel am 27. Late Spring. ❓ Jerry (Perkpocalypse) steht nicht drin
- S28 Auto-Slayer: Bei genug Geld in der Purse kommt keine Bank-Zeile, die Kosten gehen sofort von der Purse ab. ❓ Kostet die Quest nach einem Kokon etwas? (Dump ab 0.3.33: Abschnitt `== Quest starts ==`, Zeile mit „AFTER COCOON“ zeigt alle Purse-Änderungen 10 s davor bis 20 s danach)
- Gibt es inzwischen ein Tier V beim Blaze? (SB hat einen fünften XP-Wert vorbereitet)
