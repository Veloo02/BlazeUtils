package dev.blazeutils.core.attributes;

/**
 * U4: Ein Klick auf einen Shard ist genau ein Bazaar-Befehl. Bis der Bazaar offen ist, zählen weitere Klicks nicht, sonst schickt ein
 * Doppelklick den Befehl zweimal. Alle Zeiten in Millisekunden von einer Uhr, die nie zurückspringt.
 */
public final class BazaarClick {
	/** So lange darf der Server brauchen. Danach hat er wohl abgelehnt, der Grund steht im Chat. */
	static final long WAIT = 3_000;
	/** So lange bleibt der Hinweis auf den Chat danach stehen. */
	static final long NOTE = 8_000;

	private boolean clicked;
	private long at;
	private int amount;

	/** @return true, wenn der Befehl jetzt raus darf */
	public boolean click(int amount, long now) {
		if (waiting(now)) return false;
		clicked = true;
		at = now;
		this.amount = amount;
		return true;
	}

	/** Der Befehl ist raus, der Bazaar kann jeden Moment aufgehen. */
	public boolean waiting(long now) {
		return clicked && now - at < WAIT;
	}

	/** Der Bazaar hätte längst offen sein müssen. */
	public boolean failed(long now) {
		return clicked && now - at >= WAIT && now - at < WAIT + NOTE;
	}

	/** So viele Shards hat der letzte Klick kopiert. */
	public int amount() {
		return amount;
	}
}
