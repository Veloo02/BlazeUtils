package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.core.attributes.Attribute;
import dev.blazeutils.core.attributes.AttributeParser;
import dev.blazeutils.core.attributes.AttributeState;
import dev.blazeutils.core.attributes.FusionCosts;
import dev.blazeutils.core.attributes.MenuItem;
import dev.blazeutils.core.text.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.nio.file.Path;

/**
 * U2: liest den Attribut-Stand mit, sobald der Spieler das „Attribute Menu“ öffnet oder umblättert, und merkt ihn sich in
 * {@code config/blazeutils/attributes.json}. Nur lesen: kein Klick, kein Paket.
 */
public final class AttributeReader {
	private static AttributeState state;
	/** Offenes Menü, null = keins. */
	private static AbstractContainerMenu seen;
	/** Zuletzt gelesenes Item je Platz: Hypixel schickt die Items einzeln nach. */
	private static ItemStack[] done;
	private static boolean unsaved;
	/** Zählt bei jeder Änderung hoch. */
	private static int version;

	private AttributeReader() {
	}

	public static AttributeState state() {
		if (state == null) {
			AttributeState saved = ConfigManager.read(file(), AttributeState.class);
			state = saved == null ? new AttributeState() : saved.repaired();
		}
		return state;
	}

	public static int version() {
		return version;
	}

	/** Jeden Tick. */
	public static void tick(Minecraft mc) {
		AbstractContainerMenu menu = mc.gui.screen() instanceof AbstractContainerScreen<?> screen ? screen.getMenu() : null;
		if (menu != seen) {
			save();
			seen = menu;
			done = menu != null && Text.clean(mc.gui.screen().getTitle().getString()).contains("Attribute Menu") ? new ItemStack[menu.slots.size()] : null;
		}
		if (done == null || !BlazeUtils.config().feature("U2")) return;
		for (Slot slot : menu.slots) {
			ItemStack stack = slot.getItem();
			if (stack == done[slot.index] || slot.container instanceof Inventory) continue;
			done[slot.index] = stack;
			MenuItem item = AttributeRecorder.read(slot);
			if (item != null) read(item);
		}
	}

	private static void read(MenuItem item) {
		Attribute a = AttributeParser.parse(item, System.currentTimeMillis());
		AttributeParser.Totals totals = a == null ? AttributeParser.totals(item) : null;
		if (a != null) state().put(a);
		if (totals != null) state().totals(totals);
		if (a == null && totals == null) return;
		unsaved = true;
		version++;
	}

	/** U4: Der Spieler hat etwas an seinem Einkauf geändert. */
	public static void changed() {
		unsaved = true;
		version++;
		save();
	}

	/** U3: Mit einem neuen Limit wird alles neu gerechnet, wofür der Spieler noch nicht im Bazaar war. */
	static void limit(FusionCosts.Limit now) {
		if (!state().shopping().limit(now)) return;
		unsaved = true;
		version++;
	}

	/** Beim Blättern, beim Schließen des Menüs und beim Spielende. */
	public static void save() {
		if (!unsaved) return;
		unsaved = false;
		ConfigManager.save(file(), state);
	}

	private static Path file() {
		return ConfigManager.dataDir().resolve("attributes.json");
	}
}
