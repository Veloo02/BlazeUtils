package dev.blazeutils.core.update;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * F5: neue Version in den Mods-Ordner legen. Die laufende Jar ist unter Windows gesperrt, deshalb kommt die neue unter eigenem
 * Namen daneben (Fabric startet immer die höchste Version) und die alte räumt erst die neue Version beim nächsten Start weg.
 * Angefasst werden nur Dateien, die der Updater selbst abgelegt oder ersetzt hat ({@link #listFile}) und die wirklich BlazeUtils sind.
 */
public final class JarInstaller {
	public static final String MOD_ID = "blazeutils";

	private final Path mods;
	private final Path listFile;

	/**
	 * @param mods     Mods-Ordner
	 * @param listFile merkt sich je Zeile den Namen einer Jar, die nach dem Update überflüssig ist
	 */
	public JarInstaller(Path mods, Path listFile) {
		this.mods = mods;
		this.listFile = listFile;
	}

	public static String sha256(byte[] data) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Prüft weitere Bedingungen, bevor die Datei zu einer Jar wird. */
	public interface Check {
		/** @return Grund, warum diese Version hier nicht laufen würde, oder null */
		String problem(JarInfo info);
	}

	/**
	 * Geladene Datei prüfen und ablegen.
	 *
	 * @param running die gerade laufende Jar im Mods-Ordner
	 * @return die neue Jar
	 * @throws IOException mit einem Text für den Spieler, wenn etwas nicht stimmt; der Mods-Ordner ist dann unverändert
	 */
	public Path install(byte[] data, Release release, Path running, Check check) throws IOException {
		if (data.length != release.size() || !sha256(data).equals(release.sha256())) throw new IOException("The download is not complete yet, try again in a few minutes");
		Path target = mods.resolve(MOD_ID + "-" + release.version() + ".jar");
		// Endet nicht auf .jar → Fabric beachtet sie nicht, falls das Spiel mittendrin abstürzt
		Path temp = mods.resolve(target.getFileName() + ".download");
		try {
			Files.write(temp, data);
			JarInfo info = JarInfo.read(temp);
			if (!info.id().equals(MOD_ID) || !info.version().equals(release.version())) throw new IOException("The download is not BlazeUtils " + release.version());
			String problem = check.problem(info);
			if (problem != null) throw new IOException(problem);
			remember(running.getFileName().toString());
			remember(target.getFileName().toString());
			try {
				Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
			}
			return target;
		} finally {
			Files.deleteIfExists(temp);
		}
	}

	private List<String> remembered() throws IOException {
		return Files.exists(listFile) ? new ArrayList<>(Files.readAllLines(listFile)) : new ArrayList<>();
	}

	private void remember(String name) throws IOException {
		List<String> names = remembered();
		if (names.contains(name)) return;
		names.add(name);
		Files.createDirectories(listFile.getParent());
		Files.write(listFile, names);
	}

	/**
	 * Beim Start: Jars löschen, die ein früheres Update abgelegt oder ersetzt hat und die älter sind als die laufende.
	 *
	 * @return gelöschte Dateinamen
	 */
	public List<String> cleanUp(Path running, String runningVersion) throws IOException {
		List<String> left = new ArrayList<>(), deleted = new ArrayList<>();
		for (String name : remembered()) {
			Path jar = mods.resolve(name);
			if (name.isBlank() || !jar.getParent().equals(mods) || !Files.isRegularFile(jar)) continue; // schon weg
			boolean own = Files.isSameFile(jar, running);
			if (own || !outdated(jar, runningVersion)) {
				left.add(name);
				continue;
			}
			try {
				Files.delete(jar);
				deleted.add(name);
			} catch (IOException e) {
				left.add(name); // noch gesperrt → nächster Start
			}
		}
		if (Files.exists(listFile)) Files.write(listFile, left);
		return deleted;
	}

	private static boolean outdated(Path jar, String runningVersion) {
		try {
			JarInfo info = JarInfo.read(jar);
			return info.id().equals(MOD_ID) && Release.compare(info.version(), runningVersion) < 0;
		} catch (IOException e) {
			return false;
		}
	}
}
