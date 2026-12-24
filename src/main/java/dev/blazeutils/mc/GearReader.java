package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.prep.FlareTimer;
import dev.blazeutils.core.text.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * B42/E19: sieht nach, wo eine Flare steht (Rüstungsständer mit Flare-Kopf), und liest den Pet-Block der Tab-Liste (S47).
 * Nur lesend, zweimal pro Sekunde und nur, wenn die Anzeige eingeschaltet ist.
 */
public final class GearReader {
	private static final int FLARE_TICKS = 10;
	private static final int PET_TICKS = 20;
	/** Anzeigereihenfolge der Tab-Liste wie in Vanilla. */
	private static final Comparator<PlayerInfo> TAB_ORDER = Comparator.<PlayerInfo>comparingInt(p -> -p.getTabListOrder())
			.thenComparing(p -> p.getTeam() == null ? "" : p.getTeam().getName())
			.thenComparing(p -> p.getProfile().name(), String::compareToIgnoreCase);
	private static int tick;

	private GearReader() {
	}

	/** Jeden Client-Tick. */
	public static void tick(Minecraft mc) {
		tick++;
		var cfg = BlazeUtils.config();
		boolean flares = tick % FLARE_TICKS == 0 && cfg.feature("B42"), pets = tick % PET_TICKS == 0 && cfg.feature("E19");
		if (!flares && !pets || !SidebarReader.onSkyBlock(mc)) return;
		if (flares) flares(mc);
		if (pets) pet(mc);
	}

	private static void flares(Minecraft mc) {
		long now = BlazeUtils.now();
		FlareTimer t = BlazeUtils.FLARE;
		t.beginScan();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ArmorStand stand)) continue;
			var head = stand.getItemBySlot(EquipmentSlot.HEAD);
			if (head.isEmpty()) continue;
			FlareTimer.Type type = FlareTimer.Type.byTexture(Heads.texture(head));
			if (type != null) t.onSeen(e.getId(), type, e.tickCount * 50L, e.distanceTo(mc.player), now);
		}
		t.endScan(now);
	}

	private static void pet(Minecraft mc) {
		List<String> block = petBlock(mc);
		if (!block.isEmpty()) BlazeUtils.PETS.onTab(block, BlazeUtils.now());
	}

	/** Die Zeile „Pet:“ der Tab-Liste und die zwei darunter mit §-Codes, leer = dieser Block ist nicht eingeblendet. */
	static List<String> petBlock(Minecraft mc) {
		if (mc.getConnection() == null) return List.of();
		List<PlayerInfo> tab = new ArrayList<>(mc.getConnection().getListedOnlinePlayers());
		tab.sort(TAB_ORDER);
		for (int i = 0; i < tab.size(); i++) {
			var name = tab.get(i).getTabListDisplayName();
			if (name == null || !Text.clean(name.getString()).equals("Pet:")) continue;
			List<String> block = new ArrayList<>(3);
			for (int j = i; j < Math.min(tab.size(), i + 3); j++) {
				var line = tab.get(j).getTabListDisplayName();
				block.add(line == null ? "" : LegacyText.of(line));
			}
			return block;
		}
		return List.of();
	}
}
