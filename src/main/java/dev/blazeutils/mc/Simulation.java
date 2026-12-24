package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.model.Attunement;
import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.parse.ChatParser;
import dev.blazeutils.core.parse.SidebarParser;

import java.util.ArrayList;
import java.util.List;

/**
 * R3 Kampf-Simulation: spielt einen kompletten Blaze-Kampf als künstliche Signale ab – ohne Hypixel.
 * Damit lassen sich HUDs, Splits, Session und Chat-Filter-Logik im Einzelspieler testen.
 * Während die Simulation läuft, wird die echte Sidebar ignoriert.
 */
public final class Simulation {
	private record Step(int tick, Runnable action) {
	}

	private static final List<Step> STEPS = new ArrayList<>();
	private static int tick;
	private static int idle;
	private static boolean active;

	private Simulation() {
	}

	public static boolean active() {
		return active;
	}

	/** @param speed 1 = Echtzeit (ca. 2:30 Kampf), 4 = viermal so schnell */
	public static void start(Tier tier, int speed) {
		restoreRng(); // falls eine frühere Simulation noch nicht zurückgesetzt hat
		STEPS.clear();
		tick = 0;
		active = true;
		BlazeUtils.SCAN.clear();
		int sp = Math.max(1, speed);
		String roman = tier.name();
		chat(0, "  SLAYER QUEST STARTED!");
		rngItem = BlazeUtils.RNG.item();
		rngStored = BlazeUtils.RNG.stored();
		if (BlazeUtils.RNG.item().isEmpty()) chat(0, "You set your Inferno Demonlord RNG Meter to drop High Class Archfiend Dice!");
		if (BlazeUtils.RNG.stored() < 0) BlazeUtils.RNG.onStored(121_000);
		chat(1, "   » Slay " + tier.spawnCombatXp + " Combat XP worth of Blazes.");
		// S44: eine lokale Actionbar, damit der ActionBarReader in der Simulation etwas sieht (nur Anzeige)
		at(3, () -> {
			var mc = net.minecraft.client.Minecraft.getInstance();
			if (mc.gui != null) mc.gui.hud.setOverlayMessage(net.minecraft.network.chat.Component.literal("§c4,250/4,250❤     §bBlazeUtils-Simulation"), false);
		});
		int spawnTicks = 40 * 20 / sp;
		for (int i = 0; i <= 10; i++) {
			int xp = tier.spawnCombatXp * i / 10;
			sidebar(2 + spawnTicks * i / 10, roman, "(" + xp + "/" + tier.spawnCombatXp + ") Combat XP");
		}
		if (tier.number >= 3) {
			int mt = 2 + spawnTicks / 2;
			chat(mt, "MINIBOSS! The Burningsoul Demon spawned!");
			// H5: Miniboss verliert in ein paar Sekunden seine HP
			for (int i = 0; i <= 5; i++) {
				final long hp = 2_000_000L * (5 - i) / 5;
				at(mt + 1 + i * 20 / sp, () -> BlazeUtils.MINIBOSS.onSeen("Burningsoul Demon", hp, BlazeUtils.now()));
			}
		}
		int t0 = 2 + spawnTicks + 1;
		sidebar(t0, roman, "Slay the boss!");
		int fight = 100 * 20 / sp;
		long max = tier.bossHp;
		Attunement[] cycle = {Attunement.ASHEN, Attunement.SPIRIT, Attunement.AURIC, Attunement.CRYSTAL};
		double[] splits = tier.splitFractions();
		int demonTicks = 12 * 20 / sp;
		int t = t0;
		for (int step = 0; step <= 50; step++) {
			final double frac = 1.0 - step / 50.0;
			final int hits = 8 - (step % 8);
			final Attunement att = cycle[(step / 8) % 4];
			t += fight / 50;
			final long hp = Math.max(1, Math.round(max * frac));
			at(t, () -> {
				BlazeUtils.SCAN.bossFound = true;
				BlazeUtils.SCAN.bossHp = hp;
				BlazeUtils.SCAN.attunement = att;
				BlazeUtils.SCAN.hitsLeft = hits;
				BlazeUtils.SCAN.timerSeconds = Math.max(0, 240 - tick / 20);
				BlazeUtils.SCAN.poison = (tick / 20) % 40 < 20; // B9: alle 40 s neu aufgetragen
				BlazeUtils.TRACKER.onBossHp(hp, BlazeUtils.now());
			});
			for (double f : splits) {
				if (frac <= f && frac + 0.02 > f) {
					int start = t + 1;
					at(start, () -> {
						BlazeUtils.SCAN.demonsVisible = true;
						BlazeUtils.SCAN.quaziiHp = tier.demonHp;
						BlazeUtils.SCAN.typhoeusHp = tier.demonHp;
						BlazeUtils.SCAN.quaziiAttunement = Attunement.SPIRIT;
						BlazeUtils.SCAN.typhoeusAttunement = Attunement.IMMUNE;
						BlazeUtils.TRACKER.onDemonsVisible(true, BlazeUtils.now());
					});
					at(start + demonTicks / 2, () -> {
						BlazeUtils.SCAN.quaziiHp = 0;
						BlazeUtils.SCAN.typhoeusAttunement = Attunement.ASHEN;
					});
					at(start + demonTicks, () -> {
						BlazeUtils.SCAN.demonsVisible = false;
						BlazeUtils.TRACKER.onDemonsVisible(false, BlazeUtils.now());
					});
					t += demonTicks + 1;
				}
			}
		}
		chat(t + 1, "  NICE! SLAYER BOSS SLAIN!");
		chat(t + 2, "RARE DROP! (Bundle of Magma Arrows) (+120% ✯ Magic Find)");
		chat(t + 3, "   Blaze Slayer LVL 8 - Next LVL in 312,450 XP!");
		chat(t + 4, "   RNG Meter - " + String.format(java.util.Locale.ROOT, "%,d", 121_000 + tier.slayerXp) + " Stored XP"); // D4
		at(t + 4, () -> {
			BlazeUtils.SCAN.clear();
			active = false;
		});
		restorePending = true;
	}

