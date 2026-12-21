# Survival research — MarsModTerra 1.1.0

Every implemented matter family now has a Survival route. Ordinary samples and
fixtures come from a craftable **Research Fabricator**; short-lived beams are
delivered to existing prepared machines. High-pressure ice stays confined while
you recover a paper measurement record. The recipes do not claim that hypothetical
matter or stellar containment has been demonstrated in real laboratories.

## Start without cheats

Begin in a normal Overworld Survival world for food, wood, iron, copper, glass,
redstone and Nether progression. Mars remains intentionally lifeless: it does
not grow trees or provide ordinary starting food. If you choose the Mars world
preset, bring your server's intended starting supplies.

Craft a water pressure chamber first, then the research fabricator:

    Iron ingot | Copper block    | Iron ingot
    Redstone block | Pressure chamber | Redstone block
    Iron ingot | Glass           | Iron ingot

Four empty specimen vials are crafted from four glass panes and one copper ingot
(pattern: pane/empty/pane; pane/empty/pane; empty/copper/empty).

An **accelerator core** is needed only for beam programs:

    Diamond     | Netherite scrap | Diamond
    Ender pearl | Lodestone       | Ender pearl
    Copper ingot | Netherite scrap | Copper ingot

The core is reusable and remains installed. Normal isotope/fixture refining does
not require it. The existing isotope analyzer also has a Survival crafting recipe.

## Use the fabricator

![Research fabricator menu in the running game](images/tutorial/12-survival-fabricator.png)

1. Place it and right-click with redstone dust (**20000 FE**) or redstone blocks
   (**180000 FE**). It also accepts Forge Energy, with 5 million FE capacity.
2. Open it empty-handed. Use **< / >** to select a program. Hover over the program
   information for required ingredients and notes.
3. Put the listed ingredients in the six left feed slots. Put the accelerator
   core in the upper-right core slot when required.
4. Click **Seal / vent** to seal the apparatus, then **Start**.
5. The complete FE cost and finite feed are consumed once at the start. The work
   counter advances while loaded. Take the right-hand output and any empty bucket
   in the return slot.
6. Clear the output before starting another batch. **Abort**, venting during a
   job, or breaking the machine loses the spent feed/energy rather than refunding
   it into a duplication loop. Unloading pauses unfinished work.

The menu is server-authoritative. Selection/core removal is locked during a job.
Stored capsules and radioactive output cells retain their absolute clocks:
reloading does not renew their support or age.

## Refining and preparation programs

| Program | Required feed | FE | Loaded work time | Delivery |
| --- | --- | ---: | ---: | --- |
| Protium sampling | Vial + water bucket | 20,000 | 5 s | Output slot |
| Deuterium enrichment | Vial + water bucket + 2 coal/charcoal | 80,000 | 8 s | Output slot |
| Rock-gas helium assay | Vial + 8 granite + blaze powder | 80,000 | 8 s | Output slot |
| Helium-3 separation | Vial + helium mixture | 120,000 | 9 s | Output slot |
| Helium-4 separation | Vial + helium mixture | 40,000 | 6 s | Output slot |
| Carbon-12 separation | Vial + 2 coal/charcoal | 20,000 | 5 s | Output slot |
| Modern-carbon tracer assay | Vial + 4 charcoal | 100,000 | 9 s | Output slot |
| Uranium-235 trace enrichment | Vial + 16 granite + copper ingot | 200,000 | 12 s | Output slot |
| Uranium-238 trace assay | Vial + 8 granite | 60,000 | 8 s | Output slot |
| Rubidium-87 trap preparation | Vial + 16 granite + copper ingot | 100,000 | 10 s | Output slot |
| Lead loop fabrication | Vial + 16 granite + 2 copper ingots | 100,000 | 10 s | Output slot |
| Niobium loop fabrication | Vial + 32 granite + 2 copper ingots | 150,000 | 12 s | Output slot |
| Dark-matter detector calibration | Vial + echo shard + compass + paper | 250,000 | 12 s | Output slot |

A vial is consumed for each batch. Water buckets return empty buckets. The
ordinary buffered fraction of a consumed bulk feed is discarded, not copied
into multiple full-size output cells.

