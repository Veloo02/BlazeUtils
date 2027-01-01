package dev.blazeutils.core.attributes;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * U3: alle Shards und Fusion-Rezepte. Die Daten stammen von SkyShards (MIT, Copyright (c) 2026 Campion). Eine Kopie liegt in der Jar
 * ({@code fusions.txt}, geschrieben von {@code tools/fusion_data.py}), neuere Stände liest {@link #parseJson}.
 */
public final class FusionBook {
	/**
	 * @param index      Platz in {@link #shards()}
	 * @param fuseAmount so viele Stück davon verbraucht eine Fusion
	 * @param bazaarId   z. B. „SHARD_SEA_EMPEROR“ für „Loch Emperor“
	 */
	public record Shard(int index, String id, String name, int fuseAmount, String bazaarId) {
		public ShardRarity rarity() {
			return ShardRarity.ofId(id);
		}

		/** Öffnet die Bazaar-Seite dieses Shards. Der Name kommt aus dem Netz, deshalb nur harmlose Zeichen. */
		public String bazaarCommand() {
			return "/bz " + name.replaceAll("[^A-Za-z0-9 '.-]", "") + " Shard";
		}
	}

	/**
	 * Von jeder Zutat braucht eine Fusion {@link Shard#fuseAmount()} Stück, auch wenn beide Zutaten gleich sind.
	 *
	 * @param amount so viele Shards kommen heraus
	 */
	public record Recipe(Shard first, Shard second, int amount) {
	}

	private final Map<String, Shard> byId = new LinkedHashMap<>();
	private final List<Shard> shards = new ArrayList<>();
	private final List<List<Recipe>> recipes = new ArrayList<>();
	private int recipeCount;

	private FusionBook() {
	}

	public List<Shard> shards() {
		return shards;
	}

	/** @return null = unbekannte ID */
	public Shard shard(String id) {
		return byId.get(id);
	}

	/** Alle Wege zu diesem Shard, leer = nicht fusionierbar. */
	public List<Recipe> recipes(Shard result) {
		return recipes.get(result.index);
	}

	/** @return null = aus diesen beiden wird er nicht (mehr) */
	Recipe recipe(Shard result, String first, String second) {
		for (Recipe r : recipes(result)) {
			String a = r.first.id, b = r.second.id;
			if (a.equals(first) && b.equals(second) || a.equals(second) && b.equals(first)) return r;
		}
		return null;
	}

	public int recipeCount() {
		return recipeCount;
	}

	/** Prüfung für heruntergeladene Rezepte: Shards kommen nur dazu, und Rezepte fallen höchstens einzeln weg. Sonst ist die Datei kaputt. */
	public boolean canReplace(FusionBook old) {
		return shards.size() >= old.shards.size() && recipeCount >= old.recipeCount * 9 / 10;
	}

	private void addShard(String id, int fuseAmount, String bazaarId, String name) {
		if (fuseAmount < 1 || name == null || bazaarId == null) throw new IllegalArgumentException("odd shard " + id);
		Shard s = new Shard(shards.size(), id, name, fuseAmount, bazaarId);
		if (byId.putIfAbsent(id, s) != null) throw new IllegalArgumentException("shard twice: " + id);
		shards.add(s);
		recipes.add(new ArrayList<>());
	}

	private void addRecipe(String result, int amount, String first, String second) {
		if (amount < 1) throw new IllegalArgumentException("odd amount for " + result);
		recipes.get(known(result).index).add(new Recipe(known(first), known(second), amount));
		recipeCount++;
	}

	private Shard known(String id) {
		Shard s = byId.get(id);
		if (s == null) throw new IllegalArgumentException("unknown shard " + id);
		return s;
	}

	/**
	 * Kopie aus der Jar: zuerst die Shards („L42 5 SHARD_MOLTHORN Molthorn“), dann die Rezepte
	 * („L36 1 L4 + L33-35“ = L4 mit jedem von L33 bis L35 gibt 1× L36).
	 *
	 * @throws IllegalArgumentException wenn etwas nicht stimmen kann
	 */
	public static FusionBook parseText(List<String> lines) {
		FusionBook book = new FusionBook();
		for (String line : lines) {
			if (line.isBlank() || line.startsWith("#")) continue;
			String[] p = line.split(" ", 4);
			if (p[2].startsWith("SHARD_")) {
				book.addShard(p[0], Integer.parseInt(p[1]), p[2], p[3]);
				continue;
			}
			String[] sides = line.split(" ", 3)[2].split(" \\+ ");
			List<String> right = ids(sides[1]);
			for (String a : ids(sides[0])) for (String b : right) book.addRecipe(p[0], Integer.parseInt(p[1]), a, b);
		}
		return book;
	}

	/** „U1-3 U7“ → U1, U2, U3, U7 */
	private static List<String> ids(String ranges) {
		List<String> out = new ArrayList<>();
		for (String r : ranges.split(" ")) {
			int dash = r.indexOf('-');
			if (dash < 0) out.add(r);
			else IntStream.rangeClosed(Integer.parseInt(r.substring(1, dash)), Integer.parseInt(r.substring(dash + 1)))
					.forEach(i -> out.add(r.charAt(0) + String.valueOf(i)));
		}
		return out;
	}

	private record JsonShard(String name, int fuse_amount, String internal_id) {
	}

	/** @param recipes Ergebnis → Ergebnismenge → Paare von Zutaten */
	private record Json(Map<String, JsonShard> shards, Map<String, Map<Integer, String[][]>> recipes) {
	}

	/**
	 * {@code fusion-data.json} von SkyShards.
	 *
	 * @throws IllegalArgumentException wenn etwas nicht stimmen kann
	 */
	public static FusionBook parseJson(String json) {
		FusionBook book = new FusionBook();
		try {
			Json data = new Gson().fromJson(json, Json.class);
			data.shards.forEach((id, s) -> book.addShard(id, s.fuse_amount, s.internal_id, s.name));
			data.recipes.forEach((result, byAmount) -> byAmount.forEach((amount, pairs) -> {
				for (String[] pair : pairs) book.addRecipe(result, amount, pair[0], pair[1]);
			}));
		} catch (JsonParseException | NullPointerException | ArrayIndexOutOfBoundsException e) {
			throw new IllegalArgumentException("fusion data is not readable", e);
		}
		return book;
	}
}
