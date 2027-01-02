package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.RngMeters;
import dev.blazeutils.core.attributes.MenuItem;
import dev.blazeutils.core.loot.RngMenu;
import dev.blazeutils.core.text.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** D4: liest den RNG-Meter-Stand mit, wenn der Spieler ein Slayer-Menü öffnet. Nur lesen: kein Klick, kein Paket. */
public final class RngMenuReader {
	/** Offenes Menü, null = keins. */
	private static AbstractContainerMenu seen;
	private static String title;
	/** Zuletzt gelesenes Item je Platz: Hypixel schickt die Items einzeln nach. null = Menü ohne RNG-Meter. */
	private static ItemStack[] done;

	private RngMenuReader() {
	}

	/** Jeden Tick. */
	public static void tick(Minecraft mc) {
		AbstractContainerMenu menu = mc.gui.screen() instanceof AbstractContainerScreen<?> screen ? screen.getMenu() : null;
		if (menu != seen) {
			seen = menu;
			title = menu == null ? "" : Text.clean(mc.gui.screen().getTitle().getString());
			done = menu != null && RngMenu.wanted(title) ? new ItemStack[menu.slots.size()] : null;
		}
		if (done == null || !BlazeUtils.config().feature("D4")) return;
		for (Slot slot : menu.slots) {
			ItemStack stack = slot.getItem();
			if (stack == done[slot.index] || slot.container instanceof Inventory) continue;
			done[slot.index] = stack;
			MenuItem item = AttributeRecorder.read(slot);
			if (item != null) RngMenu.read(title, item).ifPresent(RngMeters::onMenu);
		}
	}
}
