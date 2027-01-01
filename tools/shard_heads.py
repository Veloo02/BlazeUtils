#!/usr/bin/env python3
"""U2: Bilder der Attribut-Shards aus dem NotEnoughUpdates-REPO (MIT) sammeln.

Aufruf im Projektordner: python3 tools/shard_heads.py <Ordner von NotEnoughUpdates-REPO>
Quelle: https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO (constants/attribute_shards.json, items/ATTRIBUTE_SHARD_*.json)

Ausgabe (gelesen von mc/Heads): Shard-ID → Textur-Hash des Kopfes oder Minecraft-Item, z. B. "U18": "minecraft:obsidian".
"""
import base64
import json
import pathlib
import re
import sys

repo = pathlib.Path(sys.argv[1])
looks = {}
for shard in json.loads((repo / "constants/attribute_shards.json").read_text(encoding="utf-8"))["attributes"]:
    nbt = json.loads((repo / "items" / f"{shard['internalName']}.json").read_text(encoding="utf-8"))["nbttag"]
    texture = re.search(r'Value:"([A-Za-z0-9+/=]+)"', nbt)
    if texture:
        skin = json.loads(base64.b64decode(texture[1] + "=="))["textures"]["SKIN"]["url"]
        looks[shard["shardId"]] = re.fullmatch(r"https?://textures\.minecraft\.net/texture/([0-9a-f]{50,64})", skin)[1]
    else:
        looks[shard["shardId"]] = re.search(r'ItemModel:"(minecraft:[a-z_]+)"', nbt)[1]
looks = dict(sorted(looks.items(), key=lambda e: ("CUREL".index(e[0][0]), int(e[0][1:]))))
pathlib.Path("src/main/resources/assets/blazeutils/shards.json").write_text(json.dumps(looks, indent=1) + "\n", encoding="utf-8")
print(len(looks), "Shards,", [f"{k} {v}" for k, v in looks.items() if ":" in v])
