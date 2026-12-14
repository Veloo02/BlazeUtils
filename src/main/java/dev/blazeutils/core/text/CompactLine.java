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

	/** F12: Statuszeile „T4 · 2:01.9 +1.2 · 17,8/h · 7,7M/h“ (Profit/h fällt ohne Preise weg). */
	public static String status(int tier, long runMs, Long delta, double perHour, double profitPerHour, boolean german) {
		StringBuilder b = new StringBuilder();
		if (tier > 0) b.append('T').append(tier);
		if (runMs >= 0) {
			sep(b).append(Fmt.time(runMs));
			if (delta != null) b.append(' ').append(Fmt.delta(delta));
		}
		String ph = String.format(java.util.Locale.ROOT, "%.1f", Math.max(0, perHour));
		sep(b).append(german ? ph.replace('.', ',') : ph).append("/h");
		if (!Double.isNaN(profitPerHour) && profitPerHour != 0) {
			String p = String.format(java.util.Locale.ROOT, "%.1f", profitPerHour / 1e6);
			sep(b).append(german ? p.replace('.', ',') : p).append("M/h");
		}
		return b.toString();
	}

	private static StringBuilder sep(StringBuilder b) {
		if (b.length() > 0) b.append(" · ");
		return b;
	}
}
