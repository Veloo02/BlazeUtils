package dev.blazeutils.core.loot;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** D15: Shards aus Drop-Texten („2x Inferno Demonlord Shard“) zählen. */
public final class Shards {
	public static final List<String> NAMES = List.of("Inferno Demonlord Shard", "Paragon Shard");

	private Shards() {
	}

	/** Menge je Shard (immer alle Namen, auch 0). */
	public static Map<String, Integer> count(Iterable<String> drops) {
		Map<String, Integer> out = new LinkedHashMap<>();
		for (String n : NAMES) out.put(n, 0);
		for (String d : drops) {
			int amount = 1;
			String name = d;
			int i = d.indexOf("x ");
			if (i > 0 && d.substring(0, i).chars().allMatch(Character::isDigit)) {
				amount = Integer.parseInt(d.substring(0, i));
				name = d.substring(i + 2);
			}
			if (out.containsKey(name)) out.merge(name, amount, Integer::sum);
		}
		return out;
	}
}
