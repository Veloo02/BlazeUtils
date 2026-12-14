package dev.infernokit.core;

import dev.infernokit.core.carry.CarryBook;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CarryTest {
	@Test
	void bookkeeping() {
		CarryBook b = new CarryBook();
		b.add("Steve", 4, 3, 1_000_000);
		b.add("Alex", 4, 2, 1_200_000);
		b.add("steve", 4, 2, 999);                      // gleicher Kunde → Bestellung erhöht, Preis bleibt
		var steve = b.find("STEVE").orElseThrow();
		assertEquals(5, steve.ordered);
		assertEquals(1_000_000, steve.pricePerBoss);
		assertTrue(b.isCustomer("Alex"));
		assertFalse(b.isCustomer("Notch"));
		b.markKill("Steve", 1);
		b.markKill("Steve", 2);
		assertEquals(3, steve.remaining());
		assertEquals(2_000_000, steve.owed());
		b.pay("Steve", 3_000_000);
		assertEquals(-1_000_000, steve.owed());          // Vorauszahlung
		b.undoKill("Steve");
		assertEquals(1, steve.done);
		assertEquals("Steve", b.current().orElseThrow().name);
		for (int i = 0; i < 4; i++) b.markKill("Steve", 10 + i);
		assertTrue(steve.finished());
		assertEquals("Alex", b.current().orElseThrow().name);
		assertEquals("5/5 T4 erledigt · 3000000 Coins erhalten · danke!", CarryBook.receipt(steve));
		b.remove("alex");
		assertTrue(b.current().isEmpty());
	}

	@Test
	void sessionGoal() {
		var G = dev.infernokit.core.goals.SessionGoal.class;
		assertEquals(0.5, dev.infernokit.core.goals.SessionGoal.progress(25, 50), 1e-9);
		assertEquals(1.0, dev.infernokit.core.goals.SessionGoal.progress(60, 50), 1e-9);
		assertEquals(0.0, dev.infernokit.core.goals.SessionGoal.progress(10, 0), 1e-9);
		assertEquals(3_600_000L, dev.infernokit.core.goals.SessionGoal.etaMs(30, 50, 20.0));
		assertEquals(-1L, dev.infernokit.core.goals.SessionGoal.etaMs(1, 50, 20.0));
		assertEquals(0L, dev.infernokit.core.goals.SessionGoal.etaMs(50, 50, 20.0));
		assertTrue(dev.infernokit.core.goals.SessionGoal.justReached(49, 50, 50));
		assertFalse(dev.infernokit.core.goals.SessionGoal.justReached(50, 51, 50));
		assertNotNull(G);
	}

	@Test
	void sacksAndComboFilter() {
		var f = new dev.infernokit.core.chat.ChatFilter();
		var st = dev.infernokit.core.chat.ChatFilterSettings.defaults();
		var sacks = dev.infernokit.core.parse.ChatParser.parse("§6[Sacks] §r§a+12§r§e items.§r§8 (Last 30s.)");
		var combo = dev.infernokit.core.parse.ChatParser.parse("+5 Kill Combo +3% ✯ Magic Find");
		assertEquals(dev.infernokit.core.parse.ChatParser.Type.SACKS, sacks.type());
		assertFalse(f.decide(sacks, st, false, 0).hide());       // Standard: sichtbar
		st.hide.put(dev.infernokit.core.chat.ChatFilterSettings.Keys.SACKS, true);
		st.hide.put(dev.infernokit.core.chat.ChatFilterSettings.Keys.KILL_COMBO, true);
		assertTrue(f.decide(sacks, st, false, 10).hide());        // überall
		assertTrue(f.decide(combo, st, true, 20).hide());
	}
}
