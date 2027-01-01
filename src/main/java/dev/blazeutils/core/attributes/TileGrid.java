package dev.blazeutils.core.attributes;

import java.util.List;

/**
 * U2: größte Kacheln, mit denen alle Gruppen ohne Scrollen untereinander passen. Geht es gar nicht, die kleinsten.
 *
 * @param columns so viele Kacheln stehen nebeneinander
 * @param width   Breite einer Kachel, sie füllen die Zeile genau
 * @param height  Höhe einer Kachel: Bild und darunter eine Zahl
 */
public record TileGrid(int columns, float width, float height) {
	/** Abstand zwischen zwei Kacheln. */
	public static final int GAP = 2;
	private static final int NARROWEST = 27, WIDEST = 60, LOWEST = 28, NUMBER = 9;

	/**
	 * @param width  Platz für eine Zeile
	 * @param height Platz für alle Zeilen zusammen
	 * @param groups so viele Kacheln hat jede Gruppe. Jede Gruppe fängt eine neue Zeile an.
	 */
	public static TileGrid fit(int width, int height, List<Integer> groups) {
		int most = Math.max(1, (width + GAP) / (NARROWEST + GAP));
		for (int columns = Math.clamp((width + GAP) / (WIDEST + GAP), 1, most); ; columns++) {
			TileGrid grid = new TileGrid(columns, (width - (columns - 1) * GAP) / (float) columns, 0);
			int lines = groups.stream().mapToInt(grid::lines).sum();
			float each = (height - (lines - groups.size()) * GAP) / (float) Math.max(1, lines), nice = grid.width + NUMBER;
			if (each >= nice || columns == most) return new TileGrid(columns, grid.width, Math.max(LOWEST, Math.min(each, nice + 3)));
		}
	}

	private int lines(int tiles) {
		return (tiles + columns - 1) / columns;
	}

	/** So hoch ist eine Gruppe mit so vielen Kacheln. */
	public float height(int tiles) {
		return lines(tiles) * (height + GAP) - GAP;
	}
}
