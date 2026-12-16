package dev.blazeutils.core.state;

import dev.blazeutils.core.loot.DropTable;
import dev.blazeutils.core.loot.SessionLoot;
import java.util.List;
import java.util.OptionalDouble;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LootTest {
	@Test
	void sessionLootTable() {
		String rare = DropTable.DROPS.stream().filter(d -> d.chancePercentT4() > 0).map(DropTable.BlazeDrop::name).findFirst().orElseThrow();
		Run a = new Run(0, false);
		a.drops.add(new Run.Drop("Derelict Ashe", 80, "", -1, false, 1));
		a.drops.add(new Run.Drop(rare, 1, "", -1, false, 2));
		Run b = new Run(10, false);
		b.drops.add(new Run.Drop("Derelict Ashe", 70, "", -1, false, 11));
		var rows = SessionLoot.table(List.of(a, b), n -> n.equals(rare) ? OptionalDouble.of(5_000_000) : OptionalDouble.of(1_000), SessionLoot.Sort.VALUE);
		assertEquals(rare, rows.get(0).item());
		assertEquals(150, rows.get(1).amount());
		assertEquals(2, rows.get(1).drops());
		assertEquals(5_150_000, SessionLoot.total(rows), 1e-6);
		assertEquals("Derelict Ashe", SessionLoot.table(List.of(a, b), n -> OptionalDouble.empty(), SessionLoot.Sort.COUNT).get(0).item());
		assertEquals(rare, SessionLoot.table(List.of(a, b), n -> OptionalDouble.empty(), SessionLoot.Sort.RARITY).get(0).item());
	}

	@Test
	void deathsAreCounted() {
		SlayerTracker t = new SlayerTracker();
		t.onChat(dev.blazeutils.core.parse.ChatParser.parse("  SLAYER QUEST STARTED!"), 0);
		var d = dev.blazeutils.core.parse.ChatParser.parse("§c☠ §7You were killed by Inferno Demonlord§7§7.");
		assertEquals(dev.blazeutils.core.parse.ChatParser.Type.DEATH, d.type());
		t.onChat(d, 100);
		assertEquals(1, t.current().deaths());
		var e = new dev.blazeutils.core.stats.RunAnalytics.Entry("IV", "FAILED", "Death", new long[0], null);
		assertEquals("Death", dev.blazeutils.core.stats.RunAnalytics.failReason(e));
	}
}
