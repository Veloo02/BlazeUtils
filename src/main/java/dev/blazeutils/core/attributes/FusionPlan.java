package dev.blazeutils.core.attributes;

import dev.blazeutils.core.attributes.FusionBook.Recipe;
import dev.blazeutils.core.attributes.FusionBook.Shard;

import java.util.Comparator;
import java.util.List;

/**
 * U3: Anleitung, um {@code need} Stück eines Shards selbst zu machen.
 *
 * @param buy   Einkaufsliste, jeder Shard einmal, das Teuerste zuerst
 * @param steps Fusionen in der Reihenfolge, in der man sie macht. Die letzte ergibt den gesuchten Shard.
 * @param tree  dasselbe als Baum: oben der gesuchte Shard, unter jeder Fusion ihre Zutaten
 * @param way   dieselben Rezepte ohne Mengen
 */
public record FusionPlan(Shard shard, int need, List<Buy> buy, List<Step> steps, List<Line> tree, double cost, FusionWay way) {
	/** So oft muss man dafür insgesamt fusionieren. */
	public int fusions() {
		return steps.stream().mapToInt(Step::crafts).sum();
	}

	/** @param cost für alle zusammen, unendlich = gibt es gerade nicht */
	public record Buy(Shard shard, int amount, double cost) {
		/** Das Teuerste zuerst, ohne Preis ans Ende. */
		static final Comparator<Buy> DEAREST = Comparator.comparingDouble(b -> b.priced() ? -b.cost : 1);

		public boolean priced() {
			return cost < Double.POSITIVE_INFINITY;
		}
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

	/**
	 * Zeile im Rezeptbaum. Wer von unten nach oben fusioniert, hat immer schon alles da.
	 *
	 * @param depth  so weit eingerückt, 0 = der gesuchte Shard
	 * @param amount so viele braucht man hier, bei einer Fusion: so viele hat man danach
	 * @param step   Fusion, die sie macht, null = kaufen
	 * @param below  die Fusion versorgt mehrere Stellen und steht weiter unten, dort mit der ganzen Menge und ihren Zutaten
	 */
	public record Line(int depth, Shard shard, int amount, Step step, boolean below) {
	}
}
