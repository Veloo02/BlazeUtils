package dev.blazeutils.core;

import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.config.RecordStore;
import dev.blazeutils.core.stats.SessionSummary;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Nutzer-Log 15.12. 20:06: „NaN is not a valid double value“ – runs.json wurde nie gespeichert. */
class SaveNaNTest {
	@Test
	void recordsWithNaNSessionSummaryRoundTrip() {
		RecordStore rs = new RecordStore();
		SessionSummary s = new SessionSummary();
		s.profit = Double.NaN;
		s.avgMagicFind = Double.NaN;
		rs.sessions = new java.util.ArrayList<>();
		rs.sessions.add(s);
		String json = assertDoesNotThrow(() -> ConfigManager.GSON.toJson(rs));
		RecordStore back = ConfigManager.GSON.fromJson(json, RecordStore.class);
		assertTrue(Double.isNaN(back.sessions.get(0).profit));
	}
}
