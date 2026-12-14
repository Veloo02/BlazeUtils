package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.model.Attunement;
import dev.blazeutils.core.parse.MobTag;
import dev.blazeutils.core.parse.NameplateParser;
import dev.blazeutils.core.text.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;

/**
 * B19: Ziel-Anzeige. Liest das Vanilla-Fadenkreuz-Ziel ({@code crosshairPickEntity} – nur sichtbare Mobs
 * in Reichweite) und die Namensschilder direkt darüber. Nur lesend, alle 2 Ticks.
 */
public final class TargetReader {
	/** Wie lange das letzte Ziel nach dem Wegschauen stehen bleibt. */
	private static final long HOLD_MS = 1_500;

	public static MobTag tag;
	public static Attunement attunement;
	public static int hitsLeft = -1;
	private static long seenAt;
	private static int tick;

	private TargetReader() {
	}

	public static boolean visible() {
		return tag != null && BlazeUtils.now() - seenAt < HOLD_MS;
	}

	public static void tick(Minecraft mc) {
		if (!BlazeUtils.config().feature("B19") || mc.level == null || mc.player == null) {
			tag = null;
			return;
		}
		if (++tick % 2 != 0) return;
		try {
			Entity e = mc.crosshairPickEntity;
			if (e == null || e instanceof ArmorStand) return;
			AABB box = e.getBoundingBox();
			AABB search = new AABB(box.minX - 0.6, box.minY, box.minZ - 0.6, box.maxX + 0.6, box.maxY + 3.0, box.maxZ + 0.6);
			MobTag found = null;
			Attunement att = null;
			int hits = -1;
			for (Entity s : mc.level.getEntities(e, search, x -> x instanceof ArmorStand && x.hasCustomName())) {
				if (s.getCustomName() == null) continue;
				String text = Text.clean(s.getCustomName().getString());
				if (found == null) found = MobTag.parse(text).orElse(null);
				var a = NameplateParser.attunement(text);
				if (a.isPresent() && att == null) {
					att = a.get().attunement();
					hits = a.get().hitsLeft();
				}
			}
			if (found == null) return;
			tag = found;
			attunement = att;
			hitsLeft = hits;
			seenAt = BlazeUtils.now();
		} catch (Exception ex) {
			BlazeUtils.LOG.debug("Ziel-Anzeige", ex);
		}
	}
}
