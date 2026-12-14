package dev.blazeutils.core.text;

/** B13: Boss in einer Zeile: „T4 · P2/3 · 61.2M · AURIC 5 · ⌛2:41“. Fehlende Werte fallen weg. */
public final class CompactLine {
	private CompactLine() {
	}

	/**
	 * @param phase        aktuelle Phase (1-basiert), 0 = Dämonenphase
	 * @param attunement   Name oder null
	 * @param hitsLeft     Treffer bis zum Wechsel, -1 = unbekannt
	 * @param timerSeconds Restzeit, -1 = unbekannt
	 */
	public static String boss(int tier, int phase, int phases, long hp, boolean german, String attunement, int hitsLeft, int timerSeconds) {
		StringBuilder b = new StringBuilder();
		if (tier > 0) b.append('T').append(tier);
		sep(b).append(phase <= 0 ? "Dämonen" : "P" + phase + "/" + phases);
		if (hp >= 0) sep(b).append(Fmt.shortNumber(hp, german));
		if (attunement != null && !attunement.isEmpty()) {
			sep(b).append(attunement);
			if (hitsLeft >= 0) b.append(' ').append(hitsLeft);
		}
		if (timerSeconds >= 0) sep(b).append('⌛').append(timerSeconds / 60).append(':').append(String.format(java.util.Locale.ROOT, "%02d", timerSeconds % 60));
		return b.toString();
	}

	private static StringBuilder sep(StringBuilder b) {
		if (b.length() > 0) b.append(" · ");
		return b;
	}
}
