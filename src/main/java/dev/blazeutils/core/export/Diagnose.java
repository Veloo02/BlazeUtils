package dev.blazeutils.core.export;

import java.util.List;

/**
 * R4: Diagnose-Bericht für Fehlermeldungen (in die Zwischenablage). Bewusst ohne Spielername, UUID, Pfade oder Kunden.
 */
public final class Diagnose {
	public record Info(String modVersion, String mcVersion, String loaderVersion, String fabricApiVersion, String javaVersion, String os,
			List<String> featuresOn, List<String> otherMods, List<String> errors, List<String> selfTestFailures,
			List<String> silentSignals, String profile, String scanInfo) {
	}

	private Diagnose() {
	}

	public static String build(Info i) {
		StringBuilder b = new StringBuilder();
		b.append("BlazeUtils-Diagnose\n");
		b.append("Mod ").append(i.modVersion()).append(" · MC ").append(i.mcVersion())
				.append(" · Loader ").append(i.loaderVersion()).append(" · Fabric API ").append(i.fabricApiVersion()).append('\n');
		b.append("Java ").append(i.javaVersion()).append(" · ").append(i.os()).append('\n');
		b.append("Profil: ").append(i.profile()).append('\n');
		b.append("Features an (").append(i.featuresOn().size()).append("): ").append(join(i.featuresOn())).append('\n');
		b.append("Andere SkyBlock-Mods: ").append(join(i.otherMods())).append('\n');
		b.append("Scan: ").append(i.scanInfo()).append('\n');
		b.append("Selbsttest: ").append(i.selfTestFailures().isEmpty() ? "ok" : "Fehler bei " + join(i.selfTestFailures())).append('\n');
		b.append("Stille Signale: ").append(join(i.silentSignals())).append('\n');
		b.append("Letzte Fehler:");
		if (i.errors().isEmpty()) b.append(" keine");
		for (String e : i.errors()) b.append("\n- ").append(e);
		return b.toString();
	}

	private static String join(List<String> l) {
		return l == null || l.isEmpty() ? "–" : String.join(", ", l);
	}
}
