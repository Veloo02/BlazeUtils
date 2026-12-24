package dev.blazeutils.mc;

import dev.blazeutils.BlazeUtils;
import dev.blazeutils.BlazeUtilsClient;
import dev.blazeutils.Messages;
import dev.blazeutils.config.ConfigManager;
import dev.blazeutils.core.update.JarInfo;
import dev.blazeutils.core.update.JarInstaller;
import dev.blazeutils.core.update.Release;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * F5: sieht beim Start und alle paar Stunden nach, ob es eine neuere Version gibt, und lädt sie auf Klick oder – wenn so
 * eingestellt – von selbst. Sie läuft ab dem nächsten Start. Quelle ist nur der Ordner {@code download/} im öffentlichen Repo.
 * In der Gesamt-Mod und im Entwicklungs-Start ist alles aus: dort gibt es keine eigene BlazeUtils-Jar im Mods-Ordner.
 */
public final class Updater {
	public static final int OFF = 0, NOTIFY = 1, AUTO = 2;

	public enum State { IDLE, CHECKING, UP_TO_DATE, AVAILABLE, DOWNLOADING, READY }

	private static final String SOURCE = "https://raw.githubusercontent.com/Veloo02/BlazeUtils/main/download/";
	private static final long CHECK_EVERY_MS = 3 * 3_600_000L;
	/** GitHub liefert bis zu 5 min lang die alte Datei – dann später noch einmal. */
	private static final long RETRY_MS = 10 * 60_000L;

	/** Laufende Jar im Mods-Ordner, null = Updater aus. */
	private static Path jar;
	private static JarInstaller installer;
	private static HttpClient http;
	private static State state = State.IDLE;
	private static Release release;
	/** Letzter Fehler oder Hinweis für das Menü, leer = keiner. */
	private static String note = "";
	private static long nextCheckAt;
	private static long nextDownloadAt;
	/** Neuigkeit, die beim nächsten Mal auf SkyBlock im Chat stehen soll. */
	private static boolean noticeDue;

	private Updater() {
	}

	/** Beim Spielstart. */
	public static void init() {
		jar = ownJar();
		if (jar == null) return;
		installer = new JarInstaller(jar.getParent(), ConfigManager.dataDir().resolve("updater.txt"));
		try {
			List<String> gone = installer.cleanUp(jar, BlazeUtilsClient.modVersion());
			if (!gone.isEmpty()) BlazeUtils.LOG.info("Removed old version after the update: {}", gone);
		} catch (IOException e) {
			BlazeUtils.LOG.warn("Couldn't clean up after the update", e);
		}
	}

	private static Path ownJar() {
		var loader = FabricLoader.getInstance();
		var mod = loader.getModContainer(BlazeUtils.MOD_ID).orElse(null);
		if (mod == null || !mod.getMetadata().getId().equals(BlazeUtils.MOD_ID) || mod.getOrigin().getKind() != ModOrigin.Kind.PATH) return null;
		String folder = System.getProperty("fabric.modsFolder"); // manche Launcher setzen einen eigenen Ordner
		Path mods = folder == null ? loader.getGameDir().resolve("mods") : Path.of(folder);
		for (Path p : mod.getOrigin().getPaths()) {
			try {
				if (Files.isRegularFile(p) && p.toString().endsWith(".jar") && Files.isSameFile(p.toAbsolutePath().getParent(), mods)) return p.toAbsolutePath();
			} catch (IOException ignored) { // kein Mods-Ordner
			}
		}
		return null;
	}

	/** Läuft BlazeUtils als eigene Jar aus dem Mods-Ordner? */
	public static boolean supported() {
		return jar != null;
	}

	public static State state() {
		return state;
	}

	/** Neueste Version, sobald eine gefunden wurde ({@link State#AVAILABLE} bis {@link State#READY}), sonst null. */
	public static Release release() {
		return release;
	}

	public static String note() {
		return note;
	}

	/** Jeden Client-Tick. */
	public static void tick(boolean onSkyBlock) {
		if (jar == null) return;
		long now = BlazeUtils.now();
		int mode = BlazeUtils.config().updateMode;
		if (mode != OFF && now >= nextCheckAt && (state == State.IDLE || state == State.UP_TO_DATE)) check(false);
		if (mode == AUTO && state == State.AVAILABLE && now >= nextDownloadAt) download(false);
		if (noticeDue && onSkyBlock) {
			noticeDue = false;
			if (mode != OFF) tell();
		}
	}

	/** Befehl und Menüknopf: je nach Stand nachsehen oder herunterladen. */
	public static void next() {
		if (jar == null) {
			Messages.info("Updates only work with the BlazeUtils jar in your mods folder.");
			return;
		}
		switch (state) {
			case IDLE, UP_TO_DATE -> check(true);
			case AVAILABLE -> download(true);
			case READY -> tell();
			case CHECKING, DOWNLOADING -> Messages.info("One moment, still working on it.");
		}
	}

