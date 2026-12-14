package dev.blazeutils.core.sound;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Töne pro Ereignis frei wählbar: Auswahlliste bekannter Minecraft-Töne, Tonhöhe, Lautstärke und fertige Vorlagen.
 * Alles nur lokal abgespielt. Die Ton-IDs sind gegen MC 26.2 ({@code SoundEvents}) geprüft.
 */
public final class SoundBoard {
	private SoundBoard() {
	}

	/** Ereignisse, für die der Mod einen Ton spielt (Schlüssel wie in {@code config.soundIds}). */
	public enum Event {
		WARN("warn", "Warnung"),
		INFO("info", "Hinweis"),
		RARE("rare", "Seltener Drop / Ziel"),
		TICK("tick", "Countdown-Ticken"),
		ATTUNEMENT("attunement", "Attunement-Wechsel");

		public final String key;
		public final String label;

		Event(String key, String label) {
			this.key = key;
			this.label = label;
		}
	}

	public record Sound(String id, String name) {
	}

	/** Leere ID = Ton aus. */
	public static final String OFF = "";

	public static final List<Sound> CATALOG = List.of(
			new Sound(OFF, "Aus"),
			new Sound("minecraft:block.note_block.pling", "Pling"),
			new Sound("minecraft:block.note_block.bass", "Bass"),
			new Sound("minecraft:block.note_block.chime", "Glockenspiel"),
			new Sound("minecraft:block.note_block.bell", "Glocke"),
			new Sound("minecraft:block.note_block.xylophone", "Xylophon"),
			new Sound("minecraft:block.note_block.iron_xylophone", "Vibraphon"),
			new Sound("minecraft:block.note_block.harp", "Harfe"),
			new Sound("minecraft:block.note_block.flute", "Flöte"),
			new Sound("minecraft:block.note_block.guitar", "Gitarre"),
			new Sound("minecraft:block.note_block.banjo", "Banjo"),
			new Sound("minecraft:block.note_block.bit", "8-Bit"),
			new Sound("minecraft:block.note_block.cow_bell", "Kuhglocke"),
			new Sound("minecraft:block.note_block.didgeridoo", "Didgeridoo"),
			new Sound("minecraft:block.note_block.hat", "Hi-Hat"),
			new Sound("minecraft:block.note_block.snare", "Snare"),
			new Sound("minecraft:block.amethyst_block.chime", "Amethyst"),
			new Sound("minecraft:block.bell.use", "Dorfglocke"),
			new Sound("minecraft:entity.experience_orb.pickup", "XP-Kugel"),
			new Sound("minecraft:entity.player.levelup", "Level-Up"),
			new Sound("minecraft:ui.toast.challenge_complete", "Erfolg"),
			new Sound("minecraft:ui.button.click", "Klick"),
			new Sound("minecraft:block.anvil.land", "Amboss"),
			new Sound("minecraft:block.beacon.activate", "Leuchtfeuer"),
			new Sound("minecraft:item.totem.use", "Totem"),
			new Sound("minecraft:entity.firework_rocket.twinkle", "Feuerwerk"),
			new Sound("minecraft:entity.blaze.ambient", "Blaze"),
			new Sound("minecraft:entity.villager.no", "Villager „Hmm“ (nein)"),
			new Sound("minecraft:entity.villager.yes", "Villager „Hmm“ (ja)"),
			new Sound("minecraft:entity.chicken.egg", "Huhn legt Ei"),
			new Sound("minecraft:entity.goat.screaming.ambient", "Schreiende Ziege"),
			new Sound("minecraft:entity.ghast.scream", "Ghast-Schrei"),
			new Sound("minecraft:entity.player.burp", "Rülpser"),
			new Sound("minecraft:entity.panda.sneeze", "Panda niest"),
			new Sound("minecraft:entity.frog.ambient", "Frosch"),
			new Sound("minecraft:entity.parrot.ambient", "Papagei"),
			new Sound("minecraft:entity.sniffer.happy", "Sniffer freut sich"),
			new Sound("minecraft:entity.allay.ambient_without_item", "Allay"),
			new Sound("minecraft:entity.witch.celebrate", "Hexe lacht"),
			new Sound("minecraft:entity.donkey.angry", "Wütender Esel"),
			new Sound("minecraft:entity.slime.squish", "Schleim"),
			new Sound("minecraft:entity.puffer_fish.blow_up", "Kugelfisch"),
			new Sound("minecraft:entity.llama.spit", "Lama spuckt"),
			new Sound("minecraft:entity.fox.screech", "Fuchs kreischt"),
			new Sound("minecraft:entity.creeper.primed", "Creeper zischt"),
			new Sound("minecraft:entity.enderman.teleport", "Enderman"),
			new Sound("minecraft:entity.ender_dragon.growl", "Drache"),
			new Sound("minecraft:entity.warden.sonic_boom", "Warden-Knall"));

	public static final float[] PITCHES = {0.5f, 0.6f, 0.7f, 0.8f, 0.9f, 1.0f, 1.2f, 1.4f, 1.6f, 1.8f, 2.0f};
	public static final float[] VOLUMES = {0.25f, 0.5f, 0.75f, 1.0f};

	/** Einstellung eines Ereignisses in einer Vorlage. */
	public record Setting(String id, float pitch, float volume) {
	}

