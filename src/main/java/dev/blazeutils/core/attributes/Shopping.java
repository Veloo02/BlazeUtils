package dev.blazeutils.core.attributes;

import dev.blazeutils.core.attributes.AttributeCalc.Material;
import dev.blazeutils.core.attributes.AttributeCalc.Use;
import dev.blazeutils.core.attributes.FusionBook.Recipe;
import dev.blazeutils.core.attributes.FusionBook.Shard;
import dev.blazeutils.core.attributes.FusionWay.Fusion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * U4: Wofür der Spieler schon einkauft. Ab dem ersten Klick bleibt der Weg gleich: Mit neuen Preisen wäre vielleicht ein anderes Rezept
 * billiger, aber seine Shards passen nur zu dem, für das er sie bestellt hat. Liegt mit in {@code attributes.json}.
 */
public final class Shopping {
	/** {@link Fusion} mit IDs: Die Objekte im {@link FusionBook} sind nach jedem Auffrischen neu. */
	private record Kept(String result, String first, String second, boolean buyRest) {
	}

	/** Attribut → sein Weg, leer = fertig kaufen. */
	private Map<String, List<Kept>> ways = new HashMap<>();
	/** Attribut → Shard → für so viele Stück war der Spieler schon im Bazaar, egal ob aus der gemeinsamen Liste oder der des Attributs. */
	private Map<String, Map<String, Integer>> opened = new HashMap<>();
	/** Mit diesem Limit hat der Spieler zuletzt gerechnet. Null = noch ohne (vor 0.3.41). */
	private FusionCosts.Limit limit;

	Shopping repaired() {
		if (ways == null) ways = new HashMap<>();
		if (opened == null) opened = new HashMap<>();
		ways.values().removeIf(way -> way == null || way.contains(null));
		opened.values().removeIf(shards -> shards == null || shards.containsValue(null));
		return this;
	}

	/** Für die Rechnung im Hintergrund. Ein Weg wird nie geändert, nur ausgetauscht. */
	Shopping copy() {
		Shopping c = new Shopping();
		c.ways.putAll(ways);
		return c;
	}

	/**
	 * Ab jetzt bleibt es bei diesem Weg. Der erste Klick entscheidet, weitere auf demselben Weg ändern nichts.
	 *
	 * @param way null = fertig kaufen
	 */
	public void keep(String attribute, FusionWay way) {
		List<Kept> old = ways.get(attribute);
		if (old != null && old.isEmpty() == (way == null)) return;
		forget(attribute);
		ways.put(attribute, way == null ? List.of() : way.fusions().stream()
				.map(f -> new Kept(f.result().id(), f.recipe().first().id(), f.recipe().second().id(), f.buyRest())).toList());
	}

	/**
	 * Ein neues Limit gilt sofort. Der erste Klick in der gemeinsamen Liste hält alle Wege fest, und ohne das hier bliebe es dabei. Fest
	 * bleibt nur, wofür der Spieler schon im Bazaar war.
	 *
	 * @return true = es ist neu
	 */
	public boolean limit(FusionCosts.Limit now) {
		if (now.equals(limit)) return false;
		limit = now;
		ways.keySet().retainAll(opened.keySet());
		return true;
	}

	/** Wieder frei: Beim nächsten Rechnen zählt nur, was sich lohnt. */
	public void forget(String attribute) {
		ways.remove(attribute);
		opened.remove(attribute);
	}

	/** Der Spieler kauft diesen Shard fertig. */
	boolean buys(String attribute) {
		List<Kept> way = ways.get(attribute);
		return way != null && way.isEmpty();
	}

	/** So macht er ihn selbst. Null = noch offen, oder ein Rezept davon gibt es nicht mehr. */
	FusionWay way(String attribute, FusionBook book) {
		List<Fusion> out = new ArrayList<>();
		Set<Shard> before = new HashSet<>();
		for (Kept k : ways.getOrDefault(attribute, List.of())) {
			Shard s = book.shard(k.result);
			Recipe r = s == null ? null : book.recipe(s, k.first, k.second);
			if (r == null || !before.add(s) || before.contains(r.first()) || before.contains(r.second())) return null;
			out.add(new Fusion(s, r, k.buyRest));
		}
		return out.isEmpty() || !out.getFirst().result().id().equals(attribute) ? null : new FusionWay(out);
	}

	/** Der Spieler ist gerade im Bazaar, um diesen Posten zu kaufen. */
	public void open(Material m) {
		for (Use u : m.uses()) opened.computeIfAbsent(u.attribute().id(), a -> new HashMap<>()).put(m.buy().shard().id(), u.amount());
	}

	/** Für so viele davon war er schon im Bazaar. Für alle = nichts mehr zu tun. */
	public int opened(Material m) {
		return m.uses().stream().mapToInt(u -> Math.min(u.amount(), opened.getOrDefault(u.attribute().id(), Map.of()).getOrDefault(m.buy().shard().id(), 0))).sum();
	}

	/** So viele kopiert der nächste Klick: was noch fehlt. War er schon für alle im Bazaar, ist es wieder die ganze Menge. */
	public int next(Material m) {
		int left = m.buy().amount() - opened(m);
		return left == 0 ? m.buy().amount() : left;
	}
}
