package dev.blazeutils.core.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** G16: Zeilen im eigenen Chatfenster. */
class RecentLinesTest {
	@Test
	void sameLineOnlyOnceAndAtTheBottom() {
		var r = new RecentLines<String>();
		r.add("[Sacks] +24 items. (Last 5s.)", "sacks 1", 10);
		r.add("Friend > Steve left.", "steve", 20);
		r.add("[Sacks] +371 items. (Last 28s.)", "sacks 2", 30);
		var list = r.list();
		assertEquals(2, list.size());
		assertEquals("steve", list.get(0).line());
		assertEquals("sacks 2", list.get(1).line());
		assertEquals("[Sacks] +371 items. (Last 28s.)", list.get(1).text());
		assertEquals(2, list.get(1).count());
		assertEquals(3, r.added());
	}

	@Test
	void forgetsTheOldest() {
		var r = new RecentLines<Integer>();
		for (int i = 0; i < RecentLines.MAX + 5; i++) r.add("line " + "x".repeat(i), i, i);
		assertEquals(RecentLines.MAX, r.list().size());
		assertEquals(5, r.list().getFirst().line());
	}
}
