package dev.blazeutils.core.attributes;

/**
 * U2: ein Attribut, so wie es zuletzt im „Attribute Menu“ stand.
 *
 * @param id      ID des Shards, Seltenheit und Nummer: „C1“
 * @param shard   Name des Shards ohne das Wort „Shard“
 * @param name    Name des Attributs ohne Level
 * @param level   0 = gesperrt
 * @param missing so viele Shards fehlen bis Level 10, 0 = fertig
 * @param seenAt  wann es gelesen wurde (ms)
 */
public record Attribute(String id, String shard, String name, int level, int missing, long seenAt) {
	public boolean maxed() {
		return missing == 0;
	}

	public boolean locked() {
		return level == 0;
	}

	public ShardRarity rarity() {
		return ShardRarity.ofId(id);
	}
}