The rock-gas assay produces the existing finite helium mixture. Use the isotope
analyzer with the mixture offhand and shift-use to recover **both** helium isotope
fractions. The separate fabricator programs recover just the selected fraction
and discard the other; they are less material-efficient.

Charcoal, rather than ancient coal, is required for the carbon-14 assay. This
uses an assumed modern-carbon trace profile. Granite trace-metal/helium
availability and recovery yields are explicit geological gameplay assumptions,
not precise measurements of every real or Martian granite.

## Beam and extreme-condition programs

| Program | Required feed | FE | Loaded work time | Delivery |
| --- | --- | ---: | ---: | --- |
| D-D tritium branch | Vial + TWO deuterium cells (>=1000 atoms each) | 500,000 | 12 s | Output slot |
| Nuclear preparation credit | Vial + C-12 cell (>=834 atoms) + echo shard + netherite scrap | 2,000,000 | 30 s | Output slot |
| Pair production: positron | Vial + protium cell (>=1000 atoms) | 250,000 | 15 s | Output slot |
| Pair production: antiproton | Vial + protium cell (>=1000 atoms) | 1,000,000 | 15 s | Output slot |
| Antihydrogen transfer capsule | Vial + protium cell (>=1000 atoms) + blue ice | 1,500,000 | 15 s | Output slot |
| Antihydrogen transfer capsule | Vial + protium cell (>=1000 atoms) + blue ice | 1,500,000 | 15 s | Output slot |
| Particle beam: muon | Vial + protium cell (>=1000 atoms) | 500,000 | 12 s | Adjacent spectrometer |
| Particle beam: antimuon | Vial + protium cell (>=1000 atoms) | 500,000 | 12 s | Adjacent spectrometer |
| Contained strange matter | Vial + C-12 cell (>=84 atoms) + ender pearl | 1,000,000 | 15 s | Adjacent quark chamber |
| Contained strangelet | Vial + C-12 cell (>=84 atoms) + ender pearl | 1,000,000 | 15 s | Adjacent quark chamber |
| Contained quark gluon plasma | Vial + C-12 cell (>=84 atoms) + ender pearl | 2,000,000 | 15 s | Adjacent quark chamber |

### Timed receiver delivery

Place the matching receiver directly beside, above or below the fabricator.
Power and prepare it before the batch finishes:

- **Muon or antimuon:** a powered muon spectrometer. Iron selects free-beam mode.
  Prepare a negative-muon target with a protium cell or water bucket to form
  muonic hydrogen or the experimental muonic-water state.
- **Strange matter/strangelet:** quark containment chamber, charged and prepared
  with iron.
- **Quark-gluon plasma:** the same chamber, charged and prepared with blaze powder.

If the receiver is missing, full or unsupported, the producer waits at completion
without creating a decaying particle sample. Production commits once when a
receiver accepts the charge. The fabricator's output is a **zero-charge receipt**;
the active sample belongs to the receiver. Extract the finite sample/outcome from
that machine. QGP is a short time-expanded pulse, not a permanently stored fluid.

Antiparticles instead leave in supported transfer capsules. Their lifetime starts
when production finishes, including while left in the output slot. Pick them up
and insert them into an already prepared antimatter trap. Neutral antihydrogen
requires the blue-ice preparation preset.

### Quantum and dense matter

The produced He-3/He-4 cells, Rb-87 reference, lead loop and niobium loop work in
the existing quantum bench. They leave production as ordinary samples/fixtures:
cooling, trapping and field conditions are still required.

Protium and C-12 cells feed the stellar chamber's metallic-hydrogen and
electron-degenerate experiments. A **nuclear preparation card** is funded by
consumed C-12 feed and beam work. It is a preparation credit, not portable
neutron-star matter. Select neutron-rich mode in an empty stellar chamber,
charge it, run the diamond preset, then insert the card. Venting yields the
finite nuclear outcome record and cannot regenerate the card.

Dark-matter cards are Survival calibration controls and are consumed on use.
They initialize the existing bounded, invisible **SPECULATIVE candidate model**;
they do not assert that real dark matter has been synthesized or identified.

## Ice phases and measurement records

The water chamber and every implemented ice protocol work in Survival. Load a
water bucket, then use redstone to cycle II, III, IX, V, VI, VII, VIII, XI, Ic,
amorphous and superionic preparations. Ordinary water/Ih, vapor and unsupported
state reports are available at the corresponding controlled conditions.

