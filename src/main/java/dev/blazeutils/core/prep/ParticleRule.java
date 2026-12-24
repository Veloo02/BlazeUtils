package dev.blazeutils.core.prep;

import dev.blazeutils.core.parse.SidebarParser;

/** B11 (Nutzerwunsch 0.3.33): wann Partikel ausgeblendet werden – nur im Smoldering Tomb, auf Wunsch nicht im eigenen Bosskampf. */
public final class ParticleRule {
	private ParticleRule() {
	}

	public static boolean hide(String area, boolean bossFight, boolean keepInBossFight) {
		return SidebarParser.SMOLDERING_TOMB.equals(area) && !(bossFight && keepInBossFight);
	}
}