	private static void check(boolean asked) {
		state = State.CHECKING;
		note = "";
		nextCheckAt = BlazeUtils.now() + CHECK_EVERY_MS;
		latest().whenComplete((r, error) -> onMainThread(() -> {
			state = State.UP_TO_DATE;
			if (error != null) {
				note = "Couldn't check for updates: " + reason(error);
				if (asked) Messages.info(note);
			} else if (!r.newerThan(BlazeUtilsClient.modVersion())) {
				if (asked) Messages.info("You have the newest version (" + BlazeUtilsClient.modVersion() + ").");
			} else if (!matches("minecraft", List.of(r.minecraft()))) {
				note = "BlazeUtils " + r.version() + " is out, but needs Minecraft " + r.minecraft() + ".";
				if (asked) Messages.info(note);
			} else {
				release = r;
				state = State.AVAILABLE;
				if (BlazeUtils.config().updateMode == AUTO) download(asked); // meldet sich nach dem Download
				else if (asked) tell();
				else noticeDue = true;
			}
		}));
	}

	private static void download(boolean asked) {
		state = State.DOWNLOADING;
		note = "";
		if (asked) Messages.info("Downloading BlazeUtils " + release.version() + " …");
		// version.json noch einmal: seit dem Nachsehen kann schon die nächste Version da sein, dann passt die Prüfsumme nicht mehr
		latest().thenCompose(r -> get("blazeutils.jar", 120, HttpResponse.BodyHandlers.limiting(HttpResponse.BodyHandlers.ofByteArray(), Release.MAX_SIZE)).thenApply(data -> {
			try {
				if (!r.newerThan(BlazeUtilsClient.modVersion())) throw new IOException("There is no newer version right now");
				installer.install(data, r, jar, Updater::problem);
				return r;
			} catch (IOException e) {
				throw new CompletionException(e);
			}
		})).whenComplete((r, error) -> onMainThread(() -> {
			if (error == null) {
				release = r;
				state = State.READY;
				BlazeUtils.LOG.info("BlazeUtils {} is installed and runs after a restart", r.version());
				if (asked) tell();
				else noticeDue = true;
				return;
			}
			BlazeUtils.LOG.warn("Update to {} failed", release.version(), error);
			state = State.AVAILABLE;
			nextDownloadAt = BlazeUtils.now() + RETRY_MS;
			note = "Update failed: " + reason(error) + ".";
			if (asked) Messages.info(note);
		}));
	}

	/** Chatzeile zum aktuellen Stand mit Knöpfen (F7). */
	private static void tell() {
		if (release == null) return;
		boolean buttons = BlazeUtils.config().feature("F7");
		var news = Messages.commandButton("What's new", "Show what changed", "/blazeutils update changes");
		if (state == State.READY) {
			Messages.infoWith("BlazeUtils " + release.version() + " is installed. Restart Minecraft to use it.", news);
		} else {
			Messages.infoWith("BlazeUtils " + release.version() + " is out. You have " + BlazeUtilsClient.modVersion() + "."
							+ (buttons ? "" : " Type /blazeutils update to get it."),
					Messages.commandButton("Download", "Download it into your mods folder", "/blazeutils update"), news);
		}
	}

	/** Was in der neuen Version anders ist. */
	public static void tellChanges() {
		if (release == null) {
			Messages.info("No update found yet. Type /blazeutils update to check.");
			return;
		}
		Messages.info("New in BlazeUtils " + release.version() + ":");
		for (String c : release.changes()) Messages.send(Component.literal("  • " + c).withColor(0xB4B4BC));
	}

	/** Fehlt etwas, das die neue Version braucht? Dann würde das Spiel mit ihr nicht starten. */
	private static String problem(JarInfo info) {
		for (var e : info.depends().entrySet()) {
			if (matches(e.getKey(), e.getValue())) continue;
			String name = FabricLoader.getInstance().getModContainer(e.getKey()).map(m -> m.getMetadata().getName()).orElse(e.getKey());
			return "it needs " + name + " " + String.join(" or ", e.getValue());
		}
		return null;
	}

	private static boolean matches(String modId, List<String> allowed) {
		var mod = FabricLoader.getInstance().getModContainer(modId);
		if (mod.isEmpty()) return false;
		Version installed = mod.get().getMetadata().getVersion();
		for (String a : allowed) {
			try {
				if (VersionPredicate.parse(a).test(installed)) return true;
			} catch (VersionParsingException e) {
				BlazeUtils.LOG.warn("Odd version requirement '{}'", a);
			}
		}
		return false;
	}

	private static CompletableFuture<Release> latest() {
		return get("version.json", 20, HttpResponse.BodyHandlers.ofString()).thenApply(Release::parse);
	}

	private static <T> CompletableFuture<T> get(String file, int seconds, HttpResponse.BodyHandler<T> body) {
		if (http == null) http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
		HttpRequest req = HttpRequest.newBuilder(URI.create(SOURCE + file)).timeout(Duration.ofSeconds(seconds))
				.header("User-Agent", "BlazeUtils (Minecraft mod)").GET().build();
		return http.sendAsync(req, body).thenApply(r -> {
			if (r.statusCode() != 200) throw new IllegalStateException("HTTP " + r.statusCode());
			return r.body();
		});
	}

	private static void onMainThread(Runnable r) {
		Minecraft.getInstance().execute(r);
	}

	private static String reason(Throwable t) {
		while (t instanceof CompletionException && t.getCause() != null) t = t.getCause();
		return t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
	}
}
