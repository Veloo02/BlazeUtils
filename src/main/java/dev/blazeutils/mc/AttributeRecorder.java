package dev.blazeutils.mc;

import com.mojang.blaze3d.Blaze3D;
import dev.blazeutils.BlazeUtils;
import dev.blazeutils.BlazeUtilsClient;
import dev.blazeutils.Messages;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.core.attributes.AttributeDump;
import dev.blazeutils.core.attributes.MenuItem;
import dev.blazeutils.core.attributes.MenuTitle;
import dev.blazeutils.core.text.Text;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * U1: schreibt jede Seite von „Attribute Menu“, „Hunting Box“ und den Fusion-Menüs, die der Spieler öffnet, in eine Textdatei, solange
 * die Aufnahme läuft. Liest nur das offene Menü: kein Klick, kein Paket, das eigene Inventar bleibt draußen.
 * Die Chatzeilen sind Deutsch, weil der Nutzer ihr Format so vorgegeben hat.
 */
public final class AttributeRecorder {
	/** Laufende Aufnahme, null = aus. */
	private static AttributeDump dump;
	/** Datei der laufenden oder letzten Aufnahme. */
	private static Path file;
	/** Zuletzt gesehenes Menü und das wievielte es ist – Hypixel vergibt die Container-Nummern je Server neu. */
	private static AbstractContainerMenu seen;
	private static int opened;
	/** Ergebnis der letzten Aufnahme für das Menü. */
	private static List<String> last = List.of();

	private AttributeRecorder() {
	}

	public static boolean recording() {
		return dump != null;
	}

