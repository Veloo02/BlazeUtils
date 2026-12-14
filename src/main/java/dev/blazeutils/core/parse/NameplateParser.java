package dev.blazeutils.core.parse;

import dev.blazeutils.core.model.Attunement;
import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.text.Numbers;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Liest bereinigte Nametags (Armor-Stand-Namen) rund um den Blaze-Boss.
 * Beispiele aus HYPIXEL-SIGNALS.md: S7, S8, S9, S11, S13, S31, S39, S40.
 */
public final class NameplateParser {
	public static final String BOSS_NAME = "Inferno Demonlord";
	public static final String QUAZII = "ⓆⓊⒶⓏⒾⒾ";
	public static final String TYPHOEUS = "ⓉⓎⓅⒽⓄⒺⓊⓈ";
	public static final String POISON_SYMBOL = "ᛤ";

	private static final Pattern HP = Pattern.compile("([0-9][0-9,]*(?:\\.[0-9]+)?[kKmMbB]?)\\s*❤");
	private static final Pattern BOSS_TIER = Pattern.compile("Inferno Demonlord\\s+(IV|III|II|I|V|[1-5])\\b");
	private static final Pattern ATTUNEMENT = Pattern.compile("\\b(ASHEN|SPIRIT|CRYSTAL|AURIC|IMMUNE)\\b");
	private static final Pattern HITS = Pattern.compile("♨\\s*(\\d+)|(\\d+)\\s*[Hh]its?\\b");
	private static final Pattern PILLAR = Pattern.compile("^(\\d+)s (\\d+) hits?$");
	private static final Pattern OWNER = Pattern.compile("^(?<name>.+?)'(?:s | )SLAYER BOSS$");
	private static final Pattern TIMER = Pattern.compile("(?<!\\d)(\\d{1,2}):(\\d{2})(?!\\d)");

	private NameplateParser() {
	}

	/** Boss-Namensschild: {@code ☠ Inferno Demonlord 45M❤ ASHEN ♨8}. */
	public record BossTag(Optional<Tier> tier, long hp, boolean dead) {
	}

	/** Attunement + verbleibende Treffer (Treffer -1 = unbekannt). */
	public record AttunementTag(Attunement attunement, int hitsLeft) {
	}

	/** Fire Pillar: Sekunden bis zur Explosion und benötigte Treffer. */
	public record PillarTag(int seconds, int hits) {
	}

	public static Optional<BossTag> boss(String cleaned) {
		if (cleaned == null || !cleaned.contains(BOSS_NAME)) return Optional.empty();
		OptionalLongHolder hp = hp(cleaned);
		if (!hp.present) return Optional.empty();
		Matcher t = BOSS_TIER.matcher(cleaned);
		Optional<Tier> tier = t.find() ? Tier.parse(t.group(1)) : Optional.empty();
		return Optional.of(new BossTag(tier, hp.value, hp.value <= 0));
	}

	/** HP-Wert vor dem ❤ (letztes Vorkommen), z. B. „61.2M❤“ → 61.200.000. */
	public static OptionalLongHolder hp(String cleaned) {
		if (cleaned == null) return OptionalLongHolder.EMPTY;
		Matcher m = HP.matcher(cleaned);
		String last = null;
		while (m.find()) last = m.group(1);
		if (last == null) return OptionalLongHolder.EMPTY;
		long v = Numbers.parseShortLong(last, -1);
		return v < 0 ? OptionalLongHolder.EMPTY : new OptionalLongHolder(true, v);
	}

	public static Optional<AttunementTag> attunement(String cleaned) {
		if (cleaned == null) return Optional.empty();
		Matcher m = ATTUNEMENT.matcher(cleaned);
		if (!m.find()) return Optional.empty();
		Attunement a = Attunement.valueOf(m.group(1));
		int hits = -1;
		Matcher h = HITS.matcher(cleaned.substring(m.end()));
		if (h.find()) {
			hits = Integer.parseInt(h.group(1) != null ? h.group(1) : h.group(2));
		}
		return Optional.of(new AttunementTag(a, hits));
	}

	public static Optional<PillarTag> pillar(String cleaned) {
		if (cleaned == null) return Optional.empty();
		Matcher m = PILLAR.matcher(cleaned.strip());
		if (!m.matches()) return Optional.empty();
		return Optional.of(new PillarTag(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))));
	}

	/** Besitzer aus {@code Name's SLAYER BOSS}. */
	public static Optional<String> owner(String cleaned) {
		if (cleaned == null) return Optional.empty();
		Matcher m = OWNER.matcher(cleaned.strip());
		if (!m.matches()) return Optional.empty();
		String name = m.group("name").strip();
		// Rang-Präfixe wie „[MVP+] Name“ entfernen
		int bracket = name.lastIndexOf(']');
		if (bracket >= 0) name = name.substring(bracket + 1).strip();
		return name.isEmpty() ? Optional.empty() : Optional.of(name);
	}

	/** Exakter Besitzer-Vergleich: „Steve2's SLAYER BOSS“ gehört nicht „Steve“. */
	public static boolean isOwnedBy(String cleaned, String playerName) {
		return playerName != null && owner(cleaned).map(playerName::equals).orElse(false);
	}

	public static boolean isQuazii(String cleaned) {
		return cleaned != null && cleaned.contains(QUAZII);
	}

	public static boolean isTyphoeus(String cleaned) {
		return cleaned != null && cleaned.contains(TYPHOEUS);
	}

	public static boolean isDemon(String cleaned) {
		return isQuazii(cleaned) || isTyphoeus(cleaned);
	}

	public static boolean hasPoison(String cleaned) {
		return cleaned != null && cleaned.contains(POISON_SYMBOL);
	}

	/** Zeitlimit-Tag {@code 02:41} → 161 Sekunden. */
	public static OptionalInt timerSeconds(String cleaned) {
		if (cleaned == null || cleaned.contains("❤")) return OptionalInt.empty();
		Matcher m = TIMER.matcher(cleaned);
		if (!m.find()) return OptionalInt.empty();
		return OptionalInt.of(Integer.parseInt(m.group(1)) * 60 + Integer.parseInt(m.group(2)));
	}

	/** S20b: Blaze-Minibosses (Namen belegt, Form des Namensschilds ❓ – per Dump prüfen). */
	public static final java.util.List<String> MINIBOSSES = java.util.List.of("Flare Demon", "Kindleheart Demon", "Burningsoul Demon");

	/** H5: Name des Minibosses, wenn das Namensschild einen enthält und eine HP-Angabe hat. */
	public static Optional<String> miniboss(String cleaned) {
		if (cleaned == null || !cleaned.contains("❤")) return Optional.empty();
		for (String n : MINIBOSSES) if (cleaned.contains(n)) return Optional.of(n);
		return Optional.empty();
	}

	/** Kleiner Ersatz für OptionalLong mit lesbaren Feldern. */
	public record OptionalLongHolder(boolean present, long value) {
		public static final OptionalLongHolder EMPTY = new OptionalLongHolder(false, 0);
	}
}
