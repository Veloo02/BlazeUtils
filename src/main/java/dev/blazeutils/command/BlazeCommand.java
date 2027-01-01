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
import dev.blazeutils.mc.AttributeRecorder;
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
						Messages.info(file != null ? "Dump saved: " + file.getFileName() : "Dump failed (see log)");
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("sim")
							.executes(ctx -> sim(4))
							.then(ClientCommands.argument("tier", IntegerArgumentType.integer(1, 4))
									.executes(ctx -> sim(IntegerArgumentType.getInteger(ctx, "tier")))))
					.then(ClientCommands.literal("help").executes(ctx -> help()))
					.then(ClientCommands.literal("update")
							.executes(ctx -> {
								dev.blazeutils.mc.Updater.next();
								return Command.SINGLE_SUCCESS;
							})
							.then(ClientCommands.literal("changes").executes(ctx -> {
								dev.blazeutils.mc.Updater.tellChanges();
								return Command.SINGLE_SUCCESS;
							})))
					.then(ClientCommands.literal("import")
							.then(ClientCommands.literal("skyhanni").executes(ctx -> {
								dev.blazeutils.Messages.info(dev.blazeutils.mc.SkyHanniImporter.run());
								return 1;
							})))
					.then(ClientCommands.literal("setup").executes(ctx -> {
						BlazeUtilsClient.open(new dev.blazeutils.gui.SetupScreen());   // A15
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("profile")
							.executes(ctx -> usage("Load profile: /blazeutils profile Standard (or Minimal, Everything, Carry, Streamer, Custom)"))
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
										Messages.info(ok ? "Profile \"" + profile + "\" loaded" : "Unknown profile. Available: "
												+ String.join(", ", dev.blazeutils.config.Profiles.BUILT_IN) + ", " + dev.blazeutils.config.Profiles.CUSTOM);
										return Command.SINGLE_SUCCESS;
									})))
					.then(ClientCommands.literal("price")
							.executes(ctx -> usage("Price check: /blazeutils price archfiend"))
							.then(ClientCommands.argument("item", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
									.executes(ctx -> {
										// K20: Preis-Schnellcheck
										String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "item");
										var d = dev.blazeutils.core.loot.PriceLine.search(q);
										if (d.isEmpty()) {
											Messages.info("No Blaze drop matches \"" + q + "\" – e.g. /blazeutils price archfiend");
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
							.executes(ctx -> usage("Drop chance: /blazeutils chance 100 high class"))
							.then(ClientCommands.argument("bosse", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 100_000))
									.then(ClientCommands.argument("item", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
											.executes(ctx -> {
												// D5: Chance auf mindestens einen Drop (T4-Chance aus dem Wiki)
												int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "bosse");
												String item = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "item");
												var d = dev.blazeutils.core.loot.DropTable.find(item);
												if (d.isEmpty()) {
													Messages.info("Unknown item \"" + item + "\" – write the name as in chat, e.g. High Class Archfiend Dice");
												} else {
													double p = dev.blazeutils.core.loot.LuckMath.atLeastOne(d.get().chancePercentT4() / 100.0, n);
													Messages.info(String.format(java.util.Locale.ROOT, "Chance of at least 1× %s in %d T4 bosses: %.1f %%",
															d.get().name(), n, p * 100));
												}
												return Command.SINGLE_SUCCESS;
											}))))
					.then(ClientCommands.literal("note")
							.executes(ctx -> usage("Note on the last run: /blazeutils note new pet"))
							.then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
									.executes(ctx -> {
										boolean ok = BlazeUtils.records().noteLast(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text"));
										Messages.info(ok ? "Note saved on the last run" : "No runs yet");
										return Command.SINGLE_SUCCESS;
									})))
					.then(ClientCommands.literal("wiki")
							.executes(ctx -> wiki(""))
							.then(ClientCommands.argument("begriff", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
									.executes(ctx -> wiki(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "begriff")))))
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
						Messages.info("Diagnostics report copied to clipboard (without player name). Just paste it with Ctrl+V.");
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("regex")
							.executes(ctx -> usage("Test patterns: /blazeutils regex <line from chat/sidebar>"))
							.then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
									.executes(ctx -> {
										// R2: welches Muster/welche Filterregel greift
										String text = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text");
										if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) text = text.substring(1, text.length() - 1);
										for (String line : dev.blazeutils.core.parse.PatternTester.test(text, BlazeUtils.config().chat, BlazeUtils.CHAT_FILTER.fresh())) Messages.info(line);
										return Command.SINGLE_SUCCESS;
									})))
					.then(ClientCommands.literal("chatprobe")
							.executes(ctx -> usage("Test chat display (G7/G8/G9, filter): /blazeutils chatprobe <line>"))
							.then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
									.executes(ctx -> {
										String text = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text");
										dev.blazeutils.mc.ChatHook.probe(text);
										return Command.SINGLE_SUCCESS;
									})))
					.then(ClientCommands.literal("test").executes(ctx -> {
						dev.blazeutils.hud.HudRenderer.demo(10_000);   // A5
						Messages.info("Demo: all displays for 10 seconds with sample data");
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("state").executes(ctx -> {
						Messages.info("State: " + BlazeUtils.TRACKER.state() + " · Run: " + BlazeUtils.TRACKER.current());
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("hide").executes(ctx -> {
						BlazeUtilsClient.open(new dev.blazeutils.gui.ChatHideScreen(null)); // G16
						return Command.SINGLE_SUCCESS;
					}))
					.then(ClientCommands.literal("chatlog").executes(ctx -> {
						var log = BlazeUtils.CHAT_FILTER.hiddenLog();
						Messages.info("Recently hidden (" + log.size() + "):");
						log.stream().limit(15).forEach((ChatFilter.Hidden h) -> Messages.info("  " + h.text() + "  [" + h.reason() + "]"));
						return Command.SINGLE_SUCCESS;
					})));
		}
		// U2, U3
		dispatcher.register(ClientCommands.literal("attributecalc").executes(ctx -> {
			BlazeUtilsClient.open(new dev.blazeutils.gui.AttributeCalcScreen(null));
			return Command.SINGLE_SUCCESS;
		}));
		// U1
		dispatcher.register(ClientCommands.literal("dumpattributes")
				.executes(ctx -> usage("Save your attributes: /dumpattributes start, open all pages, /dumpattributes stop"))
				.then(ClientCommands.literal("start").executes(ctx -> {
					AttributeRecorder.start();
					return Command.SINGLE_SUCCESS;
				}))
				.then(ClientCommands.literal("stop").executes(ctx -> {
					AttributeRecorder.stop();
					return Command.SINGLE_SUCCESS;
				})));
	}

	/** A13: alle Befehle, gruppiert. Alles läuft lokal. */
	/** M9: klickbarer Wiki-Link; der Browser öffnet sich erst nach Klick und Rückfrage von Minecraft. */
	private static int wiki(String term) {
		String url = dev.blazeutils.core.coach.Wiki.url(term);
		try {
			Messages.infoWith("Wiki: " + (term.isBlank() ? "Inferno Demonlord" : term.strip()),
					Messages.button("[Open]", url, new net.minecraft.network.chat.ClickEvent.OpenUrl(java.net.URI.create(url))));
		} catch (IllegalArgumentException e) {
			Messages.info("Invalid term");
		}
		return Command.SINGLE_SUCCESS;
	}

	private static int help() {
		Messages.info("BlazeUtils – commands (also /bu, everything also works in the menu):");
		String[][] cmds = {
				{"/blazeutils", "Open menu (key I)"},
				{"/blazeutils hud", "HUD editor: move, scale, toggle displays"},
				{"/blazeutils profile <name>", "Load profile: Standard, Minimal, Everything, Carry, Streamer, Custom"},
				{"/blazeutils setup", "Open the setup wizard again"},
				{"/blazeutils test", "all displays for 10 s with sample data"},
				{"/blazeutils sim [1-4]", "simulate a full fight (no Hypixel needed)"},
				{"/blazeutils chance <bosses> <item>", "chance of at least 1 drop in that many T4 bosses"},
				{"/blazeutils price <item>", "price of a Blaze drop: instant, offer, Lowest BIN, 24 h trend"},
				{"/blazeutils note <text>", "attach a note to the last run"},
				{"/blazeutils wiki <term>", "link to the Hypixel wiki (opens only when clicked)"},
				{"/blazeutils runs", "open the menu on the Runs page"},
				{"/blazeutils undo", "undo the last reset (session/PB) – within 30 s"},
				{"/blazeutils update", "check for a new version and download it"},
				{"/blazeutils diag", "copy diagnostics report (versions, features, errors) to clipboard"},
				{"/blazeutils dump", "write a debug file for bug reports"},
				{"/blazeutils regex <text>", "test which pattern matches a line"},
				{"/blazeutils hide", "pick chat lines you never want to see again"},
				{"/blazeutils chatlog", "recently hidden chat lines"},
				{"/blazeutils state", "current state (for debugging)"},
				{"/attributecalc", "missing attribute shards, and if buying or fusing is cheaper"},
				{"/dumpattributes start", "save every attribute page you open to a text file"},
				{"/dumpattributes stop", "finish the file and show where it is"}};
		for (String[] c : cmds) Messages.info("  " + c[0] + "  –  " + c[1]);
		return Command.SINGLE_SUCCESS;
	}

	private static int sim(int tier) {
		Simulation.start(Tier.fromNumber(tier).orElse(Tier.IV), 3);
		Messages.info("Simulation T" + tier + " running (triple speed)");
		return Command.SINGLE_SUCCESS;
	}

	/** Befehl ohne Angaben: kurzer Hinweis statt Minecrafts „Unknown or incomplete command“. */
	private static int usage(String text) {
		Messages.info(text);
		return 1;
	}
}
