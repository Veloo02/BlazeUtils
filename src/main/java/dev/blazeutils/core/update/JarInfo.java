package dev.blazeutils.core.update;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * F5: was in der {@code fabric.mod.json} einer Jar steht.
 *
 * @param depends benötigte Mods → erlaubte Versionen (eine davon muss passen)
 */
public record JarInfo(String id, String version, Map<String, List<String>> depends) {
	/** @throws IOException wenn die Datei keine lesbare Fabric-Mod ist */
	public static JarInfo read(Path jar) throws IOException {
		try (ZipFile zip = new ZipFile(jar.toFile())) {
			ZipEntry entry = zip.getEntry("fabric.mod.json");
			if (entry == null) throw new IOException("no fabric.mod.json");
			JsonObject o = new Gson().fromJson(new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8), JsonObject.class);
			Map<String, List<String>> depends = new LinkedHashMap<>();
			if (o.has("depends")) {
				for (var e : o.getAsJsonObject("depends").entrySet()) {
					depends.put(e.getKey(), e.getValue().isJsonArray()
							? e.getValue().getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList() : List.of(e.getValue().getAsString()));
				}
			}
			return new JarInfo(o.get("id").getAsString(), o.get("version").getAsString(), depends);
		} catch (RuntimeException e) {
			throw new IOException("fabric.mod.json is not readable", e);
		}
	}
}
