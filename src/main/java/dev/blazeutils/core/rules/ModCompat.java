package dev.blazeutils.core.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * P7 Kompatibilität: andere SkyBlock-Mods erkennen und auf doppelte Anzeigen hinweisen.
 * Mod-IDs aus den fabric.mod.json der Projekte (Stand 14.12.2026), nicht geraten.
 */
public final class ModCompat {
	public record KnownMod(String id, String name, String overlap) {
	}

	public static final List<KnownMod> KNOWN = List.of(
			new KnownMod("skyhanni", "SkyHanni", "Fire Pillar, slayer chat filter, slayer profit"),
			new KnownMod("skyblocker", "Skyblocker", "slayer displays and PBs"),
			new KnownMod("nofrills", "NoFrills", "slayer helpers and chat filter"),
			new KnownMod("kaisers_slayers", "Kaiser's Slayers", "slayer splits and timer"),
			new KnownMod("blazeslayerhelper", "BlazeOverlay", "attunement at the crosshair, Gummy timer, profit"));

	private ModCompat() {
	}

	/** @param loaded z. B. {@code FabricLoader.getInstance()::isModLoaded} */
	public static List<KnownMod> installed(Predicate<String> loaded) {
		List<KnownMod> out = new ArrayList<>();
		for (KnownMod m : KNOWN) if (loaded.test(m.id())) out.add(m);
		return out;
	}

	/** Schlüssel der installierten Mods, um denselben Hinweis nicht bei jedem Start zu zeigen. */
	public static String key(List<KnownMod> mods) {
		StringBuilder b = new StringBuilder();
		for (KnownMod m : mods) b.append(m.id()).append(';');
		return b.toString();
	}

	public static String hint(KnownMod m) {
		return m.name() + " is also installed – possible duplicates: " + m.overlap() + ". Turn off the duplicates in one of the two mods.";
	}
}
