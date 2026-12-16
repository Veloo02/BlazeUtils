# BlazeUtils – Anweisungen für Claude Code

Ein clientseitiger Fabric-Mod für **Hypixel SkyBlock**, komplett auf den **Blaze Slayer (Inferno Demonlord)** ausgelegt.

## Stand des Codes (14.12.2026, Nacht) – ZUERST LESEN
- **Build grün gegen echtes MC 26.2** (Fabric Loader 0.20.1, Fabric API 0.161.2+26.2), **226 JUnit-Tests grün** (Stand 0.3.0).
- 26.2-Abweichungen, die schon korrigiert sind: `mc.options.hideGui` → `mc.gui.hud.isHidden()`, `mc.screen` → `mc.gui.screen()`, Fabric `Screens.getButtons` → `Screens.getWidgets`. Weitere Namen bei Bedarf per `javap` im Loom-Cache nachsehen (`~/.gradle/caches/fabric-loom/minecraftMaven/.../minecraft-merged-deobf-26.2.jar`).
- **Im Spiel noch nicht getestet** – Nutzer testet mit `/blazeutils sim 4` und `/blazeutils test` (Checkliste in UEBERGABE.md Schritt 2).
- Preis-IDs für Bücher/Runen (`PriceService.ID_OVERRIDES`) weiter ❓.

**Danach testen ohne Hypixel:** `./gradlew runClient` → Einzelspielerwelt → Taste **I** (Menü) → Einstellungen › HUD → „Kampf simulieren“ oder `/blazeutils sim 4`. Die Simulation füttert alle Anzeigen mit einem künstlichen Kampf (inkl. Miniboss, Rare Drop, Level-Zeile).

