package dev.blazeutils;

import dev.blazeutils.core.state.Run;
import dev.blazeutils.core.text.Fmt;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Eigene Chatzeilen (G6) – immer nur lokal angezeigt, nie an den Server gesendet. */
public final class Messages {
	private Messages() {
	}

	public static MutableComponent prefix() {
		return Component.literal("◆ ").withColor(0xFF6A1A);
	}

	public static void info(String text) {
		send(prefix().append(Component.literal(text).withStyle(ChatFormatting.GRAY)));
	}

	public static void send(Component c) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) mc.player.sendSystemMessage(c);
	}

	/** Kompakte Zeile nach dem Run (G5-Grundform). */
	static void runSummary(Run run, boolean pb, double profit) {
		if (run.tier() == null) return;
		MutableComponent c = prefix().append(Component.literal("T" + run.tier().number + " ").withStyle(ChatFormatting.GRAY));
		switch (run.outcome()) {
			case KILLED -> {
				c.append(Component.literal(Fmt.time(run.totalMs())).withStyle(ChatFormatting.WHITE));
				if (pb) c.append(Component.literal("  neue PB!").withColor(0xFACC15));
				if (!Double.isNaN(profit)) c.append(Component.literal("  · " + (profit >= 0 ? "+" : "") + Fmt.shortNumber(profit, BlazeUtils.config().germanNumbers))
						.withColor(profit >= 0 ? 0x4ADE80 : 0xF87171));
				if (run.wrongHits() > 0) c.append(Component.literal("  · falsche Treffer: " + run.wrongHits()).withStyle(ChatFormatting.GRAY));
				if (!run.drops().isEmpty()) {
					StringBuilder d = new StringBuilder("  · ");
					for (Run.Drop drop : run.drops()) d.append(drop.amount() > 1 ? drop.amount() + "x " : "").append(drop.item()).append(", ");
					c.append(Component.literal(d.substring(0, d.length() - 2)).withStyle(ChatFormatting.GRAY));
				}
			}
			case FAILED -> c.append(Component.literal("gescheitert").withColor(0xF87171));
			case CANCELLED -> c.append(Component.literal("abgebrochen").withStyle(ChatFormatting.GRAY));
			case ABORTED -> c.append(Component.literal("abgebrochen (" + run.endReason() + ")").withStyle(ChatFormatting.GRAY));
			default -> {
			}
		}
		send(c);
	}
}
