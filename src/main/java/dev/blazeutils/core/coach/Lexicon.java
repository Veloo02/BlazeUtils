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
					"Fireballs (knockback only) + true damage per second in the aggro radius. At 100/66/33 % HP: T1 45/65/115 · T2 65/130/190 · T3 80/160/320 · T4 385/575/955.",
					"Opal gemstones and healing against true damage; phase 3 hurts the most."),
			new Entry("Demonsplit", 1,
					"T1/T2 at 50 % HP, T3/T4 at 66.7 % and 33.3 %: Quazii and Typhoeus appear, the boss disappears. Once Quazii dies, Typhoeus can be hit; then the boss returns.",
					"Quazii first, then Typhoeus. From T2 watch the shield attunement (IMMUNE display)."),
			new Entry("Hellion Shield", 2,
					"99 % damage reduction. Only dagger hits with the matching attunement get through. After 8 correct hits it changes: Ashen → Spirit → Auric → Crystal → Ashen.",
					"Twilight dagger: Spirit/Crystal · Firedust dagger: Ashen/Auric. The preview shows the next attunement."),
			new Entry("Fire Pillars", 2,
					"T2 from 50 %, T3/T4 from 66.7 % HP, every 20 s. Fireball charges 3.5 s, then pillar: 7 s, 8 left clicks. Otherwise true damage = 1000 × max HP to everyone.",
					"Wither Cloak Sword or Mithril Coat block the explosion. Breakable without a Wisp pet since July 2026."),
			new Entry("ROFLcopter", 3,
					"Quazii spins a beam: 1,500 true damage (changelog: 2,000) and heals Quazii by 20 % (T3 1 M, T4 2 M).",
					"Walk out of the beam instead of tanking it – the heal costs more time than the damage."),
			new Entry("Fire Pits", 3,
					"DDR Apocalypse: from 33.3 % HP up to 5 fire pits near you, 1.5 s warning. In the fire: 3× phase 3 true damage per second.",
					"Move a few blocks aside as soon as the warning shows."),
			new Entry("Trail of Fire", 4,
					"Typhoeus leaves fire behind: 1,350 true damage on contact (changelog: 1,800).",
					"Don't walk behind Typhoeus."),
			new Entry("Time limit", 1,
					"The boss nametag shows the time left (mm:ss). If it runs out, the quest fails.",
					"Time limit warning (B8) colors the time left."),
			new Entry("Minibosses", 3,
					"During the spawn phase: Flare Demon (T3+, 8.75 M HP), Kindleheart Demon (T4, 17.5 M), Burningsoul Demon (T4, 35 M). They give Derelict Ashe and Combat XP.",
					"Miniboss panel (H5) shows the HP; the alert (E5) announces the spawn."));

	/** M8: Glossar – Begriff → kurze Erklärung. */
	public static final List<String[]> GLOSSARY = List.of(
			new String[]{"Attunement", "Element of the boss shield (Ashen, Spirit, Auric, Crystal). Only the matching dagger deals damage."},
			new String[]{"Hellion Shield", "Shield from T2: 99 % less damage, except with a dagger in the right attunement."},
			new String[]{"Demonsplit", "The boss splits into Quazii and Typhoeus; then it comes back."},
			new String[]{"Quazii", "First demon – kill it first. ROFLcopter beam from T3."},
			new String[]{"Typhoeus", "Second demon, immune while Quazii is alive. T4: Trail of Fire."},
			new String[]{"Derelict Ashe", "Guaranteed drop (64–96 at T4), never shows in chat."},
			new String[]{"RNG Meter", "Collects Slayer XP towards a chosen rare drop until it's guaranteed."},
			new String[]{"Magic Find", "Raises drop chances; shown at the end of every drop message."},
			new String[]{"Smoldering", "Effect from the Re-heated Gummy Polar Bear (1 h), needed in the Blaze areas."},
			new String[]{"Fire Pillar", "Pillar after a fireball: 8 hits in 7 s, otherwise it explodes."});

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
