package dev.blazeutils.core.prep;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * B42: Restzeit der Flare. Hypixel zeigt keine Uhr; gezählt wird ab dem Moment, in dem die Flare auftaucht (3 min laut Item).
 * Quellen: der sichtbare Rüstungsständer der Flare und zwei Chatzeilen (S51). Fremde Flares in Reichweite zählen mit,
 * weil ihr Buff für alle in 40 Blöcken gilt; bei mehreren wirkt nur die stärkste.
 */
public final class FlareTimer {
	public static final long DURATION_MS = 180_000;
	/** Reichweite des Buffs in Blöcken. */
	public static final double RANGE = 40;
	/** So lange bleibt „expired“ bzw. „too far away“ stehen. */
	static final long END_NOTE_MS = 8_000;
	/** Rüstungsständer und Chatzeile derselben Flare kommen nicht im selben Moment. */
	private static final long SAME_FLARE_MS = 3_000;
	/** Verschwindet die Flare so kurz vor dem Ende, ist sie abgelaufen (sonst ersetzt oder außer Sicht). */
	private static final long NEAR_END_MS = 3_000;
	/** Steht der Rüstungsständer so lange nach dem Ende noch da, ist er übrig geblieben und zählt nicht mehr. */
	static final long LEFTOVER_MS = 30_000;
	private static final Pattern REPLACED = Pattern.compile("^Your previous (Warning|Alert|SOS) Flare was removed!$");
	private static final String TOO_FAR = "Your flare disappeared because you were too far away!";

	/** Reihenfolge = Stärke. Texturen: Kopf des Rüstungsständers. */
	public enum Type {
		WARNING("Warning Flare", "22e2bf6c1ec330247927ba63479e5872ac66b06903c86c82b52dac9f1c971458"),
		ALERT("Alert Flare", "9d2bf9864720d87fd06b84efa80b795c48ed539b16523c3b1f1990b40c003f6b"),
		SOS("SOS Flare", "c0062cc98ebda72a6a4b89783adcef2815b483a01d73ea87b3df76072a89d13b");

		public final String label;
		public final String texture;

		Type(String label, String texture) {
			this.label = label;
			this.texture = texture;
		}

		/** @return Flare-Typ zu einer Kopf-Textur oder null */
		public static Type byTexture(String hash) {
			for (Type t : values()) if (t.texture.equals(hash)) return t;
			return null;
		}
	}

	public enum State { RUNNING, OUT_OF_RANGE, EXPIRED, TOO_FAR }

	/**
	 * @param leftMs   Restzeit, 0 nach dem Ende
	 * @param distance Entfernung in Blöcken, -1 = Flare gerade nicht zu sehen
	 */
	public record View(Type type, long leftMs, double distance, State state) {
		/** Rest als Anteil 0..1. */
		public double fraction() {
			return Math.min(1, leftMs / (double) DURATION_MS);
		}

		public boolean ended() {
			return state == State.EXPIRED || state == State.TOO_FAR;
		}
	}

	private static final class Flare {
		final Type type;
		final long endsAt;
		double distance = -1;
		boolean visible;
		boolean before;

		Flare(Type type, long endsAt) {
			this.type = type;
			this.endsAt = endsAt;
		}
	}

	private final Map<Integer, Flare> flares = new HashMap<>();
	/** Eigene Flare laut Chat, solange kein Rüstungsständer dazu gesehen wurde. */
	private Flare fromChat;
	private Type endedType;
	private State endedState;
	private long endedAt = Long.MIN_VALUE / 2;

	/** Vor jedem Scan: alles gilt als nicht gesehen. */
	public void beginScan() {
		for (Flare f : flares.values()) {
			f.before = f.visible;
			f.visible = false;
		}
	}

	/** Sichtbare Flare. {@code ageMs} = wie lange der Client den Rüstungsständer schon kennt. */
	public void onSeen(int entityId, Type type, long ageMs, double distance, long now) {
		Flare f = flares.get(entityId);
		if (f == null || f.type != type) {
			f = new Flare(type, now - ageMs + DURATION_MS);
			flares.put(entityId, f);
			if (sameAsChat(f)) fromChat = null;
		}
		f.visible = true;
		f.distance = distance;
	}

	private boolean sameAsChat(Flare f) {
		return fromChat != null && fromChat.type == f.type && Math.abs(fromChat.endsAt - f.endsAt) <= SAME_FLARE_MS;
	}

	/** Nach jedem Scan: Verschwundene auswerten und Abgelaufene vergessen. */
	public void endScan(long now) {
		flares.values().removeIf(f -> {
			if (f.visible) return false;
			if (f.before && now >= f.endsAt - NEAR_END_MS) {
				ended(f.type, State.EXPIRED, now);
				return true;
			}
			return now >= f.endsAt;
		});
		if (fromChat != null && now >= fromChat.endsAt) {
			ended(fromChat.type, State.EXPIRED, now);
			fromChat = null;
		}
	}

	/** Chatzeile ohne §-Codes; true, wenn sie zur Flare gehört. */
	public boolean onChat(String text, long now) {
		Matcher m = REPLACED.matcher(text);
		if (m.matches()) {
			// Die Zeile kommt beim Aufstellen einer neuen Flare
			Flare own = new Flare(Type.valueOf(m.group(1).toUpperCase(Locale.ROOT)), now + DURATION_MS);
			fromChat = own;
			for (Flare f : flares.values()) if (f.visible && sameAsChat(f)) own = null;
			fromChat = own;
			return true;
		}
		if (text.equals(TOO_FAR)) {
			Flare own = best(now);
			ended(own != null ? own.type : Type.SOS, State.TOO_FAR, now);
			fromChat = null;
			flares.clear();
			return true;
		}
		return false;
	}

	private void ended(Type type, State state, long at) {
		endedType = type;
		endedState = state;
		endedAt = at;
	}

	/** Stärkste Flare in Reichweite, sonst die aus dem Chat, sonst die nächste sichtbare. */
	private Flare best(long now) {
		Flare in = null, out = null;
		for (Flare f : flares.values()) {
			if (!f.visible || now >= f.endsAt + LEFTOVER_MS) continue;
			if (f.distance <= RANGE) {
				if (in == null || f.type.compareTo(in.type) > 0 || (f.type == in.type && f.endsAt > in.endsAt)) in = f;
			} else if (out == null || f.distance < out.distance) out = f;
		}
		return in != null ? in : fromChat != null ? fromChat : out;
	}

	/** Was gerade anzuzeigen ist; null = keine Flare. */
	public View view(long now) {
		Flare f = best(now);
		if (f != null) return new View(f.type, Math.max(0, f.endsAt - now), f.distance, f.distance > RANGE ? State.OUT_OF_RANGE : State.RUNNING);
		return now - endedAt < END_NOTE_MS ? new View(endedType, 0, -1, endedState) : null;
	}

	/** Anderer Server oder SkyBlock verlassen. */
	public void clear() {
		flares.clear();
		fromChat = null;
		endedAt = Long.MIN_VALUE / 2;
	}
}
