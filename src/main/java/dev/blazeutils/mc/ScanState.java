package dev.blazeutils.mc;

import dev.blazeutils.core.model.Attunement;

/** Ergebnis des letzten Entity-Scans rund um den eigenen Boss – wird von den HUDs gelesen. */
public final class ScanState {
	public boolean bossFound;
	public long bossHp = -1;
	public Attunement attunement;
	public int hitsLeft = -1;
	public int timerSeconds = -1;
	public boolean poison;
	public boolean demonsVisible;
	public long quaziiHp = -1;
	public long typhoeusHp = -1;
	public Attunement quaziiAttunement;
	public Attunement typhoeusAttunement;
	public int pillarSeconds = -1;
	public int pillarHits = -1;
	public long lastScan;
	/** J8: Bosse von Carry-Kunden in der Nähe: Name → {HP, max. HP, Tier (0 = unbekannt)}. */
	public final java.util.Map<String, long[]> customerBosses = new java.util.LinkedHashMap<>();

	public void clear() {
		bossFound = false;
		bossHp = -1;
		attunement = null;
		hitsLeft = -1;
		timerSeconds = -1;
		poison = false;
		demonsVisible = false;
		quaziiHp = -1;
		typhoeusHp = -1;
		quaziiAttunement = null;
		typhoeusAttunement = null;
		pillarSeconds = -1;
		pillarHits = -1;
		customerBosses.clear();
	}
}
