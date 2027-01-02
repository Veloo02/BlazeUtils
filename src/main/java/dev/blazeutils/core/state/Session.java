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

	private long pauseAfterMs;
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

	/** Vom Spieler angehalten (Knopf „Stop“ im Inventar): keine Zeit, keine Kills, kein Profit. */
	private boolean stopped;

	public boolean stopped() {
		return stopped;
	}

	/** Anhalten bzw. fortsetzen; beim Fortsetzen zählt die Zeit dazwischen nicht. */
	public void setStopped(boolean stop, long now) {
		if (stopped == stop) return;
		if (stop && start >= 0) activity(now); // laufende Lücke noch mitnehmen
		stopped = stop;
		if (!stop && start >= 0) lastActivity = now;
	}

	/** Fortsetzen. Läuft gerade eine Quest, beginnt damit auch die Uhr einer Session, die noch gar nichts gezählt hat. */
	public void resume(boolean questRunning, long now) {
		setStopped(false, now);
		if (questRunning) activity(now);
	}

	/** Aktivität melden (Quest-Ereignis, Kill, Eingabe). Lange Lücken zählen nicht als aktive Zeit. */
	public void activity(long now) {
		if (stopped) return;
		if (start < 0) {
			start = now;
			lastActivity = now;
			return;
		}
		long gap = now - lastActivity;
		if (gap > 0 && gap <= pauseAfterMs) {
			activeMs += gap;
			if (onActive != null) onActive.accept(gap);
		}
		lastActivity = Math.max(lastActivity, now);
	}

	/** C38: bekommt jedes gezählte Stück aktiver Zeit bzw. Leerlauf (für den Tageszähler, der einen Reset überlebt). */
	private java.util.function.LongConsumer onActive;
	private java.util.function.LongConsumer onIdle;

	public void setTimeListener(java.util.function.LongConsumer active, java.util.function.LongConsumer idle) {
		onActive = active;
		onIdle = idle;
	}

	/** C20: Pausenschwelle ändern (Einstellung „AFK nach … min“). */
	public void setPauseAfterMs(long ms) {
		pauseAfterMs = Math.max(30_000, ms);
	}

	public long pauseAfterMs() {
		return pauseAfterMs;
	}

	/** C20: lokale Eingabe (Bewegung, Blickrichtung). Startet keine Session, hält nur eine laufende wach. */
	public void input(long now) {
		if (start >= 0) activity(now);
	}

	/** Wechsel zu diesem Slayer: Die Zeit bei einem anderen zählt hier nicht. Lange Lücken zählen sowieso nie. */
	public void skip(long now) {
		if (start >= 0 && now > lastActivity && now - lastActivity <= pauseAfterMs) lastActivity = now;
	}

	/** C20: AFK – seit der letzten Aktivität ist mehr als die Pausenschwelle vergangen. */
	public boolean paused(long now) {
		return start >= 0 && now - lastActivity > pauseAfterMs;
	}

	/** Aktive Zeit inklusive der laufenden Lücke (für eine tickende Uhr); während einer Pause steht sie. */
	public long activeMs(long now) {
		if (start < 0) return 0;
		if (stopped) return activeMs;
		long gap = now - lastActivity;
		return gap > 0 && gap <= pauseAfterMs ? activeMs + gap : activeMs;
	}

	/** F9: kompletten Stand von einer Kopie übernehmen (Rückgängig nach einem Reset). */
	public void copyFrom(Session o) {
		start = o.start;
		lastActivity = o.lastActivity;
		activeMs = o.activeMs;
		kills = o.kills;
		fails = o.fails;
		slayerXp = o.slayerXp;
		runs.clear();
		runs.addAll(o.runs);
		lastKillAt = o.lastKillAt;
		idleSumMs = o.idleSumMs;
		idleSamples = o.idleSamples;
		pauseAfterMs = o.pauseAfterMs;
	}

	public Session snapshot() {
		Session c = new Session(pauseAfterMs);
		c.copyFrom(this);
		return c;
	}

	/** Monotone Startzeit oder -1. */
	public long startedAt() {
		return start;
	}

	public long lastActivity() {
		return lastActivity;
	}

	/** true, wenn schon etwas gezählt wurde (Kill oder Fail). */
	public boolean hasRuns() {
		return kills + fails > 0;
	}

	private long autoSplitMs = -1;
	private java.util.function.Consumer<Session> onEnded;

	/** C8/F10: Nach so langer Pause beginnt beim nächsten Quest-Start eine neue Session; die alte geht an {@code ended}. */
	public void setAutoSplit(long gapMs, java.util.function.Consumer<Session> ended) {
		this.autoSplitMs = gapMs;
		this.onEnded = ended;
	}

	@Override
	public void onQuestStarted(Run run) {
		if (stopped || run.simulated) return;
		if (autoSplitMs > 0 && start >= 0 && hasRuns() && run.acceptedAt - lastActivity > autoSplitMs) {
			if (onEnded != null) onEnded.accept(snapshot());
			reset();
		}
		activity(run.acceptedAt);
		if (lastKillAt >= 0 && run.acceptedAt >= lastKillAt) {
			long idle = run.acceptedAt - lastKillAt;
			if (idle <= pauseAfterMs) {
				idleSumMs += idle;
				idleSamples++;
				if (onIdle != null) onIdle.accept(idle);
			}
		}
	}

	@Override
	public void onRunFinished(Run run) {
		if (stopped || run.simulated) return;
		activity(run.endAt);
		runs.add(run);
		if (run.outcome() == Run.Outcome.KILLED) {
			kills++;
			lastKillAt = run.endAt;
			slayerXp += run.slayerXp();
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
		stopped = false;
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
