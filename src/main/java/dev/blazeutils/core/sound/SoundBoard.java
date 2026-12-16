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
		WARN("warn", "Warning"),
		INFO("info", "Hint"),
		RARE("rare", "Rare drop / goal"),
		TICK("tick", "Countdown tick"),
		ATTUNEMENT("attunement", "Attunement change");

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
			new Sound(OFF, "Off"),
			new Sound("minecraft:block.note_block.pling", "Pling"),
			new Sound("minecraft:block.note_block.bass", "Bass"),
			new Sound("minecraft:block.note_block.chime", "Chime"),
			new Sound("minecraft:block.note_block.bell", "Bell"),
			new Sound("minecraft:block.note_block.xylophone", "Xylophone"),
			new Sound("minecraft:block.note_block.iron_xylophone", "Vibraphone"),
			new Sound("minecraft:block.note_block.harp", "Harp"),
			new Sound("minecraft:block.note_block.flute", "Flute"),
			new Sound("minecraft:block.note_block.guitar", "Guitar"),
			new Sound("minecraft:block.note_block.banjo", "Banjo"),
			new Sound("minecraft:block.note_block.bit", "8-Bit"),
			new Sound("minecraft:block.note_block.cow_bell", "Cow bell"),
			new Sound("minecraft:block.note_block.didgeridoo", "Didgeridoo"),
			new Sound("minecraft:block.note_block.hat", "Hi-Hat"),
			new Sound("minecraft:block.note_block.snare", "Snare"),
			new Sound("minecraft:block.amethyst_block.chime", "Amethyst"),
			new Sound("minecraft:block.bell.use", "Village bell"),
			new Sound("minecraft:entity.experience_orb.pickup", "XP orb"),
			new Sound("minecraft:entity.player.levelup", "Level-Up"),
			new Sound("minecraft:ui.toast.challenge_complete", "Achievement"),
			new Sound("minecraft:ui.button.click", "Click"),
			new Sound("minecraft:block.anvil.land", "Anvil"),
			new Sound("minecraft:block.beacon.activate", "Beacon"),
			new Sound("minecraft:item.totem.use", "Totem"),
			new Sound("minecraft:entity.firework_rocket.twinkle", "Firework"),
			new Sound("minecraft:entity.blaze.ambient", "Blaze"),
			new Sound("minecraft:entity.villager.no", "Villager \"Hmm\" (no)"),
			new Sound("minecraft:entity.villager.yes", "Villager \"Hmm\" (yes)"),
			new Sound("minecraft:entity.chicken.egg", "Chicken lays egg"),
			new Sound("minecraft:entity.goat.screaming.ambient", "Screaming goat"),
			new Sound("minecraft:entity.ghast.scream", "Ghast scream"),
			new Sound("minecraft:entity.player.burp", "Burp"),
			new Sound("minecraft:entity.panda.sneeze", "Panda sneeze"),
			new Sound("minecraft:entity.frog.ambient", "Frog"),
			new Sound("minecraft:entity.parrot.ambient", "Parrot"),
			new Sound("minecraft:entity.sniffer.happy", "Happy sniffer"),
			new Sound("minecraft:entity.allay.ambient_without_item", "Allay"),
			new Sound("minecraft:entity.witch.celebrate", "Witch laugh"),
			new Sound("minecraft:entity.donkey.angry", "Angry donkey"),
			new Sound("minecraft:entity.slime.squish", "Slime"),
			new Sound("minecraft:entity.puffer_fish.blow_up", "Pufferfish"),
			new Sound("minecraft:entity.llama.spit", "Llama spit"),
			new Sound("minecraft:entity.fox.screech", "Fox screech"),
			new Sound("minecraft:entity.creeper.primed", "Creeper hiss"),
			new Sound("minecraft:entity.enderman.teleport", "Enderman"),
			new Sound("minecraft:entity.ender_dragon.growl", "Dragon"),
			new Sound("minecraft:entity.warden.sonic_boom", "Warden boom"));

	public static final float[] PITCHES = {0.5f, 0.6f, 0.7f, 0.8f, 0.9f, 1.0f, 1.2f, 1.4f, 1.6f, 1.8f, 2.0f};
	public static final float[] VOLUMES = {0.25f, 0.5f, 0.75f, 1.0f, 1.5f, 2.0f, 3.0f};
	/** Gesamtlautstärke im Menü (bis 500 %). */
	public static final float[] MASTER_VOLUMES = {0.25f, 0.5f, 0.75f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f, 4.0f, 5.0f};
	/** Höchstens so viele gleichzeitige Kopien eines Tons. */
	public static final int MAX_STACK = 8;

	/** Einstellung eines Ereignisses in einer Vorlage. */
	public record Setting(String id, float pitch, float volume) {
	}

	public static final Map<String, Map<Event, Setting>> PRESETS = new LinkedHashMap<>();

	static {
		preset("Standard",
				s("block.note_block.bass", 0.8f, 1f), s("block.note_block.pling", 1.6f, 1f), s("ui.toast.challenge_complete", 1f, 1f),
				s("block.note_block.hat", 1f, 1f), s("block.note_block.chime", 1f, 1f));
		preset("Subtle",
				s("block.note_block.bell", 0.7f, 0.5f), s("block.note_block.xylophone", 1.4f, 0.5f), s("entity.player.levelup", 1.2f, 0.5f),
				s("block.note_block.hat", 1f, 0.25f), s("block.amethyst_block.chime", 1f, 0.5f));
		preset("Arcade",
				s("block.note_block.bit", 0.6f, 1f), s("entity.experience_orb.pickup", 1.2f, 1f), s("entity.player.levelup", 1f, 1f),
				s("block.note_block.bit", 2f, 0.75f), s("block.note_block.bit", 1f, 1f));
		preset("Funny",
				s("entity.villager.no", 1f, 1f), s("entity.chicken.egg", 1f, 1f), s("entity.goat.screaming.ambient", 1f, 1f),
				s("entity.slime.squish", 1.4f, 0.75f), s("entity.frog.ambient", 1.2f, 1f));
		preset("Chaos",
				s("entity.ghast.scream", 1f, 0.75f), s("entity.player.burp", 1f, 1f), s("entity.witch.celebrate", 1f, 1f),
				s("entity.puffer_fish.blow_up", 1.6f, 0.75f), s("entity.panda.sneeze", 1f, 1f));
		preset("Farm",
				s("entity.donkey.angry", 1f, 0.75f), s("entity.parrot.ambient", 1.2f, 1f), s("entity.sniffer.happy", 1f, 1f),
				s("block.note_block.cow_bell", 1.4f, 0.5f), s("entity.allay.ambient_without_item", 1f, 1f));
		preset("Epic",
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
		return "custom: " + normalize(id).replace("minecraft:", "");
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

	public static float stepMasterVolume(float current, int dir) {
		return stepIn(MASTER_VOLUMES, current, dir);
	}

	/**
	 * Minecraft spielt einen Ton höchstens mit Lautstärke 1.0. Lauter geht nur, indem man ihn mehrfach
	 * gleichzeitig abspielt: liefert die Lautstärke je Kopie (Länge = Anzahl Kopien, max. {@link #MAX_STACK}).
	 */
	public static float[] stack(float total) {
		if (!(total > 0)) return new float[0];
		int n = Math.min(MAX_STACK, (int) Math.ceil(total - 1e-4));
		float[] out = new float[n];
		java.util.Arrays.fill(out, Math.min(1f, total / n));
		return out;
	}

	private static float stepIn(float[] steps, float current, int dir) {
		int best = 0;
		for (int i = 1; i < steps.length; i++) if (Math.abs(steps[i] - current) < Math.abs(steps[best] - current)) best = i;
		return steps[Math.floorMod(best + dir, steps.length)];
	}
}
