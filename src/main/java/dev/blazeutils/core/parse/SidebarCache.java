package dev.blazeutils.core.parse;

import java.util.List;

/**
 * P2 Sidebar-Cache: wertet die Sidebar nur neu aus, wenn sich die Zeilen geändert haben.
 * Der Tracker bekommt trotzdem jedes Mal einen Schnappschuss (er braucht ihn für Zeitfristen).
 */
public final class SidebarCache {
	private List<String> last;
	private SidebarParser.SidebarInfo info;
	private int parses;

	public SidebarParser.SidebarInfo get(List<String> lines) {
		if (info == null || !lines.equals(last)) {
			last = List.copyOf(lines);
			info = SidebarParser.parse(last);
			parses++;
		}
		return info;
	}

	/** Wie oft wirklich neu ausgewertet wurde (für Tests und den Signal-Monitor). */
	public int parses() {
		return parses;
	}

	public void clear() {
		last = null;
		info = null;
	}
}
