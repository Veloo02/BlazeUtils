package dev.blazeutils.core.chat;

/**
 * G8: gleiche Folgemeldungen erkennen. Zählt, wie oft dieselbe (bereinigte) Zeile direkt hintereinander kam.
 * Leer- und Trennzeilen werden nie gestapelt und unterbrechen eine Folge auch nicht.
 */
public final class ChatStacker {
	/** Nach so langer Pause beginnt eine neue Folge. */
	public static final long WINDOW_MS = 60_000;

	private String last = "";
	private long lastAt = Long.MIN_VALUE;
	private int count;

	/** @return 1 = neue Zeile, n &gt; 1 = n-te gleiche Zeile in Folge, 0 = nicht stapelbar (leer/Trennzeile) */
	public int observe(String clean, long now) {
		String s = clean == null ? "" : clean.strip();
		if (s.isEmpty() || dev.blazeutils.core.text.Text.isSeparator(s)) return 0;
		if (s.equals(last) && now - lastAt <= WINDOW_MS) {
			count++;
		} else {
			last = s;
			count = 1;
		}
		lastAt = now;
		return count;
	}

	/** Andere (nicht stapelbare) angezeigte Zeile dazwischen – Folge endet. */
	public void interrupt() {
		last = "";
		count = 0;
	}

	public static String suffix(int count) {
		return " (×" + count + ")";
	}
}
