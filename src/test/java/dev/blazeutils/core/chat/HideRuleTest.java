package dev.blazeutils.core.chat;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** G16: Regeln aus dem Chatfenster. */
class HideRuleTest {
	private static HideRule rule(String line, int... any) {
		HideRule r = HideRule.of(ChatStacker.key(line));
		for (int i : any) assertTrue(r.toggle(i));
		return r;
	}

	@Test
	void numbersMayAlwaysDiffer() {
		var sacks = rule("§6[Sacks] §r§a+24 §r§eitems§r§e.§r§8 (Last 5s.)");
		assertTrue(sacks.matches("[Sacks] +371 items. (Last 28s.)"));
		assertFalse(sacks.matches("[Sacks] -371 items. (Last 28s.)"));
		assertFalse(sacks.matches("[Sacks] +371 items, +2 items. (Last 28s.)"));
		assertTrue(rule("Bought 12x Re-heated Gummy for 1.2M coins!").matches("Bought 1x Re-heated Gummy for 950,000 coins!"));
	}

	@Test
	void onlyTheWholeLineMatches() {
		var gg = rule("[119] ᛝ [MVP+] Steve: gg");
		assertTrue(gg.matches("[368] ᛝ [MVP+] Steve: gg"));
		assertFalse(gg.matches("[368] ᛝ [MVP+] Steve: gg wp"));
		assertFalse(gg.matches("[368] ᛝ [MVP+] Alex: gg"));
		assertFalse(gg.matches(""));
	}

	@Test
	void freedWordCanBeAnyTextButNotNothing() {
		var left = rule("Friend > Steve left.", 2);
		assertTrue(left.matches("Friend > Alex_42 left."));
		assertTrue(left.matches("Friend > [MVP+] Alex left."), "auch mehrere Wörter");
		assertFalse(left.matches("Friend > left."));
		assertFalse(left.matches("Friend > Alex joined."));
		assertTrue(left.toggle(2), "wieder festlegen");
		assertFalse(left.matches("Friend > Alex left."));
	}

	@Test
	void severalFreedWords() {
		var says = rule("[119] ᛝ [MVP+] Steve: hi", 1, 2, 3, 4);
		assertTrue(says.matches("[7] ☠ Alex: can someone carry bladesoul?"));
		var egg = rule("HOPPITY'S HUNT A Chocolate Lunch Egg has appeared!", 4, 7);
		assertTrue(egg.matches("HOPPITY'S HUNT A Chocolate Dinner Egg has disappeared again!"));
		assertFalse(egg.matches("HOPPITY'S HUNT A Chocolate Dinner Rabbit has appeared!"));
		// Das zweite „a“ gehört nicht zum freien Teil dazwischen
		var twice = rule("a x b y c", 1, 3);
		assertTrue(twice.matches("a b b b c c"));
		assertFalse(twice.matches("a x b c"));
	}

	@Test
	void rankGoesWithTheName() {
		var lobby = rule("[MVP+] Steve slid into the lobby!", 1);
		assertTrue(lobby.isAny(0));
		assertTrue(lobby.matches("[MVP++] Alex slid into the lobby!"));
		assertTrue(lobby.matches("Alex slid into the lobby!"), "ohne Rang");
		assertFalse(lobby.matches("[MVP+] Alex joined the lobby!"));
		assertTrue(lobby.toggle(1));
		assertTrue(lobby.any.isEmpty(), "beides wieder fest");
		assertTrue(lobby.toggle(0), "nur der Rang");
		assertTrue(lobby.matches("[VIP] Steve slid into the lobby!"));
		assertFalse(lobby.matches("[VIP] Alex slid into the lobby!"));
		var npc = rule("[NPC] Maddox: Hello", 1);
		assertFalse(npc.matches("[MVP+] Alex: Hello"), "kein Spielerrang");
		assertFalse(rule("[MVP+] Steve").toggle(1), "beides zusammen wäre die ganze Zeile");
	}

	@Test
	void oneWordAlwaysStays() {
		var r = rule("Friend > Steve", 0, 2);
		assertFalse(r.toggle(1), "sonst träfe die Regel jede Zeile");
		assertFalse(r.isAny(1));
		r.any.add(1); // von Hand in der Config
		HideRule loaded = new Gson().fromJson(new Gson().toJson(r), HideRule.class);
		assertFalse(loaded.matches("Friend > Steve"));
		assertFalse(rule("Steve").toggle(0));
	}

	@Test
	void firstRuleThatMatches() {
		var a = rule("Friend > Steve left.");
		var b = rule("Friend > Steve left.", 2);
		List<HideRule> rules = new ArrayList<>(List.of(a, b));
		rules.addFirst(null); // kaputte Config
		assertSame(a, HideRule.find(rules, "Friend > Steve left."));
		assertSame(b, HideRule.find(rules, "Friend > Alex left."));
		assertNull(HideRule.find(rules, "Friend > Alex joined."));
		assertNull(HideRule.find(rules, ""));
		assertNull(HideRule.find(null, "Friend > Alex left."));
	}

	@Test
	void survivesSavingAndResetToStandard() {
		var s = ChatFilterSettings.defaults();
		s.hideLines.add(rule("Friend > Steve left.", 2));
		s.hideLines.getFirst().hidden = 7;
		s.customHide.add("^\\[Bazaar\\]");
		s.dropMinCoins = 250_000;
		var loaded = new Gson().fromJson(new Gson().toJson(s), ChatFilterSettings.class).reset();
		assertEquals(0, loaded.dropMinCoins);
		assertEquals(List.of("^\\[Bazaar\\]"), loaded.customHide);
		assertEquals(7, loaded.hideLines.getFirst().hidden);
		assertTrue(loaded.hideLines.getFirst().matches("Friend > Alex left."));
		assertFalse(loaded.hideLines.getFirst().matches("Friend > Alex joined."));
	}

	@Test
	void splitsWordsForTheWindow() {
		assertEquals(List.of("[", "119", "]"), HideRule.parts("[119]"));
		assertEquals(List.of("+", "1,500", ""), HideRule.parts("+1,500"));
		assertEquals(List.of("Steve"), HideRule.parts("Steve"));
		assertEquals(List.of("x", "3", "y", "4", ""), HideRule.parts("x3y4"));
		assertArrayEquals(new String[]{"Friend", ">", "Steve", "left."}, rule("  Friend >  Steve left.").words());
	}
}
