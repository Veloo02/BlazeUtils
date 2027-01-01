#!/usr/bin/env python3
"""U3: Fusion-Rezepte aus SkyShards (MIT) in die kleine Textdatei umwandeln, die in der Jar liegt.

Aufruf im Projektordner: python3 tools/fusion_data.py <fusion-data.json>
Quelle: https://raw.githubusercontent.com/Campionnn/SkyShards/master/public/fusion-data.json

Aufbau der Ausgabe (gelesen von core/attributes/FusionBook):
    # …                                 Kommentar
    L42 5 SHARD_MOLTHORN Molthorn       Shard: ID, Menge je Fusion, Bazaar-ID, Name
    L42 2 L36 + L39                     Rezepte: Ergebnis, Ergebnismenge, jede linke Zutat mit jeder rechten
"""
import json
import pathlib
import sys

data = json.loads(pathlib.Path(sys.argv[1]).read_text(encoding="utf-8"))
shards, recipes = data["shards"], data["recipes"]


def order(shard):
    return "CUREL".index(shard[0]), int(shard[1:])


def ranges(ids):
    """U1 U2 U3 U7 → U1-3 U7"""
    out, ids = [], sorted(ids, key=order)
    i = 0
    while i < len(ids):
        j = i
        while j + 1 < len(ids) and ids[j + 1] == f"{ids[j][0]}{int(ids[j][1:]) + 1}":
            j += 1
        out.append(ids[i] if i == j else f"{ids[i]}-{ids[j][1:]}")
        i = j + 1
    return " ".join(out)


lines = ["# Fusion-Rezepte aus SkyShards (https://github.com/Campionnn/SkyShards), MIT License, Copyright (c) 2026 Campion.",
         "# Lizenztext: fusions-license.txt. Erzeugt mit tools/fusion_data.py, nicht von Hand ändern."]
for shard in sorted(shards, key=order):
    s = shards[shard]
    lines.append(f"{shard} {s['fuse_amount']} {s['internal_id']} {s['name']}")
pairs = 0
for result in sorted(recipes, key=order):
    for amount, list_ in sorted(recipes[result].items()):
        right = {}
        for a, b in list_:
            right.setdefault(a, []).append(b)
            pairs += 1
        left = {}
        for a, bs in right.items():
            left.setdefault(ranges(bs), []).append(a)
        lines += [f"{result} {amount} {ranges(a)} + {bs}" for bs, a in left.items()]
pathlib.Path("src/main/resources/assets/blazeutils/fusions.txt").write_text("\n".join(lines) + "\n", encoding="utf-8")
print(len(shards), "Shards,", pairs, "Rezepte,", len(lines), "Zeilen")
