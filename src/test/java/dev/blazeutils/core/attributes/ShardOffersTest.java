package dev.blazeutils.core.attributes;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** U3: Was Shards im Bazaar wirklich kosten. */
class ShardOffersTest {
	private static ShardOffers parse(String json) {
		return ShardOffers.parse(JsonParser.parseString(json).getAsJsonObject());
	}

	private static ShardOffers top(double price) {
		return parse("{\"sell_summary\": [{\"amount\": 12, \"pricePerUnit\": " + price + ", \"orders\": 1}, {\"amount\": 9000, \"pricePerUnit\": 3.5, \"orders\": 4}],"
				+ "\"quick_status\": {\"sellPrice\": 5400, \"buyPrice\": 30000}}");
	}

	/** Die zwei Aufträge des Nutzers: „Buy Order Setup! 240x Bunbun Shard for 5,119,008 coins.“ und „240x Rabbit Cat Shard for 15,695,448 coins.“ */
	@Test
	void buyOrdersOfTheUser() {
		assertEquals(5_119_008, top(21_329.1).cost(240, true), .01);
		assertEquals(15_695_448, top(65_397.6).cost(240, true), .01);
	}

	/** Sofort kaufen leert ein Angebot nach dem anderen, egal in welcher Reihenfolge sie in der Antwort stehen. */
	@Test
	void instaBuyTakesOneOfferAfterTheOther() {
		ShardOffers o = parse("{\"buy_summary\": [{\"amount\": 50, \"pricePerUnit\": 12}, {\"amount\": 100, \"pricePerUnit\": 10}]}");
		assertEquals(10, o.cost(1, false));
		assertEquals(1_000, o.cost(100, false));
		assertEquals(1_000 + 20 * 12, o.cost(120, false));
		assertEquals(1_600 + 50 * 12, o.cost(200, false), "mehr als angeboten: der Rest zum letzten bekannten Preis");
		assertEquals(1_000, o.cost(100, true), "noch niemand bietet, also zählt der Sofortpreis");
	}

	/** Eine Buy Order füllt sich nur so schnell, wie Spieler den Shard sofort verkaufen: 5.425 in der Woche sind 775 am Tag. */
	@Test
	void daysUntilTheOrderIsFull() {
		String order = "\"sell_summary\": [{\"amount\": 1, \"pricePerUnit\": 10}], \"buy_summary\": [{\"amount\": 9000, \"pricePerUnit\": 12}]";
		ShardOffers o = parse("{" + order + ", \"quick_status\": {\"sellMovingWeek\": 5425, \"buyMovingWeek\": 70}}");
		assertEquals(14_400 / 775.0, o.days(14_400, true), 1e-9, "fast 19 Tage");
		assertEquals(0, o.days(14_400, false), "sofort gekauft");
		assertEquals(14, parse("{" + order + ", \"quick_status\": {\"sellMovingWeek\": 0}}").days(2, true), "höchstens einer in der Woche");
		assertEquals(0, parse("{" + order + "}").days(100, true), "unbekannt");
		assertEquals(0, parse("{\"buy_summary\": [{\"amount\": 9000, \"pricePerUnit\": 12}], \"quick_status\": {\"sellMovingWeek\": 7}}").days(100, true),
				"noch niemand bietet, also kauft man sofort");
	}

	@Test
	void nobodySells() {
		assertEquals(Double.POSITIVE_INFINITY, parse("{}").cost(5, false));
		assertEquals(Double.POSITIVE_INFINITY, parse("{\"buy_summary\": [], \"sell_summary\": []}").cost(5, true));
		assertEquals(Double.POSITIVE_INFINITY, parse("{\"buy_summary\": [{\"amount\": 0, \"pricePerUnit\": 5}, {\"amount\": 5, \"pricePerUnit\": 0}]}").cost(5, false));
		assertEquals(50.5, parse("{\"sell_summary\": [{\"amount\": 1, \"pricePerUnit\": 10}]}").cost(5, true), 1e-9, "eine Buy Order geht auch ohne Angebot");
		assertEquals(Double.POSITIVE_INFINITY, parse("{\"sell_summary\": [{\"amount\": 1, \"pricePerUnit\": 10}]}").cost(5, false));
	}
}
