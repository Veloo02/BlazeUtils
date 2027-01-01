package dev.blazeutils.core.attributes;

/** U2: Seltenheit eines Shards. Sie bestimmt, wie viele Shards ein Attribut je Level braucht. */
public enum ShardRarity {
	COMMON(1, 3, 5, 6, 7, 8, 10, 14, 18, 24),
	UNCOMMON(1, 2, 3, 4, 5, 6, 7, 8, 12, 16),
	RARE(1, 2, 3, 3, 4, 4, 5, 6, 8, 12),
	EPIC(1, 1, 2, 2, 3, 3, 4, 4, 5, 7),
	LEGENDARY(1, 1, 1, 2, 2, 2, 3, 3, 4, 5);

	public static final int MAX_LEVEL = 10;
	private final int[] perLevel;

	ShardRarity(int... perLevel) {
		this.perLevel = perLevel;
	}

	/** So viele Shards kostet der Weg von diesem Level bis Level 10. */
	public int toMax(int level) {
		int sum = 0;
		for (int i = Math.max(0, level); i < MAX_LEVEL; i++) sum += perLevel[i];
		return sum;
	}

	/** Seltenheit aus einer Shard-ID wie „C1“, null = unbekannter Buchstabe. */
	public static ShardRarity ofId(String id) {
		for (ShardRarity r : values()) if (!id.isEmpty() && id.charAt(0) == r.name().charAt(0)) return r;
		return null;
	}
}
