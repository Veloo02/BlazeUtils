package dev.infernokit.core.model;

import dev.infernokit.core.text.Numbers;

import java.util.List;
import java.util.Optional;

/**
 * Inferno-Demonlord-Tiers mit Werten aus dem Wiki (Stand Dezember 2026).
 * Werte können sich ändern – die Config darf sie überschreiben.
 */
public enum Tier {
	I(1, 2_500_000L, 500_000L, 10_000L, 6_000, 5, new double[]{0.5}),
	II(2, 10_000_000L, 1_750_000L, 25_000L, 10_000, 25, new double[]{0.5}),
	III(3, 45_000_000L, 5_000_000L, 60_000L, 14_000, 100, new double[]{2.0 / 3.0, 1.0 / 3.0}),
	IV(4, 150_000_000L, 10_000_000L, 150_000L, 28_000, 500, new double[]{2.0 / 3.0, 1.0 / 3.0});

	public final int number;
	public final long bossHp;
	public final long demonHp;
	public final long questCost;
	public final int spawnCombatXp;
	public final int slayerXp;
	/** HP-Anteile, bei denen der Boss in die Dämonenphase wechselt (absteigend). */
	private final double[] splitFractions;

	Tier(int number, long bossHp, long demonHp, long questCost, int spawnCombatXp, int slayerXp, double[] splitFractions) {
		this.number = number;
		this.bossHp = bossHp;
		this.demonHp = demonHp;
		this.questCost = questCost;
		this.spawnCombatXp = spawnCombatXp;
		this.slayerXp = slayerXp;
		this.splitFractions = splitFractions;
	}

	public double[] splitFractions() {
		return splitFractions.clone();
	}

	/** Anzahl der Kampfphasen (T1/T2: 2, T3/T4: 3). */
	public int bossPhases() {
		return splitFractions.length + 1;
	}

	/** Phase (1-basiert) für einen HP-Anteil 0..1. */
	public int phaseFor(double hpFraction) {
		int phase = 1;
		for (double f : splitFractions) {
			if (hpFraction <= f + 1e-9) phase++;
		}
		return phase;
	}

	/** HP-Schwelle der nächsten Dämonenphase, oder -1, wenn keine mehr kommt. */
	public long nextSplitHp(long currentHp, long maxHp) {
		for (double f : splitFractions) {
			long threshold = Math.round(maxHp * f);
			if (currentHp > threshold) return threshold;
		}
		return -1;
	}

	/** Fire Pits (DDR Apocalypse) gibt es ab T3 unter 1/3 HP. */
	public boolean hasFirePits() {
		return number >= 3;
	}

	/** Namen der Split-Abschnitte für die Splits-Anzeige. */
	public List<String> segmentNames() {
		return number <= 2
				? List.of("Spawn", "Phase 1", "Dämonen 1", "Phase 2")
				: List.of("Spawn", "Phase 1", "Dämonen 1", "Phase 2", "Dämonen 2", "Phase 3");
	}

	public static Optional<Tier> fromNumber(int n) {
		for (Tier t : values()) {
			if (t.number == n) return Optional.of(t);
		}
		return Optional.empty();
	}

	/** „IV“, „4“ → Tier. */
	public static Optional<Tier> parse(String text) {
		return fromNumber(Numbers.roman(text));
	}
}
