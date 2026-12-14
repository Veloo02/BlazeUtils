package dev.blazeutils.config;

import dev.blazeutils.config.BlazeConfig.Anchor;
import dev.blazeutils.config.BlazeConfig.HudPos;

import java.util.List;

/**
 * N8 Layout-Vorlagen: setzen nur Positionen und Größen der HUD-Elemente – Schalter, Farben und Schatten bleiben.
 * Standard = DESIGN.md Abschnitt 7, Zentriert = alles nahe am Fadenkreuz, Streamer = große Splits rechts (links Platz für die Facecam),
 * Minimal = kleine Elemente am Rand.
 */
public final class Layouts {
	public static final List<String> ALL = List.of("Standard", "Zentriert", "Streamer", "Minimal");

	private Layouts() {
	}

	/** @return false bei unbekanntem Namen */
	public static boolean apply(BlazeConfig cfg, String name) {
		if (!ALL.contains(name)) return false;
		BlazeConfig d = BlazeConfig.defaults();
		for (var e : d.hud.entrySet()) set(cfg, e.getKey(), e.getValue());
		switch (name) {
			case "Zentriert" -> {
				set(cfg, "splits", new HudPos(Anchor.CENTER, -150, -20, 1.0f));
				set(cfg, "boss", new HudPos(Anchor.CENTER, 0, -90, 1.0f));
				set(cfg, "spawn", new HudPos(Anchor.CENTER, 0, -90, 1.0f));
				set(cfg, "session", new HudPos(Anchor.CENTER, 150, -20, 1.0f));
				set(cfg, "demons", new HudPos(Anchor.CENTER, -150, 50, 1.0f));
				set(cfg, "bossline", new HudPos(Anchor.CENTER, 0, 40, 1.0f));
			}
			case "Streamer" -> {
				set(cfg, "splits", new HudPos(Anchor.TOP_RIGHT, -6, 6, 1.5f));
				set(cfg, "session", new HudPos(Anchor.BOTTOM_RIGHT, -6, -6, 1.25f));
				set(cfg, "hint", new HudPos(Anchor.TOP_CENTER, 0, 60, 1.0f));
				set(cfg, "signals", new HudPos(Anchor.BOTTOM_LEFT, 6, -6, 1.0f));
				set(cfg, "carry", new HudPos(Anchor.CENTER_RIGHT, -6, 0, 1.0f));
			}
			case "Minimal" -> {
				set(cfg, "splits", new HudPos(Anchor.TOP_LEFT, 4, 4, 0.75f));
				set(cfg, "session", new HudPos(Anchor.BOTTOM_RIGHT, -4, -4, 0.75f));
				set(cfg, "boss", new HudPos(Anchor.TOP_CENTER, 0, 20, 0.85f));
				set(cfg, "spawn", new HudPos(Anchor.TOP_CENTER, 0, 20, 0.85f));
				set(cfg, "attunement", new HudPos(Anchor.CENTER, 0, 14, 1.5f));
				set(cfg, "demons", new HudPos(Anchor.TOP_LEFT, 4, 100, 0.75f));
				set(cfg, "alert", new HudPos(Anchor.CENTER, 0, -60, 2.0f));
			}
			default -> {
			}
		}
		cfg.layout = name;
		return true;
	}

	/** Position/Größe übernehmen, Stil (Farbe, Schatten, Hintergrund) des Spielers behalten. */
	private static void set(BlazeConfig cfg, String element, HudPos src) {
		HudPos old = cfg.hud.get(element);
		HudPos p = src.copy();
		if (old != null) {
			p.shadow = old.shadow;
			p.color = old.color;
			p.bgAlpha = old.bgAlpha;
		}
		cfg.hud.put(element, p);
	}
}
