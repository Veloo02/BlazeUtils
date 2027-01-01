package dev.blazeutils.core.attributes;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * U1: eine Aufnahme der Attribut-Menüs. Bekommt jeden Tick das offene Menü und sagt, wann eine Seite in die Datei gehört.
 * Geblättert wird nur vom Spieler.
 */
public final class AttributeDump {
	/** So lange darf sich nichts mehr ändern, bis eine offene Seite als geladen gilt: Hypixel schickt die Slots einzeln. */
	static final int LOADED_AFTER_TICKS = 10;
	/** Wer schneller weiterblättert, bekommt die Seite trotzdem – außer sie war noch am Laden. Dann fehlt sie lieber sichtbar. */
	static final int SETTLED_AFTER_TICKS = 2;

	/** @param id ändert sich mit jedem neu geöffneten Menü */
	public record Menu(int id, String title, List<MenuItem> items) {
		public Menu {
			items = items.stream().filter(i -> !i.filler()).toList();
		}
	}

	/**
	 * @param completes Name des Menüs, von dem mit dieser Seite alle gespeichert sind, sonst null
	 * @param of        Zahl der Seiten laut Titel, 0 = unbekannt
	 */
	public record Page(String title, int number, List<MenuItem> items, String completes, int of) {
		public String text() {
			StringBuilder b = new StringBuilder("=== ").append(title).append(" | Seite ").append(number).append(" ===\n\n");
			for (MenuItem i : items) i.write(b);
			return b.toString();
		}
	}

	/** @param total Zahl der Seiten laut Titel, 0 = unbekannt */
	public record Progress(String menu, int saved, int total, List<Integer> missing) {
	}

	private final Set<List<MenuItem>> saved = new HashSet<>();
	/** Menü → Seitenzahl laut Titel → gespeicherte Seiten. Ein Filter im Menü ändert die Seitenzahl, dann zählt es für sich. */
	private final Map<String, TreeMap<Integer, TreeSet<Integer>>> menus = new LinkedHashMap<>();
	private final Set<String> others = new LinkedHashSet<>();
	private int pages;
	private Menu open;
	private int unchanged;
	/** Zuletzt gespeicherter Inhalt des offenen Menüs. */
	private List<MenuItem> written = List.of();

	/**
	 * @param now offenes Attribut-Menü oder null
	 * @return Seite, die jetzt in die Datei gehört, oder null
	 */
	public Page tick(Menu now) {
		if (now != null && now.equals(open)) return ++unchanged == LOADED_AFTER_TICKS ? save() : null;
		Page done = null;
		if (open != null && (now == null || now.id != open.id)) {
			// Fehlt nur etwas, ist es das gerade angeklickte Item: Minecraft nimmt es weg, bevor der Server antwortet
			if (unchanged >= SETTLED_AFTER_TICKS && !written.containsAll(open.items)) done = save();
			written = List.of();
		}
		open = now;
		unchanged = 0;
		return done;
	}

	private Page save() {
		written = open.items;
		if (open.items.isEmpty() || !saved.add(open.items)) return null;
		pages++;
		MenuTitle t = MenuTitle.parse(open.title);
		TreeSet<Integer> known = menus.computeIfAbsent(t.name(), k -> new TreeMap<>()).computeIfAbsent(t.pages(), k -> new TreeSet<>());
		int number = t.pages() > 0 ? t.page() : known.size() + 1;
		boolean complete = known.add(number) && t.pages() > 1 && known.size() == t.pages();
		return new Page(open.title, number, open.items, complete ? t.name() : null, t.pages());
	}

	/** Menü, das nicht in den Dump gehört. Der Titel steht am Ende der Datei, falls Hypixel eines umbenennt. */
	public void other(String title) {
		if (others.size() < 100) others.add(title);
	}

	public Collection<String> others() {
		return others;
	}

	public int pages() {
		return pages;
	}

	public List<Progress> progress() {
		List<Progress> out = new ArrayList<>();
		menus.forEach((name, views) -> {
			var full = views.lastEntry(); // die meisten Seiten = ohne Filter
			List<Integer> missing = new ArrayList<>();
			for (int p = 1; p <= full.getKey(); p++) if (!full.getValue().contains(p)) missing.add(p);
			out.add(new Progress(name, full.getValue().size(), full.getKey(), missing));
		});
		return out;
	}

	/** Schluss der Datei. */
	public String summary() {
		StringBuilder b = new StringBuilder("=== Ende | ").append(count(pages)).append(" ===\n");
		for (Progress p : progress()) {
			b.append(p.menu).append(": ").append(p.total == 0 ? count(p.saved) : p.saved + " von " + count(p.total));
			if (!p.missing.isEmpty()) b.append(", es fehlt Seite ").append(ranges(p.missing));
			b.append('\n');
		}
		if (!others.isEmpty()) b.append("Andere Menüs (nicht gespeichert): ").append(String.join(", ", others)).append('\n');
		return b.toString();
	}

	public static String count(int pages) {
		return pages + (pages == 1 ? " Seite" : " Seiten");
	}

	/** [2, 5, 6, 7] → „2, 5–7“ */
	public static String ranges(List<Integer> pages) {
		StringBuilder b = new StringBuilder();
		for (int i = 0; i < pages.size(); i++) {
			int from = pages.get(i);
			while (i + 1 < pages.size() && pages.get(i + 1) == pages.get(i) + 1) i++;
			if (!b.isEmpty()) b.append(", ");
			b.append(from);
			if (pages.get(i) != from) b.append('–').append(pages.get(i));
		}
		return b.toString();
	}
}
