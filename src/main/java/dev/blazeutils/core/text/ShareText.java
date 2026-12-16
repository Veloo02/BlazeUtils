package dev.blazeutils.core.text;

/**
 * F4 Teilen per Zwischenablage, z. B. „Inferno T4: 3:05.8 (PB) · 18 Bosse/h · 4,2M/h“.
 * Der Mod schreibt nie selbst in den Chat – der Text landet nur in der Zwischenablage.
 */
public final class ShareText {
	private ShareText() {
	}

	/**
	 * @param tier          1–4, 0 = unbekannt
	 * @param lastMs        letzte Kill-Zeit (Quest-Start → Kill), -1 = keine
	 * @param killsPerHour  Bosse pro Stunde der Session, ≤ 0 = weglassen
	 * @param profitPerHour Coins pro Stunde, NaN = weglassen
	 */
	public static String build(int tier, long lastMs, boolean pb, double killsPerHour, double profitPerHour, boolean german) {
		StringBuilder b = new StringBuilder("Inferno");
		if (tier > 0) b.append(" T").append(tier);
		if (lastMs > 0) b.append(": ").append(Fmt.time(lastMs)).append(pb ? " (PB)" : "");
		if (killsPerHour > 0) b.append(" · ").append(Math.round(killsPerHour)).append(" bosses/h");
		if (!Double.isNaN(profitPerHour) && profitPerHour != 0) b.append(" · ").append(Fmt.shortNumber(profitPerHour, german)).append("/h");
		return b.toString();
	}
}
