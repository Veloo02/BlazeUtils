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
	/** J6: alle Carry-Kills (auch von entfernten Kunden) und Zahlungen [Zeit, Betrag]. */
	public int totalKills;
	public List<long[]> payments = new ArrayList<>();
	/** J12: Vorschlagspreise je Tier (Index 0 = T1) und Rabatt ab X Bossen. */
	public long[] tierPrices = {100_000, 250_000, 600_000, 1_500_000};
	public int discountFrom = 10;
	public int discountPercent = 10;

	/** J12: Gesamtpreis für eine Anfrage inkl. Mengenrabatt. */
	public long quote(int tier, int count) {
		if (tier < 1 || tier > tierPrices.length || count <= 0) return 0;
		long total = tierPrices[tier - 1] * count;
		if (discountFrom > 0 && count >= discountFrom && discountPercent > 0) total = Math.round(total * (100 - discountPercent) / 100.0);
		return total;
	}

	/** J6: eingenommene Coins seit dem Zeitpunkt. */
	public long earnedSince(long fromMillis) {
		long sum = 0;
		for (long[] p : payments) if (p.length >= 2 && p[0] >= fromMillis) sum += p[1];
		return sum;
	}

	/** J6: Carry-Kills aller aktuellen Kunden seit dem Zeitpunkt. */
	public int killsSince(long fromMillis) {
		int n = 0;
		for (Customer c : customers) for (long t : c.killTimes) if (t >= fromMillis) n++;
		return n;
	}

	/** J6: Ø Einnahme pro Carry-Boss, −1 ohne Daten. */
	public long averagePerBoss() {
		return totalKills > 0 ? totalEarned / totalKills : -1;
	}

	/** J13: Kill-Protokoll eines Kunden als Text (eine Zeile pro Kill). */
	public static String killLog(Customer c, java.time.ZoneId zone) {
		StringBuilder b = new StringBuilder("Carry-Protokoll " + c.name + " (T" + c.tier + ")\n");
		java.time.format.DateTimeFormatter f = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
		for (int i = 0; i < c.killTimes.size(); i++) {
			b.append(i + 1).append(". ").append(java.time.Instant.ofEpochMilli(c.killTimes.get(i)).atZone(zone).format(f)).append('\n');
		}
		b.append(c.done).append('/').append(c.ordered).append(" erledigt, bezahlt ").append(c.paid);
		return b.toString();
	}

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
			totalKills++;
		});
		return c;
	}

	public void undoKill(String name) {
		find(name).ifPresent(x -> {
			if (x.done > 0) {
				x.done--;
				if (totalKills > 0) totalKills--;
			}
			if (!x.killTimes.isEmpty()) x.killTimes.remove(x.killTimes.size() - 1);
		});
	}

	public void pay(String name, long amount) {
		pay(name, amount, System.currentTimeMillis());
	}

	public void pay(String name, long amount, long whenMillis) {
		find(name).ifPresent(x -> {
			x.paid += amount;
			totalEarned += amount;
			if (payments == null) payments = new ArrayList<>();
			payments.add(new long[]{whenMillis, amount});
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
