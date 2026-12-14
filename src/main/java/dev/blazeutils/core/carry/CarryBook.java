package dev.blazeutils.core.carry;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Carry-Buchhaltung (J1–J7, J11, J13). Reines Datenobjekt + Logik, Gson-tauglich.
 * Der Mod schreibt nie in den Chat und nimmt keine Trades an – er zählt nur mit.
 */
public final class CarryBook {
	public static final class Customer {
		public String name = "";
		public int tier = 4;
		public int ordered;
		public int done;
		public long pricePerBoss;
		public long paid;
		public String note = "";
		public List<Long> killTimes = new ArrayList<>();

		public int remaining() {
			return Math.max(0, ordered - done);
		}

		/** Noch offener Betrag für bereits erledigte Bosse (negativ = Vorauszahlung). */
		public long owed() {
			return (long) done * pricePerBoss - paid;
		}

		public boolean finished() {
			return ordered > 0 && done >= ordered;
		}
	}

	/** Reihenfolge = Warteschlange (J11). */
	public List<Customer> customers = new ArrayList<>();
	public long totalEarned;

	public Customer add(String name, int tier, int ordered, long pricePerBoss) {
		Optional<Customer> existing = find(name);
		if (existing.isPresent()) {
			existing.get().ordered += Math.max(0, ordered);
			return existing.get();
		}
		Customer c = new Customer();
		c.name = name.strip();
		c.tier = tier;
		c.ordered = Math.max(0, ordered);
		c.pricePerBoss = Math.max(0, pricePerBoss);
		customers.add(c);
		return c;
	}

	/** Exakter, aber groß/klein-unabhängiger Namensvergleich (Minecraft-Namen sind eindeutig ohne Groß/Klein). */
	public Optional<Customer> find(String name) {
		if (name == null) return Optional.empty();
		for (Customer c : customers) {
			if (c.name.equalsIgnoreCase(name.strip())) return Optional.of(c);
		}
		return Optional.empty();
	}

	public boolean isCustomer(String name) {
		return find(name).isPresent();
	}

	/** Kill für einen Kunden zählen (automatisch oder per Knopf). */
	public Optional<Customer> markKill(String name, long whenMillis) {
		Optional<Customer> c = find(name);
		c.ifPresent(x -> {
			x.done++;
			x.killTimes.add(whenMillis);
		});
		return c;
	}

	public void undoKill(String name) {
		find(name).ifPresent(x -> {
			if (x.done > 0) x.done--;
			if (!x.killTimes.isEmpty()) x.killTimes.remove(x.killTimes.size() - 1);
		});
	}

	public void pay(String name, long amount) {
		find(name).ifPresent(x -> {
			x.paid += amount;
			totalEarned += amount;
		});
	}

	public void remove(String name) {
		customers.removeIf(c -> c.name.equalsIgnoreCase(name));
	}

	/** Erster Kunde mit offenen Bossen (aktueller Kunde fürs Panel). */
	public Optional<Customer> current() {
		return customers.stream().filter(c -> !c.finished()).findFirst();
	}

	/** Quittungstext für die Zwischenablage (J5). */
	public static String receipt(Customer c) {
		return c.done + "/" + c.ordered + " T" + c.tier + " erledigt" + (c.paid > 0 ? " · " + c.paid + " Coins erhalten" : "") + " · danke!";
	}
}
