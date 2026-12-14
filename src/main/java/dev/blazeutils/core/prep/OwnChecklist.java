package dev.blazeutils.core.prep;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** E14: eigene Punkte zum Abhaken („Gummys gekauft“, „Booster Cookie aktiv“), Reset täglich oder pro Session. */
public final class OwnChecklist {
	public static final int MAX_ITEMS = 12;
	public List<String> items = new ArrayList<>();
	public Set<String> checked = new LinkedHashSet<>();
	/** Tag (ISO) des letzten Resets. */
	public String day = "";
	/** true = jeden Tag zurücksetzen, false = beim Start jeder Session. */
	public boolean daily = true;

	public boolean add(String text) {
		String t = text == null ? "" : text.strip();
		if (t.isEmpty() || items.size() >= MAX_ITEMS || items.contains(t)) return false;
		items.add(t);
		return true;
	}

	public void remove(String text) {
		items.remove(text);
		checked.remove(text);
	}

	public void toggle(String text) {
		if (!items.contains(text)) return;
		if (!checked.remove(text)) checked.add(text);
	}

	public boolean isChecked(String text) {
		return checked.contains(text);
	}

	public int open() {
		int n = 0;
		for (String i : items) if (!checked.contains(i)) n++;
		return n;
	}

	/** Täglicher Reset: beim ersten Aufruf an einem neuen Tag alle Haken entfernen. @return true bei Reset */
	public boolean ensureDay(String today) {
		if (!daily || today.equals(day)) return false;
		day = today;
		checked.clear();
		return true;
	}

	/** Reset beim Session-Start (nur im Session-Modus). */
	public void onSessionStart() {
		if (!daily) checked.clear();
	}
}
