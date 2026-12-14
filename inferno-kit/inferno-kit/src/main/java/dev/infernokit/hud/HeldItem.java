package dev.infernokit.hud;

import dev.infernokit.core.model.Attunement;
import dev.infernokit.core.model.DaggerLine;
import dev.infernokit.core.text.Text;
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

	public static List<String> lore(ItemStack stack) {
		List<String> out = new ArrayList<>();
		ItemLore lore = stack.getComponents().get(DataComponents.LORE);
		if (lore != null) {
			for (Component line : lore.lines()) out.add(Text.clean(line.getString()));
		}
		return out;
	}
}
