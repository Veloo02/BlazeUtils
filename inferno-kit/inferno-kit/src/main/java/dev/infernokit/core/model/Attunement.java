package dev.infernokit.core.model;

import java.util.Locale;
import java.util.Optional;

/**
 * Hellion-Shield-Attunements. Reihenfolge laut Wiki: ASHEN → SPIRIT → AURIC → CRYSTAL → ASHEN,
 * Wechsel nach 8 richtigen Treffern. IMMUNE ist kein Attunement, sondern „gerade kein Schaden möglich“.
 */
public enum Attunement {
	ASHEN(0xFFA8A29E, 'A'),
	SPIRIT(0xFFFFFFFF, 'S'),
	AURIC(0xFFFFD84D, 'U'),
	CRYSTAL(0xFF67E8F9, 'C'),
	IMMUNE(0xFFFF4D4D, 'X');

	public static final int HITS_PER_ATTUNEMENT = 8;

	/** Anzeigefarbe (ARGB, auf Schwarz lesbar – siehe DESIGN.md). */
	public final int color;
	/** Buchstabe für den Farbenblind-Modus. */
	public final char letter;

	Attunement(int color, char letter) {
		this.color = color;
		this.letter = letter;
	}

	/** Nächstes Attunement im Zyklus. IMMUNE bleibt IMMUNE. */
	public Attunement next() {
		return switch (this) {
			case ASHEN -> SPIRIT;
			case SPIRIT -> AURIC;
			case AURIC -> CRYSTAL;
			case CRYSTAL -> ASHEN;
			case IMMUNE -> IMMUNE;
		};
	}

	/**
	 * Nächstes Attunement, wenn nur zwei möglich sind (Dämonen ab T2: Quazii Spirit/Crystal,
	 * Typhoeus Ashen/Auric).
	 */
	public Attunement nextWithin(DaggerLine pair) {
		if (this == IMMUNE || pair == null) return next();
		return pair.first == this ? pair.second : pair.first;
	}

	public boolean isShield() {
		return this != IMMUNE;
	}

	public static Optional<Attunement> byName(String name) {
		if (name == null) return Optional.empty();
		try {
			return Optional.of(valueOf(name.strip().toUpperCase(Locale.ROOT)));
		} catch (IllegalArgumentException e) {
			return Optional.empty();
		}
	}
}
