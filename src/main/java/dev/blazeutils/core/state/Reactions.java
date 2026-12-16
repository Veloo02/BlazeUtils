package dev.blazeutils.core.state;

import dev.blazeutils.core.model.Attunement;

/**
 * C28 Attunement-Reaktionszeit (Wechsel → erster richtiger Treffer). Nur aus sichtbaren Namensschildern.
 */
public final class Reactions {
	private Attunement att;
	private int attHits = -1;
	private long attSince = -1;
	private boolean attHit;
	private long attSum;
	private int attCount;

	public void reset() {
		att = null;
		attHits = -1;
		attSince = -1;
		attHit = false;
		attSum = 0;
		attCount = 0;
	}

	/** Attunement und Resttreffer des eigenen Bosses (nur Schild-Attunements zählen). */
	public void observeAttunement(long now, Attunement a, int hitsLeft) {
		if (a == null || !a.isShield()) {
			att = a;
			attSince = -1;
			return;
		}
		if (a != att) {
			// Der Wechsel selbst entsteht durch den letzten Treffer – ab jetzt läuft die Uhr
			if (att != null && att.isShield()) {
				attSince = now;
				attHit = false;
			} else attSince = -1;
			att = a;
			attHits = hitsLeft;
			return;
		}
		if (attSince >= 0 && !attHit && hitsLeft >= 0 && attHits >= 0 && hitsLeft < attHits) {
			attHit = true;
			attSum += now - attSince;
			attCount++;
		}
		attHits = hitsLeft;
	}

	/** Ø ms Attunement-Wechsel → erster richtiger Treffer, −1 ohne Daten. */
	public long attunementMean() {
		return attCount > 0 ? attSum / attCount : -1;
	}

	public int attunementCount() {
		return attCount;
	}
}
