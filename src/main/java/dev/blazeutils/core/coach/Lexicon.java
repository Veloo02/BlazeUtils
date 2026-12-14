package dev.blazeutils.core.coach;

import java.util.ArrayList;
import java.util.List;

/**
 * M3: Mechanik-Lexikon – Fähigkeiten des Inferno Demonlord je Tier (Quelle: docs/BLAZE-MECHANIKEN.md, Wiki Dezember 2026).
 * Reiner Nachschlage-Text; Hypixel ändert Zahlen gelegentlich.
 */
public final class Lexicon {
	/** @param minTier ab welchem Tier (1–4) die Fähigkeit vorkommt */
	public record Entry(String name, int minTier, String text, String tip) {
	}

	public static final List<Entry> ALL = List.of(
			new Entry("Immolate", 1,
					"Feuerbälle (nur Rückstoß) + True Damage pro Sekunde im Aggro-Radius. Bei 100/66/33 % HP: T1 45/65/115 · T2 65/130/190 · T3 80/160/320 · T4 385/575/955.",
					"Opal-Gemstones und Heilung gegen True Damage; Phase 3 tut am meisten weh."),
			new Entry("Demonsplit", 1,
					"T1/T2 bei 50 % HP, T3/T4 bei 66,7 % und 33,3 %: Quazii und Typhoeus erscheinen, der Boss verschwindet. Stirbt Quazii, wird Typhoeus angreifbar; danach kehrt der Boss zurück.",
					"Erst Quazii, dann Typhoeus. Ab T2 auf das Schild-Attunement achten (IMMUN-Anzeige)."),
			new Entry("Hellion Shield", 2,
					"99 % Schadensreduktion. Nur Dolch-Treffer im passenden Attunement gehen durch. Nach 8 richtigen Treffern wechselt es: Ashen → Spirit → Auric → Crystal → Ashen.",
					"Twilight-Dolch: Spirit/Crystal · Firedust-Dolch: Ashen/Auric. Die Vorschau zeigt das nächste Attunement."),
			new Entry("Fire Pillars", 2,
					"T2 ab 50 %, T3/T4 ab 66,7 % HP, alle 20 s. Feuerball lädt 3,5 s, dann Säule: 7 s Zeit, 8 Linksklicks. Sonst True Damage = 1000 × max HP an alle.",
					"Wither Cloak Sword oder Mithril Coat blocken die Explosion. Seit Juli 2026 ohne Wisp-Pet zerstörbar."),
			new Entry("ROFLcopter", 3,
					"Quazii dreht einen Strahl: 1.500 True Damage (Changelog: 2.000) und heilt Quazii um 20 % (T3 1 M, T4 2 M).",
					"Aus dem Strahl laufen statt durchtanken – die Heilung kostet mehr Zeit als der Schaden."),
			new Entry("Fire Pits", 3,
					"DDR Apocalypse: ab 33,3 % HP bis zu 5 Feuergruben nahe dir, 1,5 s Vorwarnung. Im Feuer: 3× Phase-3-True-Damage pro Sekunde.",
					"Bei der Warnung sofort ein paar Blöcke zur Seite."),
			new Entry("Trail of Fire", 4,
					"Typhoeus hinterlässt Feuer: 1.350 True Damage bei Kontakt (Changelog: 1.800).",
					"Nicht hinter Typhoeus herlaufen."),
			new Entry("Zeitlimit", 1,
					"Das Boss-Namensschild zeigt die Restzeit (mm:ss). Läuft sie ab, scheitert die Quest.",
					"Zeitlimit-Warnung (B8) färbt die Restzeit ein."),
			new Entry("Minibosses", 3,
					"In der Spawnphase: Flare Demon (T3+, 8,75 M HP), Kindleheart Demon (T4, 17,5 M), Burningsoul Demon (T4, 35 M). Geben Derelict Ashe und Combat XP.",
					"Miniboss-Panel (H5) zeigt die HP; der Alarm (E5) meldet den Spawn."));

	/** M8: Glossar – Begriff → kurze Erklärung. */
	public static final List<String[]> GLOSSARY = List.of(
			new String[]{"Attunement", "Element des Boss-Schilds (Ashen, Spirit, Auric, Crystal). Nur der passende Dolch macht Schaden."},
			new String[]{"Hellion Shield", "Schild ab T2: 99 % weniger Schaden, außer mit Dolch im richtigen Attunement."},
			new String[]{"Demonsplit", "Der Boss teilt sich in Quazii und Typhoeus; danach kommt er zurück."},
			new String[]{"Quazii", "Erster Dämon – zuerst töten. Ab T3 mit ROFLcopter-Strahl."},
			new String[]{"Typhoeus", "Zweiter Dämon, immun solange Quazii lebt. T4: Trail of Fire."},
			new String[]{"Derelict Ashe", "Garantierter Drop (64–96 bei T4), taucht nie im Chat auf."},
			new String[]{"RNG Meter", "Sammelt Slayer-XP für einen gewählten seltenen Drop, bis er garantiert kommt."},
			new String[]{"Magic Find", "Erhöht Drop-Chancen; steht am Ende jeder Drop-Meldung."},
			new String[]{"Smoldering", "Effekt aus dem Re-heated Gummy Polar Bear (1 h), nötig in den Blaze-Gebieten."},
			new String[]{"Fire Pillar", "Säule nach einem Feuerball: 8 Treffer in 7 s, sonst Explosion."});

	private Lexicon() {
	}

	/** Einträge, die bei diesem Tier vorkommen (0 = alle). */
	public static List<Entry> forTier(int tier) {
		if (tier <= 0) return ALL;
		List<Entry> out = new ArrayList<>();
		for (Entry e : ALL) if (e.minTier() <= tier) out.add(e);
		return out;
	}

	/** Text an Wortgrenzen in Zeilen von höchstens {@code width} Zeichen umbrechen (zu lange Wörter bleiben ganz). */
	public static List<String> wrap(String text, int width) {
		List<String> out = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String w : text.strip().split("\\s+")) {
			if (line.length() > 0 && line.length() + 1 + w.length() > width) {
				out.add(line.toString());
				line.setLength(0);
			}
			if (line.length() > 0) line.append(' ');
			line.append(w);
		}
		if (line.length() > 0) out.add(line.toString());
		return out;
	}
}
