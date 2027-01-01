package dev.blazeutils.core.attributes;

import dev.blazeutils.core.attributes.FusionBook.Recipe;
import dev.blazeutils.core.attributes.FusionBook.Shard;

import java.util.List;

/**
 * U3: Anleitung, um {@code need} Stück eines Shards selbst zu machen.
 *
 * @param buy   Einkaufsliste, jeder Shard einmal, das Teuerste zuerst
 * @param steps Fusionen in der Reihenfolge, in der man sie macht. Die letzte ergibt den gesuchten Shard.
 */
public record FusionPlan(Shard shard, int need, List<Buy> buy, List<Step> steps, double cost) {
	public record Buy(Shard shard, int amount, double cost) {
	}

	/**
	 * @param crafts so oft fusionieren
	 * @param cost   was alle Zutaten dafür gekostet haben, samt früheren Fusionen
	 */
	public record Step(Shard result, Recipe recipe, int crafts, double cost) {
		public int made() {
			return crafts * recipe.amount();
		}
	}
}
