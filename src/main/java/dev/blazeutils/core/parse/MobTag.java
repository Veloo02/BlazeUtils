package dev.blazeutils.core.parse;

import dev.blazeutils.core.text.Numbers;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * B19: allgemeines Mob-Namensschild von Hypixel, z. B. {@code [Lv250] Flare Demon 4.5M/6M❤}
 * oder {@code ☠ Inferno Demonlord 45M❤}. Nur der sichtbare Text, nichts Erratenes.
 */
public record MobTag(int level, String name, long hp, long maxHp) {
	private static final Pattern TAG = Pattern.compile(
			"^(?:\\[Lv(\\d+)\\]\\s*)?(.*?)\\s*([0-9][0-9,]*(?:\\.[0-9]+)?[kKmMbB]?)(?:/([0-9][0-9,]*(?:\\.[0-9]+)?[kKmMbB]?))?\\s*❤");

	/** Zeile schon ohne §-Codes. */
	public static Optional<MobTag> parse(String cleaned) {
		if (cleaned == null) return Optional.empty();
		Matcher m = TAG.matcher(cleaned.trim());
		if (!m.find()) return Optional.empty();
		String name = m.group(2).replace("☠", "").replaceAll("\\s+", " ").trim();
		if (name.isEmpty()) return Optional.empty();
		long hp = Numbers.parseShortLong(m.group(3), -1);
		if (hp < 0) return Optional.empty();
		long max = m.group(4) != null ? Numbers.parseShortLong(m.group(4), -1) : -1;
		int lv = m.group(1) != null ? Integer.parseInt(m.group(1)) : -1;
		return Optional.of(new MobTag(lv, name, hp, max));
	}

	/** Anteil Rest-HP 0..1, oder -1 wenn kein Maximum im Namensschild steht. */
	public double fraction() {
		return maxHp > 0 ? Math.min(1, (double) hp / maxHp) : -1;
	}
}
