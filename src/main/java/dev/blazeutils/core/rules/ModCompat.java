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
			new KnownMod("skyhanni", "SkyHanni", "Fire Pillar, Slayer-Chat-Filter, Slayer-Profit"),
			new KnownMod("skyblocker", "Skyblocker", "Slayer-Anzeigen und Bestzeiten"),
			new KnownMod("nofrills", "NoFrills", "Slayer-Hilfen und Chat-Filter"),
			new KnownMod("kaisers_slayers", "Kaiser's Slayers", "Slayer-Splits und -Timer"),
			new KnownMod("blazeslayerhelper", "BlazeOverlay", "Attunement am Fadenkreuz, Gummy-Timer, Profit"));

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
		return m.name() + " ist auch installiert – doppelt möglich: " + m.overlap() + ". Doppeltes in einem der beiden Mods abschalten.";
	}
}
