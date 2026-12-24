#!/usr/bin/env python3
"""Release vorbereiten (F5): Jar aus build/libs prüfen, nach download/ kopieren und download/version.json für den Updater schreiben.

Aufruf im Projektordner nach dem Build: python3 tools/release.py <Zahl der neuen Zeilen oben in SettingsScreen.CHANGES>
Danach download/ mit committen – ohne passende version.json meldet die Mod kein Update.
"""
import hashlib
import json
import pathlib
import re
import shutil
import sys
import zipfile

new = int(sys.argv[1])
version = re.search(r"^version=(.+)$", pathlib.Path("gradle.properties").read_text(), re.M)[1].strip()
jar = pathlib.Path(f"build/libs/blazeutils-{version}.jar")
meta = json.loads(zipfile.ZipFile(jar).read("fabric.mod.json"))
assert meta["id"] == "blazeutils" and meta["version"] == version, meta

source = pathlib.Path("src/main/java/dev/blazeutils/gui/SettingsScreen.java").read_text(encoding="utf-8")
block = source.split("List<String> CHANGES = List.of(", 1)[1]
# Ein Java-String ohne Verkettung liest sich wie ein JSON-String
changes = [json.loads(s) for s in re.findall(r'^\t\t\t("(?:[^"\\]|\\.)*")[,)]', block, re.M)[:new]]
assert len(changes) == new, changes

data = jar.read_bytes()
for target in ("download/blazeutils.jar", "download/blazeutils-0.1.0.jar", f"build/blazeutils-{version}.jar"):
    shutil.copyfile(jar, target)
info = {"version": version, "minecraft": meta["depends"]["minecraft"], "sha256": hashlib.sha256(data).hexdigest(), "size": len(data), "changes": changes}
pathlib.Path("download/version.json").write_text(json.dumps(info, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
print(json.dumps(info, indent=2, ensure_ascii=False))
