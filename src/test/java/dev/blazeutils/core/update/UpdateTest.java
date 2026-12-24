package dev.blazeutils.core.update;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/** F5: Update-Hinweis und Updater. */
class UpdateTest {
	private static final String SHA = "a".repeat(64);
	@TempDir
	Path dir;
	private Path mods, list;
	private JarInstaller installer;

	@BeforeEach
	void setUp() throws IOException {
		mods = Files.createDirectory(dir.resolve("mods"));
		list = dir.resolve("config/blazeutils/updater.txt");
		installer = new JarInstaller(mods, list);
	}

	private static byte[] jar(String id, String version) throws IOException {
		var out = new ByteArrayOutputStream();
		try (var zip = new ZipOutputStream(out)) {
			zip.putNextEntry(new ZipEntry("fabric.mod.json"));
			zip.write(("{\"schemaVersion\":1,\"id\":\"" + id + "\",\"version\":\"" + version
					+ "\",\"depends\":{\"minecraft\":\">=26.2 <26.4\",\"fabric-api\":[\"*\",\"1\"]}}").getBytes(StandardCharsets.UTF_8));
		}
		return out.toByteArray();
	}

	private static Release release(String version, byte[] jar) {
		return new Release(version, "*", JarInstaller.sha256(jar), jar.length, List.of());
	}

	private Path put(String name, byte[] jar) throws IOException {
		return Files.write(mods.resolve(name), jar);
	}

	private TreeSet<String> files() throws IOException {
		try (var s = Files.list(mods)) {
			return s.map(p -> p.getFileName().toString()).collect(TreeSet::new, TreeSet::add, TreeSet::addAll);
		}
	}

	@Test
	void versionsCompareAsNumbers() {
		assertTrue(Release.compare("0.3.10", "0.3.9") > 0);
		assertTrue(Release.compare("0.4", "0.3.99") > 0);
		assertEquals(0, Release.compare("0.3.33", "0.3.33.0"));
		assertEquals(0, Release.compare("0.3.33", "0.3.33-beta"));
		assertTrue(Release.compare("0.3.33", "?") > 0);
		assertFalse(new Release("0.3.33", "*", SHA, 1, List.of()).newerThan("0.3.34"));
	}

	@Test
	void parsesReleaseFile() {
		Release r = Release.parse("{\"version\":\"0.3.34\",\"minecraft\":\">=26.2 <26.4\",\"sha256\":\"" + SHA + "\",\"size\":600000,\"changes\":[\"One\",\"Two\"]}");
		assertEquals("0.3.34", r.version());
		assertEquals(List.of("One", "Two"), r.changes());
		assertTrue(r.newerThan("0.3.33"));
	}

	@Test
	void rejectsOddReleaseFiles() {
		for (String bad : new String[]{"", "404: Not Found", "{}", "[]", "null",
				"{\"version\":\"../../x\",\"minecraft\":\"*\",\"sha256\":\"" + SHA + "\",\"size\":1}",
				"{\"version\":\"0.3.34\",\"minecraft\":\"*\",\"sha256\":\"abc\",\"size\":1}",
				"{\"version\":\"0.3.34\",\"minecraft\":\"*\",\"sha256\":\"" + SHA + "\",\"size\":99999999999}",
				"{\"version\":\"0.3.34\",\"minecraft\":\"*\",\"sha256\":\"" + SHA + "\",\"size\":\"x\"}",
				"{\"version\":{},\"minecraft\":\"*\",\"sha256\":\"" + SHA + "\",\"size\":1}"}) {
			assertThrows(IllegalArgumentException.class, () -> Release.parse(bad), bad);
		}
	}

	@Test
	void installsNextToTheRunningJarAndCleansUpAfterTheRestart() throws IOException {
		Path old = put("blazeutils.jar", jar("blazeutils", "0.3.33"));
		put("other.jar", jar("other", "1.0"));
		byte[] update = jar("blazeutils", "0.3.34");
		Path fresh = installer.install(update, release("0.3.34", update), old, i -> null);
		assertEquals(List.of("blazeutils-0.3.34.jar", "blazeutils.jar", "other.jar"), List.copyOf(files()));
		assertArrayEquals(update, Files.readAllBytes(fresh));
		// Start der alten Version (z. B. Launcher hat die neue noch nicht genommen): nichts anfassen
		assertEquals(List.of(), installer.cleanUp(old, "0.3.33"));
		// Start der neuen Version
		assertEquals(List.of("blazeutils.jar"), installer.cleanUp(fresh, "0.3.34"));
		assertEquals(List.of("blazeutils-0.3.34.jar", "other.jar"), List.copyOf(files()));
		// nächstes Update räumt die selbst abgelegte Version weg
		byte[] next = jar("blazeutils", "0.3.35");
		Path newest = installer.install(next, release("0.3.35", next), fresh, i -> null);
		assertEquals(List.of("blazeutils-0.3.34.jar"), installer.cleanUp(newest, "0.3.35"));
		assertEquals(List.of("blazeutils-0.3.35.jar", "other.jar"), List.copyOf(files()));
	}

	@Test
	void neverDeletesWhatItDidNotPutThere() throws IOException {
		put("blazeutils-old-backup.jar", jar("blazeutils", "0.3.1"));
		Path run = put("blazeutils.jar", jar("blazeutils", "0.3.33"));
		assertEquals(List.of(), installer.cleanUp(run, "0.3.33"));
		// Name steht in der Liste, dahinter liegt aber inzwischen eine andere Mod oder eine neuere Version
		Files.createDirectories(list.getParent());
		put("a.jar", jar("other", "0.1"));
		put("b.jar", jar("blazeutils", "0.9.0"));
		put("c.jar", new byte[]{1, 2, 3});
		Files.write(dir.resolve("outside.jar"), jar("blazeutils", "0.0.1"));
		Files.write(list, List.of("a.jar", "b.jar", "c.jar", "../outside.jar", "", "missing.jar", "blazeutils.jar"));
		assertEquals(List.of(), installer.cleanUp(run, "0.3.33"));
		assertEquals(5, files().size());
		assertTrue(Files.exists(dir.resolve("outside.jar")));
	}

	@Test
	void rejectsWrongDownloads() throws IOException {
		Path old = put("blazeutils.jar", jar("blazeutils", "0.3.33"));
		byte[] good = jar("blazeutils", "0.3.34"), foreign = jar("other", "0.3.34"), stale = jar("blazeutils", "0.3.33"), text = "404: Not Found".getBytes();
		assertThrows(IOException.class, () -> installer.install(stale, release("0.3.34", good), old, i -> null)); // Cache noch alt
		assertThrows(IOException.class, () -> installer.install(stale, release("0.3.34", stale), old, i -> null)); // falsche Version darin
		assertThrows(IOException.class, () -> installer.install(foreign, release("0.3.34", foreign), old, i -> null));
		assertThrows(IOException.class, () -> installer.install(text, release("0.3.34", text), old, i -> null));
		var e = assertThrows(IOException.class, () -> installer.install(good, release("0.3.34", good), old, i -> "needs " + i.depends()));
		assertEquals("needs {minecraft=[>=26.2 <26.4], fabric-api=[*, 1]}", e.getMessage());
		assertEquals(List.of("blazeutils.jar"), List.copyOf(files()));
		assertFalse(Files.exists(list));
	}
}
