package dev.blazeutils.core;

import dev.blazeutils.core.chat.ChatFilterSettings;
import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.PatternTester;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PreviewTest {
	@Test
	void everyPreviewLineIsRecognized() {
		for (String l : PatternTester.PREVIEW_LINES) assertNotEquals(ChatParser.Type.OTHER, ChatParser.parse(l).type(), l);
	}

	@Test
	void previewFollowsSettings() {
		ChatFilterSettings s = ChatFilterSettings.defaults();
		var def = PatternTester.preview(s);
		assertTrue(def.stream().anyMatch(p -> !p.shown()), "Standard blendet etwas aus");
		assertTrue(def.stream().filter(p -> p.line().startsWith("PRAY TO RNGESUS")).allMatch(PatternTester.Preview::shown));
		s.enabled = false;
		assertTrue(PatternTester.preview(s).stream().allMatch(PatternTester.Preview::shown));
		s.enabled = true;
		s.setAll(true);
		assertTrue(PatternTester.preview(s).stream().noneMatch(p -> p.line().equals("NICE! SLAYER BOSS SLAIN!") && p.shown()));
	}
}
