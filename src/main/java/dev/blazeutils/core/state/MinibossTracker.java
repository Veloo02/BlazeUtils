package dev.blazeutils.core.state;

/**
 * H5 Miniboss-Panel: Name, HP und Zeit seit Spawn des aktuellen Minibosses in der Spawnphase.
 * Gestartet durch die Chatzeile „MINIBOSS! The … spawned!“ (S20), HP vom Namensschild (S20b).
 */
public final class MinibossTracker {
	/** Ohne Namensschild verschwindet das Panel nach dieser Zeit. */
	public static final long UNSEEN_TIMEOUT_MS = 20_000;
	/** War das Namensschild schon zu sehen und ist jetzt weg: nach dieser Zeit gilt er als erledigt. */
	public static final long GONE_AFTER_MS = 4_000;
	public static final long MAX_MS = 180_000;

	private String name = "";
	private long spawnedAt = -1;
	private long lastSeen = -1;
	private long hp = -1;
	private long maxHp = -1;
	private boolean reported;

	/** H6: erledigter Miniboss mit Zeit vom Spawn bis zum letzten Sehen. */
	public record Finished(String name, long ms) {
	}

	/**
	 * H6: einmal melden, wenn ein gesehener Miniboss weg ist (getötet oder außer Sicht).
	 * Mit {@code force} auch, wenn er noch als aktiv gilt (z. B. weil der Boss spawnt).
	 */
	public Finished poll(long now, boolean force) {
		if (spawnedAt < 0 || reported || lastSeen < 0) return null;
		if (!force && active(now)) return null;
		reported = true;
		return new Finished(name, lastSeen - spawnedAt);
	}

	public void onSpawned(String name, long now) {
		this.name = name == null ? "" : name;
		spawnedAt = now;
		reported = false;
		lastSeen = -1;
		hp = -1;
		maxHp = -1;
	}

	/** Vom Scanner, wenn ein passendes Namensschild in der Nähe ist. */
	public void onSeen(String seenName, long seenHp, long now) {
		if (spawnedAt < 0) return;
		if (!name.isEmpty() && !name.equals(seenName)) return;
		name = seenName;
		lastSeen = now;
		hp = seenHp;
		if (seenHp > maxHp) maxHp = seenHp;
	}

	public boolean active(long now) {
		if (spawnedAt < 0 || now - spawnedAt > MAX_MS) return false;
		if (hp == 0) return false;
		if (lastSeen < 0) return now - spawnedAt <= UNSEEN_TIMEOUT_MS;
		return now - lastSeen <= GONE_AFTER_MS;
	}

	public void reset() {
		spawnedAt = -1;
		reported = false;
		name = "";
		lastSeen = -1;
		hp = -1;
		maxHp = -1;
	}

	public String name() {
		return name;
	}

	public long hp() {
		return hp;
	}

	public long maxHp() {
		return maxHp;
	}

	/** Zeit seit Spawn, -1 ohne Miniboss. */
	public long ageMs(long now) {
		return spawnedAt < 0 ? -1 : now - spawnedAt;
	}

	/** Name wird gerade erwartet (Chat schon da) – für den Scanner. */
	public boolean waiting() {
		return spawnedAt >= 0;
	}
}
