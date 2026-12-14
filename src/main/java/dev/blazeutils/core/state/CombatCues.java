package dev.blazeutils.core.state;

import dev.blazeutils.core.model.Attunement;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Kleine Kampf-Helfer, alle nur aus sichtbaren Namensschildern/Chat abgeleitet:
 * B18 Treffer-Feedback, B21 Dämonen-Fortschritt, B25 Säulen-Rettungshinweis, B32 Boss nicht sichtbar, I11 Countdown-Ticken.
 */
public final class CombatCues {
	private CombatCues() {
	}

	/** B18: „−1“ bei richtigem Treffer (Trefferzahl sinkt), „✖“ bei falschem Attunement (S24). */
	public static final class HitFeedback {
		public static final long SHOW_MS = 300;
		private Attunement lastAtt;
		private int lastHits = -1;
		private String text;
		private long at;

		public void observe(Attunement a, int hitsLeft, long now) {
			if (a != null && a == lastAtt && hitsLeft >= 0 && lastHits >= 0 && hitsLeft < lastHits) {
				text = "−" + (lastHits - hitsLeft);
				at = now;
			}
			lastAtt = a;
			lastHits = hitsLeft;
		}

		public void onWrong(long now) {
			text = "✖";
			at = now;
		}

		/** Anzeigetext oder null. */
		public String current(long now) {
			return text != null && now - at <= SHOW_MS ? text : null;
		}
	}

	/** B21: gemeinsamer Fortschritt beider Dämonen und Prognose, wann der Boss zurückkommt. */
	public static final class DemonProgress {
		public static final long WINDOW_MS = 5_000;
		private record Sample(long at, long hp) {
		}

		private final Deque<Sample> samples = new ArrayDeque<>();
		private long maxSeen;

		public void reset() {
			samples.clear();
			maxSeen = 0;
		}

		/** HP-Werte (−1 = nicht sichtbar, zählt als 0). {@code maxEach}: Dämonen-HP laut Tier. */
		public void observe(long now, long quazii, long typhoeus, long maxEach) {
			long sum = Math.max(0, quazii) + Math.max(0, typhoeus);
			maxSeen = Math.max(maxSeen, Math.max(sum, maxEach * 2));
			samples.addLast(new Sample(now, sum));
			while (!samples.isEmpty() && now - samples.peekFirst().at > WINDOW_MS) samples.removeFirst();
		}

		/** Restanteil 0..1, −1 ohne Daten. */
		public double remaining() {
			if (samples.isEmpty() || maxSeen <= 0) return -1;
			return Math.min(1, samples.peekLast().hp / (double) maxSeen);
		}

		/** ms bis beide Dämonen tot sind, −1 ohne verlässliche Rate. */
		public long etaMs() {
			if (samples.size() < 2) return -1;
			Sample a = samples.peekFirst(), b = samples.peekLast();
			long dt = b.at - a.at, dhp = a.hp - b.hp;
			if (dt < 1_000 || dhp <= 0) return -1;
			return Math.round(b.hp / (dhp / (double) dt));
		}
	}

	/** B25: Säule rechnerisch nicht mehr zu schaffen? Rate = eigene Treffer/s an dieser Säule (Start 2/s). */
	public static final class PillarRescue {
		public static final double DEFAULT_HITS_PER_SECOND = 2.0;
		private long firstAt = -1;
		private int firstHits = -1;
		private int lastHits = -1;
		private long lastAt;

		public void observe(long now, int seconds, int hits) {
			if (seconds < 0 || hits < 0) {
				firstAt = -1;
				firstHits = -1;
				lastHits = -1;
				return;
			}
			if (firstAt < 0) {
				firstAt = now;
				firstHits = hits;
			}
			lastHits = hits;
			lastAt = now;
		}

		public double hitsPerSecond() {
			if (firstAt < 0 || lastAt - firstAt < 1_500 || firstHits <= lastHits) return DEFAULT_HITS_PER_SECOND;
			return (firstHits - lastHits) / ((lastAt - firstAt) / 1000.0);
		}

		/** true, wenn die Resttreffer bei deinem Tempo nicht mehr in die Restzeit passen. */
		public boolean impossible(int seconds, int hits) {
			if (seconds < 0 || hits <= 0) return false;
			return hits / Math.max(0.1, hitsPerSecond()) > seconds + 0.5;
		}
	}

	/** B32: Boss-Namensschild im Kampf länger als 5 s weg (ohne Dämonenphase) → einmaliger Hinweis. */
	public static final class BossVisibility {
		public static final long MISSING_MS = 5_000;
		private long missingSince = -1;
		private boolean reported;

		public void reset() {
			missingSince = -1;
			reported = false;
		}

		/** @return true genau einmal pro Verschwinden */
		public boolean observe(long now, boolean fighting, boolean demonPhase, boolean bossVisible) {
			if (!fighting || demonPhase || bossVisible) {
				missingSince = -1;
				reported = false;
				return false;
			}
			if (missingSince < 0) missingSince = now;
			if (!reported && now - missingSince > MISSING_MS) {
				reported = true;
				return true;
			}
			return false;
		}
	}

	/** I11: in den letzten 3 s jeder Sekunde einmal ticken, Tonhöhe steigt. */
	public static final class CountdownTick {
		private int last = -1;

		/** @return Tonhöhe oder NaN, wenn diesmal kein Tick */
		public float observe(int secondsLeft) {
			if (secondsLeft < 1 || secondsLeft > 3) {
				last = secondsLeft;
				return Float.NaN;
			}
			if (secondsLeft == last) return Float.NaN;
			last = secondsLeft;
			return 1.0f + (3 - secondsLeft) * 0.25f;
		}
	}
}
