package dev.blazeutils.core.rules;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * N15 Ampel & „Warum erlaubt?“: Für jeden Schalter im Menü ein Satz, warum das Feature zu den Hypixel-Regeln passt
 * (CLAUDE.md → Hypixel-Regeln). 🟡-Features sind standardmäßig aus und tragen den Hinweis „auf eigenes Risiko“.
 */
public final class FeatureRules {
	public enum Light { GREEN, YELLOW }

	public record Rule(String id, Light light, String why) {
	}

	private static final Map<String, Rule> RULES = new LinkedHashMap<>();

	private static void green(String id, String why) {
		RULES.put(id, new Rule(id, Light.GREEN, why));
	}

	private static void yellow(String id, String why) {
		RULES.put(id, new Rule(id, Light.YELLOW, why));
	}

	static {
		// Kampf
		green("B1", "liest nur das sichtbare Attunement-Namensschild des eigenen Bosses und zeigt es größer");
		green("B2", "vergleicht den Dolch in deiner Hand mit dem sichtbaren Attunement – wechseln musst du selbst");
		green("B3", "liest HP aus dem sichtbaren Boss-Namensschild und rechnet die Phase aus");
		green("B4", "zeigt HP und Attunement der sichtbaren Dämonen-Namensschilder");
		green("B6", "liest den sichtbaren Säulen-Countdown; schlagen musst du selbst");
		green("B7", "Warnung aus der Boss-HP, die das Namensschild ohnehin zeigt");
		green("B14", "rechnet aus der sichtbaren Boss-HP den Schaden pro Sekunde aus");
		green("B15", "Schätzung aus sichtbarer HP und deinen eigenen alten Runs");
		green("B17", "färbt nur das Fadenkreuz nach Infos, die das Spiel schon zeigt");
		green("B30", "liest deine eigenen Herzen, die du ohnehin siehst");
		green("B31", "Banner aus der sichtbaren Boss-HP");
		green("B33", "zählt sichtbare Treffer-Zähler und Chat-Meldungen mit");
		green("B16", "zeigt das sichtbare Attunement als Ring – nur Anzeige");
		green("B18", "leitet Treffer aus dem sichtbaren ♨-Zähler und der Chat-Meldung ab");
		green("B21", "rechnet mit den sichtbaren Dämonen-HP");
		green("B25", "vergleicht sichtbare Restzeit und Resttreffer der Säule");
		green("B32", "merkt nur, dass das Boss-Namensschild fehlt");
		green("B34", "kurze Texttipps, keine Aktion");
		green("M5", "einmalige Texttipps, keine Aktion");
		green("I11", "lokaler Ton aus dem sichtbaren Countdown");
		green("H7", "eigene Statistik aus gespeicherten Spawnzeiten");
		green("D8", "eigene Statistik aus gespeicherten Drops");
		green("C22", "eigene Etiketten für die eigene Statistik");
		green("L12", "eigene Statistik, rein lokal");
		green("J6", "eigene Buchhaltung, rein lokal");
		green("J7", "eigene Notizen, rein lokal");
		green("J12", "Rechner, sendet nichts");
		green("J13", "eigene Aufzeichnung, Kopieren macht der Spieler selbst");
		green("E14", "Abhaken von Hand, keine Aktion im Spiel");
		green("H2", "zählt die sichtbare Sidebar-Zahl mit");
		green("H14", "andere Darstellung der Spawn-Anzeige");
		green("D15", "eigene Statistik aus Drop-Meldungen");
		green("R8", "misst nur den eigenen Mod");
		green("C14", "eigenes Ziel, rein lokal");
		green("C27", "misst sichtbare Säulen-Treffer mit");
		green("C28", "misst den sichtbaren ♨-Zähler mit");
		green("O5", "lokaler Ton aus dem sichtbaren Attunement");
		green("B22", "andere Darstellung der sichtbaren Resttreffer");
		green("I6", "Optik-Effekt aus sichtbaren Werten");
		green("H11", "Anzeige aus Chat-Meldungen");
		green("E13", "liest die sichtbare Purse in der Sidebar");
		green("C30", "eigene Statistik aus sichtbaren Boss-HP");
		green("K13", "eigene Statistik, rein lokal");
		green("B29", "feste Werte aus dem Wiki, nur Anzeige");
		green("E10", "eigener Merkzettel, es wird nichts angezogen");
		green("E16", "liest Namen der eigenen Ausrüstung, eigene Statistik");
		green("H3", "eigene Statistik aus Sidebar-Gebiet und Spawnzeiten");
		green("K15", "Empfehlung aus öffentlichen Preisen, verkaufen macht der Spieler");
		green("K18", "öffentliche Bazaar-/AH-Preise anzeigen");
		green("K17", "eigene Statistik, lokaler Ton");
		green("B40", "markiert nur einen Slot, gewechselt wird vom Spieler");
		green("K16", "Rechnung aus RNG-Chatzeile und öffentlichen Preisen");
		green("B39", "eigene Bestzeit gegen sichtbare Boss-HP, nur Anzeige");
		green("B38", "vergleicht eigene Prognose mit dem sichtbaren Timer, nur Hinweis");
		green("C33", "eigene Statistik aus der Run-Historie");
		green("B41", "Rechnung aus sichtbarer Boss-HP und eigenen DPS");
		green("K19", "eigenes Inventar + öffentliche Preise, verkaufen macht der Spieler");
		green("K21", "eigene Statistik + öffentliche Preise");
		green("C34", "eigene Statistik aus der Run-Historie");
		green("C35", "eigene Statistik, nur Chat-Hinweis");
		green("E6", "liest Namen und Lore der eigenen Items, nur Checkliste");
		green("F3", "eigene Einstellung, nur Anzeige");
		green("Q6", "geht an den eigenen Discord, nicht an Hypixel; Standard aus");
		green("G7", "ersetzt nur lokal die eigene Drop-Zeile durch eine kürzere, Original beim Überfahren");
		green("G8", "fasst nur im eigenen Chat gleiche Folgezeilen zusammen");
		green("G9", "markiert nur lokal Zeilen mit Schlüsselwörtern");
		green("G12", "blendet nur lokal Chatzeilen aus, wie der übrige Chat-Filter");
		green("E7", "liest Itemnamen im eigenen Inventar");
		green("E8", "liest Pet-Meldungen im Chat, nur Hinweis");
		green("H10", "liest die Actionbar und die Sidebar, nur Hinweis");
		green("D16", "lokaler Screenshot wie F2, keine Eingabe ans Spiel");
		green("D13", "nur Farben in eigenen Listen");
		green("D4", "liest die RNG-Meter-Chatzeile, rechnet Fortschritt, nur Anzeige");
		green("D12", "Empfehlung aus Preisen + XP-Zielen, Auswahl macht der Spieler");
		green("B19", "Vanilla-Fadenkreuz-Ziel + dessen sichtbares Namensschild, nur Anzeige");
		green("B9", "Restzeit des sichtbaren Poison-Symbols am Boss-Nametag");
		green("E4", "liest das sichtbare Gebiet in der Sidebar");
		green("E11", "liest das eigene Inventar");
		green("E12", "liest das eigene Inventar");
		green("M10", "zusätzliche Erklärtexte");
		green("K4", "speichert öffentliche Preise lokal");
		green("K5", "lokale Meldung, handelt nicht");
		green("K9", "eigene Rechnung, rein lokal");
		green("B35", "zeichnet nur auf, was im Kampf sichtbar passiert ist");
		// Splits & Session
		green("C1", "eigene Stoppuhr aus Chat und Sidebar, ändert am Spiel nichts");
		green("C3", "eigene Statistik aus Chat und Sidebar");
		green("C13", "vergleicht die sichtbare Boss-HP mit deinem eigenen Bestzeit-Verlauf");
		green("C16", "misst nur, wie schnell die Weltzeit vom Server ankommt");
		green("C17", "eigene Bestzeiten, rein lokal");
		green("C19", "eigene Statistik, rein lokal");
		green("H12", "Fortschritt aus der Sidebar, eigene Bestzeiten");
		green("H4", "Wiki-Regel + Sidebar-Fortschritt, zeigt nur eine Möglichkeit an");
		green("F12", "eigene Werte in einer Zeile");
		green("E3", "lokaler Hinweis, startet nichts selbst");
		green("E17", "reagiert auf die Maddox-Zeile im Chat, klickt nichts");
		green("L9", "Aufgaben aus eigener Statistik, rein lokal");
		green("C15", "eigene Bestzeit, lokaler Ton");
		green("L6", "eigene Statistik, rein lokal");
		green("O6", "Text zu eigenen, lokalen Tönen");
		green("D11", "liest Magic Find aus der Drop-Meldung im Chat");
		green("C8", "eigene Session-Statistik als lokale Chatzeile");
		green("F7", "Knöpfe in eigenen Chatzeilen: öffnen nur das Menü oder kopieren in die Zwischenablage – du klickst selbst");
		green("B13", "zeigt Boss-Namensschild-Werte kompakt in einer Zeile");
		green("L3", "eigene Ziele aus eigener Statistik, rein lokal");
		green("C20", "liest nur die eigene Bewegung, um die Session-Uhr anzuhalten – sendet nichts");
		green("C21", "eigene Statistik vom Vortag, rein lokal");
		green("L1", "liest die Level-Zeile aus dem Chat");
		green("L4", "eigene Meilensteine, rein lokal");
		green("M6", "Tipps aus deinen eigenen Zeiten, nach dem Kill");
		green("I8", "lässt nur das eigene Fenster in der Taskleiste blinken");
		// Loot & Profit
		green("D2", "Preise kommen von der öffentlichen Hypixel-API, nicht vom Spielserver");
		green("D3", "reagiert auf die Drop-Meldung im Chat");
		green("D14", "prüft nur dein eigenes Inventar");
		green("K1", "ergänzt den Tooltip um Preis und Chance – rein optisch");
		green("K6", "rechnet nur deine eigene Profit-Statistik anders");
		green("K10", "liest nur die Purse aus der Sidebar");
		green("K2", "rechnet nur dein eigenes Inventar mit öffentlichen Bazaar-Preisen zusammen");
		green("K3", "Hinweis im Tooltip, wie man am besten verkauft – verkaufen machst du selbst");
		// Vorbereitung
		green("E1", "prüft nur deine eigene Hotbar und zeigt, was fehlt");
		green("E2", "Timer startet, wenn der Chat das Essen meldet");
		green("E5", "reagiert auf die Miniboss-Meldung im Chat");
		green("E15", "Hinweis aus Sidebar-Gebiet und eigenem Gummy-Timer");
		green("H1", "Fortschritt steht ohnehin in der Sidebar");
		green("H5", "liest HP vom sichtbaren Miniboss-Namensschild, Start aus der Chatmeldung");
		green("H13", "Hinweis aus dem Sidebar-Fortschritt");
		// Oberfläche, Chat, Carry
		green("F11", "zusätzlicher Knopf im eigenen Esc-Menü");
		green("G0", "blendet Chatzeilen nur bei dir aus – der Server merkt nichts");
		green("I1", "große Anzeige von Ereignissen, die das Spiel meldet");
		green("I1b", "kleine Hinweise aus Ereignissen, die das Spiel meldet");
		green("J1", "zählt Kills über das sichtbare Namensschild des Kunden-Bosses");
		green("R1", "zeigt nur, was der Mod selbst erkannt hat – zur Fehlersuche");
		green("J3", "eigene Carry-Buchhaltung, rein lokal");
		// 🟡 – nicht gebaut, aber falls doch: standardmäßig aus
		yellow("B11", "verändert, was du siehst – Graubereich, auf eigenes Risiko");
		yellow("B12", "färbt Entities ein – Graubereich, auf eigenes Risiko");
		yellow("B23", "Richtungspfeil zur Säule – Graubereich, auf eigenes Risiko");
	}

	private FeatureRules() {
	}

	public static Optional<Rule> of(String id) {
		return Optional.ofNullable(RULES.get(id));
	}

	public static Map<String, Rule> all() {
		return java.util.Collections.unmodifiableMap(RULES);
	}

	/** Kurztext für den Tooltip im Menü. */
	public static String tooltip(String id) {
		Rule r = RULES.get(id);
		if (r == null) return "";
		return (r.light() == Light.GREEN ? "Erlaubt: " : "Auf eigenes Risiko, standardmäßig aus: ") + r.why();
	}
}
