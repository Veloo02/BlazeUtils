package dev.blazeutils.core.attributes;

import dev.blazeutils.core.attributes.FusionBook.Recipe;
import dev.blazeutils.core.attributes.FusionBook.Shard;

import java.util.List;

/**
 * U3: Weg zu einem selbst gemachten Shard, noch ohne Mengen und Preise. Jeder Shard hat darin genau ein Rezept, was keins hat, kauft man.
 *
 * @param fusions zuerst die für den gesuchten Shard. Wofür man eine Zutat braucht, steht immer vor der Fusion, die sie macht.
 */
public record FusionWay(List<Fusion> fusions) {
	/** @param buyRest Geht es nicht auf, kauft man den Rest, statt einmal mehr zu fusionieren. */
	public record Fusion(Shard result, Recipe recipe, boolean buyRest) {
		/** So oft muss man für so viele Stück fusionieren. */
		int crafts(int need) {
			int full = need / recipe.amount();
			return need % recipe.amount() > 0 && !buyRest ? full + 1 : full;
		}
	}

	public Shard target() {
		return fusions.getFirst().result();
	}
}
