package dev.blazeutils.core.state;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * B35 Kampf-Zeitleiste: Ereignisse eines Bosskampfs mit Zeit relativ zum Spawn (ms).
 * Phasengrenzen = Ende einer Dämonenphase ({@link Type#DEMONS_END}).
 * Wird vom Tracker (Phasen, Dämonen, Tode, falsche Treffer) gefüttert,
 * im Boss-Panel als dünne Leiste gezeichnet und nach dem Kill im Run-Detail (C11) gezeigt.
 */
public final class FightTimeline {
	public enum Type {
		DEMONS_START('D', "Demons"), DEMONS_END('E', "next phase"),
		DEATH('X', "Death"), WRONG_HIT('W', "wrong hit");

		/** Ein Buchstabe zum Speichern – nie ändern, sonst passen alte runs.json nicht mehr. 'F' (Fire Pits, entfernt 0.2.9) und 'S' (Pillar) nicht neu vergeben, alte Einträge werden übersprungen. */
		public final char code;
		public final String label;

		Type(char code, String label) {
			this.code = code;
			this.label = label;
		}
	}

	public record Event(Type type, long atMs) {
	}

	/** Obergrenze, damit Spam (z. B. viele falsche Treffer) die Liste nicht aufbläht. */
	public static final int MAX_EVENTS = 200;

	private final List<Event> events = new ArrayList<>();

	/** @param atMs Zeit seit Spawn; negative Werte (vor dem Spawn) werden ignoriert */
	public void add(Type type, long atMs) {
		if (atMs < 0 || events.size() >= MAX_EVENTS) return;
		events.add(new Event(type, atMs));
	}

	public List<Event> events() {
		return Collections.unmodifiableList(events);
	}

	public int count(Type type) {
		int n = 0;
		for (Event e : events) if (e.type == type) n++;
		return n;
	}

	/** Kompakt zum Speichern: „S12000“ (Buchstabe = Typ, siehe {@link Type#code}, Zahl = ms seit Spawn). */
	public List<String> encode() {
		List<String> out = new ArrayList<>(events.size());
		for (Event e : events) out.add(String.valueOf(e.type.code) + e.atMs);
		return out;
	}

	public static FightTimeline decode(List<String> codes) {
		FightTimeline t = new FightTimeline();
		if (codes == null) return t;
		for (String c : codes) {
			if (c == null || c.length() < 2) continue;
			Type type = null;
			for (Type x : Type.values()) if (x.code == c.charAt(0)) type = x;
			if (type == null) continue;
			try {
				t.add(type, Long.parseLong(c.substring(1)));
			} catch (NumberFormatException ignored) {
				// kaputter Eintrag – überspringen
			}
		}
		return t;
	}

	/** Lesbare Kurzfassung für das Run-Detail, z. B. „Demons 0:31 · ✗ 3“. */
	public String summary(java.util.function.LongFunction<String> time) {
		StringBuilder b = new StringBuilder();
		for (Event e : events) {
			if (e.type == Type.WRONG_HIT) continue;
			if (!b.isEmpty()) b.append("  ·  ");
			b.append(e.type.label).append(' ').append(time.apply(e.atMs));
		}
		int wrong = count(Type.WRONG_HIT);
		if (wrong > 0) b.append(b.isEmpty() ? "" : "  ·  ").append("✗ ").append(wrong);
		return b.toString();
	}
}
