#!/usr/bin/env python3
"""Proves that Survival can reach every Biomod item, starting from vanilla items only.

Elementarium has no ores, so any element a recipe needs must first come out of a digested cell or a reaction."""
import json
import sys
from pathlib import Path

D = Path(__file__).resolve().parents[1] / "src/main/resources/data/biomod"


def options(x):
    if isinstance(x, list):
        return {o for i in x for o in options(i)}
    if "any" in x:
        return options(x["any"])
    return {x.get("item") or "#" + x["tag"]}


def rules():
    for f in D.glob("recipes/**/*.json"):
        r = json.loads(f.read_text(encoding="utf8"))
        needs = [options(i) for i in (r["key"].values() if "key" in r else r["ingredients"])]
        if "catalyst" in r:
            needs.append(options(r["catalyst"]))
        if r["type"] == "biomod:bioreaction":
            needs.append({"biomod:bioreactor"})
        out = [x["item"] for x in r["results"]] if "results" in r else [r["result"]["item"]]
        yield f.stem, needs, out
    for tag in D.glob("tags/blocks/substrate/*.json"):
        for block in json.loads(tag.read_text())["values"]:
            table = json.loads((D / f"loot_tables/blocks/{block.split(':')[1]}.json").read_text())
            drops = [e["name"] for pool in table["pools"][1:] for e in pool["entries"]]
            yield "mine " + block, [{block}, {"biomod:" + tag.stem}], drops


# Fibrin forms in the world when calcium reaches a platelet, and a micropipette lifts it out.
every = [*rules(), ("clotting", [{"biomod:platelet"}, {"ptmaterials:calcium_tiny_dust"}, {"biomod:micropipette"}], ["biomod:fibrin_clot"])]
have = set()
ok = lambda o: o in have or o.startswith(("minecraft:", "#minecraft:", "#forge:"))
grew = True
while grew:
    grew = False
    for name, needs, out in every:
        if not set(out) <= have and all(any(ok(o) for o in n) for n in needs):
            have |= set(out)
            grew = True
items = {"biomod:" + f.stem for f in (D.parents[1] / "assets/biomod/models/item").glob("*.json")}
missing = sorted(i for i in items - have if not i.endswith("_bucket"))
dead = sorted(n for n, needs, _ in every if not all(any(ok(o) for o in x) for x in needs))
print("unreachable items:", missing or "none")
print("recipes needing an element from another mod:", dead or "none")
sys.exit(bool(missing))
