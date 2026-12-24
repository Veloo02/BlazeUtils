package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.prep.ParticleRule;
import dev.blazeutils.core.state.SlayerTracker;
import net.minecraft.client.Minecraft;

/**
 * B11: Partikel im Smoldering Tomb nicht anzeigen. Am Ende jedes Ticks wird die Liste geleert; neue Partikel kommen erst im
 * nächsten {@code ParticleEngine.tick()} hinein, es wird also nie eins gezeichnet. Kein Mixin, keine Pakete – reine Optik.
 */
public final class ParticleHider {
	private ParticleHider() {
	}

	/** Am Ende jedes Client-Ticks aufrufen. */
	public static void tick(Minecraft mc) {
		var cfg = BlazeUtils.config();
		if (!cfg.feature("B11")) return;
		boolean boss = BlazeUtils.TRACKER.state() == SlayerTracker.State.BOSS;
		if (ParticleRule.hide(BlazeUtils.area, boss, cfg.particlesInBossFight)) mc.particleEngine.clearParticles();
	}
}
