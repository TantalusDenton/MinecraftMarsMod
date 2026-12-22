#!/usr/bin/env python3
"""Writes Biomod's models, language, drops, tags, recipes, reactions and worlds as committed JSON."""
import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
A, D = RES / "assets/biomod", RES / "data/biomod"
M = "biomod:"


def w(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def b(name):
    return name if ":" in name else M + name


# ============================================================ blocks
# id: (display name, substrate of these enzymes, drops when digested)
ANIMAL = ["trypsin", "pepsin"]
CELLS = {
    "red_blood_cell": ("Red Blood Cell", ANIMAL, [("hemoglobin", 1)]),
    "neutrophil": ("Neutrophil", ANIMAL, [("protein", 1), ("lysozyme", 1)]),
    "macrophage": ("Macrophage", ANIMAL, [("protein", 1), ("minecraft:iron_nugget", 1)]),
    "helper_t_cell": ("Helper T Cell", ANIMAL, [("protein", 1), ("nucleotide", 1)]),
    "b_cell": ("B Cell", ANIMAL, [("protein", 1), ("nucleotide", 1)]),
    "platelet": ("Platelet", ANIMAL, [("ptmaterials:calcium_tiny_dust", 1)]),
    "endothelial_cell": ("Endothelial Cell", ANIMAL, [("protein", 1)]),
    "enterocyte": ("Enterocyte", ANIMAL, [("protein", 1), ("phospholipid", 1)]),
    "gastric_parietal_cell": ("Gastric Parietal Cell", ANIMAL, [("hydrochloric_acid", 1), ("protein", 1)]),
    "hepatocyte": ("Hepatocyte", ANIMAL, [("starch", 1), ("protein", 1)]),
    "muscle_fiber": ("Muscle Fiber", ANIMAL, [("protein", 2)]),
    "neuron": ("Neuron", ANIMAL, [("protein", 1), ("ptmaterials:sodium_tiny_dust", 1)]),
    "adipocyte": ("Adipocyte", ["lipase"], [("triglyceride", 2)]),
    "stem_cell": ("Stem Cell", ANIMAL, [("nucleotide", 1), ("protein", 1)]),
    "plant_cell": ("Leaf Mesophyll Cell", ["cellulase"], [("cellulose", 1), ("starch", 1)]),
    "yeast_cell": ("Yeast Cell", ["cellulase"], [("protein", 1), ("nucleotide", 1)]),
    "bacterium": ("Bacterium", ["lysozyme"], [("nucleotide", 1)]),
    "mitochondrion": ("Mitochondrion", ["lipase"], [("minecraft:iron_nugget", 1), ("ptmaterials:copper_tiny_dust", 1)]),
    "chloroplast": ("Chloroplast", ["lipase"], [("ptmaterials:magnesium_tiny_dust", 1), ("ptmaterials:manganese_tiny_dust", 1)]),
    "lysosome": ("Lysosome", ["lipase"], [("hydrochloric_acid", 1), ("phospholipid", 1)]),
}
STRUCTURE = {
    "phospholipid_membrane": ("Phospholipid Bilayer", ["lipase"], [("fatty_acid", 2), ("phosphate", 1)]),
    "cytoplasm": ("Cytoplasm", ANIMAL, [("amino_acid", 1), ("ptmaterials:potassium_tiny_dust", 1)]),
    "nuclear_envelope": ("Nuclear Envelope", ["lipase"], [("phospholipid", 2), ("protein", 1)]),
    "chromatin": ("Chromatin", ["nuclease"], [("nucleotide", 3)]),
    "rough_er": ("Rough Endoplasmic Reticulum", ["lipase"], [("phospholipid", 1), ("protein", 1), ("nucleotide", 1)]),
    "golgi_apparatus": ("Golgi Apparatus", ["lipase"], [("phospholipid", 2)]),
    "cellulose_wall": ("Cellulose Cell Wall", ["cellulase"], [("cellulose", 2)]),
    "collagen_matrix": ("Collagen Matrix", ["collagenase", "pepsin"], [("protein", 3)]),
    "bone_matrix": ("Bone Matrix", ["acid_applicator"], [("ptmaterials:calcium_tiny_dust", 5), ("phosphate", 3)]),
    "myelin": ("Myelin Sheath", ["lipase"], [("phospholipid", 2)]),
    "fibrin_clot": ("Fibrin Clot", ANIMAL, [("amino_acid", 2)]),
}
MACHINES = {"bioreactor": "Bioreactor", "microscope": "Microscope"}
HAS_ACTIVE = {"red_blood_cell", "neutrophil", "macrophage", "helper_t_cell", "b_cell", "gastric_parietal_cell", "muscle_fiber", "neuron", "bacterium"}

ROUND = [([1, 3, 3], [15, 13, 13]), ([3, 1, 3], [13, 15, 13]), ([3, 3, 1], [13, 13, 15]), ([2, 2, 2], [14, 14, 14])]
SHAPES = {
    # Biconcave disc: a thick rim around a thin centre.
    "red_blood_cell": [([4, 5, 1], [12, 11, 4]), ([4, 5, 12], [12, 11, 15]), ([1, 5, 4], [4, 11, 12]), ([12, 5, 4], [15, 11, 12]),
                       ([2, 5.5, 2], [5, 10.5, 5]), ([11, 5.5, 2], [14, 10.5, 5]), ([2, 5.5, 11], [5, 10.5, 14]), ([11, 5.5, 11], [14, 10.5, 14]),
                       ([4, 7, 4], [12, 9, 12])],
    "platelet": [([4, 6, 4], [12, 10, 12]), ([3, 7, 5], [13, 9, 11]), ([5, 7, 3], [11, 9, 13])],
    # Rod with pili and a flagellum.
    "bacterium": [([3, 4, 5], [13, 10, 11]), ([2, 5, 6], [3, 9, 10]), ([13, 5, 6], [14, 9, 10]), ([14, 6.5, 7.5], [16, 7.5, 8.5]),
                  ([5, 10, 7], [5.5, 12, 7.5]), ([9, 10, 9], [9.5, 12, 9.5]), ([7, 5, 3.5], [7.5, 5.5, 5]), ([10, 7, 11], [10.5, 7.5, 12.5])],
    "mitochondrion": [([2, 3, 3], [14, 13, 13]), ([0, 5, 5], [2, 11, 11]), ([14, 5, 5], [16, 11, 11])],
    **{k: ROUND for k in ("neutrophil", "macrophage", "helper_t_cell", "b_cell", "lysosome", "yeast_cell")},
}


def cuboid(parts, texture, extra=None):
    faces = {f: {"texture": "#all"} for f in ("north", "south", "east", "west", "up", "down")}
    return {"parent": "minecraft:block/block", "textures": {"all": texture, "particle": texture},
            "elements": [{"from": lo, "to": hi, "faces": faces} for lo, hi in parts], **(extra or {})}


def block_assets():
    for name in CELLS:
        for suffix in ([""] + (["_active"] if name in HAS_ACTIVE else [])):
            tex = f"biomod:block/{name}{suffix}"
            if name == "enterocyte":
                model = {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": M + "block/enterocyte_top", "side": M + "block/enterocyte_side", "bottom": M + "block/collagen_matrix"}}
            elif name in SHAPES:
                model = cuboid(SHAPES[name], tex)
            else:
                model = {"parent": "minecraft:block/cube_all", "textures": {"all": tex}}
            w(A / f"models/block/{name}{suffix}.json", model)
        active = name + ("_active" if name in HAS_ACTIVE else "")
        w(A / f"blockstates/{name}.json", {"variants": {"active=false": {"model": f"biomod:block/{name}"}, "active=true": {"model": f"biomod:block/{active}"}}})
    for name in STRUCTURE:
        model = {"parent": "minecraft:block/cube_all", "textures": {"all": f"biomod:block/{name}"}}
        if name == "phospholipid_membrane":
            model["render_type"] = "minecraft:translucent"
        w(A / f"models/block/{name}.json", model)
        w(A / f"blockstates/{name}.json", {"variants": {"": {"model": f"biomod:block/{name}"}}})
    for suffix in ("", "_on"):
        w(A / f"models/block/bioreactor{suffix}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "top": M + "block/bioreactor_top", "bottom": M + "block/bioreactor_top", "side": M + "block/bioreactor_side" + suffix}})
    w(A / "blockstates/bioreactor.json", {"variants": {"running=false": {"model": M + "block/bioreactor"}, "running=true": {"model": M + "block/bioreactor_on"}}})
    w(A / "models/block/microscope.json", cuboid([([3, 0, 3], [13, 2, 13]), ([6, 2, 10], [10, 12, 13]), ([4, 5, 3], [12, 6, 10]), ([6.5, 10, 4], [9.5, 16, 7]),
                                                  ([7, 7, 4.5], [9, 10, 6.5]), ([6, 11, 6], [10, 13, 13]), ([10, 4, 10.5], [11.5, 6, 12.5])], M + "block/microscope"))
    w(A / "blockstates/microscope.json", {"variants": {f"facing={f}": {"model": M + "block/microscope", "y": y} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    for name in [*CELLS, *STRUCTURE, *MACHINES]:
        w(A / f"models/item/{name}.json", {"parent": f"biomod:block/{name}"})
    for fluid in FLUIDS:
        w(A / f"blockstates/{fluid}.json", {"variants": {"": {"model": f"biomod:block/{fluid}"}}})
        w(A / f"models/block/{fluid}.json", {"textures": {"particle": "minecraft:block/water_still"}})
    for name in [*ITEMS, *(f + "_bucket" for f in FLUIDS)]:
        parent = "minecraft:item/handheld" if name in ("micropipette", "metabolic_probe") else "minecraft:item/generated"
        w(A / f"models/item/{name}.json", {"parent": parent, "textures": {"layer0": f"biomod:item/{name}"}})


FLUIDS = {"blood_plasma": "Blood Plasma", "gastric_juice": "Gastric Juice", "cytosol": "Cytosol"}
ENZYMES = {
    "amylase": ("Amylase", "Cuts starch into glucose. Bioreactor catalyst."),
    "lipase": ("Lipase", "Digests membranes, myelin and fat."),
    "trypsin": ("Trypsin", "Frees animal cells whole by cutting their anchors."),
    "pepsin": ("Pepsin", "Digests animal cells to protein. Works in acid."),
    "cellulase": ("Cellulase", "Digests plant and yeast cell walls."),
    "collagenase": ("Collagenase", "Digests collagen. Its active site holds zinc."),
    "nuclease": ("Nuclease", "Cuts chromatin into nucleotides. Needs magnesium."),
    "lysozyme": ("Lysozyme", "Breaks bacterial cell walls."),
    "acid_applicator": ("Acid Applicator", "Dissolves bone mineral, as an osteoclast does."),
}
ITEMS = {
    "micropipette": "Micropipette", "metabolic_probe": "Metabolic Probe", **{k: v[0] for k, v in ENZYMES.items()},
    "glucose": "Glucose", "starch": "Starch", "pyruvate": "Pyruvate", "lactate": "Lactic Acid", "ethanol": "Ethanol", "protein": "Protein",
    "amino_acid": "Amino Acid", "triglyceride": "Triglyceride", "fatty_acid": "Fatty Acid", "glycerol": "Glycerol", "salt": "Sodium Chloride",
    "ammonia": "Ammonia", "carbon_dioxide": "Carbon Dioxide", "hydrochloric_acid": "Hydrochloric Acid", "urea": "Urea", "phosphate": "Phosphate",
    "phospholipid": "Phospholipid", "nucleotide": "Nucleotide", "cellulose": "Cellulose", "protoporphyrin": "Protoporphyrin IX", "heme": "Heme",
    "hemoglobin": "Hemoglobin", "growth_factor": "Growth Factor",
}


def lang():
    t = {"itemGroup.biomod": "Biomod"}
    for table in (CELLS, STRUCTURE):
        t.update({f"block.biomod.{k}": v[0] for k, v in table.items()})
    t.update({f"block.biomod.{k}": v for k, v in {**MACHINES, **FLUIDS}.items()})
    t.update({f"item.biomod.{k}": v for k, v in ITEMS.items()})
    t.update({f"item.biomod.{k}_bucket": f"{v} Bucket" for k, v in FLUIDS.items()})
    t.update({f"tooltip.biomod.{k}": v[1] for k, v in ENZYMES.items()})
    t.update({f"biome.biomod.{k}": v for k, v in {
        "vessel_bed": "Vessel Bed", "bone_marrow": "Bone Marrow", "gut": "Gut Lining", "nervous_tissue": "Nervous Tissue", "skeletal_muscle": "Skeletal Muscle",
        "lung": "Lung", "cytoplasm": "Cytoplasm", "perinuclear": "Perinuclear Region", "golgi_region": "Golgi Region"}.items()})
    t.update({
        "generator.biomod.body": "Inside a Body", "generator.biomod.cell": "Inside a Cell",
        "tooltip.biomod.feeds": "Feeds %s units to a cell",
        "message.biomod.fed": "The cell took up %s %s", "message.biomod.full": "The cell cannot take up any more",
        "message.biomod.clot": "Calcium activated thrombin: fibrin sealed %s plasma blocks",
        "message.biomod.division.divided": "Mitosis complete",
        "message.biomod.division.differentiated_cell": "This cell is fully differentiated and no longer divides",
        "message.biomod.division.contact_inhibited": "Contact inhibition: no room to divide on this side",
        "message.biomod.division.starved": "Not enough ATP, glucose or amino acids for mitosis",
        "message.biomod.probe": "%s: %s / %s ATP", "message.biomod.saturation": "Hemoglobin saturation %s%%",
        "message.biomod.nothing_to_draw": "No product to draw off yet",
        "message.biomod.microscope": "Mount a sample: an animal cell for the body, a stem cell, microbe or organelle for the cell",
        "reactor.biomod.ready": "Ready", "reactor.biomod.none": "Running", "reactor.biomod.feed": "Needs feed", "reactor.biomod.catalyst": "Needs catalyst",
        "reactor.biomod.atp": "Needs ATP", "reactor.biomod.atp_full": "ATP full", "reactor.biomod.light": "Needs light", "reactor.biomod.air": "Needs air",
        "reactor.biomod.output": "Output full",
        "advancement.biomod.root": "Biomod", "advancement.biomod.root.desc": "Build a bioreactor and give metabolism a home",
        "advancement.biomod.atp": "The Second Fermentation", "advancement.biomod.atp.desc": "Ferment glucose to ethanol with yeast",
        "advancement.biomod.hemoglobin": "Four Atoms of Iron", "advancement.biomod.hemoglobin.desc": "Assemble hemoglobin from four hemes and four globin chains",
        "advancement.biomod.stem": "Potential", "advancement.biomod.stem.desc": "Assemble a stem cell",
        "advancement.biomod.microscope": "Look Closer", "advancement.biomod.microscope.desc": "Build a microscope and mount a sample",
    })
    w(A / "lang/en_us.json", t)


# ============================================================ drops and tags
def loot():
    def entry(item, n=1):
        e = {"type": "minecraft:item", "name": b(item)}
        if n > 1:
            e["functions"] = [{"function": "minecraft:set_count", "count": n}]
        return e

    def tool(name):
        return [{"condition": "minecraft:match_tool", "predicate": {"items": [M + name]}}]
    for name, (_, enzymes, drops) in {**CELLS, **STRUCTURE}.items():
        whole = ["micropipette"] + (["trypsin"] if "trypsin" in enzymes and name in CELLS else [])
        intact = [{**entry(name), "conditions": tool(t)} for t in whole]
        torn = [{"condition": "minecraft:inverted", "term": {"condition": "minecraft:match_tool", "predicate": {"items": [M + t for t in whole]}}}]
        # One pool per product, because a pool only ever picks one of its entries.
        w(D / f"loot_tables/blocks/{name}.json", {"type": "minecraft:block", "pools": [
            {"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": intact}]},
            *({"rolls": 1, "entries": [entry(i, n)], "conditions": torn} for i, n in drops)]})
    for name in MACHINES:
        w(D / f"loot_tables/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entry(name)], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def tag(kind, name, values, ns="biomod"):
    w(RES / f"data/{ns}/tags/{kind}/{name}.json", {"replace": False, "values": values})


def tags():
    everything = {**CELLS, **STRUCTURE}
    for e in ENZYMES:
        tag("blocks", f"substrate/{e}", [M + k for k, v in everything.items() if e in v[1]])
    tag("blocks", "tissue", [M + k for k in everything])
    tag("blocks", "open_space", ["minecraft:air", "minecraft:cave_air", "biomod:blood_plasma", "biomod:cytosol"])
    tag("blocks", "tissue_or_open", ["#biomod:tissue", "#biomod:open_space"])
    tag("blocks", "mineable/pickaxe", [M + k for k in MACHINES], "minecraft")
    tag("items", "calcium_sources", ["ptmaterials:calcium_dust", "ptmaterials:calcium_small_dust", "ptmaterials:calcium_tiny_dust"])
    cell = ["stem_cell", "plant_cell", "yeast_cell", "bacterium", "mitochondrion", "chloroplast", "lysosome", "cytoplasm", "chromatin", "rough_er", "golgi_apparatus"]
    tag("items", "cell_samples", [M + k for k in cell])
    tag("items", "body_samples", [M + k for k in CELLS if k not in cell] + [M + "collagen_matrix", M + "bone_matrix", M + "myelin"])
    tag("worldgen/biome", "microscopic", [M + k for k in BIOMES])
    tag("worldgen/world_preset", "normal", [M + "body", M + "cell"], "minecraft")


# ============================================================ chemistry inside living cells
def cellular():
    r = lambda id, i, o, atp=0, note="", **k: {"id": id, "in": i, "out": o, "atp": atp, **k, "note": note}
    w(D / "chemistry/cellular_reactions.json", [
        r("aerobic_respiration", {"glucose": 1, "oxygen": 6}, {"carbon_dioxide": 6, "water": 6}, 30, "Glycolysis, citric acid cycle and oxidative phosphorylation together."),
        r("anaerobic_glycolysis", {"glucose": 1}, {"lactate": 2}, 2, "Runs when oxygen is short; lactate frees NAD+ for more glycolysis.", anaerobic=True),
        r("lactic_fermentation", {"glucose": 1}, {"lactate": 2}, 2, "Red blood cells have no mitochondria, so they do this even in air."),
        r("alcoholic_fermentation", {"glucose": 1}, {"ethanol": 2, "carbon_dioxide": 2}, 2, "Yeast without oxygen.", anaerobic=True),
        r("pyruvate_oxidation", {"pyruvate": 2, "oxygen": 5}, {"carbon_dioxide": 6, "water": 4}, 25, "What a mitochondrion does with the products of one glucose."),
        r("beta_oxidation", {"fatty_acid": 1, "oxygen": 23}, {"carbon_dioxide": 16, "water": 16}, 106, "Palmitic acid burned two carbons at a time."),
        r("photosynthesis", {"carbon_dioxide": 6, "water": 6}, {"glucose": 1, "oxygen": 6}, 0, "Light supplies the energy.", light=9),
        r("glycogen_synthesis", {"glucose": 1}, {"glycogen": 1, "water": 1}, -2, "Storage of surplus glucose as glycogen, or starch in plants.", only_above={"glucose": 24}, atp_floor=60),
        r("glycogen_breakdown", {"glycogen": 1, "water": 1}, {"glucose": 1}, 0, "Stored glucose released when supplies run low.", only_below={"glucose": 6}),
        r("starch_digestion", {"glycogen": 1, "water": 1}, {"glucose": 1}, 0, "Amylase and brush-border maltase."),
        r("protein_hydrolysis", {"protein": 1, "water": 1}, {"amino_acid": 1}, 0, "Peptidases release one residue."),
        r("fat_hydrolysis", {"triglyceride": 1, "water": 3}, {"glycerol": 1, "fatty_acid": 3}, 0, "Lipase cuts all three ester bonds."),
        r("lipolysis", {"triglyceride": 1, "water": 3}, {"glycerol": 1, "fatty_acid": 3}, 0, "Fat cells release fuel only while it is scarce.", only_below={"fatty_acid": 6}),
        r("gluconeogenesis", {"lactate": 2}, {"glucose": 1}, -6, "The liver half of the Cori cycle.", only_below={"glucose": 20}, atp_floor=60),
        r("amino_acid_oxidation", {"amino_acid": 1, "oxygen": 3}, {"carbon_dioxide": 3, "water": 2, "ammonia": 1}, 15, "Alanine burned for energy, leaving toxic ammonia.", only_above={"amino_acid": 20}),
        r("urea_cycle", {"ammonia": 2, "carbon_dioxide": 1}, {"urea": 1, "water": 1}, -4, "Ammonia made safe for the blood."),
        r("catalase", {"peroxide": 2}, {"water": 2, "oxygen": 1}, 0, "Peroxide clean-up."),
        r("respiratory_burst", {"glucose": 1, "water": 6, "oxygen": 12}, {"carbon_dioxide": 6, "peroxide": 12}, 0, "Pentose phosphate pathway, NADPH oxidase and superoxide dismutase together. Runs when a phagocyte engulfs prey."),
        r("myeloperoxidase", {"peroxide": 1, "hydrochloric_acid": 1}, {"hypochlorous_acid": 1, "water": 1}, 0, "Neutrophils make bleach."),
        r("acid_secretion", {"salt": 1, "carbon_dioxide": 1, "water": 1}, {"bicarbonate": 1, "hydrochloric_acid": 1}, -1, "Carbonic anhydrase and the H+/K+ ATPase."),
    ])


# ============================================================ recipes
def ing(x):
    if isinstance(x, (list, tuple)):
        return [ing(i) for i in x]
    return {"tag": x[1:]} if x.startswith("#") else {"item": b(x)}


def shaped(name, pattern, key, n=1, result=None, cat="misc"):
    w(D / f"recipes/{name}.json", {"type": "minecraft:crafting_shaped", "category": cat, "pattern": pattern, "key": {k: ing(v) for k, v in key.items()}, "result": {"item": b(result or name), "count": n}})


def shapeless(name, items, n=1, result=None):
    w(D / f"recipes/{name}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [ing(i) for i in items], "result": {"item": b(result or name), "count": n}})


def bio(name, title, eq, feeds, results, catalyst=None, atp=0, ticks=100, note="", **flags):
    o = {"type": "biomod:bioreaction", "title": title, "equation": eq, **flags,
         "ingredients": [({"any": ing(i)} if isinstance(i, list) else ing(i)) | {"count": n} for i, n in feeds],
         **({"catalyst": ing(catalyst)} if catalyst else {}), "atp": atp, "ticks": ticks,
         "results": [{"item": b(i), "count": n} for i, n in results], "note": note}
    w(D / f"recipes/bioreaction/{name}.json", o)


POTASSIUM = ["ptmaterials:potassium_tiny_dust", "minecraft:dried_kelp"]
OXYGEN = "ptmaterials:oxygen_gas_bucket"


def recipes():
    glass, iron = "minecraft:glass", "minecraft:iron_ingot"
    shaped("bioreactor", ["IGI", "GCG", "IRI"], {"I": iron, "G": glass, "C": "minecraft:cauldron", "R": "minecraft:redstone"})
    shaped("microscope", [" G ", "CI ", "III"], {"G": "minecraft:glass_pane", "C": "minecraft:copper_ingot", "I": iron})
    shaped("micropipette", ["  B", " G ", "P  "], {"B": "minecraft:slime_ball", "G": glass, "P": "minecraft:glass_pane"})
    shaped("metabolic_probe", [" G ", "RIR", " N "], {"G": "minecraft:glass_pane", "R": "minecraft:redstone", "I": iron, "N": "minecraft:gold_nugget"})
    # Mechanical digestion of food, and crude extracts from sources these enzymes really come from.
    shapeless("starch_from_potato", ["minecraft:potato"], 2, "starch")
    shapeless("starch_from_wheat", ["minecraft:wheat"], 1, "starch")
    for food, n in (("beef", 3), ("chicken", 2), ("cod", 2), ("salmon", 2), ("mutton", 2), ("rabbit", 2)):
        shapeless(f"protein_from_{food}", [f"minecraft:{food}"], n, "protein")
    shapeless("triglyceride_from_porkchop", ["minecraft:porkchop"], 2, "triglyceride")
    shapeless("triglyceride_from_seeds", ["#forge:seeds"] * 4, 1, "triglyceride")
    shapeless("cellulose_from_paper", ["minecraft:paper"], 1, "cellulose")
    shapeless("salt_from_kelp", ["minecraft:dried_kelp"] * 4, 1, "salt")
    shapeless("amylase_from_malt", ["minecraft:wheat_seeds", "minecraft:wheat_seeds", "minecraft:glass_bottle"], 1, "amylase")
    shapeless("trypsin_from_beef", ["minecraft:beef", "salt", "minecraft:glass_bottle"], 1, "trypsin")
    shapeless("lipase_from_porkchop", ["minecraft:porkchop", "salt", "minecraft:glass_bottle"], 1, "lipase")
    shapeless("cellulase_from_mushroom", [["minecraft:brown_mushroom", "minecraft:red_mushroom"], "salt", "minecraft:glass_bottle"], 1, "cellulase")
    shapeless("lysozyme_from_egg", ["minecraft:egg", "salt", "minecraft:glass_bottle"], 1, "lysozyme")
    shapeless("yeast_from_wheat", ["minecraft:wheat", "minecraft:sugar", "minecraft:water_bucket"], 1, "yeast_cell")
    shapeless("bacterium_from_flesh", ["minecraft:rotten_flesh", "minecraft:sugar", "minecraft:glass_bottle"], 1, "bacterium")
    shaped("acid_applicator", ["H", "H", "B"], {"H": "hydrochloric_acid", "B": "minecraft:glass_bottle"})
    # Building blocks follow the real layout of each structure.
    shaped("phospholipid_membrane", ["PPP", "PPP"], {"P": "phospholipid"}, 4, cat="building")
    shaped("cytoplasm", ["PKP", "PWP", "PSP"], {"P": "protein", "K": POTASSIUM, "W": "minecraft:water_bucket", "S": "salt"}, 8, cat="building")
    shaped("chromatin", ["NNN", "PPP", "NNN"], {"N": "nucleotide", "P": "protein"}, 2, cat="building")
    shaped("nuclear_envelope", ["MPM", "MPM"], {"M": "phospholipid_membrane", "P": "protein"}, 4, cat="building")
    shaped("rough_er", ["RPR", "MMM", "RPR"], {"R": "nucleotide", "P": "protein", "M": "phospholipid_membrane"}, 2, cat="building")
    shaped("golgi_apparatus", ["MMM", " P ", "MMM"], {"M": "phospholipid_membrane", "P": "protein"}, 4, cat="building")
    shaped("mitochondrion", ["MMM", "FPC", "MMM"], {"M": "phospholipid_membrane", "F": "minecraft:iron_nugget", "P": "protein", "C": ["ptmaterials:copper_tiny_dust", "minecraft:copper_ingot"]}, 2)
    shaped("chloroplast", ["MMM", "GPG", "MMM"], {"M": "phospholipid_membrane", "G": ["ptmaterials:magnesium_tiny_dust", "#minecraft:leaves"], "P": "protein"}, 2)
    shaped("lysosome", [" M ", "MEM", " M "], {"M": "phospholipid_membrane", "E": ["trypsin", "lipase", "lysozyme"]}, 2)
    shaped("cellulose_wall", ["CCC", "CCC", "CCC"], {"C": "cellulose"}, 4, cat="building")
    shaped("collagen_matrix", ["P", "P", "P"], {"P": "protein"}, 1, cat="building")  # triple helix
    # Hydroxyapatite Ca5(PO4)3OH on one collagen block: five calcium, three phosphate.
    shaped("bone_matrix", ["APA", "ACA", "PAP"], {"A": "ptmaterials:calcium_tiny_dust", "P": "phosphate", "C": "collagen_matrix"}, 2, cat="building")
    shaped("myelin", ["LLL", "LPL", "LLL"], {"L": "phospholipid", "P": "protein"}, 4, cat="building")
    # A tetramer: four globin chains, four hemes, and the central cavity.
    shaped("hemoglobin", ["GHG", "H H", "GHG"], {"G": "protein", "H": "heme"})
    shaped("stem_cell", ["MCM", "ONO", "MCM"], {"M": "phospholipid_membrane", "C": "cytoplasm", "O": "mitochondrion", "N": "chromatin"}, 4)
    shaped("plant_cell", ["WLW", "CNO", "WLW"], {"W": "cellulose_wall", "L": "chloroplast", "C": "cytoplasm", "N": "chromatin", "O": "mitochondrion"}, 4)
    # Differentiation: a stem cell plus the part that marks the mature cell.
    for cell, parts, n in (("red_blood_cell", ["hemoglobin"], 4), ("neutrophil", ["lysosome", "lysosome"], 2), ("macrophage", ["lysosome", "mitochondrion"], 1),
                           ("helper_t_cell", ["growth_factor"], 1), ("b_cell", ["rough_er"], 1), ("platelet", ["ptmaterials:calcium_tiny_dust"], 8),
                           ("endothelial_cell", ["phospholipid_membrane"], 2), ("enterocyte", ["amylase"], 4), ("gastric_parietal_cell", ["mitochondrion", "salt"], 1),
                           ("hepatocyte", ["mitochondrion", "starch"], 1), ("muscle_fiber", ["protein", "protein", "ptmaterials:calcium_tiny_dust"], 2),
                           ("neuron", ["myelin", "salt"], 1), ("adipocyte", ["triglyceride", "triglyceride"], 1)):
        shapeless(cell, ["stem_cell", *parts], n)

    yeast, muscle = "yeast_cell", "muscle_fiber"
    # --- energy
    bio("a_alcoholic_fermentation", "Alcoholic fermentation", "3 C6H12O6 -> 6 C2H6O + 6 CO2", [("glucose", 3)], [("ethanol", 6), ("carbon_dioxide", 1)], yeast, 6, 120,
        "Three glucose per batch, so the CO2 fills one flask of six.")
    bio("a_lactic_fermentation", "Lactic acid fermentation", "C6H12O6 -> 2 C3H6O3", [("glucose", 1)], [("lactate", 2)], ["bacterium", "red_blood_cell", muscle], 2, 60)
    bio("a_aerobic_respiration", "Aerobic respiration", "C6H12O6 + 6 O2 -> 6 CO2 + 6 H2O", [("glucose", 1)], [("carbon_dioxide", 1)], [yeast, muscle, "hepatocyte", "bacterium"], 30, 100,
        "Oxygen comes from the air next to the reactor. Fifteen times the ATP of fermentation.", aerated=True)
    bio("a_glycolysis", "Glycolysis", "C6H12O6 -> 2 C3H4O3 + 4 H", [("glucose", 1)], [("pyruvate", 2)], "cytoplasm", 2, 60, "The four hydrogens leave on NADH.")
    bio("a_pyruvate_oxidation", "Pyruvate oxidation", "2 C3H4O3 + 5 O2 -> 6 CO2 + 4 H2O", [("pyruvate", 2)], [("carbon_dioxide", 1)], "mitochondrion", 25, 100,
        "Citric acid cycle and electron transport chain.", aerated=True)
    bio("a_beta_oxidation", "Beta oxidation of palmitate", "C16H32O2 + 23 O2 -> 16 CO2 + 16 H2O", [("fatty_acid", 1)], [("carbon_dioxide", 2)], "mitochondrion", 106, 200,
        "Fat holds far more energy than sugar. Two flasks catch 12 of the 16 CO2; the rest escapes.", aerated=True)
    bio("a_photosynthesis", "Photosynthesis", "6 CO2 + 6 H2O -> C6H12O6 + 6 O2", [("carbon_dioxide", 1), ("minecraft:water_bucket", 1)], [("glucose", 1), (OXYGEN, 1)],
        ["chloroplast", "plant_cell"], 0, 200, "Needs light level 9. The water bucket carries the oxygen away.", light=True)
    # --- digestion
    bio("b_starch_digestion", "Starch digestion", "C24H42O21 + 3 H2O -> 4 C6H12O6", [("starch", 1)], [("glucose", 4)], ["amylase", "enterocyte"], 0, 60, "A four-glucose piece of starch.")
    bio("b_sucrose_digestion", "Sucrose inversion", "C12H22O11 + H2O -> 2 C6H12O6", [("minecraft:sugar", 1)], [("glucose", 2)], [yeast, "enterocyte"], 0, 60, "Gives glucose and fructose; both feed glycolysis, so both count as glucose here.")
    bio("b_protein_digestion", "Protein digestion", "C12H22N4O5 + 3 H2O -> 4 C3H7NO2", [("protein", 1)], [("amino_acid", 4)], ["trypsin", "pepsin", "enterocyte"], 0, 60, "Shown for a four-alanine peptide.")
    bio("b_fat_digestion", "Fat digestion", "C51H98O6 + 3 H2O -> C3H8O3 + 3 C16H32O2", [("triglyceride", 1)], [("glycerol", 1), ("fatty_acid", 3)], ["lipase", "enterocyte"], 0, 80)
    bio("b_cellulose_digestion", "Cellulose digestion", "C24H42O21 + 3 H2O -> 4 C6H12O6", [("cellulose", 1)], [("glucose", 4)], "cellulase", 0, 160, "Same atoms as starch, but only cellulase fits the beta bonds.")
    bio("b_gastric_acid", "Gastric acid secretion", "NaCl + CO2 + H2O -> NaHCO3 + HCl", [("salt", 6), ("carbon_dioxide", 1)], [("hydrochloric_acid", 6)], "gastric_parietal_cell", -6, 80, "Six turnovers. The bicarbonate goes to the blood.")
    # --- salvage and minerals
    bio("c_bone_by_lactic_acid", "Bone demineralisation (lactic acid)", "Ca5HP3O13 + 10 C3H6O3 -> 5 CaC6H10O6 + 3 H3PO4 + H2O", [("minecraft:bone_meal", 1), ("lactate", 10)],
        [("phosphate", 3), ("ptmaterials:calcium_tiny_dust", 5)], None, 0, 160, "Calcium leaves as dissolved ions; Elementarium's calcium stands in for them.")
    bio("c_bone_by_acid", "Bone demineralisation (HCl)", "Ca5HP3O13 + 10 HCl -> 5 CaCl2 + 3 H3PO4 + H2O", [("minecraft:bone_meal", 1), ("hydrochloric_acid", 10)],
        [("phosphate", 3), ("ptmaterials:calcium_tiny_dust", 5)], None, 0, 60, "What an osteoclast does under its ruffled border.")
    bio("c_phosphate", "Phosphorus oxidation", "4 P + 5 O2 + 6 H2O -> 4 H3PO4", [("ptmaterials:phosphorus_dust", 4)], [("phosphate", 4)], None, 0, 100, "Not biological: a route for elemental phosphorus.", aerated=True)
    bio("c_salt", "Salt from the elements", "2 Na + Cl2 -> 2 NaCl", [("ptmaterials:sodium_dust", 2), ("ptmaterials:chlorine_gas_bucket", 1)], [("salt", 2)], None, 0, 60, "Not biological: a route for elemental sodium and chlorine.")
    bio("c_iron_recycling", "Hemoglobin recycling", "hemoglobin + O2 -> 4 globin + 4 Fe + 4 biliverdin + 4 CO", [("hemoglobin", 1)], [("protein", 4), ("minecraft:iron_nugget", 4)], "macrophage", 0, 160,
        "Heme oxygenase in macrophages returns the iron of old red cells.", schematic=True, aerated=True)
    # --- liver
    bio("d_cori_cycle", "Gluconeogenesis (Cori cycle)", "2 C3H6O3 -> C6H12O6", [("lactate", 2)], [("glucose", 1)], "hepatocyte", -6, 100, "The liver pays six ATP to turn muscle lactate back into glucose.")
    bio("d_deamination", "Amino acid oxidation", "2 C3H7NO2 + 6 O2 -> 6 CO2 + 4 H2O + 2 NH3", [("amino_acid", 2)], [("ammonia", 2), ("carbon_dioxide", 1)], "hepatocyte", 30, 100, "Burning protein leaves ammonia.", aerated=True)
    bio("d_urea_cycle", "Urea cycle", "2 NH3 + CO2 -> CH4N2O + H2O", [("ammonia", 2)], [("urea", 1)], "hepatocyte", -4, 100, "CO2 comes from bicarbonate in the medium.")
    # --- synthesis
    bio("e_translation", "Translation", "4 C3H7NO2 -> C12H22N4O5 + 3 H2O", [("amino_acid", 4)], [("protein", 1)], "rough_er", -16, 80, "Ribosomes spend about four ATP per amino acid.")
    bio("e_phospholipid", "Phospholipid synthesis", "C3H8O3 + 2 C16H32O2 + H3PO4 -> C35H69O8P + 3 H2O", [("glycerol", 1), ("fatty_acid", 2), ("phosphate", 1)], [("phospholipid", 1)],
        [yeast, "hepatocyte", "rough_er"], -5, 80, "Phosphatidic acid, the parent of the membrane lipids.")
    bio("e_cellulose", "Cellulose synthesis", "4 C6H12O6 -> C24H42O21 + 3 H2O", [("glucose", 4)], [("cellulose", 1)], "plant_cell", -8, 100)
    bio("e_nucleotide", "Nucleotide synthesis", "glucose + amino acids + phosphate -> nucleotide", [("glucose", 1), ("amino_acid", 2), ("phosphate", 1)], [("nucleotide", 2)], [yeast, "hepatocyte", "stem_cell"], -12, 120,
        "Ribose from glucose, bases from amino acids.", schematic=True)
    bio("e_protoporphyrin", "Porphyrin synthesis", "8 glycine + 8 succinyl-CoA -> protoporphyrin IX", [("amino_acid", 8), ("pyruvate", 4)], [("protoporphyrin", 1)], ["mitochondrion", yeast], -8, 160,
        "Starts and ends in the mitochondrion.", schematic=True)
    bio("e_heme", "Iron insertion (ferrochelatase)", "Fe^2+ + C34H34N4O4 -> C34H32FeN4O4 + 2 H^+", [("minecraft:iron_nugget", 1), ("protoporphyrin", 1)], [("heme", 1)], "mitochondrion", 0, 80,
        "One iron per heme, four per hemoglobin.")
    bio("e_growth_factor", "Growth factor secretion", "protein + S -> folded growth factor", [("protein", 2), (["ptmaterials:sulfur_tiny_dust", "minecraft:gunpowder"], 1)], [("growth_factor", 2)], ["rough_er", "golgi_apparatus"], -8, 100,
        "Three disulfide bonds hold epidermal growth factor in shape.", schematic=True)
    for enzyme, cof, label in (("pepsin", "hydrochloric_acid", "acid cuts pepsinogen into active pepsin"), ("collagenase", "ptmaterials:zinc_tiny_dust", "zinc sits in the active site"),
                               ("nuclease", "ptmaterials:magnesium_tiny_dust", "magnesium holds the DNA backbone"), ("trypsin", "ptmaterials:calcium_tiny_dust", "calcium steadies the fold"),
                               ("amylase", "ptmaterials:calcium_tiny_dust", "calcium steadies the fold")):
        bio(f"f_{enzyme}", f"Express {ITEMS[enzyme].lower()}", f"3 protein + cofactor -> {enzyme}", [("protein", 3), (cof, 1), ("minecraft:glass_bottle", 1)], [(enzyme, 1)],
            ["rough_er", yeast], -24, 120, f"Cofactor: {label}.", schematic=True)
    bio("f_collagenase_culture", "Collagenase from a culture", "3 protein -> collagenase", [("protein", 3), ("minecraft:glass_bottle", 1)], [("collagenase", 1)], "bacterium", -24, 200,
        "Industrial collagenase comes from Clostridium bacteria, which bring their own zinc.", schematic=True)
    bio("f_nuclease_culture", "Nuclease from a culture", "3 protein -> nuclease", [("protein", 3), ("minecraft:glass_bottle", 1)], [("nuclease", 1)], "bacterium", -24, 200, "Bacteria secrete nucleases to feed on stray DNA.", schematic=True)


def advancements():
    def adv(name, icon, parent=None, item=None, frame="task"):
        o = {"display": {"icon": {"item": b(icon)}, "title": {"translate": f"advancement.biomod.{name}"}, "description": {"translate": f"advancement.biomod.{name}.desc"}, "frame": frame},
             "criteria": {"has": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [b(item or icon)]}]}}}}
        if parent:
            o["parent"] = M + parent
        else:
            o["display"]["background"] = "biomod:textures/block/cytoplasm.png"
        w(D / f"advancements/{name}.json", o)
    adv("root", "bioreactor")
    adv("atp", "ethanol", "root")
    adv("microscope", "microscope", "root")
    adv("stem", "stem_cell", "atp", frame="goal")
    adv("hemoglobin", "hemoglobin", "stem", frame="challenge")


# ============================================================ worlds
def state(name, **props):
    o = {"Name": b(name)}
    if props:
        o["Properties"] = props
    return o


def simple(name):
    return {"type": "minecraft:simple_state_provider", "state": state(name)}


def weighted(**k):
    return {"type": "minecraft:weighted_state_provider", "entries": [{"data": state(n.replace("__", ":")), "weight": v} for n, v in k.items()]}


def uni(lo, hi):
    return {"type": "minecraft:uniform", "value": {"min_inclusive": lo, "max_inclusive": hi}}


def noise(name, xz=1.0, y=1.0):
    return {"type": "minecraft:noise", "noise": name, "xz_scale": xz, "y_scale": y}


def op(kind, a, c):
    return {"type": f"minecraft:{kind}", "argument1": a, "argument2": c}


def absd(a):
    return {"type": "minecraft:abs", "argument": a}


def ygrad(y0, y1, v0, v1):
    return {"type": "minecraft:y_clamped_gradient", "from_y": y0, "to_y": y1, "from_value": v0, "to_value": v1}


def noise_settings(final, default, fluid, sea, surface, t, h):
    zero = 0
    return {"aquifers_enabled": False, "ore_veins_enabled": False, "disable_mob_generation": True, "legacy_random_source": False,
            "default_block": state(default), "default_fluid": state(fluid, level="0") if ":" not in fluid else {"Name": fluid}, "sea_level": sea,
            "noise": {"min_y": 0, "height": 192, "size_horizontal": 1, "size_vertical": 1}, "spawn_target": [],
            "noise_router": {"barrier": zero, "fluid_level_floodedness": zero, "fluid_level_spread": zero, "lava": zero, "temperature": t, "vegetation": h,
                             "continents": zero, "erosion": zero, "depth": zero, "ridges": zero, "initial_density_without_jaggedness": zero,
                             "final_density": {"type": "minecraft:interpolated", "argument": final}, "vein_toggle": zero, "vein_ridged": zero, "vein_gap": zero},
            "surface_rule": surface}


def seq(*rules):
    return {"type": "minecraft:sequence", "sequence": list(rules)}


def when(cond, then):
    return {"type": "minecraft:condition", "if_true": cond, "then_run": then}


def put(name):
    return {"type": "minecraft:block", "result_state": state(name)}


def depth(surface, offset):
    return {"type": "minecraft:stone_depth", "offset": offset, "add_surface_depth": False, "secondary_depth_range": 0, "surface_type": surface}


def speckle(n, lo, hi):
    return {"type": "minecraft:noise_threshold", "noise": n, "min_threshold": lo, "max_threshold": hi}


def in_biome(*names, ns=M):
    return {"type": "minecraft:biome", "biome_is": [ns + n for n in names]}


def above(y):
    return {"type": "minecraft:y_above", "anchor": {"absolute": y}, "surface_depth_multiplier": 0, "add_stone_depth": False}


def coat(offset, rule):
    """Applies a rule to floors and ceilings alike, so that tunnels get a lining all round."""
    return seq(when(depth("floor", offset), rule), when(depth("ceiling", offset), rule))


def biome(fog, sky, water, features, carvers=()):
    steps = [[] for _ in range(11)]
    steps[8] = list(features)
    return {"has_precipitation": False, "temperature": 0.8, "downfall": 0, "effects": {"fog_color": fog, "sky_color": sky, "water_color": water, "water_fog_color": water},
            "carvers": {}, "features": steps, "spawners": {}, "spawn_costs": {}}


def climate(biomes, ns=M):
    full = [-2, 2]
    return {"type": "minecraft:multi_noise", "biomes": [{"biome": ns + n, "parameters": {"temperature": t, "humidity": h, "continentalness": full, "erosion": full, "depth": full, "weirdness": full, "offset": 0}} for n, t, h in biomes]}


def dimension_type(light):
    return {"ultrawarm": False, "natural": False, "coordinate_scale": 1, "has_skylight": False, "has_ceiling": True, "ambient_light": light, "piglin_safe": False,
            "bed_works": True, "respawn_anchor_works": False, "has_raids": False, "min_y": 0, "height": 192, "logical_height": 192, "infiniburn": "#minecraft:infiniburn_overworld",
            "effects": "minecraft:the_nether", "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0}


def world(base, ns, name, light, settings, source, preset=True):
    gen = {"type": f"{ns}:{name}", "generator": {"type": "minecraft:noise", "settings": f"{ns}:{name}", "biome_source": source}}
    w(base / f"dimension_type/{name}.json", dimension_type(light))
    w(base / f"worldgen/noise_settings/{name}.json", settings)
    w(base / f"dimension/{name}.json", gen)
    if preset:
        w(base / f"worldgen/world_preset/{name}.json", {"dimensions": {"minecraft:overworld": gen}})


def feature(base, ns, name, type_, config, placement):
    w(base / f"worldgen/configured_feature/{name}.json", {"type": type_, "config": config})
    w(base / f"worldgen/placed_feature/{name}.json", {"feature": f"{ns}:{name}", "placement": placement})


def ellipsoid(shell, filling, radius, height, replaceable="#biomod:tissue_or_open", core=None, core_size=.4, thickness=1):
    o = {"shell": shell, "filling": filling, "radius": radius, "height": height, "shell_thickness": thickness, "replaceable": replaceable}
    if core:
        o |= {"core": core, "core_size": core_size}
    return o


def spots(count, lo, hi, *extra, rarity=None):
    p = [{"type": "minecraft:rarity_filter", "chance": rarity}] if rarity else [{"type": "minecraft:count", "count": count}]
    return [*p, {"type": "minecraft:in_square"}, {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}}, *extra, {"type": "minecraft:biome"}]


FLOOR = [{"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 24, "target_condition": {"type": "minecraft:solid"},
          "allowed_search_condition": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}},
         {"type": "minecraft:random_offset", "xz_spread": 0, "y_spread": 1}]

BODY = {"vessel_bed": (0x6B1A1A, 0x8A2A22), "bone_marrow": (0x7A3A30, 0x8A4A3A), "gut": (0x8A5A40, 0x9A6A4A), "nervous_tissue": (0x3A3A5A, 0x4A4A6A), "skeletal_muscle": (0x7A2020, 0x8A2A2A), "lung": (0xB07A80, 0xC08A90)}
CELL = {"cytoplasm": (0x8FC4C8, 0x9FD4D8), "perinuclear": (0x8A7AB0, 0x9A8AC0), "golgi_region": (0xC8A470, 0xD8B480)}
BIOMES = {**BODY, **CELL}


def worlds():
    for name, (octave, amps) in {"vessel_a": (-6, [1, .4]), "vessel_b": (-6, [1, .4]), "cavity": (-6, [1, .6, .2]), "tissue_a": (-7, [1, .3]), "tissue_b": (-7, [1, .3]),
                                 "speckle": (-2, [1, 1]), "ground": (-6, [1, .6, .3]), "sheets": (-6, [1, .3])}.items():
        w(D / f"worldgen/noise/{name}.json", {"firstOctave": octave, "amplitudes": amps})
    t, h = noise(M + "tissue_a", 1, 0), noise(M + "tissue_b", 1, 0)

    # --- inside a body: solid tissue pierced by vessels and cavities
    vessels = op("add", -.19, op("max", absd(noise(M + "vessel_a", 1, 1.4)), absd(noise(M + "vessel_b", 1, 1.4))))
    cavities = op("add", .34, op("mul", -1, noise(M + "cavity", 1, 1.6)))
    body = op("max", op("min", vessels, cavities), op("max", ygrad(2, 14, 1, -1), ygrad(166, 180, -1, 1)))
    S = M + "speckle"
    body_surface = seq(
        when(in_biome("gut"), seq(coat(0, seq(when(speckle(S, .55, 9), put("gastric_parietal_cell")), put("enterocyte"))), coat(2, put("collagen_matrix")), put("muscle_fiber"))),
        when(in_biome("bone_marrow"), seq(coat(0, seq(when(speckle(S, .35, 9), put("stem_cell")), when(speckle(S, -9, -.3), put("adipocyte")), put("endothelial_cell"))), put("bone_matrix"))),
        when(in_biome("nervous_tissue"), seq(coat(0, put("endothelial_cell")), when(speckle(S, .1, 9), put("neuron")), put("myelin"))),
        when(in_biome("skeletal_muscle"), seq(coat(0, put("endothelial_cell")), when(speckle(S, .75, 9), put("collagen_matrix")), put("muscle_fiber"))),
        when(in_biome("lung"), seq(coat(0, put("endothelial_cell")), put("collagen_matrix"))),
        coat(0, put("endothelial_cell")), coat(3, put("muscle_fiber")), put("collagen_matrix"))
    world(D, "biomod", "body", .55, noise_settings(body, "collagen_matrix", "blood_plasma", 52, body_surface, t, h), climate([
        ("bone_marrow", [-2, -.3], [-2, 0]), ("skeletal_muscle", [-2, -.3], [0, 2]), ("vessel_bed", [-.3, .3], [-.35, .35]),
        ("lung", [-.3, .3], [.35, 2]), ("nervous_tissue", [-.3, .3], [-2, -.35]), ("gut", [.3, 2], [-2, 2])]))
    plasma, air, tissue = "biomod:blood_plasma", "minecraft:air", "#biomod:tissue"
    f = lambda *a: feature(D, "biomod", *a)
    f("red_blood_cells", "biomod:scatter", {"cells": simple("red_blood_cell"), "tries": 40, "spread": 7, "replaceable": plasma}, spots(10, 8, 51))
    f("white_blood_cells", "biomod:scatter", {"cells": weighted(neutrophil=6, helper_t_cell=2, b_cell=1, macrophage=1), "tries": 4, "spread": 7, "replaceable": plasma}, spots(3, 8, 51))
    f("platelets", "biomod:scatter", {"cells": simple("platelet"), "tries": 8, "spread": 7, "replaceable": plasma}, spots(3, 8, 51))
    f("alveoli", "biomod:ellipsoid", ellipsoid(simple("endothelial_cell"), simple("minecraft:air"), uni(4, 7), uni(4, 7), tissue), spots(22, 60, 155))
    f("villi", "biomod:ellipsoid", ellipsoid(simple("enterocyte"), simple("enterocyte"), uni(1, 1), uni(2, 5), air), spots(180, 54, 160, *FLOOR))
    f("gastric_pits", "minecraft:lake", {"fluid": {"type": "minecraft:simple_state_provider", "state": state("gastric_juice", level="0")}, "barrier": simple("collagen_matrix")}, spots(24, 54, 140, *FLOOR))
    f("gut_flora", "biomod:scatter", {"cells": simple("bacterium"), "tries": 1, "spread": 0, "replaceable": air}, spots(60, 54, 160, *FLOOR))
    blood = [M + "red_blood_cells", M + "white_blood_cells", M + "platelets"]
    extra = {"lung": [M + "alveoli"], "gut": [M + "gastric_pits", M + "villi", M + "gut_flora"]}
    for name, (fog, sky) in BODY.items():
        w(D / f"worldgen/biome/{name}.json", biome(fog, sky, 0xD8B45A, blood + extra.get(name, [])))

    # --- inside a cell: a rolling cytoplasm floor, membrane sheets above it, the plasma membrane as the sky
    ground = op("add", ygrad(20, 90, 1.1, -1.6), op("mul", .6, noise(M + "ground", 1, .4)))
    sheets = op("min", op("add", .055, op("mul", -1, absd(noise(M + "sheets", .7, 5)))), op("add", -.05, noise(M + "cavity", 1, 1)))
    window = op("min", ygrad(66, 78, -1, 1), ygrad(140, 152, 1, -1))
    cell = op("max", ground, op("max", op("min", sheets, window), ygrad(160, 170, -1, 1)))
    cell_surface = seq(when(above(156), put("phospholipid_membrane")), when(above(64), seq(when(in_biome("golgi_region"), put("golgi_apparatus")), put("rough_er"))), put("cytoplasm"))
    world(D, "biomod", "cell", .6, noise_settings(cell, "cytoplasm", "cytosol", 44, cell_surface, t, h), climate([
        ("golgi_region", [.35, 2], [-2, 2]), ("cytoplasm", [-.2, .35], [-2, 2]), ("perinuclear", [-2, -.2], [-2, 2])]))
    membrane = simple("phospholipid_membrane")
    f("nucleus", "biomod:ellipsoid", ellipsoid(simple("nuclear_envelope"), weighted(chromatin=3, cytoplasm=1, minecraft__air=5), uni(12, 14), uni(11, 14), core=simple("chromatin"), core_size=.35), spots(1, 70, 110, rarity=7))
    f("mitochondria", "biomod:ellipsoid", ellipsoid(membrane, simple("minecraft:air"), uni(3, 7), uni(2, 4), core=simple("mitochondrion"), core_size=.72), spots(3, 52, 140))
    f("lysosomes", "biomod:ellipsoid", ellipsoid(membrane, simple("lysosome"), uni(2, 3), uni(2, 3)), spots(2, 52, 140))
    f("vesicles", "biomod:ellipsoid", ellipsoid(membrane, simple("cytosol"), uni(1, 3), uni(1, 3), "minecraft:air"), spots(5, 60, 140))
    common = [M + "mitochondria", M + "lysosomes"]
    for name, more in (("cytoplasm", []), ("perinuclear", [M + "nucleus"]), ("golgi_region", [M + "vesicles"])):
        fog, sky = CELL[name]
        w(D / f"worldgen/biome/{name}.json", biome(fog, sky, 0x8FD6DC, more + common))


# ============================================================ the guide's worked example: a datapack without any code
def leaf_example():
    base = ROOT / "examples/leaf-world"
    if base.exists():
        shutil.rmtree(base)
    d = base / "data/leafworld"
    w(base / "pack.mcmeta", {"pack": {"pack_format": 15, "description": "Leaf World: an example Biomod datapack"}})
    w(d / "worldgen/noise/veins.json", {"firstOctave": -6, "amplitudes": [1, 0.4]})
    w(d / "worldgen/noise/airspace.json", {"firstOctave": -4, "amplitudes": [1, 0.5]})
    # Solid block of cell wall; air spaces only in the spongy lower half, where CO2 circulates.
    spongy = op("add", .25, op("mul", -1, noise("leafworld:airspace", 1, 1)))
    final = op("max", op("max", ygrad(4, 14, 1, -1), ygrad(150, 160, -1, 1)), op("max", spongy, ygrad(70, 84, -1, 1)))
    world(d, "leafworld", "leaf", .7, noise_settings(final, "cellulose_wall", "minecraft:water", 0, seq(put("cellulose_wall")), 0, 0),
          {"type": "minecraft:fixed", "biome": "leafworld:mesophyll"})
    leaf = lambda *a: feature(d, "leafworld", *a)
    chloro = weighted(chloroplast=5, cytoplasm=2, mitochondrion=1)
    leaf("palisade_cells", "biomod:ellipsoid", ellipsoid(chloro, simple("minecraft:air"), uni(4, 5), uni(12, 16), "#biomod:tissue"), spots(9, 88, 138))
    leaf("spongy_cells", "biomod:ellipsoid", ellipsoid(simple("plant_cell"), simple("minecraft:air"), uni(4, 7), uni(4, 7), "#biomod:tissue_or_open", simple("chromatin"), .3), spots(5, 18, 72))
    w(d / "worldgen/biome/mesophyll.json", biome(0x9FCF6A, 0xB8E07A, 0x8FD6DC, ["leafworld:palisade_cells", "leafworld:spongy_cells"]))
    # The recipe shown in docs/MAKE_YOUR_OWN_WORLD.md, loaded by the game tests so that the guide stays correct.
    w(d / "recipes/lactose.json", {"type": "biomod:bioreaction", "title": "Milk sugar digestion", "equation": "C12H22O11 + H2O -> 2 C6H12O6",
                                   "ingredients": [{"item": "minecraft:milk_bucket", "count": 1}], "catalyst": {"item": "biomod:enterocyte"}, "atp": 0, "ticks": 80,
                                   "results": [{"item": "biomod:glucose", "count": 2}], "note": "Lactase gives glucose and galactose; both count as glucose here."})
    w(base / "data/minecraft/tags/worldgen/world_preset/normal.json", {"replace": False, "values": ["leafworld:leaf"]})
    w(base / "data/biomod/tags/worldgen/biome/microscopic.json", {"replace": False, "values": ["leafworld:mesophyll"]})


if __name__ == "__main__":
    for folder in (A / "models", A / "blockstates", D, RES / "data/minecraft"):
        if folder.exists():
            shutil.rmtree(folder)
    block_assets()
    lang()
    loot()
    tags()
    cellular()
    recipes()
    advancements()
    worlds()
    leaf_example()
    print(len(list(RES.rglob("*.json"))), "json files")