	/** Neue Datei anlegen und aufnehmen. Läuft schon eine Aufnahme mit Seiten, wird sie vorher beendet. */
	public static void start() {
		if (dump != null) {
			if (dump.pages() == 0) {
				say("Aufnahme läuft schon. Öffne Attribute Menu, Hunting Box oder Fusion Box.");
				return;
			}
			stop();
		}
		LocalDateTime now = LocalDateTime.now();
		try {
			file = folder().resolve("attributes-" + now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm-ss")) + ".txt");
			Files.writeString(file, "Attribute-Dump | BlazeUtils " + BlazeUtilsClient.modVersion() + " | "
					+ now.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")) + "\n\n");
		} catch (IOException e) {
			failed(e);
			return;
		}
		dump = new AttributeDump();
		say("Aufnahme an. Öffne Attribute Menu, Hunting Box oder Fusion Box und blättere alle Seiten durch.");
	}

	/** Aufnahme beenden und den Pfad zeigen. */
	public static void stop() {
		AttributeDump done = dump;
		if (done == null) {
			say("Es läuft keine Aufnahme. Starte mit /dumpattributes start");
			return;
		}
		if (!close()) return;
		if (done.pages() > 0) say("Fertig: " + AttributeDump.count(done.pages()) + " gespeichert");
		else say("Keine Seite gespeichert. " + (done.others().isEmpty() ? "Es war kein Menü offen." : "Offen waren: " + String.join(", ", done.others())));
		for (var p : done.progress()) {
			if (!p.missing().isEmpty()) say(p.menu() + ": Es fehlt Seite " + AttributeDump.ranges(p.missing()));
		}
		MutableComponent path = Component.literal(file.toString()).withStyle(s -> s.withColor(ChatFormatting.WHITE).withUnderlined(true)
				.withClickEvent(new ClickEvent.OpenFile(file)).withHoverEvent(new HoverEvent.ShowText(Component.literal("Datei öffnen"))));
		Messages.send(prefix().append(path).append(Messages.button("Ordner", "Ordner öffnen", new ClickEvent.OpenFile(file.getParent()))));
	}

	/** Schluss in die Datei schreiben, auch beim Spielende. False, wenn das Schreiben nicht ging. */
	public static boolean close() {
		if (dump != null) save(dump.tick(null)); // Menü noch offen
		if (dump == null) return false;
		AttributeDump done = dump;
		last = progress(done);
		boolean written = append(done.summary());
		dump = null;
		seen = null;
		return written;
	}

	/** Jeden Tick. */
	public static void tick(Minecraft mc) {
		if (dump == null) return;
		AttributeDump.Menu open = null;
		// Container 0 ist das eigene Inventar
		if (mc.gui.screen() instanceof AbstractContainerScreen<?> screen && screen.getMenu().containerId != 0) {
			AbstractContainerMenu menu = screen.getMenu();
			// Angeklicktes Item hängt am Mauszeiger, bis der Server antwortet. So lange gilt der Inhalt von vorher.
			if (menu == seen && !menu.getCarried().isEmpty()) return;
			String title = Text.clean(screen.getTitle().getString());
			boolean wanted = MenuTitle.wanted(title);
			if (menu != seen) {
				seen = menu;
				opened++;
				BlazeUtils.LOG.info("[Dump] Menü geöffnet: \"{}\"{}", title, wanted ? "" : " (wird nicht gespeichert)");
				if (!wanted) dump.other(title);
			}
			if (wanted) open = new AttributeDump.Menu(opened, title, read(menu));
		}
		save(dump.tick(open));
	}

	/** Oberes Inventar, so wie der Spieler es sieht. */
	private static List<MenuItem> read(AbstractContainerMenu menu) {
		return menu.slots.stream().filter(s -> !(s.container instanceof Inventory)).map(AttributeRecorder::read).filter(Objects::nonNull).toList();
	}

	/** @return null = leerer Platz oder ein Item ohne Tooltip */
	static MenuItem read(Slot slot) {
		ItemStack stack = slot.getItem();
		TooltipDisplay tooltip = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
		if (stack.isEmpty() || tooltip.hideTooltip()) return null;
		var lore = tooltip.shows(DataComponents.LORE) ? stack.get(DataComponents.LORE) : null;
		return MenuItem.of(slot.index, stack.getHoverName().getString(), stack.getCount(),
				lore == null ? List.of() : lore.lines().stream().map(Component::getString).toList());
	}

	private static void save(AttributeDump.Page page) {
		if (page == null || !append(page.text())) return;
		say("Seite " + page.number() + " gespeichert (" + page.items().size() + " Items)");
		if (page.completes() != null) say(page.completes() + " komplett (" + AttributeDump.count(page.of()) + ")");
	}

	private static boolean append(String text) {
		try {
			Files.write(file, text.getBytes(StandardCharsets.UTF_8), StandardOpenOption.APPEND); // writeString bricht bei kaputten Zeichen ab
			return true;
		} catch (IOException e) {
			dump = null;
			failed(e);
			return false;
		}
	}

	private static void failed(IOException e) {
		BlazeUtils.LOG.warn("Attribute dump failed", e);
		BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Attribute dump failed", e);
		say("Datei konnte nicht geschrieben werden (siehe Log). Aufnahme ist aus.");
	}

	private static Path folder() throws IOException {
		return Files.createDirectories(ConfigManager.dataDir().resolve("dumps").toAbsolutePath().normalize());
	}

	public static void openFolder() {
		try {
			Blaze3D.openPath(folder());
		} catch (IOException e) {
			BlazeUtils.LOG.warn("Couldn't open the dump folder", e);
		}
	}

	/** Stand der laufenden oder letzten Aufnahme fürs Menü. */
	public static List<String> status() {
		if (file == null) return List.of();
		List<String> out = new ArrayList<>();
		out.add((dump != null ? "Recording to " : "Last file: ") + file.getFileName());
		out.addAll(dump != null ? progress(dump) : last);
		return out;
	}

	private static List<String> progress(AttributeDump d) {
		if (d.pages() == 0) return List.of("No pages saved.");
		return d.progress().stream().map(p -> p.menu() + ": " + p.saved() + (p.total() == 0 ? "" : " of " + p.total())
				+ (Math.max(p.saved(), p.total()) == 1 ? " page" : " pages")
				+ (p.missing().isEmpty() ? "" : ", missing " + AttributeDump.ranges(p.missing()))).toList();
	}

	private static MutableComponent prefix() {
		return Component.literal("[Dump] ").withColor(0xFF6A1A);
	}

	private static void say(String text) {
		Messages.send(prefix().append(Component.literal(text).withStyle(ChatFormatting.GRAY)));
	}
}
