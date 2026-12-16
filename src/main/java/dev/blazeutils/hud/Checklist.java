package dev.blazeutils.hud;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.model.DaggerLine;
import dev.blazeutils.core.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * E1: Vorbereitungs-Checkliste für die Spawnphase. Liest nur die eigene Hotbar (Slots 0–8) und den Gummy-Timer.
 * Liefert nur, was FEHLT – ist alles da, bleibt das Panel ruhig. Ergebnis wird 1 s zwischengespeichert.
 */
public final class Checklist {
	private static List<String> cached = List.of();
	private static long cachedAt;

	private Checklist() {
	}

	public static List<String> missing(boolean preview) {
		if (preview) return List.of("Firedust dagger", "Smoldering");
		long now = BlazeUtils.now();
		if (now - cachedAt < 1_000) return cached;
		cachedAt = now;
		cached = compute(now);
		return cached;
	}

	private static List<String> compute(long now) {
		Minecraft mc = Minecraft.getInstance();
		var cfg = BlazeUtils.config();
		if (mc.player == null || cfg == null) return List.of();
		List<String> names = new ArrayList<>();
		for (int i = 0; i < 9; i++) {
			ItemStack st = mc.player.getInventory().getItem(i);
			if (st != null && !st.isEmpty()) names.add(Text.clean(st.getHoverName().getString()));
		}
		List<String> out = new ArrayList<>();
		boolean twilight = false, firedust = false;
		for (String n : names) {
			var line = DaggerLine.fromItemName(n);
			if (line.isPresent()) {
				if (line.get() == DaggerLine.TWILIGHT) twilight = true;
				else firedust = true;
			}
		}
		if (!twilight) out.add("Twilight dagger");
		if (!firedust) out.add("Firedust dagger");
		if (cfg.feature("E2") && BlazeUtils.GUMMY.remaining(now) < 5 * 60_000) out.add("Smoldering");
		// E11/E12: freie Plätze und Twilight Arrow Poison im ganzen Inventar
		if (cfg.feature("E11") || cfg.feature("E12")) {
			List<String> inv = new ArrayList<>(36);
			List<Integer> counts = new ArrayList<>(36);
			for (int i = 0; i < 36; i++) {
				ItemStack st = mc.player.getInventory().getItem(i);
				boolean empty = st == null || st.isEmpty();
				inv.add(empty ? "" : Text.clean(st.getHoverName().getString()));
				counts.add(empty ? 0 : st.getCount());
			}
			out.addAll(dev.blazeutils.core.prep.InventoryCheck.missing(inv, counts,
					cfg.feature("E11") ? cfg.minFreeSlots : 0, cfg.feature("E12") ? cfg.minPoison : 0));
		}
		List<dev.blazeutils.core.prep.GearRule.Item> gear = null;
		for (String want : cfg.checklistItems) {
			if (want == null || want.isBlank()) continue;
			// E6: „Name | Lore“ – ganzes Inventar + Rüstung, Lore muss passen
			var rule = dev.blazeutils.core.prep.GearRule.parse(want);
			if (rule.isPresent()) {
				if (!cfg.feature("E6")) continue;
				if (gear == null) gear = gear(mc);
				String p = rule.get().problem(gear);
				if (p != null) out.add(p);
				continue;
			}
			String w = want.toLowerCase(Locale.ROOT);
			if (names.stream().noneMatch(n -> n.toLowerCase(Locale.ROOT).contains(w))) out.add(want);
		}
		return out;
	}

	/** E6: alle 36 Slots plus Rüstung mit Name und Lore. */
	private static List<dev.blazeutils.core.prep.GearRule.Item> gear(Minecraft mc) {
		List<dev.blazeutils.core.prep.GearRule.Item> l = new ArrayList<>();
		java.util.function.Consumer<ItemStack> add = st -> {
			if (st != null && !st.isEmpty()) l.add(new dev.blazeutils.core.prep.GearRule.Item(Text.clean(st.getHoverName().getString()), HeldItem.lore(st)));
		};
		for (int i = 0; i < 36; i++) add.accept(mc.player.getInventory().getItem(i));
		for (var slot : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
				net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) add.accept(mc.player.getItemBySlot(slot));
		return l;
	}
}
