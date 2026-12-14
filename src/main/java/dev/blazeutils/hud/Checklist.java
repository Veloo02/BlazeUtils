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
		if (preview) return List.of("Firedust-Dolch", "Smoldering");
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
		if (!twilight) out.add("Twilight-Dolch");
		if (!firedust) out.add("Firedust-Dolch");
		if (cfg.feature("E2") && BlazeUtils.GUMMY.remaining(now) < 5 * 60_000) out.add("Smoldering");
		for (String want : cfg.checklistItems) {
			if (want == null || want.isBlank()) continue;
			String w = want.toLowerCase(Locale.ROOT);
			if (names.stream().noneMatch(n -> n.toLowerCase(Locale.ROOT).contains(w))) out.add(want);
		}
		return out;
	}
}
