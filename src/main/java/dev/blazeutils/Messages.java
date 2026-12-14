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

	/** F7: klickbarer Knopf. Klick führt nur einen BlazeUtils-Befehl aus bzw. kopiert Text – nie etwas an den Server. */
	public static MutableComponent button(String label, String hover, net.minecraft.network.chat.ClickEvent click) {
		return Component.literal(" [" + label + "]").withStyle(st -> st.withColor(0x60A5FA)
				.withClickEvent(click)
				.withHoverEvent(new net.minecraft.network.chat.HoverEvent.ShowText(Component.literal(hover))));
	}

	public static MutableComponent commandButton(String label, String hover, String command) {
		return button(label, hover, new net.minecraft.network.chat.ClickEvent.RunCommand(command));
	}

	public static MutableComponent copyButton(String label, String hover, String text) {
		return button(label, hover, new net.minecraft.network.chat.ClickEvent.CopyToClipboard(text));
	}

	/** Info-Zeile mit Knöpfen (F7), ohne Knöpfe, wenn F7 aus ist. */
	public static void infoWith(String text, MutableComponent... buttons) {
		MutableComponent c = prefix().append(Component.literal(text).withStyle(ChatFormatting.GRAY));
		if (BlazeUtils.config().feature("F7")) for (MutableComponent b : buttons) c.append(b);
		send(c);
	}

	/** Kompakte Zeile nach dem Run (G5-Grundform). */
	static void runSummary(Run run, boolean pb, double profit, double avgWrong) {
		if (run.tier() == null) return;
		MutableComponent c = prefix().append(Component.literal("T" + run.tier().number + " ").withStyle(ChatFormatting.GRAY));
		switch (run.outcome()) {
			case KILLED -> {
				c.append(Component.literal(Fmt.time(run.totalMs())).withStyle(ChatFormatting.WHITE));
				if (pb) c.append(Component.literal("  neue PB!").withColor(0xFACC15));
				if (!Double.isNaN(profit)) c.append(Component.literal("  · " + (profit >= 0 ? "+" : "") + Fmt.shortNumber(profit, BlazeUtils.config().germanNumbers))
						.withColor(profit >= 0 ? 0x4ADE80 : 0xF87171));
				// C5: Dolch-Disziplin mit Vergleich zum eigenen Schnitt
				if (run.wrongHits() > 0 || !Double.isNaN(avgWrong)) {
					String avg = Double.isNaN(avgWrong) ? "" : String.format(java.util.Locale.GERMANY, " (Ø %.1f)", avgWrong);
					int color = Double.isNaN(avgWrong) || run.wrongHits() <= avgWrong ? 0xA8A29E : 0xF87171;
					c.append(Component.literal("  · falsche Treffer: " + run.wrongHits() + avg).withColor(color));
				}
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
		// F7: Knöpfe – Details öffnet die Runs-Seite, Teilen kopiert nur in die Zwischenablage
		if (BlazeUtils.config().feature("F7")) {
			c.append(commandButton("Details", "Runs-Seite im Menü öffnen", "/blazeutils runs"));
			if (run.outcome() == Run.Outcome.KILLED) c.append(copyButton("Teilen", "Zeit + Bosse/h in die Zwischenablage kopieren", BlazeUtils.shareText()));
		}
		send(c);
	}
}