**Schon umgesetzte Features (Kürzel aus FEATURES.md):**
- **Basis:** A1 (Dump), A2 (Zustand + Boss-Erkennung), A3/N4 (Einstellungsmenü mit Suche), A4/N5 (HUD-Editor: jedes Element verschieben, skalieren, an/aus, Farbe, Schatten, Hintergrund, Anker, Pfeiltasten), A7, A8, A11 (Config-Ergänzung bei Updates, teilweise), A12 (tägliche Backups von runs.json, 7 Tage), A19, A20, F6 (Tasten: Menü, HUD, Chat-Filter, Split-Vergleich, HUD-Editor), F11 (Knopf im Pausenmenü), I10 (Test-Knöpfe), R3 (Simulation)
- **Kampf:** B1 (Attunement + Vorschau), B2 (Dolch-Hinweis), B3 (Boss-HP/Phase), B4/B20 (Dämonen mit IMMUN), B5, B8 (Zeitlimit-Farbe), B14 (Live-DPS), B15 (Kill-Prognose, geglättet), B17 (Fadenkreuz-Markierung, Standard aus), B30 (Wenig Leben), B31 (Phasen-Banner), B33 (Trefferquote), B36
- **Splits/Session:** C1 (Splits mit PB/Gold/Live-Delta), C2 (Zeitverlust-Analyse), C3 (Session), C4/H1 (Spawn-ETA), C7 (CSV), C9 (Vergleich PB / Sum of Best / Ø10), C10 (Layouts Detail/Kompakt/Mini), C11 (Run-Verlauf), C13 (Ghost), C16 (Lag), C18, C19 (Trendpfeil Bosse/h), C21 (Tagesrückblick), C25 (Fail-Analyse), C26 (Tode), C29 (Dämonen-Abschnitte in der Analyse)
- **Loot/Profit:** D1 (Trockenphasen), D2 (Profit, Bazaar/Lowest-BIN), D3 (Rare-Drop-Feier), D6 (Erwartungswert seltene Drops), D7 (Glücks-Index), D14 (Inventar voll), D17 (Session-Loot-Tabelle, sortierbar), D19, K1 (Preis/Chance/Trockenphase im Item-Tooltip), K7 (Tier-Vergleich XP/h + Coins/h), K8 (Gebühr), K11 (Preis-Status)
- **Vorbereitung:** E1 (Checkliste Hotbar + Smoldering + eigene Items), E2 (Gummy-Timer), E5 (Miniboss-Alarm + Zähler), E15 (Smoldering-Warnung)
- **Chat:** G0–G4 (Chat-Filter + Drop-Filter pro Item), G5 (Zusammenfassung nach dem Kill), G6, G11 (`/blazeutils chatlog`), dazu Gruppen für Kill-Combo- und Sack-Meldungen (Standard sichtbar)
- **Hinweise:** H13 (Boss gleich da), I1 (große Warnung + Hinweise), I2/I4 (Sounds), I8 (Taskleiste blinkt bei Spawn)
- **Carry:** J1–J5/J11 (Kunden im Menü, Kills automatisch zählen, offener Betrag, Quittung in Zwischenablage, Carry-HUD-Element)
- **Ziele:** L1 (Slayer-Level + Bosse bis Level-Up), L3 (Session-Ziel mit Balken + Restzeit), L4 (12 Erfolge), L5 (Serie ohne Fail), M6 (Fehler-Coach)
- **Oberfläche/Technik:** N1, N2, N6, N9, N11, N12, O1 (Farbenblind-Paletten), P3, P4
- **Neu (14.12. Nacht):** A5 (Demo `/blazeutils test`), A13 (`/blazeutils help`), A15 (Erst-Start-Assistent `SetupScreen`, `/blazeutils setup`), A16 (Profile Standard/Minimal/Alles/Carry/Streamer/Eigenes, `/blazeutils profile`), B35 (Kampf-Zeitleiste), C5 (Dolch-Disziplin je Abschnitt + Verlauf), C17 (PB Kill/Spawn), C23/C31/N14 (Dashboard, Schnellschalter, Hinweise), F2 (Fokus-Modus), F4 (`/blazeutils share`), H5 (Miniboss-Panel ❓ Namensschild), J8 (Kunden-Bosse im Carry-Panel), N15 (Ampel + „Warum erlaubt?“), P1 (adaptives Scan-Budget), P2 (Sidebar-Cache), P7 (Hinweise auf SkyHanni/Skyblocker/NoFrills/KS/BlazeOverlay), P8 (Selbsttest + Signal-Wächter), P9 (Preis-Cache offline), P10 (Aufräumen beim Verlassen), Q1 (Komplett-Export/-Import), R1 (Signal-Monitor), R2 (Muster-Tester `/blazeutils regex` + Menüfeld)
- **Neu (14.12. später):** B13 (Boss-Kompaktzeile), B24 (Säulen-Statistik), C20 (AFK-Pause der Session-Uhr), F7 (Knöpfe [Details]/[Teilen]/[Rückgängig] im Chat, `/blazeutils runs`), F9 (Rückgängig 30 s, `/blazeutils undo`), G10 (Filter-Vorschau), L3 (Ziele-System), L7 (XP-Rechner), L11 (All-Time-Zähler), M3 (Mechanik-Lexikon), N8 (Layout-Vorlagen), O2 (Großschrift), O4 (Animationen reduzieren), P5 (schlanke Historie), Q2 (Drop-CSV), R4 (Diagnose `/blazeutils diag`)
- **Neu (15.12.):** C6/L8 (Level-Prognose mit Datum), C8 (Session-Abschlusskarte), C12 (Run vs. PB je Abschnitt), C15 (PB-Feier), C24 (Tageszeit-Auswertung), C32 (Session-Vergleich), D5 (Drop-Chance-Rechner, `/blazeutils chance`), D11 (Magic-Find-Hinweis), D18 (Drops pro 100 Bosse), E3/E17 (Quest-/Maddox-Erinnerung), F8 (Notizen, `/blazeutils note`), F10 (Session-Archiv), F12 (Statuszeile), H4 („Miniboss möglich“), H6 (Miniboss-Statistik), H12 (Spawn-Zwischenzeiten), I5 (Warnungs-Verlauf), K14 (wertvollster Drop), L6 (Meilensteine), L9 (Wochen-Aufgaben), L10 (Top 10), M1 (Attunement-Trainer, `/blazeutils trainer`), O6 (Untertitel), Q8 (LiveSplit-Export)
- **Neu (15.12. später):** B16 (Attunement-Ring), B18 (Treffer-Feedback), B21 (Dämonen-Fortschritt + Prognose), B25 (Säulen-Rettung), B32 (Boss nicht sichtbar), B34 (Phasen-Tipps), C22 (Setup-Tags, `/blazeutils tag`), D8 (Drop-Chronik), D15 (Shard-Tracker), E14 (eigene Checkliste), H2 (Mob-Zähler ❓), H7 (Spawn-Tempo-Trend), H14 (Spawn-Kompaktbalken), I11 (Countdown-Ticken), J6/J7/J12/J13 (Carry: Einnahmen, Notizen, Preisrechner, Kill-Protokoll), L12 (Jahresrückblick), M5 (Erstkontakt-Tipps), M8 (Glossar), R8 (Performance-Overlay)
- **Neu (16.12.):** B22 (Säulen-Trefferbalken), B29 (Aura-Schaden), C14 (Zielzeit), C27/C28 (Reaktionszeiten Säule/Attunement), C30 (DPS-Verlauf im Run-Detail), E4 (Falsches Gebiet), E11/E12 (freie Plätze, Poison), E13 (Coins-Check), H11 (Kill-Combo), I6 (Bildschirmrand-Puls), K4 (Preisverlauf + Trend im Tooltip), K5 (Preis-Alarm), K9 (Verbrauchskosten), K13 (Profit-Verlauf), M2 (Säulen-Trainer), M9 (`/blazeutils wiki`), M10 (Neuling-Modus), O3 (hoher Kontrast), O5 (Ton je Attunement), Q3 (HTML-Bericht `/blazeutils report`). Schon durch Bestehendes abgedeckt: N18 (Taste „HUD“), I12 (eigene Lautstärke), K12 (Ziel-Art „Profit“ in L3)
- **Umbau (14.12. spät, Nutzerwunsch):** Menü komplett neu: 6 Seiten links (Kampf, Spawn, Chat, Statistik, Einstellungen, Extras), Unter-Tabs oben, Seltenes unter einklappbarem „Mehr …“, Texte werden gekürzt/umbrochen (volle Beschreibung unten beim Überfahren). Inhalte kommen weiter aus `legacy(OLD_…)`, die neue Seitenstruktur steht in `items(page, tab)` mit `pick`/`section`/`moreAfter`/`folds`. Neue Schalter: in die passende `legacy`-Liste UND ggf. in `items(page, tab)` per `pick` einhängen (sonst unsichtbar! Prüfen mit `python3 tools/check_menu.py`). **Alle HUD-Panels standardmäßig aus** (`BlazeConfig.panelsOff`, Schema 2 migriert bestehende Configs einmalig und zeigt den Assistenten erneut, dort einzeln wählen). Profil „Standard“ = `Profiles.RECOMMENDED`. Einstellungen › Diagnose zeigt live, was die Mod sieht (SkyBlock erkannt? Quest? Tracker?). Sidebar-Erkennung robuster: `PlayerScoreEntry.display()`, unsichtbare Zeichen, SkyBlock-Fallback über ⏣/Purse, Quest-Fortschritt in den nächsten Zeilen gesucht.
- **Töne frei einstellbar (Nutzerwunsch):** Einstellungen › Töne: Vorlagen (Standard, Dezent, Arcade, Lustig, Chaos, Bauernhof, Episch), je Ereignis (Warnung, Hinweis, seltener Drop, Ticken, Attunement) Ton aus Liste, Tonhöhe, Lautstärke, eigene Ton-ID; Rechtsklick blättert zurück. Logik in `core/sound/SoundBoard`, Config `soundIds`/`soundPitch`/`soundVolumes`/`soundPreset`, Abspielen in `mc/Sounds`. Nutzer wollte danach **das Menü nicht weiter umbauen** (Akkordeon-/SkyHanni-Farben-Umbau verworfen).
- **Neu (15.12., Kampf + Profit, Nutzerwunsch):** Farbwähler für alle HUD-Farben (`gui/ColorPickerScreen`, `core/color/ColorMath`, Farb-Vorlagen in `Theme.PRESETS`, auch im HUD-Editor), B9 (Poison-Timer „ᛤ 14s“ im Boss-Panel, `core/state/PoisonTimer`), B19 (Ziel-Anzeige: Mob unter dem Fadenkreuz, `mc/TargetReader` + `core/parse/MobTag`, HUD-Element „target“), B38 (neu: Zeitlimit-Warnung mit nötigen DPS, `core/stats/TimeLimitGuard`), D4/D12 (RNG-Meter in der Session + Planer, `core/loot/RngMeter`, Ziel-XP aus NEU `rngscore`), D13 (Seltenheitsfarben in Drop-Listen), D16 (Drop-Screenshot, Standard aus), E7 (Dolch-Stufen), E8 (Pet-Erinnerung ❓ Chatzeilen), H10 (Falsche-Mobs-Hinweis über Actionbar ❓), K2 (Inventarwert, HUD-Element), K3 (beste Verkaufsart im Tooltip), K6 (Aatrox Slashed Pricing → `BlazeUtils.questCost`), K10 (Mob-Coins in der Session), K15 (neu: Verkaufsplan). Dazu (später am 15.12.): B39 (PB-Tempo, HUD-Element „pace“), B40 (Hotbar-Rahmen um den passenden Dolch, auch Dämonenphase), Boss-HP als Zahl/Prozent/beides, E10 (Merkzettel beim Quest-Start), E16 (Ausrüstung am Run + Vergleich nach Ausrüstung auf der Runs-Seite), H3 (Gebiets-Vergleich, `Run.area`), K16 (RNG-Wert/h), K17 (Profit-Meilensteine), K18 (Preis-Watchlist, HUD-Element „watch“). Nacht 15.12.: B41 (Dämonen-Countdown im Boss-Panel, `core/stats/PhaseEta`), C33 (Kill-Zeit-Verteilung, `core/stats/KillHistogram`), RNG-Spielzeit bis Garantie, K19 (Verkaufs-Erinnerung, `core/loot/SellReminder`), C34 (Fehler-Trend, `core/stats/ErrorTrend`), C35 (Müdigkeits-Hinweis, `core/stats/Fatigue`), E6 (Ausrüstungs-Regeln „Name | Lore“ in der E1-Checkliste, `core/prep/GearRule`), B9-Poison-Erinnerung (Standard aus), M4 (Tier-Guide unter Extras, `core/coach/TierGuide`), F3 (Mayor-Badge im Session-Panel), O8 (Kontrast-Prüfung im Farbwähler, `ColorMath.contrast`), Menü-Suche nach Kürzel, Q6 (Discord-Webhook, Standard aus, `mc/Webhook` + `core/share/DiscordWebhook`, nie während der Simulation), G12 (eigene Chat-Regeln per Regex, nur ausblenden; G13 = Option „Nur bei Blaze-Quests“ aus), K20 (`/blazeutils price <Item>`, `core/loot/PriceLine`), D2-Preise alle 15 s auf SkyBlock (Bazaar **Sell Offer** = `quick_status.buyPrice`, sonst Lowest BIN; `core/loot/PricePick`), Session-Profit wird bei jedem Abruf komplett neu bewertet (`core/loot/SessionProfit`), K21 (Profit-Anteile je Drop, `core/loot/DropShare`), C36 (Konstanz unter C33), C14-Trefferquote („in 35 % der letzten 20 Kills geschafft“, `TargetTime.hitRate`), Actionbar jetzt über `mc/ActionBarReader` (Hud-Feld, Reflection, nur lesen). **Simulierte Runs (`Run.simulated`) zählen nirgends** (`BlazeUtils.finishRun` wird für sie übersprungen). Schema 3 verschiebt alte Standardpositionen (invworth, perf), wenn nie bewegt. Actionbar wird jetzt in `ChatHook` gelesen (nie gefiltert) → `BlazeUtils.onActionBar`. Simulation erzeugt auch Poison und RNG-Zeilen und setzt den echten RNG-Stand danach zurück.
- **Neu (0.2.3):** G7 (kompakte Drop-Zeile, Original beim Überfahren), G8 (gleiche Folgezeilen stapeln „(×3)“, entfernt die alte Zeile per Reflection aus `ChatComponent.allMessages`, `mc/ChatDisplay`), G9 (Schlüsselwörter + eigener Name → gelber Balken), alle Standard aus, Logik `core/chat/ChatStacker|DropLine|Highlight`, Test-Befehl `/blazeutils chatprobe <Zeile>`. Session-Panel (Nutzerwunsch 0.2.5) zeigt nur noch Bosse, pro Stunde, Ø Kill, Profit, Profit/h, Smoldering, Ziel – kein Slayer-XP/h, Mob-Coins, RNG, RNG-Wert/h, LVL (Werte stehen im Menü). K10 Mob-Coins: Schritt max. 10k, 5 s Pause nach Verkaufs-/Bank-/Trade-Zeilen. Alte Sim-Runs werden einmalig entfernt (`RecordStore.looksLikeOldSim/removeOldSims`, Sicherung `backups/runs-vor-sim-bereinigung.json`, PBs/All-Time neu).
- **0.2.7 (Nutzerwunsch):** Alles, was der Spieler sieht, auf Englisch, Feature-Namen/-Beschreibungen neu (SkyHanni-Stil). **Alles zu Fire Pillars entfernt** (B6, B22, B23, B24, B25, C27, M2, Pillar-Teil von I6/I11/B35/M5, Lexikon/Tier-Guide/Tipps, Erkennung im EntityScanner, `NameplateParser.pillar`) – Nutzer will keine Pillar-Features, **nicht wieder einbauen**. Beschreibungen im Menü kurz halten (ein kurzer Satz). Attunement-Panel ohne B2-Dolch-Hinweiszeile, nur „Next: X“. Alte deutsche Vorlagen-Namen in der Config werden beim Laden umbenannt (`ConfigManager.renamed`), alte deutsche Abbruchgründe in runs.json erkennt `RunAnalytics.failReason` weiter.
- **0.2.9 (Nutzerwunsch):** B7 Fire-Pits-Warnung komplett entfernt (Banner, Hinweis, „Fire Pits active“ im Boss-Panel, Zeitleisten-Marker 'F', Tipp) – **nicht wieder einbauen**. Lexikon/Tier-Guide erwähnen Fire Pits nur als Spielmechanik.
- **0.3.0 (Nutzerwunsch „Mod schlanker“, jede Gruppe einzeln abgefragt):** komplett entfernt – **nicht wieder einbauen**: Kampf-Analyse (B29 Aura, B33 Trefferquote, C28 Reaktionszeit, B35 Zeitleiste, C30 DPS-Verlauf), Coach & Tipps (B34, M5, M6, M10, C34, C35), Erfolge & Ziele-Spiel (L4, L6, L9, L12, K17), Auswertungen (C33/C36, C19, H7, H3, C22, E16), Session-Karten (C8, C21), Spawn-Extras (H2, H10, H11, H12; H4 „Miniboss möglich“ bleibt in `SpawnSplits`), Carry komplett (J1–J13, Seite, Profil, HUD-Element), Export & Teilen (Q6 Discord, Q3 HTML, Q8 LiveSplit, F4 Share, Chat-Knopf [Share]), M1 Attunement-Trainer. Alte Schalter/HUD-Positionen löscht `ConfigManager` beim Laden. Session-Archiv F10/C32 bleibt (`SessionSummary`). Loot-/Preis-Extras: Nutzer entscheidet später. **Töne:** Gesamtlautstärke bis 500 % (`SoundBoard.MASTER_VOLUMES`), über 100 % wird der Ton gleichzeitig mehrfach gespielt (`SoundBoard.stack`, max. 8), Kategorie MASTER statt UI; Schema 4 hebt alte Configs einmalig auf 200 %.
- **0.3.1:** K10 Mob-Coins entfernt (Nutzerwunsch). Drop-Filter: bekannte Blaze-Drops (`DropTable`) werden auch ohne erkannten Blaze-Kontext nach Drop-Liste gefiltert (Nutzer sah „VERY RARE DROP! (Kelvin Inverter) (+180 Magic Find)“ weiter), nur unbekannte Items brauchen den Kontext. Übrige Loot-/Preis-Extras: Nutzer entscheidet später.
- **0.3.2 (Nutzerwunsch):** Uhr eines Runs startet erst mit dem ersten Quest-Fortschritt (Sidebar-XP steigt = erste Blaze getötet, `Run.questStart` beweglich, `Run.acceptedAt` = Annahme, `Run.elapsed`). Sidebar startet nach einem Run-Ende 30 s lang keinen neuen Run im Boss-/Unbekannt-Zustand (Geister-Run → Bosse 1 zu viel). Spawn-Fortschritt auch ohne Klammern erkannt, Spawn-Panel sofort ab Quest-Erkennung. Nutzer meldete: Mod reagierte erst ab Boss-Spawn – Ursache ohne Dump unklar, Spawnphasen-Dump erbitten.
- **0.3.3 (Nutzerwunsch):** K2 Inventarwert entfernt („stimmt eh nicht“) – **nicht wieder einbauen**. Ersetzt durch K22 Loot-Tracker (HUD-Element „loot“): „Session loot“ + „Total loot“ je mit Gesamtwert und Top 3 nach Wert (`SessionLoot.table`/`fromAmounts`, Stückzahlen in `AllTime.dropAmounts`, alte Daten aus `dropItems` übernommen). Config: K2→K22 und Position invworth→loot werden übernommen. K19 Verkaufs-Erinnerung nutzt `INV_WORTH` weiter.
- **0.3.4 (Nutzerwunsch, Screenshot SkyHanni-Tracker):** K22 ist jetzt „Profit Tracker“ im SkyHanni-Stil (`core/loot/ProfitTracker`, `BlazeUtils.lootData`, `HudRenderer.lootTracker`): Titel, Menge×Item (Seltenheitsfarbe) Wert, Slayer Spawn Costs, Bosses killed, Session/Total Profit in coins, Profit Per Hour, Uptime, Preis-Status. Modus Session/Total (`cfg.lootMode`), „Only in inventory“ (`cfg.lootInventoryOnly`). Im Inventar/Kisten links neben dem Inventar mit Knöpfen [Session] [Total] [Reset Session] (`mc/LootInventory`, nur eigene Knöpfe, Klicks darauf gehen nicht ans Spiel). Drop-Parser: Magic-Find-Endung mit beliebigem Stern (★/✯) wird abgeschnitten (`ChatParser.cleanItem`, repariert auch gespeicherte Namen) – vorher landeten Namen wie „Blaze Ashes (+191★ Magic Find)“ im Tracker und Drop-Filter. „Blaze Ashes“ als Spawnphasen-Drop in `DropTable` (standardmäßig im Chat aus). Kills zählen jetzt auch ohne geladene Preise in den Session-Profit (später neu bewertet). Preise starten auch, wenn D2/K22 erst später eingeschaltet wird. Nutzer sah Profit 0 – evtl. Preise nicht erreichbar, Tracker zeigt jetzt „Prices: …“.
- **0.3.5 (Nutzerwunsch):** Profit-Tracker K22 wieder komplett entfernt (Nutzer: „Session-Panel trackt ja auch Profit“) – **nicht wieder einbauen**, ebenso K2. Stattdessen Session-Panel (C3) auch im Inventar/Kisten (`mc/SessionInventory`, `HudRenderer.sessionPanel(…, inventory)`, Schalter `cfg.sessionInInventory`, Standard an) mit Knöpfen [Stop/Resume] (`Session.setStopped`: keine Zeit, keine Kills, kein Profit) und [Reset] (`BlazeUtils.resetSession`, 30 s Undo). Profit im Panel = `sessionProfit` (ProfitCalc inkl. Derelict-Schätzung), bei jedem Preis-Abruf (15 s, Sell Offer / Lowest BIN) neu bewertet. Aus 0.3.4 bleiben: `ChatParser.cleanItem` (Stern-MF), „Blaze Ashes“ in `DropTable`, Kills ohne Preise werden nachbewertet.
- **0.3.6:** Nutzer: „Profit macht meistens nix“. Dump hat jetzt Abschnitt `== Profit ==` (Preis-Status, Session-Kills, Drops je Run mit Preis oder NO PRICE). Drops, die nach der Profit-Auswertung (2,5 s nach Kill) kommen, bewerten den letzten Kill neu (`onRunUpdated` → `SESSION_PROFIT.set`). Ursache noch offen – Dump abwarten.
- **0.3.7:** Ursache aus Nutzer-Dump: Auto-Slayer – „SLAYER QUEST COMPLETE!“ und „SLAYER QUEST STARTED!“ im selben Moment, Sidebar zeigt noch ~2 s „Slay the boss!“/„Boss slain!“ → neue Quest sofort als Kill ohne Drops gewertet (Bosse doppelt, Auswertung des echten Kills überschrieben). Fix: Boss-/Slain-Stand der Sidebar wird bis 8 s nach Annahme ignoriert, solange die Sidebar für den Run noch keine Spawnphase zeigte (`Run.sidebarSawSpawning`, `STALE_SIDEBAR_MS`). Auswertungen nach Run-Ende jetzt als Warteschlange (`BlazeUtils.PENDING`) statt einem Slot. Test `autoSlayerStaleSidebarDoesNotKillNewQuest`.
- **0.3.8 (Nutzerwunsch):** „Hide profit“ (`cfg.hideProfit`): Session-Panel zeigt bei Profit und Profit/h „Hidden“, gezählt wird weiter. Schalter im Menü (C3) und dritter Knopf im Inventar (Aktion 2). Statuszeile F12 zeigt dann keinen Profit/h.
- **0.3.9 (Nutzerwunsch):** „Inferno Fragment“ in `DropTable` (3.5 %), Zeile „RARE DROP! Inferno Fragment (3.5% Chance)“ wird erkannt (`cleanItem` schneidet „(x% Chance)“ ab) und zählt zum Profit. Chat-Filter dafür vorhanden, aber **standardmäßig sichtbar** (`DropTable.ALWAYS_SHOWN`).
- **0.3.10:** Nutzer-Log 0.3.8: nur der 1. Kill bekam eine Zusammenfassung, Kill 2/3 (nach Auto-Slayer + Insel-Warp, Bosse laut Nutzer getötet) keine – auch kein „cancelled“. Tracker-Test `killsAfterIslandWarpAreCounted` ist grün, Ursache offen (Verdacht: `Messages.runSummary` bricht bei `tier == null` still ab, oder Run nie beendet). Dump hat jetzt `== Signals ==` (150 Einträge: Run started/evaluated mit Tier, Chat-Typen, Sidebar-Zustände). `sidebarSawSpawning` stand versehentlich im BOSS_SPAWNED-Fall, jetzt im Sidebar-Start. Nächster Dump klärt es.
- **0.3.11 (Nutzerwunsch):** „Millennia-Old Blaze Ashes“ (Spawnphase) in `DropTable`, Chatzeile standardmäßig sichtbar (`ALWAYS_SHOWN`), zählt zum Profit. Magic Find ist bei allen Drops variabel (Regex, Test mit +175/+190/+1,234.5/+88★).
- **0.3.12:** Nutzer: „4 Bosse 500k ist viel zu wenig“. Verdacht: nicht ausgewertete Kills (siehe 0.3.10) fehlen im Profit, evtl. NO PRICE/Derelict-Preis fehlt. Dump zeigt jetzt je Run (letzte 20) „drops + derelict − cost = profit (unpriced, mf)“.
- **0.3.13 – Ursachen aus Nutzer-Dump 0.3.10 gefunden:** (1) Sidebar zeigt beim Event keinen Slayer-Abschnitt → Runs per Chat gestartet hatten **kein Tier** → keine Zusammenfassung („no tier → no summary“), kein Questpreis, keine Derelict-Schätzung. Fix: Tier aus „» Slay 28,000 Combat XP worth of Blazes.“ (`SlayerTracker.tierFromGoal`, über `Tier.spawnCombatXp`) und aus „SLAYER BOSS! The Inferno Demonlord IV spawned!“ auch bei laufendem Run; Boss-Zeile bestätigt auch Blaze. Test `tierFromChatWithoutSidebar`. (2) **moulberry.codes beim Nutzer nicht erreichbar** („Lowest BIN unreachable“) → AH-Items (Archfiend Dice: NO PRICE bzw. alter Preis 800k statt 1.9M). Fix: `PriceService.LOWEST_BIN_SOURCES` (moulberry → hysky.de → lb.tricked.pro, letzte funktionierende zuerst, ❓ hysky/tricked-Format ungeprüft, hier gesperrt), letzte BIN-Liste bleibt bei Fehlern erhalten, HTTP-Status geprüft, Fehlertext je Quelle, Dump zeigt „BIN source“ + Alter.
- **0.3.14 (Nutzer-Dump 20:31):** hysky.de liefert BIN (Archfiend Dice 2M ✅), Tier jetzt T4 ✅. NO PRICE war: „VERY RARE DROP! (Duplex I)“ (ohne „Enchanted Book“) und „Enchanted Book (Fire Aspect 3)“ (arabische Stufe). Fix: `core/loot/ItemIds` – `canonical` (arabisch→römisch, „Duplex I“→„Enchanted Book (Duplex I)“ für Ultimates + smoldering/sharpness/fire aspect), `guessId` (ENCHANTMENT_…_N inkl. ULTIMATE_REITERATE, Runen X_RUNE;N); `ChatParser.cleanItem` kanonisiert, `PriceService.price` fällt auf `byId` zurück. „Enchanted Book (Fire Aspect III)“ in `DropTable` (sichtbar). Offen: „Wisp's Ice-Flavored Water I Splash Potion“ ohne Preis (Trank-ID ❓). Nutzerwunsch: **jedes Item aus dem Smoldering Tomb soll zählen** – alle Drop-Zeilen während einer Quest landen schon im Run, Lücke waren nur Preise/Namen.
- **0.3.15 (Nutzer-Dump 20:52, „Cocoon trackt nichts“):** Nach „YOU COCOONED YOUR SLAYER BOSS“ startet Auto-Slayer die Quest **ohne Ziel- und ohne Spawn-Zeile**, der Boss ist sofort da → Run unbestätigt (`blazeConfirmed=false`) → Kill nicht gemeldet/gezählt. Fix: QUEST_STARTED ≤ 5 s nach Blaze-Kill erbt Blaze + Tier (`setTier(t, sure)`; Ziel-/Boss-Zeile überschreibt), WRONG_ATTUNEMENT/HELLION_REDUCED bestätigen Blaze und setzen Spawn. Test `cocoonedBossAutoSlayerWithoutGoalLine`. Boss ohne Drop-Zeile hatte MF −1 → Derelict ohne MF (+3.5k) → `BlazeUtils.runMagicFind` nimmt sonst das zuletzt gesehene MF. „Inferno Fragment“ wird mit 1.65M bewertet (Nutzer findet 2.1M zu viel) ❓ – Dump zeigt jetzt je Drop instant/offer/bin/npc.
- **0.3.16 (Nutzerwunsch):** Inferno Fragment 1.65M ist laut Nutzer korrekt. Drops zählen jetzt **sofort** zum angezeigten Profit (`BlazeUtils.displayedProfit` = `sessionProfit` + Drop-Wert des laufenden Runs und der Runs in `PENDING`; Questkosten/Derelict weiter erst beim Kill), genutzt im Session-Panel, Statuszeile und Menü. Gegen Verwirrung: Drops ab 100k bekommen eine Chatzeile „◆ Inferno Fragment +1.6M (added to session profit)“ (`cfg.dropValueLine`, Standard an, nicht bei Hide profit, Schalter im Menü bei C3).
- **0.3.17 (Nutzerwunsch):** Chat-Filter blendet standardmäßig aus: Boss-Spawn („SLAYER BOSS! … spawned!“) und Miniboss-Spawn (jetzt Standard an), neue Gruppen `HOLIDAY_REMINDER` („You haven't claimed your Holidays Rewards yet!“, „Talk to the Gingerbread Man in the Hub!“), `RADIO` (alles ab „Your radio “), `IMMUNE_MAGIC`, `EVENT_EXP` („You earned N Event EXP from playing SkyBlock!“), `MOB_COCOON` („CAUGHT! You cocooned a/an …!“, jeder Mob). **Boss-Cocoon-Zeile „YOU COCOONED YOUR SLAYER BOSS“ bleibt sichtbar** (Nutzerwunsch). Schema 5 setzt diese Gruppen in bestehenden Configs einmalig auf ausblenden. Erkennung unberührt (Signale werden vor dem Filter gelesen).
- **0.3.18 (Nutzer-Dump 21:12):** Holiday-Zeilen kamen beim Serverwechsel, bevor die Sidebar SkyBlock zeigt → `ChatHook` filtert HOLIDAY_REMINDER/RADIO/EVENT_EXP/AUTOPET auch ohne SkyBlock-Erkennung. „VERY RARE DROP! (2x \uE027 Fine Opal Gemstone)“: Symbolzeichen (Private Use Area) wird in `cleanItem` entfernt, „Fine Opal Gemstone“ in `DropTable` (Chat standardmäßig aus), Preis-ID über `ItemIds.guessId` (FINE_OPAL_GEM). „wrong hits“ aus der Kill-Zeile entfernt (Nutzerwunsch, nervt).
- **0.3.19 (Nutzerwunsch):** „You equipped Loadout N!“ ausgeblendet (Gruppe `LOADOUT`, auch vor SkyBlock-Erkennung), „Millennia-Old Blaze Ashes“ nicht mehr in `ALWAYS_SHOWN` (Chatzeile aus, zählt weiter zum Profit). Schema 6 setzt beides in bestehenden Configs.
- **0.3.20 (Nutzerwunsch):** Kill-Zeile („◆ T4 0:42.7 · +306k · Drops“) abschaltbar: `cfg.killSummary` (Standard an), Menü Chat › Messages › Abschnitt „Debug“. Nur die Chatzeile, Tracking/Profit laufen weiter. Dump 21:21 bestätigt: 6 Kills korrekt, Opal-Gemstone mit Preis, Filter greifen.
- **0.3.21 (Nutzerwunsch):** „RNG METER! Reselected the … for Blaze Slayer! CLICK HERE …“ ausgeblendet (Gruppe `RNG_RESELECT`, Schema 7) und setzt bei Blaze das RNG-Item wie RNG_SET. Kill-Zeile bei FAILED sagte noch „gescheitert“ → „failed“.
- **0.3.22 (Nutzerwunsch):** Drop-Zeile „Enchanted Book (Fire Aspect 3)“ standardmäßig ausgeblendet (aus `ALWAYS_SHOWN` raus, Schema 8 setzt `showDrop` false), zählt weiter zum Profit. `ALWAYS_SHOWN` = nur noch Inferno Fragment.
- **Bewusst offen:** A9 (Signal-Bus – größerer Umbau, erst mit Nutzer absprechen), D10 (Sack-Meldungen – braucht Dump)
Alles andere aus FEATURES.md ist offen – Reihenfolge laut Meilensteinen.

**Tests:** `src/test/java/dev/blazeutils/core/**` (JUnit 5, 226 Tests).

**Ungeprüft im Spiel (❓) – mit `/blazeutils dump` klären:**
- Carry-Kill-Erkennung (fremder Boss-Tag 0❤ oder Verschwinden bei < 5 % HP)
- Todeszeile `☠ You …` (C26), Sack-Zeile `[Sacks] …`, Level-Zeile `Blaze Slayer LVL 8 - Next LVL in … XP!` (L1)
- Level-Schwellen in `core/goals/SlayerLevel` (wie Wolf/Enderman angenommen)
- Zeitlimit-Erkennung bei FAILED (Timer-Tag ≤ 3 s beim Ende)
- Miniboss-Namensschild mit HP (S20c, H5)
- F7: Klick auf `[Rückgängig]`/`[Details]` führt `/blazeutils …` aus – prüfen, dass Fabric den Client-Befehl abfängt (sonst landet er harmlos als unbekannter Befehl beim Server)
- B24: Säule „zerstört“ vs. „explodiert“ wird aus der Restzeit beim Verschwinden geschlossen (≤ 1 s = explodiert)

Neue Logik immer zuerst in `core/` mit Test, dann anbinden, dann Schalter im GUI.

| Datei | Inhalt |
|---|---|
| `FEATURES.md` | **Was** gebaut wird: alle Features mit Priorität, Ampel, Abnahmekriterien, Meilensteinen |
| `docs/HYPIXEL-SIGNALS.md` | **Woran** der Mod etwas erkennt: Chat-, Sidebar-, Nametag-, Titel- und Item-Texte (Kürzel S1…S40) mit Beleg |
| `docs/BLAZE-MECHANIKEN.md` | Spielfakten: HP, Phasen, Fähigkeiten, Dolche, Drops, Minibosses |
| `docs/REFERENZ-MODS.md` | Andere Mods als Nachschlagewerk: wo welches Problem schon gelöst ist, bestätigte 26.2-APIs, Lizenzen |

## Über den Nutzer
- **Nach jedem Update den Download-Link nennen** (Nutzerwunsch): https://github.com/Veloo02/BlazeUtils/raw/main/download/blazeutils.jar – Jar vorher nach `download/blazeutils.jar` kopieren (alte `blazeutils-0.1.0.jar` vorerst mit aktualisieren, alter Link) und pushen. Zusätzlich Link mit Commit-Hash statt `main` nennen (GitHub-Cache liefert sonst kurz die alte Datei). Version in `gradle.properties` bei jedem Update erhöhen – Nutzer sieht sie in der Start-Meldung.
- Azubi Fachinformatiker für Systemintegration, spielt Hypixel SkyBlock auf **Minecraft Java 26.2**.
- Kommunikation auf **Deutsch**, kurz und praktisch.
- Er testet im Spiel und liefert Dumps (`/blazeutils dump`) – bei Unklarheiten ihn fragen statt raten.

## Sprache im Projekt
- Spieler-Texte (Menü, HUD, Chat-Meldungen, Hilfe): **Englisch** (Nutzerwunsch 0.2.7). Beschreibungen im SkyHanni-Stil, **kurz** (meist 3–8 Wörter): beginnt mit Verb (Show/Warn/Hide/Track …), endet mit Punkt, ohne Technik-Details. Zahlen englisch (`1.5`), Schalter „German numbers“ bleibt. Mit dem Nutzer weiter auf Deutsch reden.
- Code, Klassen, Variablen: Englisch. Kommentare und Doku: Deutsch.

## Technik
| Was | Version | Beleg |
|---|---|---|
| Minecraft | **26.2** | – |
| Java | **25** | Pflicht seit MC 26.1 |
| Fabric Loader | 0.20.1 | so in Kaiser's Slayers (26.2) |
| Fabric Loom | 1.19-SNAPSHOT, Plugin-ID **`net.fabricmc.fabric-loom`** | Kaiser's Slayers, Fabric-Template |
| Fabric API | 0.161.2+26.2 (neueste für 26.2, Stand 14.12.2026) | Fabric-API-Git-Tags |
| Gradle | 9.8.2 (Wrapper) | Kaiser's Slayers, Fabric-Template |

**Projekt:** liegt bereits vor (Gradle-Wrapper 9.8.2, `build.gradle`, `fabric.mod.json`, Mod-ID `blazeutils`, `"environment": "client"`).

**MC 26.x ist nicht mehr obfuskiert:**
- Keine `mappings`-Zeile, keine Yarn-Namen – alles heißt wie bei Mojang (`Minecraft`, `LocalPlayer`, `Component`, `ArmorStand` …).
- `implementation` statt `modImplementation`, `jar` statt `remapJar`.
- Mods für 1.21.x oder älter funktionieren nicht, nicht mal als compileOnly.
- Die HUD-Zeichenklasse heißt **`GuiGraphicsExtractor`** (nicht `GuiGraphics`), Ressourcen-IDs heißen **`Identifier`** (nicht `ResourceLocation`).
- Farben in `graphics.text(...)`/`fill(...)` sind ARGB → **Alpha `0xFF…` nicht vergessen**, sonst unsichtbar.

**Bestätigte APIs und Code-Stellen:** siehe `docs/REFERENZ-MODS.md` → „Bestätigte 26.2-APIs“ und „Wo genau nachschauen“. Bei Zweifeln: NoFrills oder Kaiser's Slayers klonen (beide 26.2) bzw. `./gradlew genSources` und im Minecraft-Code nachsehen.

**Abhängigkeiten:** Nur Fabric API. Kein Kotlin, keine Config-Bibliothek (Menü ist selbst gebaut, Vorbild KS). Gson ist in Minecraft enthalten. JUnit 5 für Tests.

**Wichtig – Nutzerwunsch:** Alles muss im **GUI** einstellbar sein (Taste I bzw. `/blazeutils` öffnet das Menü). Befehle sind nur Zusatz. Jedes neue Feature bekommt seinen Schalter/seine Optionen in `gui/SettingsScreen`.

## Hypixel-Regeln (hart, nicht verhandelbar)
Grundlage: Hypixel-Seite „Allowed Modifications“. Erlaubt sind dort nur Performance-, Optik-, kosmetische HUD- und Helligkeits-Mods; alles, was nicht klar hineinpasst, gilt offiziell als nicht erlaubt. SkyBlock-Hilfsmods wie SkyHanni laufen faktisch „auf eigenes Risiko“. Deshalb:
1. **Keine Automatisierung.** Nie Tasten drücken, klicken, Slots wechseln, Items benutzen, Befehle oder Chat senden, Menüs bedienen.
2. **Keine Server-Kommunikation verändern.** Keine eigenen Pakete, nichts abfangen/verzögern/unterdrücken. Mixins nur **lesend** (z. B. Titel mitlesen).
3. **Nichts Unsichtbares zeigen.** Kein ESP, kein Glow/Tracer durch Wände.
4. **Keine Spielmechanik ändern** (Bewegung, Kamera, Blöcke, Vanilla-Aktionen).
5. Erlaubt: Infos, die das Spiel sowieso zeigt (Chat, Sidebar, Tab-Liste, sichtbare Nametags, eigenes Inventar, Titel) anders/größer darstellen, eigene Statistik, lokale Töne.
6. Jedes Feature einzeln abschaltbar; 🟡-Features standardmäßig **aus**; 🔴-Ideen aus `FEATURES.md` nie bauen, auch nicht „zum Testen“.

## Architektur
```
dev.blazeutils
├── BlazeUtilsClient   Einstieg: registriert Events, HUDs, Befehle
├── BlazeUtils         zentrale Objekte (Tracker, Session, Filter, Scan, Config, Records)
├── Messages           eigene Chatzeilen (nur lokal)
├── core/              REINES JAVA, mit JUnit getestet
│   ├── text/          Text (Formatcodes), Numbers (61.2M), Fmt (Anzeigeformate)
│   ├── model/         Attunement, DaggerLine (+ Dolch-Check), Tier
│   ├── parse/         ChatParser, SidebarParser, NameplateParser
│   ├── state/         SlayerTracker (Automat), Run, Session, SpawnEta, Countdown
│   ├── splits/        SplitRecords (PB, Gold, Sum of Best, Live-Delta)
│   ├── chat/          ChatFilter, ChatFilterSettings
│   ├── loot/          DropTable, DropStats, LuckMath
│   ├── stats/         Stats, Dashboard, DaggerDiscipline, …
│   ├── perf/          ScanBudget (P1), SignalWatch (P8), SignalLog (R1)
│   └── rules/         FeatureRules (N15), ModCompat (P7)
├── mc/                Minecraft lesen: SidebarReader, EntityScanner, ChatHook, DumpWriter, Simulation, ScanState
├── hud/               Theme, Ui, HudRenderer, HeldItem
├── gui/               SettingsScreen (Menü), HudEditorScreen
├── config/            BlazeConfig, ConfigManager (Gson, atomar), RecordStore (runs.json)
└── command/           BlazeCommand (/blazeutils, /bu)
```
**Regeln:**
- Alles, was Text zerlegt, in `parse/` mit Beispielzeilen aus `HYPIXEL-SIGNALS.md` als JUnit-Test (Vorbild KS `ParserTest`).
- Zustandsautomat ohne Minecraft-Code mit simulierter Uhr testen (Vorbild KS `SlayerTrackerTest`).
- Keine ungeprüften Spieltexte hart im Code: Muster mit Standardwert in die Config.
- `§`-Codes entfernen, dann trimmen, dann vergleichen. Chat-Trigger mit `startsWith`/`equals`, nie `contains` (sonst löst Spielerchat sie aus). Spielernamen exakt vergleichen (`Steve2's SLAYER BOSS` ≠ `Steve`).
- Sidebar-Zeilen nach Score sortieren, bevor man „die Zeile danach“ liest.
- Entity-Scans nur bei aktivem Blaze-Quest und höchstens alle 2–5 Ticks.
- Nichts darf crashen: Reader in try/catch, Fehler einmalig loggen; Mixins mit `"defaultRequire": 0`.
- Netzwerk (Preise, Update-Check) nur asynchron, nie im Render-/Tick-Thread warten.

## Arbeitsweise
1. **Build reparieren** (siehe „Stand des Codes“ oben), dann mit `/blazeutils sim 4` testen, dann den Nutzer um einen Dump (`/blazeutils dump` bzw. Menü → Übersicht → Debug-Dump) aus einem echten Kampf bitten.
2. Muster aus dem Dump gegen `HYPIXEL-SIGNALS.md` prüfen, Status auf ✅ setzen, Abweichungen dort eintragen.
3. Meilenstein für Meilenstein; nach jedem Schritt `./gradlew build` inkl. Tests grün.
4. `/blazeutils test` (A5) früh bauen – damit lassen sich HUDs ohne Boss prüfen.
5. Code aus GPL/LGPL-Mods (NoFrills, SkyHanni, Skyblocker) nur lesen, nicht kopieren; aus MIT-Mods (Kaiser's Slayers, BlazeOverlay) nur mit Namensnennung.

## Bauen
- `./gradlew build` (Windows `gradlew.bat build`) → Jar in `build/libs/`, zusammen mit Fabric API (26.2) in den `mods`-Ordner.
- `./gradlew runClient` – Testspiel; Hypixel-Tests macht der Nutzer selbst.
- Ohne lokales JDK 25: auf GitHub pushen, Actions baut die Jar als Artefakt.
