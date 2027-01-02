package dev.blazeutils.core.state;

import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.model.Tier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Ein Slayer-Run (eine Quest). Alle Zeitpunkte sind absolute Werte der monotonen Uhr in Millisekunden,
 * -1 bedeutet „unbekannt“. Abschnitte werden erst mit bekanntem Tier berechnet.
 */
public final class Run {
	public enum Outcome { RUNNING, KILLED, FAILED, CANCELLED, ABORTED }

	public record Drop(String item, long amount, String rarity, double magicFind, boolean spawnPhase, long at) {
	}

	/** Start der Uhr: erster Fortschritt der Quest (erste Blaze getötet), bis dahin Annahme der Quest. */
	public long questStart;
	/** Wann die Quest angenommen/erkannt wurde. */
	public final long acceptedAt;
	/** Uhr läuft erst ab dem ersten Quest-Fortschritt (Nutzerwunsch 0.3.2). */
	/** Sidebar hat für diesen Run schon die Spawnphase gezeigt (sonst ist ein Boss-Stand evtl. vom alten Run). */
	boolean sidebarSawSpawning;
	/** Sidebar hat für diesen Run „Slay the boss!“ gezeigt. */
	boolean sidebarSawBoss;
	boolean timerStarted;
	/** C42: wann die Sidebar zuletzt den Fortschritt dieser Quest gezeigt hat (Anfang: Annahme). */
	long progressSeenAt;
	/** C42: Der erste Fortschritt fiel in eine Lücke der Sidebar – die Uhr läuft zu spät los, Spawn- und Gesamtzeit sind zu kurz. */
	boolean clockLate;
	/** C42: Boss ohne Spawn-Zeile und ohne gesehene Spawnphase (nach einem Kokon steht er sofort da) – keine Zeit stimmt. */
	boolean spawnGuessed;
	/** Erster gesehener Quest-Fortschritt (XP aus der Sidebar), -1 = noch keiner. */
	long firstXp = -1;
	/** Run begann nicht mit „SLAYER QUEST STARTED!“ (z. B. Mod mitten in der Quest geladen) → keine PB. */
	public final boolean partial;
	/** R3: Run stammt aus der Simulation – zählt nicht für Statistik. */
	public boolean simulated;
	Tier tier;
	/** Welcher Slayer; bei anderen als Blaze bleibt {@link #tier} leer und die Stufe steht in {@link #otherTier}. null = noch unbekannt. */
	Slayer slayer;
	int otherTier = -1;
	boolean blazeConfirmed;
	long spawnAt = -1;
	long killAt = -1;
	long endAt = -1;
	final long[] thresholdAt = {-1, -1};
	final long[] demonsEndAt = {-1, -1};
	final boolean[] demonsSeen = {false, false};
	long maxHp = -1;
	long lastHp = -1;
	int wrongHits;
	/** C5: falsche Treffer je Abschnitt (Index wie {@link Tier#segmentNames()}). */
	final int[] wrongHitsBySegment = new int[6];
	int reducedHits;
	int minibosses;
	int deaths;
	long lastDeathAt = -1;
	/** C37: „YOU COCOONED YOUR SLAYER BOSS“ kam in diesem Run. */
	boolean cocooned;
	/** Auto-Slayer-Betrag von der Bank (Chat) oder -1. */
	long questCost = -1;
	/** K6: was beim Quest-Start von der Purse abging (Sidebar), 0 = nichts gesehen. */
	long purseCharge;
	boolean lag;
	Outcome outcome = Outcome.RUNNING;
	String endReason = "";
	final List<Drop> drops = new ArrayList<>();

	Run(long questStart, boolean partial) {
		this.questStart = questStart;
		this.acceptedAt = questStart;
		this.progressSeenAt = questStart;
		this.partial = partial;
	}

	public boolean timerStarted() {
		return timerStarted;
	}

	/** Laufzeit der Uhr; 0, solange noch keine Blaze für die Quest getötet wurde. */
	public long elapsed(long now) {
		return timerStarted ? Math.max(0, now - questStart) : 0;
	}

	public Tier tier() {
		return tier;
	}

	public Slayer slayer() {
		return slayer;
	}

	/** Stufe 1–5 bei jedem Slayer, -1 = unbekannt. */
	public int tierNumber() {
		return tier != null ? tier.number : otherTier;
	}

	/** Slayer-XP für einen Kill ohne Mayor-Bonus, 0 = Stufe unbekannt. */
	public int slayerXp() {
		return tier != null ? tier.slayerXp : slayer == null ? 0 : slayer.slayerXp(otherTier);
	}

	/** Die Quest gehört sicher zu dem Slayer, den der Tracker verfolgt (im Haupt-Tracker Blaze). */
	public boolean blazeConfirmed() {
		return blazeConfirmed;
	}

	public Outcome outcome() {
		return outcome;
	}

	public String endReason() {
		return endReason;
	}

	public long spawnAt() {
		return spawnAt;
	}

	public long killAt() {
		return killAt;
	}

	/** Zeitpunkt, an dem der Run geendet hat (Kill, Fail, Abbruch), -1 solange er läuft. */
	public long endAt() {
		return endAt;
	}

