package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * Lokale Töne für Hinweise (I2/I4). Nur auf dem eigenen Client, nichts geht an den Server.
 * Aufruf wie NoFrills (MC 26.2): {@code SimpleSoundInstance.forUI(event, pitch, volume)}.
 */
public final class Sounds {
	private Sounds() {
	}

	/** @param kind Schlüssel in {@code config.soundIds} („warn“, „info“, „rare“) */
	public static void play(String kind) {
		play(kind, Float.NaN);
	}

	/** Wie {@link #play(String)}, aber mit fester Tonhöhe (I11 Countdown-Ticken). */
	public static void play(String kind, float pitchOverride) {
		var cfg = BlazeUtils.config();
		if (cfg == null || !cfg.soundsEnabled) return;
		String id = id(cfg, kind);
		if (id == null || id.isBlank()) return;
		// O6: Untertitel, falls man ohne Ton spielt
		if (cfg.feature("O6") && !"tick".equals(kind) && !"attunement".equals(kind)) BlazeUtils.subtitle("♪ " + switch (kind) {
			case "warn" -> "Warning";
			case "rare" -> "Rare drop";
			case "info" -> "Hint";
			default -> kind;
		});
		float pitch = cfg.soundPitch.getOrDefault(kind, 1.0f);
		// Feste Tonhöhen (Ticken, Ton je Attunement) bleiben unterscheidbar, die eigene Einstellung verschiebt sie nur
		if (!Float.isNaN(pitchOverride)) pitch = pitchOverride * pitch;
		raw(id, pitch, cfg.soundVolume * cfg.soundVolumes.getOrDefault(kind, 1.0f));
	}

	/** Ton für ein Ereignis zum Anhören im Menü – auch wenn Töne gerade aus sind. */
	public static void preview(String kind) {
		var cfg = BlazeUtils.config();
		if (cfg == null) return;
		String id = id(cfg, kind);
		if (id == null || id.isBlank()) return;
		float pitch = cfg.soundPitch.getOrDefault(kind, 1.0f);
		raw(id, pitch, Math.max(0.2f, cfg.soundVolume) * cfg.soundVolumes.getOrDefault(kind, 1.0f));
	}

	/** Eingestellte Ton-ID eines Ereignisses ("" = aus). */
	public static String id(dev.blazeutils.config.BlazeConfig cfg, String kind) {
		return cfg.soundIds.getOrDefault(kind, switch (kind) {
			case "tick" -> "minecraft:block.note_block.hat";
			case "attunement" -> "minecraft:block.note_block.chime";
			default -> "";
		});
	}

	private static void raw(String id, float pitch, float volume) {
		try {
			Identifier loc = Identifier.parse(id);
			float p = Math.max(0.5f, Math.min(2.0f, pitch));
			// Über 100 %: Ton mehrfach gleichzeitig (MC begrenzt jede Kopie auf 1.0). Kategorie MASTER statt UI,
			// damit ein leiser „UI“-Regler in den MC-Optionen die Warnungen nicht schluckt.
			for (float v : dev.blazeutils.core.sound.SoundBoard.stack(volume)) {
				Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(loc, SoundSource.MASTER, v, p,
						SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
			}
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Ton {} konnte nicht gespielt werden", id, e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Couldn't play sound", e);
		}
	}
}
