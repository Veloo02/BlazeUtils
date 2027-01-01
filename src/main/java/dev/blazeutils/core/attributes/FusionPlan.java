package dev.blazeutils.core.attributes;

import dev.blazeutils.core.attributes.FusionBook.Recipe;
import dev.blazeutils.core.attributes.FusionBook.Shard;

import java.util.List;

/**
 * U3: Anleitung, um {@code need} Stück eines Shards selbst zu machen.
 *
 * @param buy   Einkaufsliste, jeder Shard einmal, das Teuerste zuerst
 * @param steps Fusionen in der Reihenfolge, in der man sie macht. Die letzte ergibt den gesuchten Shard.
 * @param tree  dasselbe als Baum: oben der gesuchte Shard, unter jeder Fusion ihre Zutaten
 */
public record FusionPlan(Shard shard, int need, List<Buy> buy, List<Step> steps, List<Line> tree, double cost) {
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

	/**
	 * Zeile im Rezeptbaum. Wer von unten nach oben fusioniert, hat immer schon alles da.
	 *
	 * @param depth  so weit eingerückt, 0 = der gesuchte Shard
	 * @param amount so viele braucht man hier
	 * @param cost   was sie zusammen kosten
	 * @param step   Fusion, die sie macht, null = kaufen
	 * @param below  die Fusion versorgt mehrere Stellen und steht weiter unten, dort mit der ganzen Menge und ihren Zutaten
	 */
	public record Line(int depth, Shard shard, int amount, double cost, Step step, boolean below) {
	}
}
