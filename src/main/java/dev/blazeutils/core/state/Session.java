package dev.blazeutils.core.state;

import dev.blazeutils.core.stats.Stats;

import java.util.ArrayList;
import java.util.List;

/**
 * Session-Tracker (C3, C18, C20): zählt Runs, misst aktive Zeit (Pausen nach Leerlauf werden abgezogen).
 * Wird vom {@link SlayerTracker} über einen Listener gefüttert.
 */
public final class Session implements SlayerTracker.Listener {
	public static final long DEFAULT_PAUSE_AFTER_MS = 5 * 60_000;

	private final long pauseAfterMs;
	private long start = -1;
	private long lastActivity = -1;
	private long activeMs;
	private int kills;
	private int fails;
	private long slayerXp;
	private final List<Run> runs = new ArrayList<>();
	private long lastKillAt = -1;
	private long idleSumMs;
	private int idleSamples;

	public Session() {
		this(DEFAULT_PAUSE_AFTER_MS);
	}

	public Session(long pauseAfterMs) {
		this.pauseAfterMs = pauseAfterMs;
	}

	/** Aktivität melden (Quest-Ereignis, Kill, Eingabe). Lange Lücken zählen nicht als aktive Zeit. */
	public void activity(long now) {
		if (start < 0) {
			start = now;
			lastActivity = now;
			return;
		}
		long gap = now - lastActivity;
		if (gap > 0 && gap <= pauseAfterMs) activeMs += gap;
		lastActivity = Math.max(lastActivity, now);
	}

	@Override
	public void onQuestStarted(Run run) {
		activity(run.questStart);
		if (lastKillAt >= 0 && run.questStart >= lastKillAt) {
			long idle = run.questStart - lastKillAt;
			if (idle <= pauseAfterMs) {
				idleSumMs += idle;
				idleSamples++;
			}
		}
	}

	@Override
	public void onRunFinished(Run run) {
		activity(run.endAt);
		runs.add(run);
		if (run.outcome() == Run.Outcome.KILLED) {
			kills++;
			lastKillAt = run.endAt;
			if (run.tier() != null) slayerXp += run.tier().slayerXp;
		} else if (run.outcome() == Run.Outcome.FAILED) {
			fails++;
		}
	}

	public int kills() {
		return kills;
	}

	public int fails() {
		return fails;
	}

	public long slayerXp() {
		return slayerXp;
	}

	public long activeMs() {
		return activeMs;
	}

	public double killsPerHour() {
		return Stats.perHour(kills, activeMs);
	}

	public double xpPerHour(double mayorMultiplier) {
		return Stats.perHour(Math.round(slayerXp * mayorMultiplier), activeMs);
	}

	/** Ø Kampfzeit (Spawn → Kill) der erfolgreichen Runs, -1 wenn keine. */
	public long averageKillMs() {
		double m = Stats.mean(runs.stream().filter(r -> r.outcome() == Run.Outcome.KILLED).mapToLong(Run::killMs).toArray());
		return Double.isNaN(m) ? -1 : Math.round(m);
	}

	/** Ø Spawnzeit, -1 wenn keine. */
	public long averageSpawnMs() {
		double m = Stats.mean(runs.stream().mapToLong(Run::spawnMs).toArray());
		return Double.isNaN(m) ? -1 : Math.round(m);
	}

	/** Ø Leerlauf zwischen Kill und nächstem Quest-Start (C18), -1 wenn unbekannt. */
	public long averageIdleMs() {
		return idleSamples == 0 ? -1 : idleSumMs / idleSamples;
	}

	public List<Run> runs() {
		return List.copyOf(runs);
	}

	public void reset() {
		start = -1;
		lastActivity = -1;
		activeMs = 0;
		kills = 0;
		fails = 0;
		slayerXp = 0;
		runs.clear();
		lastKillAt = -1;
		idleSumMs = 0;
		idleSamples = 0;
	}
}
