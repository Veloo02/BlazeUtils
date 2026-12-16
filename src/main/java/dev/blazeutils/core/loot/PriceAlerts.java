package dev.blazeutils.core.loot;

import java.util.ArrayList;
import java.util.List;

/** K5: Preis-Alarm über/unter einer Grenze. Meldet nur den Übergang (einmal), bis die Grenze wieder verlassen wird. */
public final class PriceAlerts {
	public static final class Alert {
		public String item = "";
		public boolean above;
		public double price;
		public boolean triggered;

		public Alert() {
		}

		public Alert(String item, boolean above, double price) {
			this.item = item;
			this.above = above;
			this.price = price;
		}

		public String title() {
			return item + (above ? " above " : " below ");
		}
	}

	public List<Alert> alerts = new ArrayList<>();

	/** Prüft alle Alarme; gibt die neu ausgelösten zurück. {@code price} liefert NaN für unbekannte Items. */
	public List<Alert> check(java.util.function.ToDoubleFunction<String> price) {
		List<Alert> fired = new ArrayList<>();
		for (Alert a : alerts) {
			double p = price.applyAsDouble(a.item);
			if (Double.isNaN(p) || p <= 0) continue;
			boolean hit = a.above ? p >= a.price : p <= a.price;
			if (hit && !a.triggered) fired.add(a);
			a.triggered = hit;
		}
		return fired;
	}
}
