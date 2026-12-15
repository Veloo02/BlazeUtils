package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.core.text.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/**
 * A1 Debug-Dump: schreibt Sidebar, Entities mit Namen, letzte Chatzeilen und Hotbar in eine Datei,
 * damit die Muster in HYPIXEL-SIGNALS.md mit echten Daten bestätigt werden können.
 */
public final class DumpWriter {
	private static final int CHAT_BUFFER = 200;
	private static final Deque<String> CHAT = new ArrayDeque<>();

	private DumpWriter() {
	}

	static void rememberChat(String raw) {
		CHAT.addLast(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_TIME) + "  " + raw);
		while (CHAT.size() > CHAT_BUFFER) CHAT.removeFirst();
	}

	/** @return Pfad der geschriebenen Datei oder null bei Fehler */
	public static Path write(Minecraft mc) {
		StringBuilder b = new StringBuilder();
		b.append("BlazeUtils Dump ").append(LocalDateTime.now()).append("\n\n");

		b.append("== Zustand ==\n");
		b.append("Tracker: ").append(BlazeUtils.TRACKER.state()).append("  Run: ").append(BlazeUtils.TRACKER.current()).append('\n');
		b.append("Scan: boss=").append(BlazeUtils.SCAN.bossFound).append(" hp=").append(BlazeUtils.SCAN.bossHp)
				.append(" att=").append(BlazeUtils.SCAN.attunement).append(' ').append(BlazeUtils.SCAN.hitsLeft)
				.append(" demons=").append(BlazeUtils.SCAN.demonsVisible).append(" pillar=").append(BlazeUtils.SCAN.pillarSeconds)
				.append('\n');

		b.append("\n== Sidebar (roh | bereinigt) ==\n");
		b.append("Titel: ").append(SidebarReader.title(mc)).append('\n');
		b.append("Actionbar: ").append(ActionBarReader.last()).append('\n');
		for (String line : SidebarReader.rawLines(mc)) {
			b.append(line).append("   |   ").append(Text.clean(line)).append('\n');
		}

		b.append("\n== Entities mit Namen (≤ 20 Blöcke) ==\n");
		if (mc.level != null && mc.player != null) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e == mc.player || e.distanceTo(mc.player) > 20) continue;
				Component name = e.getCustomName();
				if (name == null) continue;
				b.append(String.format(Locale.ROOT, "%-16s #%-7d %7.1f %6.1f %7.1f  d=%5.1f  \"%s\"  |  \"%s\"%n",
						EntityType.getKey(e.getType()).getPath(), e.getId(), e.getX(), e.getY(), e.getZ(), e.distanceTo(mc.player),
						name.getString(), Text.clean(name.getString())));
			}
		}

		b.append("\n== Letzte Chatzeilen (roh) ==\n");
		for (String c : CHAT) b.append(c).append('\n');

		b.append("\n== Hotbar ==\n");
		if (mc.player != null) {
			for (int i = 0; i < 9; i++) {
				ItemStack stack = mc.player.getInventory().getItem(i);
				if (stack.isEmpty()) continue;
				b.append(i).append(": ").append(stack.getHoverName().getString()).append('\n');
				ItemLore lore = stack.getComponents().get(DataComponents.LORE);
				if (lore != null) {
					for (Component line : lore.lines()) b.append("     ").append(line.getString()).append('\n');
				}
			}
		}

		try {
			Path dir = ConfigManager.dataDir().resolve("dumps");
			Files.createDirectories(dir);
			Path file = dir.resolve("dump-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".txt");
			Files.writeString(file, b.toString(), StandardCharsets.UTF_8);
			return file;
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Dump fehlgeschlagen", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Dump fehlgeschlagen", e);
			return null;
		}
	}
}
