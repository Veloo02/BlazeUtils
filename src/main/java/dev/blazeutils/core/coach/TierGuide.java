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
		flow.add("Quest (" + cost[i] + " Coins) → " + spawn[i] + " Combat XP an Blazes im Smoldering Tomb/Stronghold → Boss spawnt.");
		flow.add("Boss " + hp[i] + " HP, Dämonen je " + demonHp[i] + ".");
		if (tier <= 2) flow.add("Bei 50 % HP: Dämonenphase (Quazii, Typhoeus), danach zurück zum Boss – 2 Kampfphasen.");
		else flow.add("Bei 66,7 % und 33,3 % HP je eine Dämonenphase – 3 Kampfphasen.");
		if (tier == 1) flow.add("Quazii zuerst (Typhoeus ist immun und stößt weg), dann Typhoeus.");
		if (tier == 2) flow.add("Dämonen tragen Schilde: Quazii wechselt Spirit/Crystal, Typhoeus Ashen/Auric.");
		if (tier >= 2) flow.add("Hellion Shield: nur der Dolch im passenden Attunement trifft; Wechsel nach 8 richtigen Treffern (Ashen → Spirit → Auric → Crystal).");
		out.add(new Section("Ablauf", flow));

		List<String> danger = new ArrayList<>();
		String[] aura = {"45/65/115", "65/130/190", "80/160/320", "385/575/955"};
		danger.add("Immolate: True Damage pro Sekunde je Phase " + aura[i] + ".");
		if (tier >= 2) danger.add("Fire Pillars alle 20 s (T2 ab 50 %, T3/T4 ab 66,7 %): 7 s Zeit, 8 Treffer – sonst riesiger True Damage für alle.");
		if (tier >= 3) danger.add("Fire Pits ab 33,3 %: bis zu 5 Gruben, 1,5 s Vorwarnung – sofort raus.");
		if (tier >= 3) danger.add("ROFLcopter (Quazii): rotierender Strahl, heilt Quazii um 20 %.");
		if (tier == 4) danger.add("Trail of Fire (Typhoeus): Kontakt kostet viel True Damage.");
		danger.add("Zeitlimit: Restzeit steht am Boss-Namensschild.");
		out.add(new Section("Gefahren", danger));

		List<String> prep = new ArrayList<>();
		prep.add("Smoldering aktiv (Re-heated Gummy Polar Bear, 1 h).");
		if (tier >= 2) prep.add("Beide Dolch-Linien in der Hotbar: Twilight (Spirit/Crystal) und Firedust (Ashen/Auric).");
		if (tier >= 2) prep.add("Gegen die Säule: Wither Cloak Sword oder Mithril Coat blocken den Säulen-Schaden.");
		prep.add("Twilight Arrow Poison mitnehmen (Symbol ᛤ am Boss, wirkt ca. 20 s).");
		if (tier >= 3) prep.add("Platz im Inventar für Minibosse und Drops (ab T3 Minibosse in der Spawnphase).");
		out.add(new Section("Vorbereitung", prep));

		List<String> mistakes = new ArrayList<>();
		if (tier >= 2) mistakes.add("Falsches Attunement → Treffer zählen kaum (99 % Reduktion). BlazeUtils zeigt das nächste Attunement und den passenden Hotbar-Slot.");
		if (tier >= 2) mistakes.add("Säule zu spät angegriffen → nach dem Feuerball sofort umdrehen und draufhauen.");
		mistakes.add("Dämonenphase verbummelt → Dämonen-Panel zeigt, wer gerade angreifbar ist.");
		if (tier >= 3) mistakes.add("In den Fire Pits stehen geblieben.");
		mistakes.add("Smoldering abgelaufen → Gummy-Timer im Blick behalten.");
		out.add(new Section("Typische Fehler", mistakes));
		return out;
	}
}
