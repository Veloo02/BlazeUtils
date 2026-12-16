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
		b.append("BlazeUtils diagnostics\n");
		b.append("Mod ").append(i.modVersion()).append(" · MC ").append(i.mcVersion())
				.append(" · Loader ").append(i.loaderVersion()).append(" · Fabric API ").append(i.fabricApiVersion()).append('\n');
		b.append("Java ").append(i.javaVersion()).append(" · ").append(i.os()).append('\n');
		b.append("Profile: ").append(i.profile()).append('\n');
		b.append("Features on (").append(i.featuresOn().size()).append("): ").append(join(i.featuresOn())).append('\n');
		b.append("Other SkyBlock mods: ").append(join(i.otherMods())).append('\n');
		b.append("Scan: ").append(i.scanInfo()).append('\n');
		b.append("Self-test: ").append(i.selfTestFailures().isEmpty() ? "ok" : "Errors in " + join(i.selfTestFailures())).append('\n');
		b.append("Silent signals: ").append(join(i.silentSignals())).append('\n');
		b.append("Last errors:");
		if (i.errors().isEmpty()) b.append(" none");
		for (String e : i.errors()) b.append("\n- ").append(e);
		return b.toString();
	}

	private static String join(List<String> l) {
		return l == null || l.isEmpty() ? "–" : String.join(", ", l);
	}
}