	public static final Map<String, Map<Event, Setting>> PRESETS = new LinkedHashMap<>();

	static {
		preset("Standard",
				s("block.note_block.bass", 0.8f, 1f), s("block.note_block.pling", 1.6f, 1f), s("ui.toast.challenge_complete", 1f, 1f),
				s("block.note_block.hat", 1f, 1f), s("block.note_block.chime", 1f, 1f));
		preset("Dezent",
				s("block.note_block.bell", 0.7f, 0.5f), s("block.note_block.xylophone", 1.4f, 0.5f), s("entity.player.levelup", 1.2f, 0.5f),
				s("block.note_block.hat", 1f, 0.25f), s("block.amethyst_block.chime", 1f, 0.5f));
		preset("Arcade",
				s("block.note_block.bit", 0.6f, 1f), s("entity.experience_orb.pickup", 1.2f, 1f), s("entity.player.levelup", 1f, 1f),
				s("block.note_block.bit", 2f, 0.75f), s("block.note_block.bit", 1f, 1f));
		preset("Lustig",
				s("entity.villager.no", 1f, 1f), s("entity.chicken.egg", 1f, 1f), s("entity.goat.screaming.ambient", 1f, 1f),
				s("entity.slime.squish", 1.4f, 0.75f), s("entity.frog.ambient", 1.2f, 1f));
		preset("Chaos",
				s("entity.ghast.scream", 1f, 0.75f), s("entity.player.burp", 1f, 1f), s("entity.witch.celebrate", 1f, 1f),
				s("entity.puffer_fish.blow_up", 1.6f, 0.75f), s("entity.panda.sneeze", 1f, 1f));
		preset("Bauernhof",
				s("entity.donkey.angry", 1f, 0.75f), s("entity.parrot.ambient", 1.2f, 1f), s("entity.sniffer.happy", 1f, 1f),
				s("block.note_block.cow_bell", 1.4f, 0.5f), s("entity.allay.ambient_without_item", 1f, 1f));
		preset("Episch",
				s("entity.ender_dragon.growl", 1.4f, 0.5f), s("block.bell.use", 1f, 1f), s("item.totem.use", 1f, 0.75f),
				s("block.note_block.snare", 1f, 0.75f), s("block.beacon.activate", 1.6f, 0.75f));
	}

	private static Setting s(String id, float pitch, float volume) {
		return new Setting("minecraft:" + id, pitch, volume);
	}

	/** Reihenfolge der Settings wie {@link Event#values()}. */
	private static void preset(String name, Setting... perEvent) {
		Map<Event, Setting> m = new LinkedHashMap<>();
		Event[] ev = Event.values();
		for (int i = 0; i < ev.length; i++) m.put(ev[i], perEvent[i]);
		PRESETS.put(name, m);
	}

	/** Vorlage übernehmen: schreibt Ton, Tonhöhe und Lautstärke aller Ereignisse. */
	public static boolean apply(String preset, Map<String, String> ids, Map<String, Float> pitch, Map<String, Float> volume) {
		Map<Event, Setting> p = PRESETS.get(preset);
		if (p == null) return false;
		for (var e : p.entrySet()) {
			ids.put(e.getKey().key, e.getValue().id());
			pitch.put(e.getKey().key, e.getValue().pitch());
			volume.put(e.getKey().key, e.getValue().volume());
		}
		return true;
	}

	/** Nächster/vorheriger Ton der Liste; eigene IDs (nicht in der Liste) springen an den Anfang. */
	public static Sound step(String currentId, int dir) {
		int i = indexOf(currentId);
		int n = CATALOG.size();
		int next = i < 0 ? (dir > 0 ? 0 : n - 1) : Math.floorMod(i + dir, n);
		return CATALOG.get(next);
	}

	public static int indexOf(String id) {
		String norm = normalize(id);
		for (int i = 0; i < CATALOG.size(); i++) if (CATALOG.get(i).id().equals(norm)) return i;
		return -1;
	}

	/** Anzeigename; eigene IDs erscheinen als „eigener: …“. */
	public static String nameOf(String id) {
		int i = indexOf(id);
		if (i >= 0) return CATALOG.get(i).name();
		return "eigener: " + normalize(id).replace("minecraft:", "");
	}

	/** „entity.cat.ambient“ → „minecraft:entity.cat.ambient“, Leerzeichen weg, klein. Null/leer = aus. */
	public static String normalize(String id) {
		if (id == null) return OFF;
		String s = id.strip().toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
		if (s.isEmpty()) return OFF;
		return s.contains(":") ? s : "minecraft:" + s;
	}

	/** Gültige Ressourcen-ID (nur Zeichen, die Minecraft erlaubt)? */
	public static boolean validId(String id) {
		String s = normalize(id);
		return s.isEmpty() || s.matches("[a-z0-9_.-]+:[a-z0-9_./-]+");
	}

	public static float stepPitch(float current, int dir) {
		return stepIn(PITCHES, current, dir);
	}

	public static float stepVolume(float current, int dir) {
		return stepIn(VOLUMES, current, dir);
	}

	private static float stepIn(float[] steps, float current, int dir) {
		int best = 0;
		for (int i = 1; i < steps.length; i++) if (Math.abs(steps[i] - current) < Math.abs(steps[best] - current)) best = i;
		return steps[Math.floorMod(best + dir, steps.length)];
	}
}
