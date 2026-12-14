package dev.blazeutils.core.parse;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * P8 Selbsttest: Prüft beim Start alle wichtigen Muster gegen Beispielzeilen aus docs/HYPIXEL-SIGNALS.md.
 * Schlägt einer fehl, ist meist ein Muster in der Config kaputt – der Mod meldet es einmal, statt still nichts zu erkennen.
 */
public final class SelfTest {
	private record Check(String name, String sample, Predicate<String> ok) {
	}

	private static final List<Check> CHECKS = List.of(
			chat("Quest-Start (S1)", "  §r§5§lSLAYER QUEST STARTED!", ChatParser.Type.QUEST_STARTED),
			chat("Quest-Ziel (S2)", "   §5§l» §7Slay §c28,000 Combat XP §7worth of Blazes§7.", ChatParser.Type.QUEST_GOAL),
			chat("Boss getötet (S4)", "  §r§6§lNICE! SLAYER BOSS SLAIN!", ChatParser.Type.BOSS_SLAIN),
			chat("Quest gescheitert", "  SLAYER QUEST FAILED!", ChatParser.Type.QUEST_FAILED),
			chat("Falsches Attunement (S24)", "§cStrike using the §r§f§lSPIRIT §r§cattunement on your dagger!", ChatParser.Type.WRONG_ATTUNEMENT),
			chat("Drop", "PRAY TO RNGESUS DROP! (High Class Archfiend Dice) (+250% ✯ Magic Find)", ChatParser.Type.DROP),
			chat("Miniboss", "MINIBOSS! The Burningsoul Demon spawned!", ChatParser.Type.MINIBOSS_SPAWNED),
			new Check("Spielerchat löst nichts aus", "[MVP+] Steve: SLAYER QUEST STARTED!", s -> ChatParser.parse(s).type() == ChatParser.Type.OTHER),
			new Check("Boss-Namensschild (S8)", "☠ Inferno Demonlord 45M❤ ASHEN ♨8", s -> NameplateParser.boss(s).isPresent()),
			new Check("Attunement (S9)", "AURIC ♨5", s -> NameplateParser.attunement(s).map(a -> a.hitsLeft() == 5).orElse(false)),
			new Check("Fire Pillar (S13)", "7s 8 hits", s -> NameplateParser.pillar(s).isPresent()),
			new Check("Besitzer (S7)", "Kaiserlingo's SLAYER BOSS", s -> NameplateParser.owner(s).map("Kaiserlingo"::equals).orElse(false)),
			new Check("Dämon (S11)", "ⓆⓊⒶⓏⒾⒾ 500k❤", NameplateParser::isDemon),
			new Check("Sidebar Quest (S5)", "Inferno Demonlord IV",
					s -> SidebarParser.parse(List.of("Slayer Quest", s, "Slay the boss!")).isBlazeQuest()));

	private SelfTest() {
	}

	private static Check chat(String name, String sample, ChatParser.Type type) {
		return new Check(name, sample, s -> ChatParser.parse(s).type() == type);
	}

	/** @return Namen der fehlgeschlagenen Prüfungen (leer = alles in Ordnung) */
	public static List<String> run() {
		List<String> failed = new ArrayList<>();
		for (Check c : CHECKS) {
			boolean ok;
			try {
				ok = c.ok.test(c.sample);
			} catch (RuntimeException e) {
				ok = false;
			}
			if (!ok) failed.add(c.name);
		}
		return failed;
	}

	public static int size() {
		return CHECKS.size();
	}
}
