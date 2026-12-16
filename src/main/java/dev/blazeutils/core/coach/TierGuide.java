package dev.blazeutils.core.coach;

import java.util.ArrayList;
import java.util.List;

/** M4: eine Karte pro Tier – Ablauf, Gefahren, Vorbereitung, typische Fehler (Fakten aus docs/BLAZE-MECHANIKEN.md). */
public final class TierGuide {
	public record Section(String title, List<String> lines) {
	}

	private TierGuide() {
	}

	/** @param tier 1–4; andere Werte → leere Liste. */
	public static List<Section> of(int tier) {
		if (tier < 1 || tier > 4) return List.of();
		List<Section> out = new ArrayList<>();
		String[] hp = {"2,5M", "10M", "45M", "150M"};
		String[] demonHp = {"500k", "1,75M", "5M", "10M"};
		String[] spawn = {"6.000", "10.000", "14.000", "28.000"};
		String[] cost = {"10k", "25k", "60k", "150k"};
		int i = tier - 1;

		List<String> flow = new ArrayList<>();
		flow.add("Quest (" + cost[i] + " coins) → " + spawn[i] + " Combat XP on Blazes in the Smoldering Tomb/Stronghold → boss spawns.");
		flow.add("Boss " + hp[i] + " HP, demons " + demonHp[i] + ".");
		if (tier <= 2) flow.add("At 50 % HP: demon phase (Quazii, Typhoeus), then back to the boss – 2 fight phases.");
		else flow.add("One demon phase each at 66.7 % and 33.3 % HP – 3 fight phases.");
		if (tier == 1) flow.add("Quazii first (Typhoeus is immune and knocks you back), then Typhoeus.");
		if (tier == 2) flow.add("Demons have shields: Quazii switches Spirit/Crystal, Typhoeus Ashen/Auric.");
		if (tier >= 2) flow.add("Hellion Shield: only the dagger with the matching attunement hits; changes after 8 correct hits (Ashen → Spirit → Auric → Crystal).");
		out.add(new Section("How it goes", flow));

		List<String> danger = new ArrayList<>();
		String[] aura = {"45/65/115", "65/130/190", "80/160/320", "385/575/955"};
		danger.add("Immolate: true damage per second per phase " + aura[i] + ".");
		if (tier >= 2) danger.add("Fire Pillars every 20 s (T2 from 50 %, T3/T4 from 66.7 %): 7 s, 8 hits – otherwise huge true damage to everyone.");
		if (tier >= 3) danger.add("Fire Pits from 33.3 %: up to 5 pits, 1.5 s warning – get out immediately.");
		if (tier >= 3) danger.add("ROFLcopter (Quazii): rotating beam, heals Quazii by 20 %.");
		if (tier == 4) danger.add("Trail of Fire (Typhoeus): contact deals a lot of true damage.");
		danger.add("Time limit: time left is on the boss nametag.");
		out.add(new Section("Dangers", danger));

		List<String> prep = new ArrayList<>();
		prep.add("Smoldering active (Re-heated Gummy Polar Bear, 1 h).");
		if (tier >= 2) prep.add("Both dagger lines in the hotbar: Twilight (Spirit/Crystal) and Firedust (Ashen/Auric).");
		if (tier >= 2) prep.add("Against the pillar: Wither Cloak Sword or Mithril Coat block the pillar damage.");
		prep.add("Bring Twilight Arrow Poison (symbol ᛤ on the boss, lasts about 20 s).");
		if (tier >= 3) prep.add("Inventory space for minibosses and drops (minibosses in the spawn phase from T3).");
		out.add(new Section("Preparation", prep));

		List<String> mistakes = new ArrayList<>();
		if (tier >= 2) mistakes.add("Wrong attunement → hits barely count (99 % reduction). BlazeUtils shows the next attunement and the matching hotbar slot.");
		if (tier >= 2) mistakes.add("Hit the pillar too late → turn around and hit it right after the fireball.");
		mistakes.add("Slow demon phase → the demon panel shows who can be hit right now.");
		if (tier >= 3) mistakes.add("Stood in the Fire Pits.");
		mistakes.add("Smoldering expired → keep an eye on the Gummy timer.");
		out.add(new Section("Common mistakes", mistakes));
		return out;
	}
}