	public long maxHp() {
		return maxHp;
	}

	public long lastHp() {
		return lastHp;
	}

	public int wrongHits() {
		return wrongHits;
	}

	/** C5: falsche Treffer je Abschnitt, Länge = Anzahl Abschnitte des Tiers (ohne Tier: 6). */
	public int[] wrongHitsBySegment() {
		int n = tier == null ? wrongHitsBySegment.length : tier.segmentNames().size();
		return java.util.Arrays.copyOf(wrongHitsBySegment, n);
	}

	public int reducedHits() {
		return reducedHits;
	}

	/** C26: Tode während der Quest. */
	public int deaths() {
		return deaths;
	}

	/** G14: Der Boss dieses Runs lebt und du auch. Nach {@link SlayerTracker#BOSS_TIMEOUT_MS} gilt der Kampf als vorbei. */
	public boolean fighting(long now) {
		return spawnAt >= 0 && killAt < 0 && endAt < 0 && lastDeathAt < spawnAt && now - spawnAt < SlayerTracker.BOSS_TIMEOUT_MS;
	}

	public int minibosses() {
		return minibosses;
	}

	/** C37: Boss dieses Runs im Kokon. */
	public boolean cocooned() {
		return cocooned;
	}

	public long questCost() {
		return questCost;
	}

	public long purseCharge() {
		return purseCharge;
	}

	public boolean lag() {
		return lag;
	}

	public void markLag() {
		this.lag = true;
	}


	public List<Drop> drops() {
		return List.copyOf(drops);
	}

	/** Gesamtzeit Quest-Start → Kill, -1 wenn nicht getötet. */
	public long totalMs() {
		return killAt >= 0 ? killAt - questStart : -1;
	}

	/** Kampfzeit Spawn → Kill, -1 wenn unbekannt. */
	public long killMs() {
		return killAt >= 0 && spawnAt >= 0 ? killAt - spawnAt : -1;
	}

	/** Spawnzeit Quest-Start → Spawn, -1 wenn unbekannt. */
	public long spawnMs() {
		return spawnAt >= 0 ? spawnAt - questStart : -1;
	}

	/** Kann dieser Run (sofern er erfolgreich endet) für Bestzeiten zählen? Für Live-Vergleiche während des Kampfs. */
	public boolean eligibleForRecords() {
		return !partial && blazeConfirmed && tier != null;
	}

	/** Darf diese Runde für Bestzeiten zählen? */
	public boolean countsForRecords() {
		return outcome == Outcome.KILLED && !partial && blazeConfirmed && tier != null;
	}

	/** C42: Darf die Kampfzeit in die Rekorde je Stufe? Gilt für jeden Slayer, {@link #countsForRecords} nur für Blaze. */
	public boolean killTimeExact() {
		return outcome == Outcome.KILLED && !partial && blazeConfirmed && tierNumber() > 0 && spawnAt >= 0 && !spawnGuessed;
	}

	/** C42: wie {@link #killTimeExact}, auch Spawn- und Gesamtzeit stimmen. */
	public boolean questTimeExact() {
		return killTimeExact() && !clockLate;
	}

	/**
	 * Kumulierte Abschnitts-Enden relativ zum Quest-Start (ms), passend zu {@link Tier#segmentNames()}.
	 * Unbekannte Grenzen sind -1. Ohne Tier: leeres Array.
	 */
	public long[] segmentEnds() {
		if (tier == null) return new long[0];
		long[] abs = tier.number <= 2
				? new long[]{spawnAt, thresholdAt[0], demonsEndAt[0], killAt}
				: new long[]{spawnAt, thresholdAt[0], demonsEndAt[0], thresholdAt[1], demonsEndAt[1], killAt};
		long[] rel = new long[abs.length];
		for (int i = 0; i < abs.length; i++) rel[i] = abs[i] >= 0 ? abs[i] - questStart : -1;
		return rel;
	}

	/** Index des gerade laufenden Abschnitts (erste unbekannte Grenze) bzw. -1, wenn fertig. */
	public int currentSegment() {
		long[] ends = segmentEnds();
		if (outcome != Outcome.RUNNING) return -1;
		for (int i = 0; i < ends.length; i++) {
			if (ends[i] < 0) return i;
		}
		return -1;
	}

	/** Aktuelle Kampfphase (1-basiert) aus der letzten bekannten HP, 0 wenn unbekannt. */
	public int bossPhase() {
		if (tier == null || lastHp < 0 || maxHp <= 0) return 0;
		return tier.phaseFor((double) lastHp / maxHp);
	}

	/** Läuft gerade eine Dämonenphase? */
	public boolean inDemonPhase() {
		for (int i = 0; i < 2; i++) {
			if (thresholdAt[i] >= 0 && demonsEndAt[i] < 0) return true;
		}
		return false;
	}

	@Override
	public String toString() {
		return "Run{slayer=" + slayer + ", tier=" + tierNumber() + ", outcome=" + outcome + ", ends=" + Arrays.toString(segmentEnds()) + "}";
	}
}
