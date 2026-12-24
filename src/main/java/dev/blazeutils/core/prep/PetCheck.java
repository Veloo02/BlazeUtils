package dev.blazeutils.core.prep;

import dev.blazeutils.core.text.Text;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * E8/E19: aktives Pet aus dem Chat (S47): „Autopet equipped your [Lvl 100] Subzero Wisp! VIEW RULE“,
 * „You summoned your Phoenix!“, „You despawned your Phoenix!“ und aus dem Pet-Block der Tab-Liste (❓ noch ohne Dump).
 * E8 warnt, wenn beim Quest-Start ein anderes als das Wunsch-Pet aktiv ist. Nur Anzeige.
 */
public final class PetCheck {
	private static final Pattern SUMMON = Pattern.compile("^You summoned your (?:\\[Lvl (?<level>\\d+)] )?(?<name>.+?)!$");
	private static final Pattern DESPAWN = Pattern.compile("^You despawned your (.+?)!$");
	private static final Pattern AUTOPET = Pattern.compile("^Autopet equipped your (?:\\[Lvl (?<level>\\d+)] )?(?<name>.+?)!(?: VIEW RULE)?$");
	private static final Pattern LEVEL_UP = Pattern.compile("^Your (?<name>.+?) leveled up to level (?<level>\\d+)!$");
	/** „[Lvl 100] Subzero Wisp ✦“, bei Pets über dem Maximum mit „[23✦]“ dahinter. */
	private static final Pattern TAB_PET = Pattern.compile("^\\[Lvl (?<level>\\d+)](?: \\[[^]]*])? (?<name>.+)$");
	private static final Pattern TAB_XP = Pattern.compile("\\((\\d+(?:\\.\\d+)?) ?%\\)");
	private static final Pattern SKIN = Pattern.compile("\\s*✦$");
	/** Die Tab-Liste hinkt dem Chat ein paar Sekunden hinterher. */
	private static final long TAB_LAG_MS = 5_000;

	/**
	 * @param name   Anzeigename ohne Skin-Stern
	 * @param level  -1 = unbekannt
	 * @param rarity Farbcode der Seltenheit („6“ = Legendary), leer = unbekannt
	 */
	public record Pet(String name, int level, String rarity) {
		public static final Pet NONE = new Pet("", -1, "");

		/** Golden, Jade und Rose Dragon gehen bis 200, alle anderen Pets bis 100. */
		private int maxLevel() {
			return name.endsWith("Dragon") && !name.startsWith("Ender") ? 200 : 100;
		}

		public boolean isMax() {
			return level >= maxLevel();
		}

		/** Weg bis zum höchsten Level 0..1, {@code xp} = Anteil bis zum nächsten Level. */
		public double toMax(double xp) {
			return level < 0 ? 0 : Math.min(1, (level + xp) / maxLevel());
		}
	}

	private Pet pet = Pet.NONE;
	private boolean known;
	private long since = -1;
	private long chatAt = Long.MIN_VALUE / 2;
	/** Anteil bis zum nächsten Level 0..1, -1 = unbekannt. */
	private double progress = -1;
	/** Zuletzt gesehene Pets, für Zeilen ohne Level („You summoned your …“). */
	private final Map<String, Pet> seen = new HashMap<>();

	/** Könnte diese bereinigte Zeile das Pet betreffen? Spart das Umrechnen der Farben für alle anderen. */
	public static boolean isPetLine(String cleaned) {
		return cleaned.startsWith("Autopet equipped your ") || cleaned.startsWith("You summoned your ")
				|| cleaned.startsWith("You despawned your ") || LEVEL_UP.matcher(cleaned).matches();
	}

	/** Chatzeile ohne §-Codes auswerten; true, wenn sie ein Pet-Wechsel war. */
	public boolean onChat(String cleaned) {
		return onChat(cleaned, 0);
	}

