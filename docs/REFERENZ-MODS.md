# Referenz-Mods – was es schon gibt und wo man nachschauen kann

Alle Repos sind öffentlich auf GitHub. Claude Code kann sie klonen (`git clone --depth 1 …`) und als **Nachschlagewerk** benutzen: wie Hypixel-Texte aussehen, welche Minecraft-26.x-Methoden es gibt, wie andere ein Problem gelöst haben.

## Die Mods

| Kürzel | Repo | MC-Version | Lizenz | Warum interessant |
|---|---|---|---|---|
| **NF** | `WhatYouThing/NoFrills` | **26.2** | GPL-3.0 | Gleiche MC-Version wie wir → beste Quelle für funktionierende 26.2-APIs (Sidebar, Entities, Tab-Footer, Sounds, HUD-Editor, Mixins) |
| **KS** | `Kaiserlingo/Kaisers-Slayers` | **26.2** | MIT | Reiner Slayer-Mod, deutsche Doku, eigene `CLAUDE.md`, saubere Trennung Parser ↔ Minecraft, JUnit-Tests mit echten Nametags, Game-Tests mit Screenshots |
| **BO** | `catxna/BlazeOverlay` | 26.3 | MIT | Reiner Blaze-Mod: Attunement am Fadenkreuz, Twilight-Poison, Gummy-Timer, Profit mit Magic Find + Steuern |
| **SH** | `hannibal002/SkyHanni` | 1.21.x (Kotlin) | LGPL-2.1 | Größter Funktionsumfang, Regex-Muster mit `REGEX-TEST`-Kommentaren = echte Beispieltexte |
| **SB** | `SkyblockerMod/Skyblocker` | 26.3 | LGPL-3.0 | Java + Mojang-Namen, Slayer-Manager, Boss-Erkennung, Personal Best |
| **SS** | `Campionnn/SkyShards` | Webseite | MIT | Alle Attribut-Shards mit Bazaar-ID und alle Fusion-Rezepte (`public/fusion-data.json`). Übernommen in `assets/blazeutils/fusions.txt` (U3) |

**Lizenz-Hinweis für Claude Code:** Nur nachschlagen und eigene Lösung schreiben. Code und Daten aus **MIT**-Projekten (KS, BO, SS) dürfen mit Namensnennung übernommen werden. Code aus **GPL/LGPL**-Projekten (NF, SH, SB) nicht 1:1 kopieren, sonst muss unser Mod unter dieselbe Lizenz.

## Wo genau nachschauen

| Thema | Datei |
|---|---|
| Sidebar lesen (26.2) | NF `misc/SkyblockData.java` → `updateScoreboardIfDirty()` (über `mc.player.connection.scoreboard()`, `getDisplayObjective`, `getTrackedPlayers`, `getPlayersTeam`, Prefix+Suffix) |
| Slayer-Zustand aus Sidebar | SH `data/SlayerApi.kt` → `getSlayerLines()`, `detectState()`; NF `misc/SlayerUtil.java` → `updateQuestState()` |
| Eigenen Boss finden | NF `misc/SlayerUtil.java` (Spawner-Stand `X's SLAYER BOSS` → Timer-Stand + Namens-Stand + Mob im Umkreis 1×3×1); SB `SlayerManager.findBoss()` |
| Nametag-Parser + Tests | KS `world/NameParser.java` + `src/test/.../ParserTest.java` |
| Zustandsautomat + Tests | KS `slayer/SlayerTracker.java` + `SlayerTrackerTest.java` |
| Attunement / Hellion Shield | SH `features/slayer/blaze/BlazeSlayerDaggerHelper.kt`, `HellionShield.kt`; SH `DamageIndicatorManager.checkBlazeSlayer()`; SB `boss/demonlord/AttunementColors.java` |
| Phasen | SH `DamageIndicatorManager.checkBlazeSlayer()` (T1/T2 Hälften, T3/T4 Drittel) |
| Fire Pillar | SH `FirePillarDisplay.kt`; SB `FirePillarAnnouncer.java` (22-Block-Filter); NF `PillarAlert.java` (Sound-basiert, 90–110 Ticks) |
| Fire Pits | SH `BlazeSlayerFirePitsWarning.kt` |
| Chat-Spam ausblenden | SB `HellionShieldFilter.java`; NF `NoAttunementSpam.java` |
| Kill-/Spawnzeit, Bestzeit | NF `KillTimer.java`, `SpawnTimer.java`; SB `features/SlayerTimer.java` (Personal Best) |
| Profit, Preise | BO `PriceService.java` (Bazaar-API, Moulberry Lowest BIN + Fallback, Item-Namen über Hypixel-Items-API, Steuern); SH `SlayerProfitTracker.kt` |
| RNG-Meter | SH `SlayerRngMeterDisplay.kt` |
| Gummy / Smoldering | SH `GummyWarning.kt`; BO (Timer über Chat „You ate …“) |
| Titel abfangen | BO `mixin/HudMixin.java` (`setTitle`/`setSubtitle`, `require = 0`) |
| Tab-Footer | NF `misc/Utils.getFooterLines()` (Accessor auf `PlayerTabOverlay`) |
| Sound lokal | NF `Utils.playSound()` → `mc.getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume))` |
| Item-Lore | NF `Utils.getLoreLines()` → `stack.getComponents().get(DataComponents.LORE)` |
| HUD-Editor | NF `hud/HudEditorScreen.java`; KS `gui/HudEditorScreen.java` |
| Einstellungsmenü ohne Fremd-Lib | KS `gui/KsScreen.java`, `Menus.java`, `Option.java` |
| Game-Tests mit Screenshots | KS `src/gametest/…`, Task `runClientGameTest` |

