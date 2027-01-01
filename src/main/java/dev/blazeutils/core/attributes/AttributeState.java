package dev.blazeutils.core.attributes;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * U2: Attribut-Stand des Spielers, so wie er zuletzt in den Menüs stand. Jede gelesene Seite überschreibt nur ihre eigenen Attribute,
 * der Rest bleibt. Liegt als {@code attributes.json} auf der Platte.
 */
public final class AttributeState {
	private Map<String, Attribute> attributes = new LinkedHashMap<>();
	/** Shard-ID → so viele liegen in der Hunting Box. */
	private Map<String, Integer> owned = new LinkedHashMap<>();
	private AttributeParser.Totals totals;
	private long menuAt;
	private long boxAt;

	/** Nach dem Laden: Lücken füllen, falls die Datei von Hand geändert wurde. */
	public AttributeState repaired() {
		if (attributes == null) attributes = new LinkedHashMap<>();
		if (owned == null) owned = new LinkedHashMap<>();
		attributes.values().removeIf(a -> a == null || a.id() == null || a.rarity() == null);
		owned.values().removeIf(n -> n == null);
		return this;
	}

	public void put(Attribute a) {
		attributes.put(a.id(), a);
		menuAt = a.seenAt();
	}

	public void totals(AttributeParser.Totals t) {
		totals = t;
	}

	/** Gegenprobe aus dem Kopf des Menüs, null = noch nie gesehen. */
	public AttributeParser.Totals totals() {
		return totals;
	}

	public void owned(String id, int amount, long now) {
		owned.put(id, amount);
		boxAt = now;
	}

	public Collection<Attribute> all() {
		return attributes.values();
	}

	/** Alles, was noch nicht auf Level 10 ist. */
	public List<Attribute> open() {
		return attributes.values().stream().filter(a -> !a.maxed()).toList();
	}

	public int maxed() {
		return attributes.size() - open().size();
	}

	/** So viele Shards fehlen noch, die in der Hunting Box zählen schon mit. */
	public int need(Attribute a) {
		return Math.max(0, a.missing() - owned.getOrDefault(a.id(), 0));
	}

	/** Wann das Attribute Menu zuletzt gelesen wurde (ms), 0 = noch nie. */
	public long menuAt() {
		return menuAt;
	}

	/** Wann die Hunting Box zuletzt gelesen wurde (ms), 0 = noch nie. */
	public long boxAt() {
		return boxAt;
	}
}
