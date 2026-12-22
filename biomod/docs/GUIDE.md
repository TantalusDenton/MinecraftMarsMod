# Biomod player guide

All pictures were taken in the game by an automated camera. The dark caption box belongs to that camera, not to the mod.

1. [Install](#install)
2. [First hour in Survival](#first-hour-in-survival)
3. [How a cell works](#how-a-cell-works)
4. [The cells](#the-cells)
5. [Mining with enzymes](#mining-with-enzymes)
6. [Crafting with the bioreactor](#crafting-with-the-bioreactor)
7. [Building with living blocks](#building-with-living-blocks)
8. [The immune response](#the-immune-response)
9. [Visiting a body and a cell](#visiting-a-body-and-a-cell)
10. [Settings](#settings)

## Install

1. Install Minecraft 1.20.1 with Forge 47.4.10 and Java 17.
2. Put `biomod-1.0.0.jar` and Elementarium `ptmaterials-1.0.1.jar` in the `mods` folder. Other Elementarium versions are refused.
3. Start the game and check that both are in the Mods list.

Everything is in the **Biomod** Creative tab. In Survival, start from vanilla items as below.

## First hour in Survival

Elementarium adds no ores, so the elements you need come out of cells and bones.

1. **Bioreactor**: `IGI / GCG / IRI` with iron ingots (I), glass (G), a cauldron (C) and redstone (R).
2. **Yeast**: wheat + sugar + water bucket. Put it in the reactor's catalyst slot.
3. **Glucose**: run *Sucrose inversion* on sugar, with yeast as catalyst.
4. **ATP**: run *Aerobic respiration* on glucose with an air block beside the reactor. The reactor stores the ATP for reactions that cost energy.
5. **First enzymes**: amylase (2 wheat seeds + glass bottle). With salt (4 dried kelp): trypsin (beef), lipase (porkchop), cellulase (mushroom), lysozyme (egg), each with a glass bottle.
6. **Phosphate and calcium**: ferment glucose to lactic acid, then dissolve bone meal in it.
7. **Membranes**: digest fat to glycerol and fatty acid, join them with phosphate into phospholipid, and craft 6 phospholipid into 4 membrane blocks.
8. **Nucleotides**: glucose + 2 amino acids (from digested protein) + phosphate, with yeast as catalyst. They make chromatin.
9. **Stem cell**: `MCM / ONO / MCM` with membrane (M), cytoplasm (C), mitochondria (O) and chromatin (N). It gives 4, and every other body cell starts from one.

![The bioreactor running aerobic respiration](images/05-bioreactor.png)

## How a cell works

Once a second a living cell:

1. exchanges gases, water, salt and glucose with the air or plasma touching it,
2. shares small molecules with neighbouring cells, down the concentration gradient,
3. runs its own reactions,
4. pays 1 ATP to stay alive.

Right-click a cell with the **metabolic probe** to read its ATP, its molecules and its reactions. A comparator beside a cell reads its ATP as a signal from 0 to 15.

Right-click with a molecule item to feed the cell. A water bucket gives water, and an Elementarium oxygen bucket gives oxygen.

| Process | Equation | ATP |
| --- | --- | --- |
| Aerobic respiration | C₆H₁₂O₆ + 6 O₂ → 6 CO₂ + 6 H₂O | +30 |
| Lactic fermentation | C₆H₁₂O₆ → 2 C₃H₆O₃ | +2 |
| Alcoholic fermentation (yeast) | C₆H₁₂O₆ → 2 C₂H₆O + 2 CO₂ | +2 |
| Beta oxidation of palmitate | C₁₆H₃₂O₂ + 23 O₂ → 16 CO₂ + 16 H₂O | +106 |
| Photosynthesis (light 9 or more) | 6 CO₂ + 6 H₂O → C₆H₁₂O₆ + 6 O₂ | 0 |
| Urea cycle | 2 NH₃ + CO₂ → CH₄N₂O + H₂O | −4 |

A muscle fibre beside a red cell respires with the oxygen it receives:

![A muscle fibre respiring beside a red cell](images/03-respiration.png)

Lit leaf cells turn carbon dioxide and water into glucose and oxygen:

![A wall of leaf cells between sea lanterns](images/04-photosynthesis.png)

Cells made by world generation are dormant, so that large worlds stay fast. Touching one with a probe, pipette or feed wakes it. Bacteria also wake immune cells near them.

## The cells

![All living cell types](images/01-cells.png)

| Cell | What it does |
| --- | --- |
| Red blood cell | Binds oxygen on the real hemoglobin curve; bright when loaded, dark when empty. It has no mitochondria, so it lives on fermentation. |
| Neutrophil, macrophage | Hunt and engulf bacteria |
| Helper T cell, B cell | Adaptive immunity |
| Platelet | Seals leaks when given calcium |
| Endothelial cell | Lines vessels |
| Enterocyte | Digests starch, protein and fat |
| Gastric parietal cell | Makes stomach acid from salt, CO₂ and water, and releases gastric juice |
| Hepatocyte | Glycogen store, urea cycle, turns lactic acid back into glucose |
| Muscle fiber | Contracts on a redstone signal while it has ATP |
| Neuron | Passes a redstone signal on as a spike |
| Adipocyte | Stores fat and releases it when fuel runs low |
| Stem cell | Divides, and its daughter takes on the tissue it touches |
| Leaf mesophyll cell | Photosynthesis |
| Yeast | Respires in air, ferments without it |
| Bacterium | Multiplies by itself |
| Mitochondrion, chloroplast, lysosome | Organelles; also catalysts and crafting parts |

![Organelles and structural blocks](images/02-organelles.png)

Gut cells break food down into molecules that their neighbours can use:

![Villi made of gut cells](images/07-digestion.png)

A neuron fires, rests briefly, then can fire again. Each spike costs 1 ATP and each contraction 2 ATP. When the ATP runs out the muscle stops.

![A signal running along neurons into a muscle fibre](images/10-nerve-muscle.png)

## Mining with enzymes

Each enzyme digests only its own target, and the drops are the molecules that target is made of.

| Tool | Works on | Example drops |
| --- | --- | --- |
| Trypsin | Animal cells | The **whole cell**, freed from its anchors |
| Pepsin | Animal cells, collagen | Hemoglobin from red cells, iron from macrophages, protein |
| Lipase | Membranes, myelin, fat cells, organelles | Fatty acid, phosphate, magnesium from chloroplasts, copper from mitochondria |
| Collagenase | Collagen | Protein |
| Nuclease | Chromatin | Nucleotides |
| Cellulase | Leaf cells, yeast, cell walls | Cellulose, starch |
| Lysozyme | Bacteria | Nucleotide |
| Acid applicator | Bone | 5 calcium and 3 phosphate, the ratio in bone mineral |

- **Temperature** matters: speed doubles for every 10 °C up to 42 °C, then the enzyme unfolds. Outside a microscopic world, warm biomes are faster than cold ones, and the Nether ruins enzymes.
- **Acid** matters: pepsin is six times faster next to gastric juice. The others almost stop there.
- The acid applicator is not a protein, so neither rule applies to it.
- The **micropipette** lifts any Biomod block out intact. Right-click a cell with it to draw off a product the cell has made.

## Crafting with the bioreactor

Choose one of 35 reactions with the arrows, put the ingredients in *Feed* and the enzyme, cell or organelle in *Catalyst*, and press **Run / stop**. The catalyst is not used up. If the reaction cannot run, the status line says what is missing: feed, catalyst, ATP, light, air or output space.

Making hemoglobin shows the whole chain, and why blood needs iron:

1. *Porphyrin synthesis*: amino acids + pyruvate → protoporphyrin.
2. *Iron insertion*: 1 iron nugget + 1 protoporphyrin → 1 heme.
3. Crafting table: 4 heme + 4 protein → 1 hemoglobin.
4. Stem cell + hemoglobin → 4 red blood cells.

![Inserting iron into heme](images/06-hemoglobin.png)

Other cells are a stem cell plus the part that marks the mature cell. For example, two lysosomes make neutrophils, rough ER makes a B cell, and myelin with salt makes a neuron. The recipe book lists them all.

## Building with living blocks

**Growth by mitosis.** Right-click a face of a cell with **growth factor** and the cell divides in that direction. It needs 20 ATP, 4 glucose, 4 amino acids and free space on that side. The daughters share the contents. Mature red cells, neurons, muscle, neutrophils, macrophages, platelets, fat and parietal cells refuse, as they do in the body.

**Stem cells** copy the tissue their daughter touches. Beside bone matrix they make red cells, like bone marrow.

![Tissue grown by mitosis, and a stem cell on bone](images/11-mitosis.png)

**Clotting.** Right-click a platelet with calcium dust. It turns to fibrin and seals up to nine plasma blocks close by. Use it to plug a leaking vessel.

For complete builds, see [Make your own microscopic world](MAKE_YOUR_OWN_WORLD.md).

## The immune response

1. Bacteria divide while they have food, ATP and a surface to grow on. A line stops after five generations by default.
2. Their peptides wake resting immune cells within 8 blocks.
3. Neutrophils and macrophages crawl to them by the shortest open route and engulf them, spending ATP and oxygen. A neutrophil dies after ten.

![Neutrophils reaching a bacterial colony](images/08-infection.png)

4. A macrophage that has eaten shows antigen. A helper T cell within 8 blocks answers it.
5. After about 10 seconds with that help, a B cell becomes a plasma cell and coats bacteria with antibodies. Coated bacteria are always caught, bare ones only about one time in three.
6. The B cell then becomes a memory cell. Next time it needs only about 2 seconds.

![Antibodies on bacteria](images/09-antibodies.png)

Keep a wall between bacteria and anything they should not spread across, or use lysozyme.

## Visiting a body and a cell

- **New world**: on the Create World screen choose the world type *Inside a Body* or *Inside a Cell*.
- **Survival**: craft a microscope (`_G_ / CI_ / III`: glass pane, copper ingot, iron ingots) and right-click it with a sample. An animal cell takes you into the body. A stem cell, microbe, leaf cell, organelle or cytoplasm takes you into the cell. Bring a second microscope: using one inside takes you home.
- **Commands** (operator): `/biomod body`, `/biomod cell`, `/biomod home`.

The body has six regions: vessel bed, bone marrow, gut, nervous tissue, skeletal muscle and lung. Lung can be a long way from the start; from inside the body, `/locate biome biomod:lung` finds it.

| | |
| --- | --- |
| ![Below the plasma line](images/21-plasma.png) Plasma | ![Lung](images/15-body-lung.png) Lung |
| ![Gut](images/16-body-gut.png) Gut | ![Marrow](images/17-body-marrow.png) Bone marrow |

The cell has three: cytoplasm, the region around the nucleus, and the Golgi region.

![A nucleus among mitochondria and lysosomes](images/19-cell-nucleus.png)

![Mitochondria above the cytoplasm](images/18-cell-world.png)

Vanilla mobs do not spawn in these places.

## Settings

In Biomod's config file:

- `bacterialGenerations` (default 5, 0 to 12): how far one bacterium can spread. 0 stops it.
- `starvationKillsCells` (default false): cells without ATP for a minute die. Off, so that buildings last.