## Bestätigte 26.2-APIs (in NF oder KS benutzt)
- HUD: `HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id, (graphics, delta) -> …)` mit `GuiGraphicsExtractor` (KS)
- Chat: `ClientReceiveMessageEvents.GAME.register((message, overlay) -> …)` (KS)
- Entities: `mc.level.entitiesForRendering()` (KS)
- Sidebar: `mc.player.connection.scoreboard()` → `getDisplayObjective(DisplaySlot.BY_ID.apply(1))` → `getTrackedPlayers()` → `listPlayerScores(holder).containsKey(objective)` → `getPlayersTeam(holder.getScoreboardName())` → `team.getPlayerPrefix().getString() + team.getPlayerSuffix().getString()` (NF)
- Text bereinigen: `ChatFormatting.stripFormatting(...)` (NF)
- IDs: `Identifier.fromNamespaceAndPath(...)`, `Identifier.parse(...)` (NF)
- Mixins: `"injectors": { "defaultRequire": 0 }` damit ein kaputter Hook nicht das Spiel crasht (KS)

## Was es für Blaze schon gibt

| Feature | SH | SB | NF | KS | BO |
|---|:-:|:-:|:-:|:-:|:-:|
| Boss-HP / Boss-Bar | ✓ | ✓ | | ✓ | |
| Phasen-Anzeige | ✓ | | | ✓ | |
| Attunement anzeigen / Mob einfärben | ✓ | ✓ | | ✓ | ✓ |
| Dolch-Helfer (richtiger Dolch) | ✓ | | | ✓ | |
| Falsches-Attunement-Chat ausblenden | ✓ | ✓ | ✓ | | |
| Attunement-Wechsel-Titel ausblenden | | | | | ✓ |
| IMMUNE-Warnung | | | | ✓ | |
| Dämonen-Infos | ✓ | | | ✓ | |
| Fire-Pillar-Timer/-Alarm | ✓ | ✓ | ✓ | ✓ | |
| Fire-Pits-Warnung | ✓ | | | | |
| Partikel/Feuerbälle/Sounds ausblenden | ✓ | ✓ | ✓ | | |
| Boss-Highlight | ✓ | ✓ | ✓ | ✓ | |
| Kill-/Spawnzeit | ✓ | ✓ | ✓ | ✓ | ✓ |
| Persönliche Bestzeit (Kill) | | ✓ | | | |
| Profit-Tracker | ✓ | | | ✓ | ✓ |
| RNG-Meter | ✓ | | | | |
| Miniboss-Alarm/-Highlight | ✓ | ✓ | ✓ | ✓ | |
| „Boss spawnt gleich“-Warnung | ✓ | | | | |
| Smoldering/Gummy | ✓ | | | | ✓ |
| Twilight-Arrow-Poison | | | | | ✓ |
| Slayer-XP / Level | | ✓ | | | |

**Lücken (hat keiner):** Live-Splits pro Phase gegen Bestzeit, Analyse wo man Zeit verliert, Statistik über falsche Attunement-Treffer, Vorschau aufs nächste Attunement, Zeitlimit-Warnung, Level-ETA, Langzeit-Statistik mit Export, Vorbereitungs-Checkliste. → Das sind die Alleinstellungsmerkmale in `FEATURES.md`.

## Qualitätsmerkmale, die man sich abschauen sollte
- **Jede Funktion einzeln abschaltbar**, NF: „Every feature is off by default“ – wir: sinnvolle Standards, aber alles abschaltbar.
- **Regex mit Beispielzeile im Kommentar** (SH `REGEX-TEST`) → bei uns als JUnit-Test.
- **Muster ohne Neubau änderbar** (SH lädt sie aus einem Online-Repo) → bei uns aus der Config.
- **Debug-Befehle:** SH Debug-Daten, BO `/blaze scan`, KS `/ks debug` (Nametags in Datei), KS `/ks test` (alle HUDs mit Beispieldaten).
- **Gnadenfrist bei Fehlern:** SH meldet Sidebar-Parsefehler erst nach 3 Fehlversuchen.
- **Grenzfälle:** Boss stirbt direkt nach dem Spawn (SH erzeugt die Zwischenzustände nach), Boss-Nametag verschwindet in der Dämonenphase (SB fällt auf Spielerposition zurück), Spielername als Teilstring (KS-Tests).
- **Mixins optional** (`defaultRequire: 0`), damit ein Minecraft-Update nicht alles crasht.
- **CI baut jeden Push**, Releases per Tag (KS).