	/** D4: echten RNG-Stand nach der Simulation zurückholen (Simulation soll nichts Echtes verändern). */
	private static String rngItem = "";
	private static long rngStored = -1;
	private static boolean restorePending;

	private static void restoreRng() {
		if (!restorePending) return;
		restorePending = false;
		BlazeUtils.RNG.restore(rngItem, rngStored);
		BlazeUtils.records().rngItem = rngItem;
		BlazeUtils.records().rngStored = rngStored;
	}

	public static void stop() {
		restoreRng();
		STEPS.clear();
		active = false;
		BlazeUtils.SCAN.clear();
	}

	/** Jeden Client-Tick aufrufen. */
	public static void tick() {
		if (!active) {
			// 15 s nach dem Ende den echten RNG-Stand zurück
			if (restorePending && ++idle > 300) {
				idle = 0;
				restoreRng();
			}
			return;
		}
		idle = 0;
		for (Step s : STEPS) {
			if (s.tick == tick) s.action.run();
		}
		tick++;
	}

	private static void at(int t, Runnable r) {
		STEPS.add(new Step(t, r));
	}

	private static void chat(int t, String line) {
		at(t, () -> {
			var e = ChatParser.parse(line);
			BlazeUtils.TRACKER.simulating = true;
			try {
				BlazeUtils.TRACKER.onChat(e, BlazeUtils.now());
			} finally {
				BlazeUtils.TRACKER.simulating = false;
			}
			var cur = BlazeUtils.TRACKER.current();
			if (cur != null) cur.simulated = true;
			BlazeUtils.onChatEvent(e, BlazeUtils.now());
		});
	}

	private static void sidebar(int t, String tier, String progress) {
		at(t, () -> BlazeUtils.TRACKER.onSidebar(
				SidebarParser.parse(List.of("Slayer Quest", "Inferno Demonlord " + tier, progress)), BlazeUtils.now()));
	}
}
