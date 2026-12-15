package dev.blazeutils.core.loot;

import java.util.List;

/**
 * K10 Mob-Coins: Purse-Zuwachs in der Spawnphase stammt von normalen Mobs (Blazes geben Coins).
 * Große Sprünge (Verkäufe, Bank) werden ignoriert, Abzüge (Questkosten, Käufe) setzen nur die Basis neu.
 * 0.2.3: Nach Chatzeilen zu Verkauf/Bank/Auktion/Trade zählt ein paar Sekunden lang nichts (auch kleine Verkäufe).
 */
public final class MobCoins {
	/** Mehr Zuwachs pro Sidebar-Abfrage (0,5 s) kommt nicht von Mobs. */
	public static final long MAX_STEP = 10_000;
	/** So lange nach einer Verkaufs-/Bankzeile nicht zählen. */
	public static final long PAUSE_MS = 5_000;
	/** Chatzeilen (bereinigt), nach denen Coins nicht von Mobs kommen. */
	static final List<String> NON_MOB_PREFIXES = List.of("[Bazaar]", "[Auction]", "You sold ", "You claimed ", "Deposited ",
			"Withdrew ", "Withdrawing ", "Trade completed", "You collected ", "[NPC] ", "You received ", "Sold ");

	private long last = -1;
	private long total;
	private long session;
	private long pausedUntil = Long.MIN_VALUE;

	/** true, wenn die Chatzeile Einnahmen ohne Mobs bedeutet. */
	public static boolean nonMobIncome(String clean) {
		if (clean == null) return false;
		String s = clean.strip();
		for (String p : NON_MOB_PREFIXES) if (s.startsWith(p)) return true;
		return false;
	}

	/** Chatzeile beachten (bereinigt). */
	public void onChat(String clean, long now) {
		if (nonMobIncome(clean)) pausedUntil = now + PAUSE_MS;
	}

	/** Ohne Zeitangabe (alte Aufrufer/Tests): nie pausiert. */
	public void observe(long purse, boolean spawning) {
		observe(purse, spawning, Long.MAX_VALUE / 2);
	}

	/** @param purse aktuelle Purse (−1 unbekannt), @param spawning Spawnphase der eigenen Blaze-Quest läuft */
	public void observe(long purse, boolean spawning, long now) {
		if (purse < 0) return;
		if (last >= 0 && spawning && now >= pausedUntil) {
			long d = purse - last;
			if (d > 0 && d <= MAX_STEP) {
				total += d;
				session += d;
			}
		}
		last = purse;
	}

	public long session() {
		return session;
	}

	public long total() {
		return total;
	}

	public void resetSession() {
		session = 0;
	}
}
