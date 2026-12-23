package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.core.parse.NameplateParser;
import dev.blazeutils.core.perf.ScanBudget;
import dev.blazeutils.core.state.SlayerTracker;
import dev.blazeutils.core.text.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Sucht den eigenen Boss und seine Namensschilder (A2, B1, B3, B4, B6, B8, B9, B36). Nur lesend.
 * Läuft nur bei aktiver Blaze-Quest (oder mit eingetragenen Carry-Kunden) und nur so oft, wie das
 * {@link ScanBudget} erlaubt: alle 2–5 Ticks, langsamer, wenn ein Scan über 1 ms braucht (P1).
 */
public final class EntityScanner {
	/** P1: Intervall passt sich der gemessenen Scan-Dauer an. */
	public static final ScanBudget BUDGET = new ScanBudget();
	/** R8: Anzahl Namensschilder im letzten Scan. */
	private static int lastTags;

	public static int interval() {
		return BUDGET.interval();
	}

	public static int lastTags() {
		return lastTags;
	}
	private static final double RANGE = 40;
	private static final double DEMON_RANGE = 15;

	private Vec3 lastOwnerPos;
	private final dev.blazeutils.core.perf.SignalLog.Change watchBoss = new dev.blazeutils.core.perf.SignalLog.Change();
	private final dev.blazeutils.core.perf.SignalLog.Change watchAtt = new dev.blazeutils.core.perf.SignalLog.Change();
	private final dev.blazeutils.core.perf.SignalLog.Change watchDemons = new dev.blazeutils.core.perf.SignalLog.Change();

	private record Tag(Entity entity, String text) {
	}

	public void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null) return;
		if (BlazeUtils.TRACKER.current() == null) {
			BlazeUtils.SCAN.clear();
			lastOwnerPos = null;
			return;
		}
		if (!BUDGET.due()) return;
		long start = System.nanoTime();
		try {
			scan(mc);
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Entity scan failed", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Entity scan failed", e);
		}
		long micros = (System.nanoTime() - start) / 1000;
		BlazeUtils.SCAN.lastScan = micros; // µs, für R8
		BUDGET.record(micros);
	}

	private void scan(Minecraft mc) {
		String me = mc.getUser().getName();
		Vec3 playerPos = mc.player.position();
		List<Tag> tags = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ArmorStand) || !e.hasCustomName() || e.getCustomName() == null) continue;
			if (e.position().distanceToSqr(playerPos) > RANGE * RANGE) continue; // ohne Wurzel
			tags.add(new Tag(e, Text.clean(e.getCustomName().getString())));
		}

		lastTags = tags.size();
		ScanState s = BlazeUtils.SCAN;
		s.clear();

		// 1) Spawner-Stand „<Name>'s SLAYER BOSS“ (S7) – exakter Namensvergleich
		Tag owner = null;
		for (Tag t : tags) {
			if (NameplateParser.isOwnedBy(t.text, me)) {
				owner = t;
				break;
			}
		}
		if (owner != null) lastOwnerPos = owner.entity.position();
		Vec3 center = owner != null ? owner.entity.position() : (lastOwnerPos != null ? lastOwnerPos : playerPos);

		// 2) Tags direkt am Boss (Boss-Name+HP, Timer, Attunement, Poison)
		if (owner != null) {
			for (Tag t : tags) {
				Vec3 p = t.entity.position();
				double dx = p.x - center.x, dz = p.z - center.z;
				if (Math.sqrt(dx * dx + dz * dz) > 2.0 || Math.abs(p.y - center.y) > 4) continue;
				NameplateParser.boss(t.text).ifPresent(b -> {
					s.bossFound = true;
					s.bossHp = b.hp();
				});
				NameplateParser.attunement(t.text).ifPresent(a -> {
					if (!NameplateParser.isDemon(t.text)) {
						s.attunement = a.attunement();
						s.hitsLeft = a.hitsLeft();
					}
				});
				NameplateParser.timerSeconds(t.text).ifPresent(sec -> s.timerSeconds = sec);
				if (NameplateParser.hasPoison(t.text)) s.poison = true;
			}
		}

		// 3) Dämonen (S11) im Umkreis des eigenen Bosses
		for (Tag t : tags) {
			if (!NameplateParser.isDemon(t.text) || t.entity.position().distanceTo(center) > DEMON_RANGE) continue;
			s.demonsVisible = true;
			long hp = NameplateParser.hp(t.text).present() ? NameplateParser.hp(t.text).value() : -1;
			var att = findAttunementNear(tags, t.entity.position(), t.text);
			if (NameplateParser.isQuazii(t.text)) {
				s.quaziiHp = hp;
				s.quaziiAttunement = att;
			} else {
				s.typhoeusHp = hp;
				s.typhoeusAttunement = att;
			}
		}

		// 4a) H5: Miniboss der Spawnphase (Namensschild im Umkreis des Spielers)
		if (BlazeUtils.MINIBOSS.waiting()) {
			double bestMb = Double.MAX_VALUE;
			for (Tag t : tags) {
				var mb = NameplateParser.miniboss(t.text);
				if (mb.isEmpty()) continue;
				var hp = NameplateParser.hp(t.text);
				double d = t.entity.position().distanceTo(playerPos);
				if (hp.present() && d < bestMb) {
					bestMb = d;
					BlazeUtils.MINIBOSS.onSeen(mb.get(), hp.value(), BlazeUtils.now());
				}
			}
		}

		// 5) An den Zustandsautomaten melden
		long now = BlazeUtils.now();
		// R1: nur Änderungen in den Signal-Monitor
		if (watchBoss.changed(s.bossFound ? "da" : null) && s.bossFound) BlazeUtils.SIGNALS.add(now, "Tag", "own boss found");
		if (watchAtt.changed(s.attunement == null ? null : s.attunement.name()) && s.attunement != null) {
			BlazeUtils.SIGNALS.add(now, "Tag", "Attunement " + s.attunement + (s.hitsLeft >= 0 ? " ♨" + s.hitsLeft : ""));
		}
		if (watchDemons.changed(s.demonsVisible ? "yes" : "no")) BlazeUtils.SIGNALS.add(now, "Tag", s.demonsVisible ? "demons visible" : "demons gone");
		SlayerTracker tracker = BlazeUtils.TRACKER;
		if (s.bossFound && s.bossHp > 0) tracker.onBossHp(s.bossHp, now);
		tracker.onDemonsVisible(s.demonsVisible, now);
	}

	private static dev.blazeutils.core.model.Attunement findAttunementNear(List<Tag> tags, Vec3 pos, String ownText) {
		var own = NameplateParser.attunement(ownText);
		if (own.isPresent()) return own.get().attunement();
		for (Tag t : tags) {
			if (t.entity.position().distanceTo(pos) > 2.5) continue;
			var a = NameplateParser.attunement(t.text);
			if (a.isPresent()) return a.get().attunement();
		}
		return null;
	}

	public void reset() {
		lastOwnerPos = null;
		BUDGET.reset();
		BlazeUtils.SCAN.clear();
	}
}
