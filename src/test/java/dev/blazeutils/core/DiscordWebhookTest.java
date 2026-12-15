package dev.blazeutils.core;

import dev.blazeutils.core.share.DiscordWebhook;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DiscordWebhookTest {
	@Test
	void url() {
		assertTrue(DiscordWebhook.validUrl("https://discord.com/api/webhooks/123456/abc-DEF_9.x"));
		assertTrue(DiscordWebhook.validUrl(" https://canary.discord.com/api/webhooks/1/x "));
		assertTrue(DiscordWebhook.validUrl("https://discordapp.com/api/webhooks/1/x"));
		assertFalse(DiscordWebhook.validUrl("http://discord.com/api/webhooks/1/x"));
		assertFalse(DiscordWebhook.validUrl("https://evil.com/api/webhooks/1/x"));
		assertFalse(DiscordWebhook.validUrl("https://discord.com.evil.com/api/webhooks/1/x"));
		assertFalse(DiscordWebhook.validUrl(""));
		assertFalse(DiscordWebhook.validUrl(null));
	}

	@Test
	void payload() {
		assertEquals("{\"content\":\"a \\\"b\\\"\\nc\",\"username\":\"BlazeUtils\",\"allowed_mentions\":{\"parse\":[]}}",
				DiscordWebhook.payload("a \"b\"\nc"));
		assertFalse(DiscordWebhook.payload("hi @everyone").contains("@everyone"));
		assertTrue(DiscordWebhook.payload("x".repeat(3000)).length() < 2100);
	}
}
