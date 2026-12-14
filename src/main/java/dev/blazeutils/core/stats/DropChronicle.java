package dev.blazeutils.core.stats;

import dev.blazeutils.core.loot.DropTable;

import java.util.ArrayList;
import java.util.List;

/** D8: Zeitstrahl aller seltenen Drops mit „Bosse seit dem letzten“. */
public final class DropChronicle {
	/** Ab dieser T4-Chance (Prozent) gilt ein Drop als selten. */
	public static final double RARE_AT_OR_BELOW = 1.0;

	public record Entry(long dateMillis, String tier, String item, int bossNumber, int bossesSincePrevious) {
	}

	private DropChronicle() {
	}

	/** Neueste zuerst. bossNumber zählt nur Kills (1 = erster gespeicherter Kill). */
	public static List<Entry> of(List<RunFacts> runs) {
		List<Entry> out = new ArrayList<>();
		int kills = 0, lastAt = 0;
		for (RunFacts r : runs) {
			if (r.killed()) kills++;
			for (String d : r.drops()) {
				String name = RunFacts.itemName(d);
				var drop = DropTable.find(name);
				if (drop.isEmpty() || drop.get().chancePercentT4() <= 0 || drop.get().chancePercentT4() > RARE_AT_OR_BELOW) continue;
				out.add(new Entry(r.dateMillis(), r.tier(), drop.get().name(), kills, kills - lastAt));
				lastAt = kills;
			}
		}
		java.util.Collections.reverse(out);
		return out;
	}
}
