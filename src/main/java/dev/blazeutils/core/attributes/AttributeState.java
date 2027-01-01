package dev.blazeutils.core.attributes;

import dev.blazeutils.core.text.Fmt;

import java.util.ArrayList;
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
	private Shopping shopping = new Shopping();
	private AttributeParser.Totals totals;
	private long menuAt;
	private long boxAt;

	/** Nach dem Laden: Lücken füllen, falls die Datei von Hand geändert wurde. */
	public AttributeState repaired() {
		if (attributes == null) attributes = new LinkedHashMap<>();
		if (owned == null) owned = new LinkedHashMap<>();
		shopping = shopping == null ? new Shopping() : shopping.repaired();
		attributes.values().removeIf(a -> a == null || a.id() == null || a.rarity() == null);
		owned.values().removeIf(n -> n == null);
		return this;
	}

	/** Zum Rechnen im Hintergrund, während hier weiter mitgelesen wird. */
	public AttributeState copy() {
		AttributeState c = new AttributeState();
		c.attributes.putAll(attributes);
		c.owned.putAll(owned);
		c.shopping = shopping.copy();
		c.totals = totals;
		c.menuAt = menuAt;
		c.boxAt = boxAt;
		return c;
	}

	public void put(Attribute a) {
		attributes.put(a.id(), a);
		if (a.maxed()) shopping.forget(a.id());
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

	/** U4: wofür schon eingekauft wird. */
	public Shopping shopping() {
		return shopping;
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

	/** Stand in Worten, dazu was zu tun ist, wenn etwas fehlt. */
	public List<String> status(long now, boolean germanNumbers) {
		if (attributes.isEmpty()) return List.of("Nothing read yet. Open your Attribute Menu with Advanced Mode on and flip through all pages.");
		List<Attribute> open = open();
		int missing = open.stream().mapToInt(Attribute::missing).sum();
		List<String> out = new ArrayList<>();
		out.add(maxed() + " maxed  ·  " + open.size() + " open  ·  " + Fmt.grouped(missing, germanNumbers) + " shards missing");
		if (warning() != null) out.add(warning());
		out.add("Last read " + Fmt.ago(now - menuAt) + ".");
		return out;
	}

	/** Warum die Zahlen noch nicht stimmen können, null = alles gelesen. */
	public String warning() {
		if (totals == null) return null;
		if (attributes.size() < totals.total()) return "Read " + attributes.size() + " of " + totals.total() + " attributes. Flip through the other pages too.";
		return totals.maxed() == maxed() ? null : "The menu says " + totals.maxed() + " maxed. Flip through all pages again.";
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
