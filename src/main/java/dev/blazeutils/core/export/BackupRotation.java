package dev.blazeutils.core.export;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** A12: Höchstens eine Sicherung pro Tag, die neuesten {@code keep} bleiben. Reines java.nio – testbar ohne Minecraft. */
public final class BackupRotation {
	private BackupRotation() {
	}

	/** @return Pfad der neuen Sicherung oder null, wenn heute schon eine existiert / Quelle fehlt */
	public static Path backupIfNeeded(Path source, Path backupDir, LocalDate today, int keep) throws IOException {
		if (!Files.exists(source)) return null;
		String base = source.getFileName().toString().replaceFirst("\\.json$", "");
		Files.createDirectories(backupDir);
		Path target = backupDir.resolve(base + "-" + today + ".json");
		Path created = null;
		if (!Files.exists(target)) {
			Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
			created = target;
		}
		List<Path> all = new ArrayList<>();
		try (Stream<Path> s = Files.list(backupDir)) {
			s.filter(p -> p.getFileName().toString().matches(java.util.regex.Pattern.quote(base) + "-\\d{4}-\\d{2}-\\d{2}\\.json")).forEach(all::add);
		}
		all.sort(null);   // Datum im Namen → alphabetisch = zeitlich
		for (int i = 0; i < all.size() - Math.max(1, keep); i++) Files.deleteIfExists(all.get(i));
		return created;
	}
}
