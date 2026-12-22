# Make your own microscopic world

There are two ways. Build by hand if you want one cell or organ. Write a datapack if you want an endless world that generates itself. Neither needs Java.

- [Pick a scale first](#pick-a-scale-first)
- [Part 1: build by hand](#part-1-build-by-hand)
- [Part 2: a whole world as a datapack](#part-2-a-whole-world-as-a-datapack)
- [Part 3: turn it into another organism](#part-3-turn-it-into-another-organism)
- [Part 4: add your own reaction](#part-4-add-your-own-reaction)
- [Problems](#problems)

## Pick a scale first

Decide what one block stands for, and keep to it.

| Scale | One block is | Good for | Main blocks |
| --- | --- | --- | --- |
| Organ | one cell, about 10 µm | vessels, gut, bone, leaves | cells, collagen, bone, plasma |
| Cell | a piece of a cell, about 0.5 µm | nucleus, organelles | membrane, cytoplasm, ER, chromatin, cytosol |

At organ scale a mitochondrion is too small to see. At cell scale a red cell would be about 15 blocks wide.

## Part 1: build by hand

Use a Creative superflat world, or the open space inside a Biomod world. World type *Inside a Body* gives you ready tissue to carve.

### A blood vessel

![A blood vessel cut open](images/12-vessel-build.png)

Work from the inside out. These radii give the vessel in the picture:

| Radius in blocks | Layer | Why |
| --- | --- | --- |
| 0 to 2 | Blood plasma | carries glucose, salt and waste |
| 2 to 3 | Endothelial cells | the lining, one cell thick |
| 3 to 4 | Muscle fiber | narrows the vessel |
| 4 to 5 | Collagen matrix | stops it bursting |

1. Lay the rings along the length you want.
2. Close both ends. Glass gives you a window.
3. Fill the middle from blood plasma buckets. In Survival, scoop plasma up inside the body.
4. Place red cells **into** the plasma. They keep the fluid around them.
5. For a capillary, use only the endothelium around a channel one block wide. That is where gas exchange happens, so put it beside the tissue it feeds.

### An animal cell

![An animal cell cut in half](images/13-cell-build.png)

1. Make a hollow ball of **phospholipid membrane**, 11 blocks wide here.
2. Fill it with **cytoplasm**, or leave air if you want to walk inside.
3. Place the nucleus off centre: chromatin inside, **nuclear envelope** around it.
4. Wrap **rough ER** against one side of the nucleus.
5. Put a stack of **Golgi** between the ER and the membrane, because proteins travel that way.
6. Scatter mitochondria and a few lysosomes.

For a plant cell, make it a box instead of a ball, put a **cellulose wall** outside the membrane, line the inside with chloroplasts and leave a large space of water in the middle as the vacuole.

### Make it live

- **Supply line**: every working cell should touch air, plasma, or a cell that does. Molecules spread from cell to cell, but slowly.
- **Muscle**: run neurons from a button to the muscle fibre. Feed it, or it stops.
- **Gut**: enterocytes on top, collagen below, a capillary behind. Feed starch to the top.
- **Leaf**: leaf cells with light level 9 or more.
- **Immunity**: a macrophage, a helper T cell and a B cell within 8 blocks of each other, then one bacterium.

Check each with the metabolic probe.

## Part 2: a whole world as a datapack

The example [`examples/leaf-world`](../examples/leaf-world) is a complete world inside a leaf. It is only JSON files. One block is part of a plant cell, and each green room is one cell.

![Inside the leaf world](images/20-leaf-datapack.png)

### Try it

1. Copy the folder `leaf-world` into `saves/<your world>/datapacks`.
2. Close and reopen the world. New dimensions are not picked up by `/reload`.
3. Run these commands. The first position may be inside a wall, so go in spectator mode and look around.

```
/gamemode spectator
/execute in leafworld:leaf run tp @s 0 110 0
```

To make it a **world type** for new worlds instead, add the folder on the Create World screen under *More > Data Packs*, then pick the new world type, shown as `generator.leafworld.leaf`.

### The files

Copy the folder, and replace `leafworld` with your own name in folder names and inside the files.

| File in `data/leafworld/` | Decides |
| --- | --- |
| `dimension_type/leaf.json` | light, height (0 to 192), beds |
| `dimension/leaf.json` | which terrain and biomes the dimension uses |
| `worldgen/noise_settings/leaf.json` | the solid material and its holes |
| `worldgen/noise/*.json` | the random patterns the holes follow |
| `worldgen/biome/mesophyll.json` | fog and sky colour, and the list of features |
| `worldgen/configured_feature/*.json` | what each cell or organelle is made of |
| `worldgen/placed_feature/*.json` | how many, and at what height |
| `worldgen/world_preset/leaf.json` | the entry on the Create World screen |

| File elsewhere in `data/` | Decides |
| --- | --- |
| `minecraft/tags/worldgen/world_preset/normal.json` | shows the preset in the list |
| `biomod/tags/worldgen/biome/microscopic.json` | treats your biome as microscopic: 37 °C for enzymes, no vanilla mobs, and a microscope inside takes you home |

### Step 1: the solid tissue

In `noise_settings/leaf.json`, `default_block` is what everything is made of, here `biomod:cellulose_wall`. `final_density` decides where it is solid: **above 0 is solid, below 0 is open**.

The leaf uses three simple pieces joined with `max`, which means "solid if any piece says so":

- a floor and a ceiling (`y_clamped_gradient`),
- an upper layer that is always solid, from about height 77,
- a lower layer with air spaces cut by the `airspace` noise. The number `0.25` sets how much stays solid. Raise it for fewer holes.

**Tubes instead of holes.** Blood vessels, nerves and gut need tunnels. Take two noises and carve only where both are near zero. Biomod's body does this:

```json
{
  "type": "minecraft:add",
  "argument1": -0.19,
  "argument2": {
    "type": "minecraft:max",
    "argument1": { "type": "minecraft:abs", "argument": { "type": "minecraft:noise", "noise": "biomod:vessel_a", "xz_scale": 1, "y_scale": 1.4 } },
    "argument2": { "type": "minecraft:abs", "argument": { "type": "minecraft:noise", "noise": "biomod:vessel_b", "xz_scale": 1, "y_scale": 1.4 } }
  }
}
```

`-0.19` is the width. Closer to 0 gives thin capillaries, `-0.3` gives arteries.

**Fill them with fluid.** Set `default_fluid` to `biomod:blood_plasma`, `biomod:cytosol` or `minecraft:water`, and `sea_level` to the height it should reach. The body uses 52. The leaf uses 0, so it stays dry.

**Line them with cells.** `surface_rule` replaces the blocks nearest an opening. A `stone_depth` condition with `surface_type` `floor` and another with `ceiling` coat the tunnel floor and roof. Biomod's [`body.json`](../src/main/resources/data/biomod/worldgen/noise_settings/body.json) shows this for each organ.

### Step 2: the cells and organelles

Biomod adds two features for this.

**`biomod:ellipsoid`** makes anything with a skin: cells, nuclei, organelles, alveoli.

| Field | Meaning |
| --- | --- |
| `shell` | block of the skin |
| `shell_thickness` | 1 to 4, default 1 |
| `filling` | block inside; `minecraft:air` for a room |
| `core`, `core_size` | optional centre, such as a nucleus; size is a fraction from 0 to 1, default 0.4 |
| `radius` | half the width, 1 to 15 |
| `height` | half the height, 1 to 24 |
| `replaceable` | blocks it may replace: `#biomod:tissue`, `#biomod:open_space` or `#biomod:tissue_or_open` |

**`biomod:scatter`** drops single cells, such as red cells in plasma.

| Field | Meaning |
| --- | --- |
| `cells` | block, or a weighted mix |
| `tries` | attempts, 1 to 256 |
| `spread` | how far from the centre, 0 to 15 |
| `replaceable` | for blood, `biomod:blood_plasma` |

`shell`, `filling`, `core` and `cells` are vanilla *block state providers*. Use `minecraft:simple_state_provider` for one block and `minecraft:weighted_state_provider` for a mix. The leaf's `palisade_cells.json` mixes chloroplasts, cytoplasm and mitochondria in its shell.

### Step 3: how many and where

In `placed_feature`, `count` is attempts per chunk and `height_range` limits the height. Start low: 5 large cells per chunk is already crowded. Then list the placed feature in the biome's `features`. Biomod uses the ninth list. All biomes must list shared features in the same order, or the world will not load.

### Step 4: colour

In the biome file, `fog_color` and `sky_color` do most of the mood. They are ordinary RGB colours written as decimal numbers: `0x9FCF6A` is `10473322`.

### Several organs in one world

Use `minecraft:multi_noise` as the `biome_source` and give each biome its own range of temperature and humidity. In Biomod's body these are only map coordinates, not climate. Give every biome a wide range, or it will be hard to find. See [`dimension/body.json`](../src/main/resources/data/biomod/dimension/body.json).

## Part 3: turn it into another organism

Start from the leaf world or from Biomod's body files, and change these. They are starting points, not tested worlds.

| World | Solid block | Openings and fluid | Features |
| --- | --- | --- | --- |
| Bone | `bone_matrix` | thin tubes, `blood_plasma` | scattered stem and fat cells |
| Stomach | `gastric_parietal_cell` over `collagen_matrix` | large caves, `gastric_juice` | villi are absent here; add mucus-like pits |
| Yeast colony | `cytoplasm` | gaps with `minecraft:water` | ellipsoids with a `cellulose_wall` shell and `yeast_cell` inside |
| Infected wound | `collagen_matrix` | wide vessels, `blood_plasma` | scatter `bacterium`, `neutrophil`, `macrophage`, `fibrin_clot` |
| Inside a leaf cell | `cytoplasm` | one large space of `minecraft:water` | chloroplast ellipsoids and one nucleus |
| Brain | `myelin` and `neuron` | thin capillaries | ellipsoids of `neuron` |

Cells placed by a world are dormant, so a world full of bacteria does not start growing until something touches it.

## Part 4: add your own reaction

A datapack can add bioreactor reactions. This one is in the example pack as `data/leafworld/recipes/lactose.json`. After adding your own, run `/reload`:

```json
{
  "type": "biomod:bioreaction",
  "title": "Milk sugar digestion",
  "equation": "C12H22O11 + H2O -> 2 C6H12O6",
  "ingredients": [ { "item": "minecraft:milk_bucket", "count": 1 } ],
  "catalyst": { "item": "biomod:enterocyte" },
  "atp": 0,
  "ticks": 80,
  "results": [ { "item": "biomod:glucose", "count": 2 } ],
  "note": "Lactase gives glucose and galactose; both count as glucose here."
}
```

- `atp` is positive if the reaction gives energy and negative if it costs energy.
- `"aerated": true` needs an air block beside the reactor. `"light": true` needs light level 9.
- `"schematic": true` marks an equation that is a summary and not balanced atom by atom.
- Elementarium items are named `ptmaterials:<element>_<form>`, such as `ptmaterials:magnesium_tiny_dust`. Iron, gold and copper use the vanilla items.

The reactions **inside** living cells are part of the mod and cannot be changed by a datapack.

## Problems

| What you see | Likely cause |
| --- | --- |
| The world refuses to load | A JSON error. `logs/latest.log` names the file. |
| The dimension does not exist | The world was not closed and reopened after adding the pack. |
| Everything is solid | `final_density` never goes below 0. Lower the constant. |
| Everything is empty | The opposite: raise it. |
| Features are missing | `replaceable` does not match the blocks there, or the feature is not in the biome's list. |
| Zombies in the bloodstream | Your biome is not in the `biomod:microscopic` tag. |
| Changes do not show | Old chunks keep their old shape. Travel to new ones or make a new world. |
