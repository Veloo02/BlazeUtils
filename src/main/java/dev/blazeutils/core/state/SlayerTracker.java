package dev.blazeutils.core.state;

import dev.blazeutils.core.model.Slayer;
import dev.blazeutils.core.model.Tier;
import dev.blazeutils.core.parse.ChatParser.ChatEvent;
import dev.blazeutils.core.parse.SidebarParser.QuestState;
import dev.blazeutils.core.parse.SidebarParser.SidebarInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Zustandsautomat für Slayer-Quests (Feature A2). Der normale Tracker verfolgt nur Blaze (mit Phasen und Bestzeiten),
 * {@link #others()} nach denselben Regeln alle anderen Slayer.
 *  Ohne Minecraft-Code, mit Zeitstempeln von außen
 * → vollständig per JUnit testbar.
 *
 * <p>Eingänge: Chat-Ereignisse, Sidebar-Schnappschüsse, Boss-HP und Dämonen-Sichtbarkeit (vom Entity-Scanner),
 * Lobbywechsel. Ausgänge: {@link Listener}.
 *
 * <p>Regeln (siehe FEATURES A2):
 * <ul>
 *   <li>Sidebar ist die Hauptquelle, Chat liefert genaue Zeitpunkte.</li>
 *   <li>Fehlende Zwischenzustände werden nachgezogen (Boss stirbt sofort nach dem Spawn).</li>
 *   <li>„Keine Quest“ in der Sidebar beendet einen Run erst nach {@link #NO_QUEST_GRACE_MS} (Spawnphase länger,
 *   im Bosskampf gar nicht – dort entscheidet der Chat).</li>
 * </ul>
 */
public final class SlayerTracker {
	public static final long NO_QUEST_GRACE_MS = 10_000;
	/** Spawnphase: Slayer-Abschnitt kann wegen voller Sidebar fehlen – länger warten. */
	public static final long SPAWN_NO_QUEST_GRACE_MS = 90_000;
	/** Bosskampf ohne sichtbare Quest und ohne Kill-Meldung: nach so langer Zeit abbrechen (Zeitlimit T4 = 3 min). */
	public static final long BOSS_TIMEOUT_MS = 4 * 60_000;
	public static final long DROP_WINDOW_MS = 10_000;
	public static final long MAX_RUN_MS = 30 * 60_000;
	/** HP muss so weit unter die Schwelle fallen, bevor ohne gesehene Dämonen das Phasenende angenommen wird. */
	static final double DEMON_FALLBACK_MARGIN = 0.01;

	public enum State { IDLE, SPAWNING, BOSS }

	public interface Listener {
		default void onQuestStarted(Run run) {
		}

		/** Jetzt steht fest, zu welchem Slayer die Quest gehört (einmal je Run, kurz nach dem Start). */
		default void onQuestConfirmed(Run run) {
		}

		default void onBossSpawned(Run run) {
		}

		/** Ein Abschnitt (Index in {@link Tier#segmentNames()}) ist abgeschlossen. */
		default void onSegmentCompleted(Run run, int segment) {
		}

		default void onDemonPhase(Run run, int index, boolean started) {
		}

		default void onRunFinished(Run run) {
		}

		default void onRunUpdated(Run run) {
		}
	}

	private final List<Listener> listeners = new ArrayList<>();
	private State state = State.IDLE;
	private Run current;
	private Run lastFinished;
	private long noQuestSince = -1;
	/** So lange nach Quest-Annahme per Chat gilt ein Boss-/Slain-Stand der Sidebar als veraltet (Auto-Slayer). */
	static final long STALE_SIDEBAR_MS = 8_000;
	/** Nach einem Run-Ende darf die (verzögerte) Sidebar so lange keinen neuen Run im Bosskampf starten. */
	static final long SIDEBAR_RESTART_BLOCK_MS = 30_000;
	/** Gleiches für die Spawnphase: So lange steht nach dem Abbrechen noch der alte Fortschritt da. */
	static final long SIDEBAR_LAG_MS = 3_000;
	/** Eigener Boss mit HP in den letzten … ms gesehen → er lebt, egal was die Sidebar sagt. */
	static final long BOSS_SEEN_MS = 1_000;
	/** Neue Quest so kurz nach einem Blaze-Kill ist wieder Blaze. Nach einem Kokon liegen 6 s zwischen Boss-Tod und Quest-Zeilen. */
	static final long AUTO_SLAYER_MS = 15_000;
	/** Wann der eigene Boss zuletzt mit HP gesehen wurde (für die Kill-Zeit, wenn nur die verspätete RNG-Zeile kommt). */
	private long lastHpAt = -1;
	/** So lange darf der letzte HP-Wert alt sein, um als Kill-Zeitpunkt zu gelten. */
	static final long KILL_ESTIMATE_WINDOW_MS = 8_000;

	private final boolean blaze;

	public SlayerTracker() {
		this(true);
	}

	private SlayerTracker(boolean blaze) {
		this.blaze = blaze;
	}

	/** Tracker für alle Slayer außer Blaze. */
	public static SlayerTracker others() {
		return new SlayerTracker(false);
	}

	private boolean tracks(Slayer s) {
		return (s == Slayer.BLAZE) == blaze;
	}

	public void addListener(Listener l) {
		listeners.add(l);
	}

	public State state() {
		return state;
	}

	/** Laufender Run oder null. */
	public Run current() {
		return current;
	}

	public Run lastFinished() {
		return lastFinished;
	}

	/** True, wenn eine Quest dieses Trackers (normal: Blaze) läuft oder gerade (≤ 15 s) geendet hat – für den Chat-Filter. */
	public boolean blazeContext(long now) {
		if (current != null && current.blazeConfirmed) return true;
		return lastFinished != null && lastFinished.blazeConfirmed && now - lastFinished.endAt <= 15_000;
	}

	// ------------------------------------------------------------------ Chat

	public void onChat(ChatEvent e, long now) {
		switch (e.type()) {
			case QUEST_STARTED -> {
				if (current != null) finish(Run.Outcome.ABORTED, "new quest started", now);
				start(now, false);
				// Auto-Slayer: neue Quest direkt nach einem Blaze-Kill ist wieder Blaze, gleiches Tier.
				// Nutzer-Dump 16.12.: nach „YOU COCOONED YOUR SLAYER BOSS“ fehlten Ziel- und Spawn-Zeile → Run unbestätigt, nichts gezählt.
				if (lastFinished != null && lastFinished.blazeConfirmed && now - lastFinished.endAt <= AUTO_SLAYER_MS) {
					if (lastFinished.tier != null) setTier(lastFinished.tier, false);
					current.otherTier = lastFinished.otherTier;
					confirm(lastFinished.slayer);
				}
			}
			case QUEST_GOAL -> {
				if (current != null) {
					Slayer s = Slayer.fromMobs(e.name()).orElse(null);
					if (s == null || !tracks(s)) discard();
					else {
						// „» Slay 28,000 Combat XP worth of Blazes.“ → Tier aus der XP-Menge (Sidebar fehlt bei Events oft)
						if (blaze) tierFromGoal(e.text()).ifPresent(t -> setTier(t, true));
						else current.otherTier = s.tierFromGoal(e.text());
						confirm(s);
					}
				}
			}
			case BOSS_SPAWNED -> {
				if (!blaze) {
					otherBossSpawned(e.text(), now);
					return;
				}
				// Fallback: Quest-Start nicht gesehen (Zeile von anderer Mod ausgeblendet, Auto-Slayer) → Run hier beginnen
				if (current == null && e.text().contains("Inferno Demonlord")) {
					start(now, true);
					String t = e.text().replaceFirst("^.*Inferno Demonlord\\s+", "").replaceFirst("\\s*spawned!.*$", "");
					Tier.parse(t).ifPresent(tier -> {
						current.tier = tier;
						if (current.maxHp < tier.bossHp) current.maxHp = tier.bossHp;
					});
				}
				// Tier aus „The Inferno Demonlord IV spawned!“, falls Sidebar/Quest-Zeile es nicht geliefert haben
				if (current != null && e.text().contains("Inferno Demonlord")) {
					String t = e.text().replaceFirst("^.*Inferno Demonlord\\s+", "").replaceFirst("\\s*spawned!.*$", "");
					Tier.parse(t).ifPresent(tier -> setTier(tier, true));
					confirm(Slayer.BLAZE);
				}
				if (current != null && current.spawnAt < 0) spawn(now);
			}
			case BOSS_SLAIN, QUEST_COMPLETE -> {
				if (current != null) kill(now);
			}
			case RNG_METER -> {
				// Die RNG-Zeile kommt nur zusammen mit „SLAYER QUEST COMPLETE!“ – Fallback, falls diese ausgeblendet wurde
				if (current != null && state == State.BOSS && current.killAt < 0) {
					// Boss zuletzt mit wenig HP gesehen → das ist der Kill; die RNG-Zeile kommt ~2 s später
					boolean lowHp = current.maxHp > 0 && current.lastHp >= 0 && current.lastHp <= current.maxHp * 0.10;
					long at = lowHp && lastHpAt >= current.spawnAt && now - lastHpAt <= KILL_ESTIMATE_WINDOW_MS ? lastHpAt : now;
					kill(at);
				}
			}
			case QUEST_FAILED -> {
				if (current != null) finish(Run.Outcome.FAILED, "Quest failed", now);
			}
			case QUEST_CANCELLED -> {
				if (current != null) finish(Run.Outcome.CANCELLED, "quest cancelled", now);
			}
			case WRONG_ATTUNEMENT -> {
				// Attunement-/Hellion-Zeilen gibt es nur beim Inferno Demonlord → Boss ist da, Quest ist Blaze
				if (!blaze) return;
				if (current != null) {
					confirm(Slayer.BLAZE);
					if (current.spawnAt < 0) spawn(now);
				}
				if (current != null && state == State.BOSS) {
					current.wrongHits++;
					int seg = current.currentSegment();
					if (seg >= 0 && seg < current.wrongHitsBySegment.length) current.wrongHitsBySegment[seg]++;
				}
			}
			case HELLION_REDUCED -> {
				if (!blaze) return;
				if (current != null) {
					confirm(Slayer.BLAZE);
					if (current.spawnAt < 0) spawn(now);
				}
				if (current != null && state == State.BOSS) current.reducedHits++;
			}
			case MINIBOSS_SPAWNED -> {
				if (current != null) current.minibosses++;
			}
			case DEATH -> {
				if (current != null) {
					current.deaths++;
					current.lastDeathAt = now;
				}
			}
			case COCOONED -> {
				// Zeile kommt vor „QUEST COMPLETE“ (Dump 21:19:53 → 21:20:00); andersherum gehört sie zum gerade beendeten Run
				if (current != null) current.cocooned = true;
				else if (lastFinished != null && now - lastFinished.endAt <= DROP_WINDOW_MS) lastFinished.cocooned = true;
			}
			case AUTO_SLAYER_COST -> {
				if (current != null && e.number() > 0) current.questCost = e.number();
			}
			case DROP -> onDrop(e, now);
			default -> {
			}
		}
	}

	private void onDrop(ChatEvent e, long now) {
		Run target = current;
		boolean spawnPhase = current != null && state == State.SPAWNING;
		if (target == null && lastFinished != null && now - lastFinished.endAt <= DROP_WINDOW_MS) {
			target = lastFinished;
			spawnPhase = false;
		}
		if (target == null) return;
		target.drops.add(new Run.Drop(e.name(), Math.max(1, e.number()), e.rarity(), e.magicFind(), spawnPhase, now));
		if (target == lastFinished) listeners.forEach(l -> l.onRunUpdated(lastFinished));
	}

	// ------------------------------------------------------------------ Sidebar

	/** K6: Eine Abbuchung so nah am Quest-Start gehört zur Quest (Sidebar wird alle 0,5 s gelesen und hinkt etwas nach). */
	static final long CHARGE_WINDOW_MS = 4_000;
	private long lastPurse = -1;
	private long purseDrop;
	private long purseDropAt = -1;

	/** K6: größten Abzug von der Purse rund um den Quest-Start am Run merken – ob es der Questpreis war, entscheidet {@code QuestPrice}. */
	private void onPurse(long purse, long now) {
		if (purse < 0) return;
		if (lastPurse > purse) {
			purseDrop = lastPurse - purse;
			purseDropAt = now;
		}
		lastPurse = purse;
		if (current != null && purseDropAt >= 0 && Math.abs(purseDropAt - current.acceptedAt) <= CHARGE_WINDOW_MS) {
			current.purseCharge = Math.max(current.purseCharge, purseDrop);
		}
	}

	public void onSidebar(SidebarInfo info, long now) {
		if (current != null && now - current.acceptedAt > MAX_RUN_MS) {
			finish(Run.Outcome.ABORTED, "too long without an end", now);
		}
		onPurse(info.purse(), now);
		boolean questVisible = info.bossName().isPresent();
		if (!questVisible) {
			if (current != null) {
				if (noQuestSince < 0) noQuestSince = now;
				// Hypixel kürzt die Sidebar auf 15 Zeilen: bei Events (Holidays …) fällt der Slayer-Abschnitt im Kampf oft weg.
				// Im Bosskampf beendet deshalb nur Chat (Kill/RNG-Zeile/Fail) den Run – oder nach BOSS_TIMEOUT_MS.
				else if (state == State.BOSS && current.killAt < 0) {
					if (current.spawnAt >= 0 && now - current.spawnAt >= BOSS_TIMEOUT_MS) finish(Run.Outcome.ABORTED, "no end detected", now);
				} else if (now - noQuestSince >= (state == State.SPAWNING ? SPAWN_NO_QUEST_GRACE_MS : NO_QUEST_GRACE_MS)) {
					if (current.killAt >= 0) finish(Run.Outcome.KILLED, "", now);
					else finish(Run.Outcome.ABORTED, "quest no longer visible", now);
				}
			}
			return;
		}
		noQuestSince = -1;
		Slayer s = Slayer.fromBoss(info.bossName().get()).orElse(null);
		if (s == null) return;
		if (!blaze && current != null && current.slayer != s && now - current.acceptedAt < STALE_SIDEBAR_MS) {
			// Gerade auf einen anderen Slayer gewechselt: Die Sidebar zeigt noch kurz die alte Quest
			if (current.slayer != null || info.state() != QuestState.SPAWNING) return;
		}
		if (!tracks(s)) {
			if (current != null) discard();
			return;
		}
		if (!blaze && current != null && current.slayer != null && current.slayer != s) discard();
		if (current == null) {
			if (info.state() == QuestState.SLAIN) return; // alter Zustand, nichts zu tun
			// Sidebar hinkt nach dem Ende nach („Slay the boss!“ bzw. alter Fortschritt steht noch kurz da) → sonst Geister-Run, Bosse 1 zu viel
			long block = info.state() == QuestState.SPAWNING ? SIDEBAR_LAG_MS : SIDEBAR_RESTART_BLOCK_MS;
			if (lastFinished != null && now - lastFinished.endAt < block) return;
			start(now, true);
			current.sidebarSawSpawning = true; // von der Sidebar selbst erkannt → Stand ist aktuell
			// Mitten in der Quest erkannt (Fortschritt schon da): Uhr sofort starten
			if (info.state() != QuestState.SPAWNING || info.xpCurrent() > 0) startTimer(now);
		}
		if (!blaze) {
			if (info.tierNumber() > 0) current.otherTier = info.tierNumber();
			else if (current.otherTier < 0) current.otherTier = s.tierIn(info.bossName().get());
		} else if (current.tier == null) info.tier().ifPresent(t -> {
			current.tier = t;
			if (current.maxHp < t.bossHp) current.maxHp = t.bossHp;
		});
		confirm(s);
		if (info.state() == QuestState.SPAWNING) current.sidebarSawSpawning = true;
		// Auto-Slayer: „SLAYER QUEST STARTED!“ kommt im selben Moment wie COMPLETE, die Sidebar zeigt aber
		// noch ein paar Sekunden den alten Kampf („Slay the boss!“/„Boss slain!“) → nicht als Spawn/Kill der neuen Quest werten.
		// Gilt auch, wenn der Boss schon da ist: Nach einem Kokon steht er sofort, während die Sidebar noch „Boss slain!“ zeigt.
		boolean stale = !current.sidebarSawSpawning && now - current.acceptedAt < STALE_SIDEBAR_MS;
		if (stale && (info.state() == QuestState.BOSS || info.state() == QuestState.SLAIN)) return;
		boolean bossAlive = current.lastHp > 0 && now - lastHpAt <= BOSS_SEEN_MS;
		switch (info.state()) {
			case BOSS -> {
				current.sidebarSawBoss = true;
				if (current.spawnAt < 0) {
					current.spawnGuessed = !current.sidebarSawSpawning;
					spawn(now);
				}
			}
			case SLAIN -> {
				if (!bossAlive) kill(now);
			}
			case SPAWNING -> {
				// Uhr startet mit dem ersten Fortschritt (erste Blaze getötet)
				if (info.xpCurrent() >= 0) {
					if (current.firstXp < 0) {
						current.firstXp = info.xpCurrent();
						if (info.xpCurrent() > 0) startTimer(now); // erste Blaze schon tot
					} else if (info.xpCurrent() > current.firstXp) startTimer(now);
					current.progressSeenAt = now;
				}
				// Sidebar zeigt nach „Slay the boss!“ wieder Spawnphase → Boss war schon tot (Auto-Slayer).
				// Ohne vorheriges „Slay the boss!“ hinkt sie nur dem Spawn hinterher.
				if (state == State.BOSS && current.killAt < 0 && current.sidebarSawBoss && !bossAlive && now - current.spawnAt > 1_000) {
					kill(now);
				}
			}
			default -> {
			}
		}
	}

	// ------------------------------------------------------------------ Boss

	/** HP des eigenen Bosses (aus dem Boss-Nametag). */
	public void onBossHp(long hp, long now) {
		if (current == null || hp < 0) return;
		if (current.spawnAt < 0) spawn(now);
		if (hp > current.maxHp) current.maxHp = hp;
		current.lastHp = hp;
		lastHpAt = now;
		Tier tier = current.tier;
		if (tier == null || current.maxHp <= 0) return;
		double frac = (double) hp / current.maxHp;
		double[] splits = tier.splitFractions();
		for (int i = 0; i < splits.length; i++) {
			if (current.thresholdAt[i] < 0 && frac <= splits[i] + 1e-9) {
				// vorherige Dämonenphase muss vorbei sein, sonst jetzt abschließen
				if (i > 0 && current.demonsEndAt[i - 1] < 0) endDemons(i - 1, now);
				current.thresholdAt[i] = now;
				fireSegment(i == 0 ? 1 : 3);
				final int phaseIndex = i;
				final Run run = current;
				listeners.forEach(l -> l.onDemonPhase(run, phaseIndex, true));
			}
			// Fallback: keine Dämonen gesehen, aber Boss verliert wieder HP → Dämonenphase vorbei
			if (current.thresholdAt[i] >= 0 && current.demonsEndAt[i] < 0 && !current.demonsSeen[i]
					&& frac < splits[i] - DEMON_FALLBACK_MARGIN) {
				endDemons(i, now);
			}
		}
	}

	/** Vom Scanner: sind gerade Quazii/Typhoeus des eigenen Bosses sichtbar? */
	public void onDemonsVisible(boolean visible, long now) {
		if (current == null) return;
		for (int i = 0; i < 2; i++) {
			if (current.thresholdAt[i] >= 0 && current.demonsEndAt[i] < 0) {
				if (visible) current.demonsSeen[i] = true;
				else if (current.demonsSeen[i]) endDemons(i, now);
				return;
			}
		}
	}

	/** Lobbywechsel (A8): Boss ist weg; Spawnphase darf weiterlaufen. */
	public void onLobbyChange(long now) {
		if (current != null && state == State.BOSS && current.killAt < 0) {
			finish(Run.Outcome.ABORTED, "Lobby change", now);
		}
	}

	/**
	 * P10: Server oder SkyBlock verlassen. Ein offener Run (egal in welcher Phase) wird als abgebrochen gespeichert,
	 * damit er nicht als Leiche weiterläuft.
	 */
	public void onLeave(long now, String reason) {
		if (current == null) return;
		if (current.killAt >= 0) finish(Run.Outcome.KILLED, "", now);
		else finish(Run.Outcome.ABORTED, reason, now);
	}

	// ------------------------------------------------------------------ intern

	private void confirm(Slayer s) {
		if (current == null || s == null) return;
		boolean first = !current.blazeConfirmed || current.slayer != s;
		current.slayer = s;
		current.blazeConfirmed = true;
		Run run = current;
		if (first) listeners.forEach(l -> l.onQuestConfirmed(run));
	}

	/** „SLAYER BOSS! The Sven Packmaster IV spawned!“ */
	private void otherBossSpawned(String text, long now) {
		Slayer s = Slayer.fromBoss(text).orElse(null);
		if (s != null && !tracks(s)) {
			discard();
			return;
		}
		if (current == null) {
			if (s == null) return;
			start(now, true); // Quest-Start nicht gesehen
		}
		if (s != null) {
			int tier = s.tierIn(text);
			if (tier > 0) current.otherTier = tier;
			confirm(s);
		}
		if (current.spawnAt < 0) spawn(now);
	}

	/** @param sure aus Quest-/Boss-Zeile (überschreibt ein geerbtes Tier), sonst nur setzen, wenn noch keins da ist */
	private void setTier(Tier tier, boolean sure) {
		if (current == null || (!sure && current.tier != null)) return;
		current.tier = tier;
		if (current.maxHp < tier.bossHp) current.maxHp = tier.bossHp;
	}

	private static final java.util.regex.Pattern GOAL_XP = java.util.regex.Pattern.compile("Slay\\s+([0-9][0-9,.]*)\\s+Combat XP");

	/** Tier aus der Quest-Zeile „Slay 28,000 Combat XP worth of Blazes.“ (eindeutige XP-Mengen je Tier). */
	static java.util.Optional<Tier> tierFromGoal(String text) {
		java.util.regex.Matcher m = GOAL_XP.matcher(text == null ? "" : dev.blazeutils.core.text.Text.clean(text));
		if (!m.find()) return java.util.Optional.empty();
		int xp;
		try {
			xp = Integer.parseInt(m.group(1).replace(",", "").replace(".", ""));
		} catch (NumberFormatException ex) {
			return java.util.Optional.empty();
		}
		for (Tier t : Tier.values()) if (t.spawnCombatXp == xp) return java.util.Optional.of(t);
		return java.util.Optional.empty();
	}

	/** R3: Solange true, sind neu begonnene Runs simuliert – schon bevor ein Listener sie sieht. */
	public boolean simulating;

	private void start(long now, boolean partial) {
		current = new Run(now, partial);
		current.simulated = simulating;
		state = State.SPAWNING;
		noQuestSince = -1;
		listeners.forEach(l -> l.onQuestStarted(current));
	}

	/** Uhr ab jetzt laufen lassen (erste Blaze getötet). */
	private void startTimer(long now) {
		if (current == null || current.timerStarted) return;
		current.timerStarted = true;
		current.clockLate = now - current.progressSeenAt > SIDEBAR_LAG_MS;
		current.questStart = now;
	}

	private void spawn(long now) {
		// Fortschritt nie gesehen (Sidebar fehlte) → Uhr läuft ab Quest-Annahme
		current.timerStarted = true;
		current.spawnAt = now;
		state = State.BOSS;
		fireSegment(0);
		listeners.forEach(l -> l.onBossSpawned(current));
	}

	private void endDemons(int i, long now) {
		current.demonsEndAt[i] = now;
		fireSegment(i == 0 ? 2 : 4);
		listeners.forEach(l -> l.onDemonPhase(current, i, false));
	}

	private void kill(long now) {
		if (current.killAt >= 0) return;
		if (current.spawnAt < 0) {
			// Boss nie gesehen (sofort getötet) – Spawnzeit bleibt unbekannt
			state = State.BOSS;
		}
		current.timerStarted = true;
		current.killAt = now;
		finish(Run.Outcome.KILLED, "", now);
	}

	private void fireSegment(int segment) {
		if (current.tier == null) return;
		if (segment >= current.tier.segmentNames().size()) return;
		listeners.forEach(l -> l.onSegmentCompleted(current, segment));
	}

	private void finish(Run.Outcome outcome, String reason, long now) {
		Run run = current;
		run.outcome = outcome;
		run.endReason = reason;
		run.endAt = now;
		if (outcome == Run.Outcome.KILLED && run.tier != null) {
			fireSegment(run.tier.segmentNames().size() - 1);
		}
		current = null;
		state = State.IDLE;
		noQuestSince = -1;
		if (run.blazeConfirmed) {
			lastFinished = run;
			listeners.forEach(l -> l.onRunFinished(run));
		}
	}

	/** Quest gehört zu einem anderen Slayer → ohne Meldung verwerfen. */
	private void discard() {
		current = null;
		state = State.IDLE;
		noQuestSince = -1;
	}
}
