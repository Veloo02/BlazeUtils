package dev.blazeutils.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.blazeutils.BlazeUtils;
import dev.blazeutils.BlazeUtilsClient;
import dev.blazeutils.Messages;
import dev.blazeutils.core.chat.ChatFilter;
import dev.blazeutils.core.model.Tier;
import dev.blazeutils.gui.HudEditorScreen;
import dev.blazeutils.gui.SettingsScreen;
import dev.blazeutils.mc.DumpWriter;
import dev.blazeutils.mc.Simulation;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;

/**
 * Befehle sind nur eine Ergänzung – alles geht auch im Menü. /blazeutils ohne Argument öffnet das Menü.
 * Alle Befehle laufen lokal im Client; nichts wird an den Server gesendet.
 */
public final class BlazeCommand {
	private BlazeCommand() {
	}

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		for (String name : new String[]{"blazeutils", "bu"}) {
			dispatcher.register(ClientCommands.literal(name)
					.executes(ctx -> {
						BlazeUtilsClient.open(new SettingsScreen());
						return Command.SINGLE_SUCCESS;
					})
					.then(ClientCommands.literal("hud").executes(ctx -> {
						BlazeUtilsClient.open(new HudEditorScreen(null));
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("dump").executes(ctx -> {
						var file = DumpWriter.write(Minecraft.getInstance());
						Messages.info(file != null ? "Dump gespeichert: " + file.getFileName() : "Dump fehlgeschlagen (siehe Log)");
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("sim")
							.executes(ctx -> sim(4))
							.then(ClientCommands.argument("tier", IntegerArgumentType.integer(1, 4))
									.executes(ctx -> sim(IntegerArgumentType.getInteger(ctx, "tier")))))
					.then(ClientCommands.literal("help").executes(ctx -> help()))
					.then(ClientCommands.literal("setup").executes(ctx -> {
						BlazeUtilsClient.open(new dev.blazeutils.gui.SetupScreen());   // A15
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("profile")
							.executes(ctx -> usage("Profil laden: /blazeutils profile Standard (oder Minimal, Alles, Carry, Streamer, Eigenes)"))
							.then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word())
									.suggests((ctx, b) -> {
										dev.blazeutils.config.Profiles.BUILT_IN.forEach(b::suggest);
										b.suggest(dev.blazeutils.config.Profiles.CUSTOM);
										return b.buildFuture();
									})
									.executes(ctx -> {
										// A16: Profil laden (Groß-/Kleinschreibung egal)
										String want = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name");
										String profile = java.util.stream.Stream.concat(dev.blazeutils.config.Profiles.BUILT_IN.stream(),
														java.util.stream.Stream.of(dev.blazeutils.config.Profiles.CUSTOM))
												.filter(n -> n.equalsIgnoreCase(want)).findFirst().orElse(want);
										boolean ok = dev.blazeutils.config.Profiles.apply(BlazeUtils.config(), profile);
										if (ok) dev.blazeutils.config.ConfigManager.saveConfig(BlazeUtils.config());
										Messages.info(ok ? "Profil „" + profile + "“ geladen" : "Unbekanntes Profil. Verfügbar: "
												+ String.join(", ", dev.blazeutils.config.Profiles.BUILT_IN) + ", " + dev.blazeutils.config.Profiles.CUSTOM);
										return Command.SINGLE_SUCCESS;
									})))
					.then(ClientCommands.literal("price")
							.executes(ctx -> usage("Preis abfragen: /blazeutils price archfiend"))
							.then(ClientCommands.argument("item", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
									.executes(ctx -> {
										// K20: Preis-Schnellcheck
										String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "item");
										var d = dev.blazeutils.core.loot.PriceLine.search(q);
										if (d.isEmpty()) {
											Messages.info("Kein Blaze-Drop passt zu „" + q + "“ – z. B. /blazeutils price archfiend");
											return 1;
										}
										var cfg = BlazeUtils.config();
										String itemName = d.get().name();
										var price = BlazeUtils.PRICES.price(itemName);
										String trend = "";
										var ph = BlazeUtils.records().priceHistory;
										if (ph != null && price.isPresent())
											trend = dev.blazeutils.core.loot.PriceHistory.arrow(ph.changePercent(itemName, price.getAsDouble(), System.currentTimeMillis()));
										Messages.info(dev.blazeutils.core.loot.PriceLine.format(itemName, BlazeUtils.PRICES.quote(itemName),
												price.isPresent() ? price.getAsDouble() : Double.NaN, trend, cfg.germanNumbers));
										return 1;
									})))
					.then(ClientCommands.literal("chance")
							.executes(ctx -> usage("Drop-Chance: /blazeutils chance 100 high class"))
							.then(ClientCommands.argument("bosse", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 100_000))
									.then(ClientCommands.argument("item", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
											.executes(ctx -> {
												// D5: Chance auf mindestens einen Drop (T4-Chance aus dem Wiki)
												int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "bosse");
												String item = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "item");
												var d = dev.blazeutils.core.loot.DropTable.find(item);
												if (d.isEmpty()) {
													Messages.info("Unbekanntes Item „" + item + "“ – Namen wie im Chat schreiben, z. B. High Class Archfiend Dice");
												} else {
													double p = dev.blazeutils.core.loot.LuckMath.atLeastOne(d.get().chancePercentT4() / 100.0, n);
													Messages.info(String.format(java.util.Locale.GERMANY, "Chance auf mind. 1× %s in %d T4-Bossen: %.1f %%",
															d.get().name(), n, p * 100));
												}
												return Command.SINGLE_SUCCESS;
											}))))
					.then(ClientCommands.literal("note")
							.executes(ctx -> usage("Notiz an den letzten Run: /blazeutils note neues Pet"))
							.then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
									.executes(ctx -> {
										boolean ok = BlazeUtils.records().noteLast(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text"));
										Messages.info(ok ? "Notiz am letzten Run gespeichert" : "Noch kein Run vorhanden");
										return Command.SINGLE_SUCCESS;
									})))
					.then(ClientCommands.literal("tag")
							.executes(ctx -> {
								String t = BlazeUtils.records().currentTag;
								Messages.info(t.isEmpty() ? "Kein Setup-Tag gesetzt. Beispiel: /blazeutils tag Phoenix" : "Setup-Tag: " + t + " (aus: /blazeutils tag aus)");
								return Command.SINGLE_SUCCESS;
							})
							.then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
									.executes(ctx -> {
										String t = BlazeUtils.setTag(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text"));
										Messages.info(t.isEmpty() ? "Setup-Tag entfernt" : "Setup-Tag „" + t + "“ gilt ab dem nächsten Run");
										return Command.SINGLE_SUCCESS;
									})))
					.then(ClientCommands.literal("wiki")
							.executes(ctx -> wiki(""))
							.then(ClientCommands.argument("begriff", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
									.executes(ctx -> wiki(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "begriff")))))
					.then(ClientCommands.literal("report").executes(ctx -> {
						dev.blazeutils.config.Exporter.reportWithButton(); // Q3
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("trainer").executes(ctx -> {
						BlazeUtilsClient.open(new dev.blazeutils.gui.TrainerScreen()); // M1
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("runs").executes(ctx -> {
						BlazeUtilsClient.open(new SettingsScreen(dev.blazeutils.gui.SettingsScreen.PAGE_STATS, 3)); // Runs-Seite (F7 [Details])
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("undo").executes(ctx -> {
						Messages.info(BlazeUtils.undo());
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("diag").executes(ctx -> {
						// R4: Diagnose-Bericht ohne persönliche Daten
						Minecraft.getInstance().keyboardHandler.setClipboard(BlazeUtils.diagnoseText());
						Messages.info("Diagnose-Bericht in die Zwischenablage kopiert (ohne Spielername). Einfach mit Strg+V weitergeben.");
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("share").executes(ctx -> {
						// F4: nur Zwischenablage – der Mod schreibt nie selbst in den Chat
						String text = BlazeUtils.shareText();
						Minecraft.getInstance().keyboardHandler.setClipboard(text);
						Messages.info("In die Zwischenablage kopiert: " + text);
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("regex")
							.executes(ctx -> usage("Muster testen: /blazeutils regex <Zeile aus Chat/Sidebar>"))
							.then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
									.executes(ctx -> {
										// R2: welches Muster/welche Filterregel greift
										String text = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text");
										if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) text = text.substring(1, text.length() - 1);
										for (String line : dev.blazeutils.core.parse.PatternTester.test(text, BlazeUtils.config().chat)) Messages.info(line);
										return Command.SINGLE_SUCCESS;
									})))
					.then(ClientCommands.literal("chatprobe")
							.executes(ctx -> usage("Chat-Anzeige testen (G7/G8/G9, Filter): /blazeutils chatprobe <Zeile>"))
							.then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
									.executes(ctx -> {
										String text = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text");
										dev.blazeutils.mc.ChatHook.probe(text);
										return Command.SINGLE_SUCCESS;
									})))
					.then(ClientCommands.literal("test").executes(ctx -> {
						dev.blazeutils.hud.HudRenderer.demo(10_000);   // A5
						Messages.info("Demo: alle Anzeigen 10 Sekunden mit Beispieldaten");
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("state").executes(ctx -> {
						Messages.info("Zustand: " + BlazeUtils.TRACKER.state() + " · Run: " + BlazeUtils.TRACKER.current());
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("chatlog").executes(ctx -> {
						var log = BlazeUtils.CHAT_FILTER.hiddenLog();
						Messages.info("Zuletzt ausgeblendet (" + log.size() + "):");
						log.stream().limit(15).forEach((ChatFilter.Hidden h) -> Messages.info("  " + h.text() + "  [" + h.reason() + "]"));
						return Command.SINGLE_SUCCESS;
					})));
		}
	}

	/** A13: alle Befehle, gruppiert. Alles läuft lokal. */
	/** M9: klickbarer Wiki-Link; der Browser öffnet sich erst nach Klick und Rückfrage von Minecraft. */
	private static int wiki(String term) {
		String url = dev.blazeutils.core.coach.Wiki.url(term);
		try {
			Messages.infoWith("Wiki: " + (term.isBlank() ? "Inferno Demonlord" : term.strip()),
					Messages.button("[Öffnen]", url, new net.minecraft.network.chat.ClickEvent.OpenUrl(java.net.URI.create(url))));
		} catch (IllegalArgumentException e) {
			Messages.info("Ungültiger Begriff");
		}
		return Command.SINGLE_SUCCESS;
	}

	private static int help() {
		Messages.info("BlazeUtils – Befehle (auch kurz /bu, alles geht auch im Menü):");
		String[][] cmds = {
				{"/blazeutils", "Menü öffnen (Taste I)"},
				{"/blazeutils hud", "HUD-Editor: Anzeigen verschieben, skalieren, an/aus"},
				{"/blazeutils profile <Name>", "Profil laden: Standard, Minimal, Alles, Carry, Streamer, Eigenes"},
				{"/blazeutils setup", "Einrichtungs-Assistent erneut öffnen"},
				{"/blazeutils test", "alle Anzeigen 10 s mit Beispieldaten"},
				{"/blazeutils sim [1-4]", "ganzen Kampf simulieren (ohne Hypixel)"},
				{"/blazeutils share", "letzte Zeit + Session in die Zwischenablage"},
				{"/blazeutils chance <Bosse> <Item>", "Chance auf mind. 1 Drop in so vielen T4-Bossen"},
				{"/blazeutils price <Item>", "Preis eines Blaze-Drops: sofort, Angebot, Lowest BIN, 24-h-Trend"},
				{"/blazeutils note <Text>", "Notiz an den letzten Run hängen"},
				{"/blazeutils trainer", "Attunement-Trainer (Übungsspiel, offline)"},
				{"/blazeutils report", "HTML-Bericht mit Diagrammen (lokale Datei)"},
				{"/blazeutils wiki <Begriff>", "Link ins Hypixel-Wiki (öffnet erst nach Klick)"},
				{"/blazeutils tag <Name>", "Setup-Tag für die folgenden Runs (aus: /blazeutils tag aus)"},
				{"/blazeutils runs", "Menü direkt auf der Runs-Seite öffnen"},
				{"/blazeutils undo", "letzten Reset (Session/PB) rückgängig – 30 s lang"},
				{"/blazeutils diag", "Diagnose-Bericht (Versionen, Features, Fehler) in die Zwischenablage"},
				{"/blazeutils dump", "Debug-Datei für Fehlerberichte schreiben"},
				{"/blazeutils regex <Text>", "testen, welches Muster eine Zeile erkennt"},
				{"/blazeutils chatlog", "zuletzt ausgeblendete Chatzeilen"},
				{"/blazeutils state", "aktueller Zustand (für Fehlersuche)"}};
		for (String[] c : cmds) Messages.info("  " + c[0] + "  –  " + c[1]);
		return Command.SINGLE_SUCCESS;
	}

	private static int sim(int tier) {
		Simulation.start(Tier.fromNumber(tier).orElse(Tier.IV), 3);
		Messages.info("Simulation T" + tier + " läuft (dreifache Geschwindigkeit)");
		return Command.SINGLE_SUCCESS;
	}

	/** Befehl ohne Angaben: kurzer Hinweis statt Minecrafts „Unknown or incomplete command“. */
	private static int usage(String text) {
		Messages.info(text);
		return 1;
	}
}
