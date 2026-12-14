package dev.blazeutils.core.coach;

import dev.blazeutils.core.model.Attunement;
import dev.blazeutils.core.model.DaggerLine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * M1: Offline-Trainer für Attunement-Wechsel (läuft nur im eigenen Bildschirm, nichts im Spiel).
 * Ablauf wie im Kampf: Das Attunement wechselt in der echten Reihenfolge (Ashen → Spirit → Auric → Crystal).
 * Der Spieler wählt den Dolch (1/2), schaltet ihn um (R) und schlägt zu (Leertaste/Klick).
 * Gemessen wird die Zeit vom Wechsel bis zum ersten richtigen Treffer.
 */
public final class AttunementTrainer {
	public static final int ROUNDS = 16;
	public static final long MIN_DELAY_MS = 700;
	public static final long MAX_DELAY_MS = 1_800;

	public enum Hit { CORRECT, WRONG, TOO_EARLY, FINISHED }

	private final Random random;
	private final Attunement[] dagger = {DaggerLine.TWILIGHT.first, DaggerLine.FIREDUST.first};
	private int selected;
	private Attunement target;
	private long shownAt = -1;
	private long nextAt;
	private int round;
	private int errors;
	private final List<Long> times = new ArrayList<>();

	public AttunementTrainer(long seed, long now) {
		random = new Random(seed);
		target = Attunement.values()[random.nextInt(4)];
		nextAt = now + delay();
	}

	private long delay() {
		return MIN_DELAY_MS + (long) (random.nextDouble() * (MAX_DELAY_MS - MIN_DELAY_MS));
	}

	/** Jeden Frame aufrufen: zeigt das nächste Attunement, wenn es Zeit ist. */
	public void tick(long now) {
		if (finished() || shownAt >= 0 || now < nextAt) return;
		target = round == 0 ? target : target.next();
		shownAt = now;
	}

	/** Dolch 0 = Twilight, 1 = Firedust. */
	public void select(int slot) {
		selected = Math.max(0, Math.min(1, slot));
	}

	/** Attunement des gewählten Dolchs umschalten. */
	public void toggle() {
		DaggerLine line = selected == 0 ? DaggerLine.TWILIGHT : DaggerLine.FIREDUST;
		dagger[selected] = dagger[selected] == line.first ? line.second : line.first;
	}

	public Hit hit(long now) {
		if (finished()) return Hit.FINISHED;
		if (shownAt < 0) return Hit.TOO_EARLY;
		if (dagger[selected] != target) {
			errors++;
			return Hit.WRONG;
		}
		times.add(now - shownAt);
		round++;
		shownAt = -1;
		nextAt = now + delay();
		return Hit.CORRECT;
	}

	public boolean waiting() {
		return shownAt < 0 && !finished();
	}

	public boolean finished() {
		return round >= ROUNDS;
	}

	public Attunement target() {
		return target;
	}

	/** Attunement des Dolchs im Slot. */
	public Attunement dagger(int slot) {
		return dagger[slot];
	}

	public int selected() {
		return selected;
	}

	public int round() {
		return round;
	}

	public int errors() {
		return errors;
	}

	/** Ø Reaktionszeit in ms, -1 ohne Treffer. */
	public long averageMs() {
		if (times.isEmpty()) return -1;
		long sum = 0;
		for (long t : times) sum += t;
		return sum / times.size();
	}

	/** Punktzahl (kleiner = besser): Ø Zeit + 250 ms je Fehler. */
	public long score() {
		long avg = averageMs();
		return avg < 0 ? -1 : avg + 250L * errors;
	}
}
