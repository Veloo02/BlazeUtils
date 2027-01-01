package dev.blazeutils.mc;

import com.google.common.collect.ImmutableMultimap;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import dev.blazeutils.BlazeUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Spielerköpfe mit eigener Textur: die Textur eines gesehenen Kopfes lesen (B42), die Köpfe der Pets (E19) und der Attribut-Shards (U2).
 * Daten aus NotEnoughUpdates-REPO (MIT, {@code heads-license.txt}) in {@code assets/blazeutils/}: {@code pets.json} Pet-Name → Textur-Hash,
 * {@code shards.json} Shard-ID → Textur-Hash oder Minecraft-Item (geschrieben von {@code tools/shard_heads.py}).
 */
public final class Heads {
	private static final Pattern HASH = Pattern.compile("/texture/([0-9a-f]+)");
	private static final Map<String, ItemStack> PETS = new HashMap<>();
	private static final Map<String, ResolvableProfile> PROFILES = new HashMap<>();
	private static final Map<String, Identifier> SKINS = new HashMap<>();
	private static Map<String, String> petTextures;
	private static Map<String, String> shardLooks;

	private Heads() {
	}

	/** Textur-Hash eines Kopfes, "" = kein Kopf oder keine Textur. */
	public static String texture(ItemStack stack) {
		if (stack.isEmpty() || !stack.is(Items.PLAYER_HEAD)) return "";
		ResolvableProfile profile = stack.get(DataComponents.PROFILE);
		if (profile == null) return "";
		for (Property p : profile.partialProfile().properties().get("textures")) {
			try {
				Matcher m = HASH.matcher(new String(Base64.getDecoder().decode(p.value()), StandardCharsets.UTF_8));
				if (m.find()) return m.group(1);
			} catch (IllegalArgumentException ignored) { // kein Base64
			}
		}
		return "";
	}

	/** Kopf mit dieser Textur. Das Bild lädt das Spiel selbst, wie bei jedem Kopf. */
	public static ItemStack of(String hash) {
		ItemStack stack = new ItemStack(Items.PLAYER_HEAD);
		stack.set(DataComponents.PROFILE, profile(hash));
		return stack;
	}

	private static ResolvableProfile profile(String hash) {
		String json = "{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + hash + "\"}}}";
		Property p = new Property("textures", Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8)));
		GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(hash.getBytes(StandardCharsets.UTF_8)), "",
				new PropertyMap(ImmutableMultimap.of("textures", p)));
		return ResolvableProfile.createResolved(profile);
	}

	/** U2: Textur, aus der man den Kopf selbst zeichnen kann. Null = das Spiel lädt sie noch. Einmal geladen, behält das Spiel sie bis zum Ende. */
	public static Identifier skin(String hash) {
		Identifier known = SKINS.get(hash);
		if (known == null) {
			known = Minecraft.getInstance().playerSkinRenderCache().lookup(PROFILES.computeIfAbsent(hash, Heads::profile)).getNow(Optional.empty())
					.map(PlayerSkinRenderCache.RenderInfo::playerSkin).map(s -> s.body().texturePath()).orElse(null);
			if (known != null) SKINS.put(hash, known);
		}
		return known;
	}

	/** U2: Aussehen eines Shards, Textur-Hash oder Item wie „minecraft:obsidian“. Null = der Shard ist neuer als unsere Daten. */
	public static String shardLook(String id) {
		if (shardLooks == null) shardLooks = load("shards.json");
		return shardLooks.get(id);
	}

	/** Kopf eines Pets nach seinem Namen; unbekannte Pets bekommen einen Knochen. */
	public static ItemStack pet(String name) {
		return PETS.computeIfAbsent(name, n -> {
			if (petTextures == null) petTextures = load("pets.json");
			String hash = petTextures.get(n);
			return hash == null ? new ItemStack(Items.BONE) : of(hash);
		});
	}

	private static Map<String, String> load(String file) {
		try (var in = Heads.class.getResourceAsStream("/assets/blazeutils/" + file)) {
			return new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), new TypeToken<Map<String, String>>() {
			}.getType());
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Couldn't read {}", file, e);
			return Map.of();
		}
	}
}