	/** Chatzeile auswerten ({@code raw} darf §-Codes haben, daraus kommt die Seltenheit); true, wenn sie ein Pet-Wechsel war. */
	public boolean onChat(String raw, long now) {
		if (raw == null) return false;
		String t = Text.clean(raw);
		Matcher m;
		if ((m = SUMMON.matcher(t)).find() || (m = AUTOPET.matcher(t)).find()) {
			chatAt = now;
			set(read(m, raw), now);
			return true;
		}
		if (DESPAWN.matcher(t).find()) {
			chatAt = now;
			set(Pet.NONE, now);
			return true;
		}
		if ((m = LEVEL_UP.matcher(t)).find() && !pet.name.isEmpty() && pet.name.equals(m.group("name"))) {
			pet = new Pet(pet.name, Integer.parseInt(m.group("level")), pet.rarity);
			seen.put(pet.name, pet);
			progress = -1;
		}
		return false;
	}

	/** Pet-Block der Tab-Liste: alle Zeilen von oben nach unten, mit §-Codes. */
	public void onTab(List<String> raw, long now) {
		for (int i = 0; i + 1 < raw.size(); i++) {
			if (!Text.clean(raw.get(i)).equals("Pet:")) continue;
			String line = Text.clean(raw.get(i + 1));
			Matcher m = TAB_PET.matcher(line);
			Pet p = m.matches() ? read(m, raw.get(i + 1)) : line.equals("No pet selected") ? Pet.NONE : null;
			if (p == null) return;
			if (!p.name.equals(pet.name) && now - chatAt < TAB_LAG_MS) return;
			set(p, now);
			Matcher xp = TAB_XP.matcher(i + 2 < raw.size() ? Text.clean(raw.get(i + 2)) : "");
			progress = !p.name.isEmpty() && xp.find() ? Math.min(1, Double.parseDouble(xp.group(1)) / 100) : -1;
			return;
		}
	}

	private Pet read(Matcher m, String raw) {
		String name = SKIN.matcher(m.group("name")).replaceAll("").strip();
		Pet before = seen.getOrDefault(name, Pet.NONE);
		String rarity = colorBefore(raw, name);
		Pet p = new Pet(name, m.group("level") == null ? before.level : Integer.parseInt(m.group("level")),
				rarity.isEmpty() ? before.rarity : rarity);
		seen.put(name, p);
		return p;
	}

	/** Letzter Farbcode vor dem Namen: „§7[Lvl 100] §6Subzero Wisp“ → „6“. */
	private static String colorBefore(String raw, String name) {
		for (int i = raw.indexOf(name) - 2; i >= 0; i--) {
			if (raw.charAt(i) == '§' && "0123456789abcdef".indexOf(raw.charAt(i + 1)) >= 0) return raw.substring(i + 1, i + 2);
		}
		return "";
	}

	private void set(Pet p, long now) {
		if (!known || !p.name.equals(pet.name)) {
			since = now;
			progress = -1;
		}
		pet = p;
		known = true;
	}

	/** Letzten Stand nach einem Neustart übernehmen. Zählt nicht als gesehen, E8 warnt damit also nicht. */
	public void restore(Pet p) {
		if (known || p.name.isEmpty()) return;
		pet = p;
		seen.put(p.name, p);
	}

	public boolean known() {
		return known;
	}

	/** Aktives Pet („“ = keins), nur gültig wenn {@link #known()}. */
	public String active() {
		return pet.name;
	}

	/** Aktives Pet mit Level und Seltenheit; vor dem ersten Signal das vom letzten Mal, sonst {@link Pet#NONE}. */
	public Pet pet() {
		return pet;
	}

	/** Zeitpunkt des letzten Wechsels, -1 = seit dem Start noch keiner. */
	public long since() {
		return since;
	}

	/** Anteil bis zum nächsten Level 0..1, -1 = unbekannt. */
	public double progress() {
		return progress;
	}

	/** Hinweistext, wenn das Wunsch-Pet (Teil des Namens, Groß/Klein egal) nicht aktiv ist; sonst leer. */
	public Optional<String> warning(String wish) {
		if (!known || wish == null || wish.isBlank()) return Optional.empty();
		String w = wish.strip().toLowerCase(Locale.ROOT), active = pet.name;
		if (active.toLowerCase(Locale.ROOT).contains(w)) return Optional.empty();
		return Optional.of(active.isEmpty() ? "No pet active – summon " + wish.strip() + "?" : active + " active – " + wish.strip() + " forgotten?");
	}
}
