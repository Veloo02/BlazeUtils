package dev.blazeutils.core;

import dev.blazeutils.core.export.HtmlReport;
import dev.blazeutils.core.stats.RunFacts;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportTest {
	@Test
	void reportContainsChartsAndEscapes() {
		long day = LocalDate.of(2026, 12, 10).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
		var runs = List.of(
				new RunFacts(day, "IV", true, 60_000, 180_000, List.of(), ""),
				new RunFacts(day + 3_600_000, "IV", true, 60_000, 170_000, List.of("1x Archfiend Dice"), ""),
				new RunFacts(day + 7_200_000, "IV", false, 60_000, -1, List.of(), ""));
		String html = HtmlReport.build(runs, "IV", ZoneOffset.UTC, LocalDate.of(2026, 12, 14));
		assertTrue(html.startsWith("<!DOCTYPE html>"));
		assertTrue(html.contains("Kill-Zeiten IV"));
		assertTrue(html.contains("Archfiend Dice"));
		assertTrue(html.contains("Bosse pro Tag"));
		assertFalse(html.contains("<script"));
		assertEquals("a &lt;b&gt; &amp; &quot;c&quot;", HtmlReport.esc("a <b> & \"c\""));
	}
}