Right-click a loaded chamber with **paper** to obtain the current phase's item
as a named **Phase Measurement Record**, with recorded K and Pa. Put that record
offhand and use the isotope analyzer to read it. A report cannot be loaded as
new water. The one-kilogram reference charge stays contained; normal extraction
decompresses it. This obtains the high-pressure item records without inventing
permanent ambient-pressure Ice II/III blocks.

CO2 ice can be harvested from Mars with its new block loot table and placed
again. Its sunrise sublimation remains unchanged.

## Coverage of all expansion items

| Matter/items | Survival acquisition and use |
| --- | --- |
| All water/ice phase reference items | Controlled chamber states plus paper records; ordinary sample recovery after decompression |
| Nine isotope cells and helium mixture | Fabricator assays/separation; mixture also partitions with the existing analyzer |
| Positron, antiproton, antihydrogen capsules and contained antimatter sample | Paid pair-production programs, then supported transfer/trap use |
| Dark-matter calibration card | Fabricator control production; consumed Survival use near a detector |
| Strange matter, strangelet and QGP cells | Direct paid production into prepared quark chamber; recover supported samples or finite residue |
| Muon and antimuon cells | Direct paid production into spectrometer; extract active ensembles/outcome records |
| Muonic-atom and muonic-water cells | Negative beam delivered into the spectrometer's prepared host |
| Rb-87, lead and niobium references | Fabricator refining/fixture programs, then quantum bench preparation |
| Nuclear preparation card | Paid finite C-12/beam program, then armed stellar chamber |
| Hadronic and nuclear outcome records | Safe relaxation/extraction from their existing chambers |
| Metallic hydrogen / electron-degenerate states | Existing stellar chamber using produced protium/C-12 cells |
| CO2 ice | Natural Mars generation, harvesting and replacement |

No spent record or receipt is accepted as a fresh particle/feed charge.

## Physics, energy and approximation ledger

The fabricator's declared energy calibration is **1 FE = 10^-9 J** for its own
production ledger only. It does not redefine older machines' gameplay FE or
physical material constants. Output receipts store spent FE, calibrated input
joules and the minimum creation budget.

Antiparticle production funds at least **both** pair rest masses, 2 N m c²;
the ordinary counterpart is assigned to an unrecoverable beam dump. Muon beams
likewise fund opposite-charge pair production. No energy is exported or harvested.
The hot, sealed beam apparatus is a fixed local confinement approximation, not
an easy real tabletop accelerator.

The tritium branch represents D + D → T + proton under confined hot beam-target
conditions; the proton/reaction energy is dumped. It does not create tritium by
chemical separation or provide net-positive fusion energy. Nuclear preparation
uses a finite baryon budget and funded hypothetical neutronization/containment.
Full accelerator efficiencies, nuclear reaction cross-sections, mineral
chemistry, neutron transport and stellar equations of state are not simulated.

Strange-matter and dark-matter candidate evidence labels remain **SPECULATIVE**.
The chosen stellar nuclear profile remains **THEORETICALLY_SUPPORTED**, with
**SPECULATIVE** preparation/containment. Unknown properties remain unknown.

Useful background: [IAEA fusion data](https://www-nds.iaea.org/publications/indc/indc-ccp-0326.pdf),
[USGS uranium in granitic minerals](https://pubs.usgs.gov/sir/2017/5118/sir20175118_element.php?el=92),
and [NIDC rubidium isotope abundance](https://www.isotopes.gov/products/rubidium).
These support physical context, not the chosen Minecraft feed yields or FE costs.

## Validation

Automated Survival GameTests cover catalog completeness, every program's paid
feed and output, all formerly gated item families, atomic budgets, core/field
gates, real server progress, direct receiver delivery, host binding, report
non-duplication, capsule expiry, calibration consumption, save/reload/abort,
inventory validation, recipes, menu energy synchronization and resources.
Actual validation: the build and all **43 required Forge GameTests passed**,
including eight Survival research tests. The dedicated tutorial client opened
the real research menu, captured its screenshot, and exited successfully.
The release jar excludes all tutorial helper classes. Detailed real-world
accelerator/stellar engineering remains abstracted as documented above.
