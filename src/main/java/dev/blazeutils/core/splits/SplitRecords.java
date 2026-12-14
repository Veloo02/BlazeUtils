package dev.blazeutils.core.splits;

import java.util.Arrays;

/**
 * Bestzeiten eines Tiers für Inferno Splits (Feature C1): PB-Splits, beste Abschnitte, Sum of Best.
 * Alle Werte sind kumulierte Millisekunden ab Quest-Start (wie {@code Run#segmentEnds()}), -1 = unbekannt.
 * Reines Datenobjekt + Rechenlogik, damit Gson es direkt speichern kann.
 */
public final class SplitRecords {
	/** Kumulierte Enden der PB-Runde. */
	public long[] pbEnds = new long[0];
	/** Bester Wert je Abschnitt (Dauer, nicht kumuliert). */
	public long[] bestSegments = new long[0];
	public int runsCounted;
	/** C17: getrennte Bestzeiten – Kill (Spawn → Kill) und Spawn (Quest-Start → Spawn), -1 = unbekannt. */
	public long pbKill = -1;
	public long pbSpawn = -1;
	/** C17: Ergebnis des letzten {@link #add}: neue Kill- bzw. Spawn-PB (nicht gespeichert). */
	public transient boolean lastNewKillPb;
	public transient boolean lastNewSpawnPb;

	public SplitRecords() {
	}

	public SplitRecords(int segments) {
		pbEnds = filled(segments);
		bestSegments = filled(segments);
	}

	private static long[] filled(int n) {
		long[] a = new long[n];
		Arrays.fill(a, -1);
		return a;
	}

	private void ensureSize(int n) {
		pbEnds = resized(pbEnds, n);
		bestSegments = resized(bestSegments, n);
	}

	private static long[] resized(long[] src, int n) {
		if (src != null && src.length == n) return src;
		long[] a = filled(n);
		if (src != null) System.arraycopy(src, 0, a, 0, Math.min(n, src.length));
		return a;
	}

	public long pbTotal() {
		return pbEnds.length == 0 ? -1 : pbEnds[pbEnds.length - 1];
	}

	/** Summe der besten Abschnitte oder -1, wenn ein Abschnitt fehlt. */
	public long sumOfBest() {
		if (bestSegments.length == 0) return -1;
		long sum = 0;
		for (long s : bestSegments) {
			if (s < 0) return -1;
			sum += s;
		}
		return sum;
	}

	/** Dauer jedes Abschnitts aus kumulierten Enden; -1, wenn Anfang oder Ende unbekannt. */
	public static long[] durations(long[] ends) {
		long[] d = new long[ends.length];
		long prev = 0;
		boolean prevKnown = true;
		for (int i = 0; i < ends.length; i++) {
			d[i] = ends[i] >= 0 && prevKnown ? ends[i] - prev : -1;
			prevKnown = ends[i] >= 0;
			if (prevKnown) prev = ends[i];
		}
		return d;
	}

	/** Differenz zur PB am Ende von Abschnitt {@code i} (negativ = schneller), oder null. */
	public Long deltaAt(long[] runEnds, int i) {
		if (i < 0 || i >= runEnds.length || i >= pbEnds.length) return null;
		if (runEnds[i] < 0 || pbEnds[i] < 0) return null;
		return runEnds[i] - pbEnds[i];
	}

	/** Live-Differenz für den laufenden Abschnitt, nur wenn man bereits hinter der PB liegt (wie LiveSplit). */
	public Long liveDelta(int currentSegment, long elapsedMs) {
		if (currentSegment < 0 || currentSegment >= pbEnds.length || pbEnds[currentSegment] < 0) return null;
		long d = elapsedMs - pbEnds[currentSegment];
		return d > 0 ? d : null;
	}

	/** Ist die Dauer von Abschnitt {@code i} ein neuer Bestwert (gold)? */
	public boolean isGold(long[] runEnds, int i) {
		long[] d = durations(runEnds);
		if (i < 0 || i >= d.length || d[i] < 0) return false;
		return i >= bestSegments.length || bestSegments[i] < 0 || d[i] < bestSegments[i];
	}

	/**
	 * Abgeschlossenen Run einrechnen. Aktualisiert beste Abschnitte immer, die PB nur bei schnellerer Gesamtzeit.
	 *
	 * @return true, wenn es eine neue PB ist
	 */
	public boolean add(long[] runEnds) {
		ensureSize(runEnds.length);
		long[] d = durations(runEnds);
		for (int i = 0; i < d.length; i++) {
			if (d[i] >= 0 && (bestSegments[i] < 0 || d[i] < bestSegments[i])) bestSegments[i] = d[i];
		}
		runsCounted++;
		long total = runEnds.length == 0 ? -1 : runEnds[runEnds.length - 1];
		// C17: Spawn = erstes Ende, Kill = Gesamt − Spawn (nur wenn beide bekannt)
		lastNewKillPb = false;
		lastNewSpawnPb = false;
		long spawn = runEnds.length == 0 ? -1 : runEnds[0];
		if (spawn >= 0 && total >= 0 && runEnds.length > 1) {
			if (pbSpawn < 0 || spawn < pbSpawn) {
				lastNewSpawnPb = pbSpawn >= 0;
				pbSpawn = spawn;
			}
			long kill = total - spawn;
			if (pbKill < 0 || kill < pbKill) {
				lastNewKillPb = pbKill >= 0;
				pbKill = kill;
			}
		}
		if (total < 0) return false;
		long pb = pbTotal();
		if (pb < 0 || total < pb) {
			pbEnds = runEnds.clone();
			return true;
		}
		return false;
	}
}
