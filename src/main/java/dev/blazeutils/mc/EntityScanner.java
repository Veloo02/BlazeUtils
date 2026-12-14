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
	private static final double PILLAR_RANGE = 22;

	private Vec3 lastOwnerPos;
	private final dev.blazeutils.core.perf.SignalLog.Change watchBoss = new dev.blazeutils.core.perf.SignalLog.Change();
	private final dev.blazeutils.core.perf.SignalLog.Change watchAtt = new dev.blazeutils.core.perf.SignalLog.Change();
	private final dev.blazeutils.core.perf.SignalLog.Change watchDemons = new dev.blazeutils.core.perf.SignalLog.Change();
	private final dev.blazeutils.core.perf.SignalLog.Change watchPillar = new dev.blazeutils.core.perf.SignalLog.Change();

	private record Tag(Entity entity, String text) {
	}

	public void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null) return;
		boolean carry = BlazeUtils.config().feature("J1") && !BlazeUtils.CARRY.customers.isEmpty();
		if (BlazeUtils.TRACKER.current() == null && !carry) {
			BlazeUtils.SCAN.clear();
			lastOwnerPos = null;
			return;
		}
		if (!BUDGET.due()) return;
		long start = System.nanoTime();
		try {
			scan(mc);
		} catch (Exception e) {
			BlazeUtils.LOG.warn("Entity-Scan fehlgeschlagen", e);
			dev.blazeutils.BlazeUtils.ERRORS.add(System.currentTimeMillis(), "Entity-Scan fehlgeschlagen", e);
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
			if (e.position().distanceTo(playerPos) > RANGE) continue;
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

		// 4) Fire Pillar (S13) – nur eigene (≤ 22 Blöcke vom Boss), nächste zuerst
		double best = Double.MAX_VALUE;
		for (Tag t : tags) {
			var pillar = NameplateParser.pillar(t.text);
			if (pillar.isEmpty()) continue;
			double d = t.entity.position().distanceTo(center);
			if (d <= PILLAR_RANGE && d < best) {
				best = d;
				s.pillarSeconds = pillar.get().seconds();
				s.pillarHits = pillar.get().hits();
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

		// 4b) J2: Bosse von Carry-Kunden – Kill zählt, wenn der Boss-Tag auf 0❤ fällt oder bei < 5 % HP verschwindet (❓ im Spiel prüfen)
		if (BlazeUtils.config().feature("J1") && !BlazeUtils.CARRY.customers.isEmpty()) scanCustomers(tags, me);

		// 5) An den Zustandsautomaten melden
		long now = BlazeUtils.now();
		// R1: nur Änderungen in den Signal-Monitor
		if (watchBoss.changed(s.bossFound ? "da" : null) && s.bossFound) BlazeUtils.SIGNALS.add(now, "Tag", "eigener Boss gefunden");
		if (watchAtt.changed(s.attunement == null ? null : s.attunement.name()) && s.attunement != null) {
			BlazeUtils.SIGNALS.add(now, "Tag", "Attunement " + s.attunement + (s.hitsLeft >= 0 ? " ♨" + s.hitsLeft : ""));
		}
		if (watchDemons.changed(s.demonsVisible ? "ja" : "nein")) BlazeUtils.SIGNALS.add(now, "Tag", s.demonsVisible ? "Dämonen sichtbar" : "Dämonen weg");
		if (watchPillar.changed(s.pillarSeconds >= 0 ? "ja" : null) && s.pillarSeconds >= 0) {
			BlazeUtils.SIGNALS.add(now, "Tag", "Fire Pillar " + s.pillarSeconds + " s");
		}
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

	private final java.util.Map<String, Long> customerHp = new java.util.HashMap<>();
	private final java.util.Map<String, Long> customerMax = new java.util.HashMap<>();

	private void scanCustomers(List<Tag> tags, String me) {
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (Tag t : tags) {
			var owner = NameplateParser.owner(t.text);
			if (owner.isEmpty() || owner.get().equals(me) || !BlazeUtils.CARRY.isCustomer(owner.get())) continue;
			String name = owner.get();
			Vec3 c = t.entity.position();
			for (Tag b : tags) {
				Vec3 p = b.entity.position();
				double dx = p.x - c.x, dz = p.z - c.z;
				if (Math.sqrt(dx * dx + dz * dz) > 2.0 || Math.abs(p.y - c.y) > 4) continue;
				var boss = NameplateParser.boss(b.text);
				if (boss.isEmpty()) continue;
				seen.add(name);
				long hp = boss.get().hp();
				customerMax.merge(name, hp, Math::max);
				// J8: für das Carry-Panel
				BlazeUtils.SCAN.customerBosses.put(name, new long[]{hp, customerMax.get(name), boss.get().tier().map(x -> (long) x.number).orElse(0L)});
				if (hp <= 0 && customerHp.getOrDefault(name, 1L) > 0) countCustomerKill(name);
				customerHp.put(name, hp);
			}
		}
		// Boss verschwunden: bei wenig Rest-HP als Kill werten
		for (String name : new java.util.ArrayList<>(customerHp.keySet())) {
			if (seen.contains(name)) continue;
			long last = customerHp.remove(name);
			long max = customerMax.getOrDefault(name, -1L);
			customerMax.remove(name);
			if (last > 0 && max > 0 && last <= max * 0.05) countCustomerKill(name);
		}
	}

	private static void countCustomerKill(String name) {
		BlazeUtils.CARRY.markKill(name, System.currentTimeMillis()).ifPresent(c -> {
			BlazeUtils.flash("Carry: " + c.name + " " + c.done + "/" + c.ordered, 4_000);
			if (c.finished()) BlazeUtils.alert(c.name.toUpperCase(java.util.Locale.ROOT) + " FERTIG", 0xFF4ADE80, 2_000);
			BlazeUtils.saveCarry();
		});
	}

	public void reset() {
		lastOwnerPos = null;
		BUDGET.reset();
		customerHp.clear();
		customerMax.clear();
		BlazeUtils.SCAN.clear();
	}
}
