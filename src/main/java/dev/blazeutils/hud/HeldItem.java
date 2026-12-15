package dev.blazeutils.hud;

import dev.blazeutils.core.model.Attunement;
import dev.blazeutils.core.model.DaggerLine;
import dev.blazeutils.core.text.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/** Liest das Item in der Hand (nur lesen, B2). */
public final class HeldItem {
	private HeldItem() {
	}

	public static DaggerLine.Check daggerCheck(Attunement boss) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return DaggerLine.Check.NO_DAGGER;
		ItemStack stack = mc.player.getMainHandItem();
		if (stack == null || stack.isEmpty()) return DaggerLine.Check.NO_DAGGER;
		return DaggerLine.check(Text.clean(stack.getHoverName().getString()), lore(stack), boss);
	}

	/** B40: bereinigte Namen der 9 Hotbar-Slots (leer = nichts). */
	public static List<String> hotbar() {
		Minecraft mc = Minecraft.getInstance();
		List<String> out = new ArrayList<>(9);
		if (mc.player == null) return out;
		for (int i = 0; i < 9; i++) {
			ItemStack st = mc.player.getInventory().getItem(i);
			out.add(st == null || st.isEmpty() ? "" : Text.clean(st.getHoverName().getString()));
		}
		return out;
	}

	/** B40: gewählter Hotbar-Slot (0–8). */
	public static int selectedSlot() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player == null ? -1 : mc.player.getInventory().getSelectedSlot();
	}

	public static List<String> lore(ItemStack stack) {
		List<String> out = new ArrayList<>();
		ItemLore lore = stack.getComponents().get(DataComponents.LORE);
		if (lore != null) {
			for (Component line : lore.lines()) out.add(Text.clean(line.getString()));
		}
		return out;
	}
}
