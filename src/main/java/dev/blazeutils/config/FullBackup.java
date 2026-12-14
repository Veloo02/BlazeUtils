package dev.blazeutils.config;

/**
 * Q1 Komplett-Export: Einstellungen, Runs/PBs und Carry-Kunden in einer JSON-Datei – für Backup oder Umzug.
 * Reines Datenobjekt für Gson.
 */
public final class FullBackup {
	public static final int VERSION = 1;

	public int version = VERSION;
	/** Erstellt am (ISO-Datum/Zeit, nur zur Info). */
	public String created = "";
	public BlazeConfig config;
	public RecordStore records;
	public dev.blazeutils.core.carry.CarryBook carry;

	/** Vollständig genug zum Einspielen? */
	public boolean valid() {
		return version >= 1 && version <= VERSION && config != null && records != null;
	}
}
