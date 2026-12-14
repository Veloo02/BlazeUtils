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

	private static int sim(int tier) {
		Simulation.start(Tier.fromNumber(tier).orElse(Tier.IV), 3);
		Messages.info("Simulation T" + tier + " läuft (dreifache Geschwindigkeit)");
		return Command.SINGLE_SUCCESS;
	}
}
