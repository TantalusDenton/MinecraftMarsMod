# MarsModTerra: player tutorial

This guide covers the Mars world and every currently implemented matter family.
Version 1.1.0 includes **Survival production for every implemented matter family**.
Start with the [Survival production guide](SURVIVAL.md): craft the research
fabricator, supply finite feed and FE, and connect prepared receivers for timed beams.
No cheats are required. The `/give` commands below are optional Creative/debug
shortcuts, not the Survival acquisition route.

You need Minecraft Java **1.20.1**, **Forge 47.4.10**, MarsModTerra, and
**Elementarium 1.0.1**. Use the compatible Elementarium
[file 8434005](https://www.curseforge.com/minecraft/mc-mods/elementarium/files/8434005).
Put both mod jars in the Forge instance's `mods` directory. This is a Forge
addon, not a KubeJS script pack.

From a source checkout, select Java 17 and start both mods with:

```powershell
.\gradlew.bat runClient
```

On Linux/macOS, use `./gradlew runClient`. Gradle supplies the Elementarium dependency.

The pictures below are **actual Minecraft framebuffer screenshots** from an
isolated creative tutorial world. An optional development-only overlay makes
sampled instrument readouts readable in the pictures. That overlay is not a
shipped machine screen: during ordinary play, right-clicking shows the same
instrument readouts in Minecraft chat. Press **T** to read long messages.
No desktop, debug/F3 screen, private save or computer information is pictured.

## 1. Explore Mars and set up your lab

Create a new world and select **Mars — Lifeless Red Planet**, or type `/mars`
to visit the separate Mars dimension. Explore the icy plains, deserts, canyons,
mountains, impact craters and cold basins. Caverns remain underground; natural
terrain has no plants, animals, dirt/grass or water.

Place `marsmodterra:co2_ice` under open sky. At sunrise (around
`/time set 0`), exposed blocks eventually disappear with light smoke as random
ticks occur. They do not melt into water.

Find the machines and references in the **MarsModTerra** creative tab, or use:

```mcfunction
/give @s marsmodterra:pressure_chamber
/give @s marsmodterra:antimatter_trap
/give @s marsmodterra:dark_matter_detector
/give @s marsmodterra:quark_containment_chamber
/give @s marsmodterra:muon_spectrometer
/give @s marsmodterra:quantum_bench
/give @s marsmodterra:stellar_containment_chamber
/give @s minecraft:redstone 64
```

![Seven instruments placed in an actual Mars tutorial world](images/tutorial/01-laboratory.png)

Left to right: pressure chamber, antimatter trap, dark-matter detector, quark
chamber, muon spectrometer, quantum bench and stellar containment chamber.

General controls:

- **Right-click with the required item:** insert a sample or operate a control.
- **Right-click with an empty hand:** read the instrument.
- **Shift-right-click with an empty hand:** extract from most chambers.
- Keep your selected hotbar slot empty when the instructions say empty-handed.
- Sample transfers consume the finite source even in Creative where specified.
  Obtain another creative reference when starting a separate experiment.

Most instruments accept Forge Energy, or redstone dust as a gameplay power source:

| Instrument | FE per redstone dust | Preparation |
| --- | ---: | --- |
| Water pressure chamber | No FE system | Redstone advances its phase presets |
| Antimatter trap | 10000 | Iron for charged particles; blue ice for antihydrogen |
| Dark-matter detector | 2000 | Creative calibration card creates an invisible reference cloud |
| Quark chamber | 20000 | Iron for strange candidates; blaze powder for QGP |
| Muon spectrometer | 2000 | Iron/free beam, protium/hydrogen target, water bucket/water target |
| Quantum bench | 2000 | Snowball cools; glass controls the atom trap |
| Stellar chamber | 20000 | Diamond runs the selected compression preset |

FE costs are gameplay scaling, not measured SI energy conversions.
Comparators read instrument measurements; they do not create electrical energy.

## 2. Metallic hydrogen

This experiment uses an existing **protium** isotope cell. It produces a confined
conducting hydrogen **fluid**, not a permanent metallic-hydrogen ingot.

```mcfunction
/give @s marsmodterra:protium_sample
/give @s minecraft:diamond
```

1. Place the **Stellar Matter Containment Chamber**.
2. Right-click it with the protium cell. It selects metallic-hydrogen mode.
3. Right-click with redstone to add 20000 FE.
4. Right-click with a diamond to run the 2000-FE preset.
5. Read it empty-handed: expect **CONFINED**, about **3000 K**, **150 GPa**,
   and a conductivity reference of **200000 S/m**. A comparator reads 12.

![Confined metallic fluid hydrogen with the chamber's sampled readout](images/tutorial/07-metallic-hydrogen.png)

The machine confines at most one million hydrogen atoms from the cell. The
remaining atoms stay in an ordinary buffer. The volume is microscopic.

Right-click with a **lever** to disable containment, or a **snowball** to vent.
The metallic response stops. Shift-right-click empty-handed to recover the
original ordinary isotope cell once. Heating/decompression never leaves a
magically stable ambient metallic phase.

**Evidence:** metallic fluid hydrogen is experimentally established.
The instrument window and tiny containment fixture are model approximations.
[Detailed physics and limits](DENSE_MATTER.md).

## 3. Electron-degenerate carbon

```mcfunction
/give @s marsmodterra:carbon_12_sample
```

1. Empty the stellar chamber after the hydrogen experiment.
2. Insert the carbon-12 cell; its mode changes automatically.
3. Add redstone power, then right-click with a diamond.
4. Read the confined state: the preset is **10^7 K**, **10^23 Pa** and a model
   density of **10^9 kg/m³**.
5. Check the positive **ideal support pressure** and comparator response.
6. Vent and extract. You receive the same finite carbon-12 cell, including its
   ordinary buffered atoms.

![Carbon-12 and electron-degenerate matter in the running chamber](images/tutorial/08-electron-degenerate.png)

Only up to 83333 carbon-12 ions are modeled as dense. The chamber approximates a
fully ionized carbon/electron mixture; it is not a portable white dwarf.

**Evidence:** this specific stellar reference is **THEORETICALLY_SUPPORTED**.
Electron degeneracy has strong physical support, but a real white-dwarf-like
tabletop containment device is **SPECULATIVE**.

## 4. Neutron-star-like nuclear matter and safe release

This profile starts from a **funded preparation card** made by the research
fabricator from finite C-12 feed and beam work. The card is a preparation credit,
not portable neutron-star matter; actual confinement still requires the stellar chamber.

```mcfunction
/give @s marsmodterra:nuclear_matter_reference
```

1. Use an empty stellar chamber and charge it with redstone.
2. Right-click with **quartz** until the readout selects
   `NEUTRON_STAR_MATTER`. From a fresh default chamber, this takes two clicks.
3. Run the diamond preset **before inserting the card**.
4. Insert the card. An unprepared or unpowered chamber rejects it.
5. Read the confined nuclear profile at **10^8 K**, **10^34 Pa** and a model
   density of **2.8×10^17 kg/m³**.

![A finite neutron-rich sample under the specialized containment preset](images/tutorial/09-nuclear-matter.png)

The default card specifies just **10000 baryons**, with a model neutron-rich
composition. This is not a one-metre nuclear-density block. The matter profile
is **THEORETICALLY_SUPPORTED**; tabletop preparation and containment are
**SPECULATIVE**.

Now right-click with a lever or snowball. The state releases once. Shift-empty
extracts a **Nuclear Decompression — Outcome Record**.

![The chamber after safe nuclear decompression](images/tutorial/10-nuclear-outcome.png)

Right-click the record in the air to read it. In its explicitly approximate
free-nucleon channel, neutrons decay into protons, electrons and electron
antineutrinos. The real free-neutron mean-life calibration is about 878.4 seconds;
expected populations and the finite beta Q budget update with elapsed time.
The record is inert and cannot be reinserted to regenerate nuclear material.

Power loss, including while unloaded, also releases confinement. Recharging
does not restore the former state. At default settings, one fresh redstone charge
supports roughly 3 minutes 45 seconds after one compression preset.

There are **no explosions, destructive gravity, radiation damage or chain
reactions** from these dense-matter experiments.
Full nuclear decompression/r-process physics and survival nuclear production
are not implemented.

## 5. Superfluid helium, condensates and superconductors

Place a **Cryogenic Quantum Matter Bench**. Obtain these references:

```mcfunction
/give @s marsmodterra:helium_3_sample
/give @s marsmodterra:helium_4_sample
/give @s marsmodterra:rubidium_87_reference
/give @s marsmodterra:lead_loop_reference
/give @s marsmodterra:niobium_loop_reference
```

### Superfluid helium-3 and helium-4

Insert a helium cell and charge with redstone. A **stick** applies a finite flow
pulse. Read the left/right atom counts. A normal reference transfers 1% of the
charge per pulse.

Right-click with a **snowball** to cool: He-3 uses **0.0005 K**, He-4 **1 K**.
Pulse again: the superfluid-channel demonstration transfers 10% per pulse.
Shift-stick reverses the flow. Reservoir totals remain constant.

![Superfluid helium-3 showing finite flow between reservoirs](images/tutorial/04-helium-3.png)

**Blaze powder** warms the sample and removes the special state. Shift-empty
extracts the original ordinary helium cell. This is a local channel experiment,
not a world-spreading superfluid bucket.

### Bose-Einstein condensate

Insert the **rubidium-87 reference**, add redstone, and cool with a snowball.
Then right-click with **glass** to enable the atom trap. Cold gas without a trap
does not become the modeled condensate.

![A trapped rubidium-87 condensate in the quantum bench](images/tutorial/05-condensate.png)

At **50 nK**, expect a condensate fraction near **0.975** and comparator output
14. Glass again disables the trap; blaze powder warms it. Either removes the
condensate response. The 2000-atom Rb-87 reference is prepared by the research fabricator.

### Superconductors

Insert a **lead or niobium loop reference**, or the matching Elementarium metal
ingot. Add redstone, cool with a snowball to **4 K**, then use a **stick** to seed
a 1-ampere current.

![A seeded lead loop with low-field Meissner screening](images/tutorial/06-superconductor.png)

While supported, the current persists with zero modeled DC resistance.
**Copper ingot** cycles the applied field through 0, 0.01, 0.1 and 0 tesla.
An admitted low-field superconducting state reports zero internal field.
Warming or leaving the permitted field envelope dissipates finite stored energy
as heat; it never exports free FE.

These named physical states are experimentally established.
Niobium's conservative fixture cutoff is not its full real critical-field
diagram. [Quantum controls, accounting and approximations](QUANTUM_MATTER.md).

## 6. High-pressure water ice

Place a **Water Pressure Chamber** and load a **water bucket into the machine**.
Do not pour it into Mars terrain. Each redstone right-click advances a controlled
pressure/temperature preset.

The first click produces Ice II at **220 K / 0.3 GPa**:

![Ice II produced inside the pressure chamber](images/tutorial/02-ice-ii.png)

The second produces Ice III at **250 K / 0.3 GPa**:

![A separate Ice III phase after the next preset](images/tutorial/03-ice-iii.png)

Continue redstone clicks for IX, V, VI, VII, VIII, XI, Ic, amorphous and superionic
states. Some presets represent preparation history, not simple equilibrium
freezing. Superionic ice gives the chamber a conductivity measurement and
comparator signal.

Snowballs cool and blaze powder heats in 5 K steps. Iron increases pressure;
shift-iron decompresses. Shift-empty extraction also decompresses, so you do not
receive a permanently stable high-pressure block.
[Preset table and phase limits](ICE_ISOTOPES.md).

## 7. Isotope analysis and separation

```mcfunction
/give @s marsmodterra:isotope_analyzer
```

Hold an isotope cell in your **offhand** and the analyzer in your main hand.
Right-click to read proton/neutron counts, nuclear mass, stability or half-life,
and the finite parent/daughter populations.

![Helium-3's distinct stable nuclear metadata](images/tutorial/11-isotope-analysis.png)

For helium separation, put an actual **Elementarium helium gas bucket** in your
offhand and use the analyzer. It samples a finite mixture and returns the bucket.
Put that mixture in the offhand and **shift-use** the analyzer. It splits the
modeled composition into helium-3 and helium-4 cells without copying the charge.

Nine isotope cells are available: protium, deuterium, tritium, helium-3, helium-4,
carbon-12, carbon-14, uranium-235 and uranium-238. Radioactive isotope ages use a
separate documented gameplay scale; they are not free-neutron record lifetimes.
[Isotope metadata and age scaling](ICE_ISOTOPES.md).

## 8. Antimatter, dark matter, quark states and muons

These families have short-lived references or hypothetical experiments. **Prepare
the apparatus before obtaining timed samples.** The laboratory overview picture
shows all four instruments.

| Experiment | Try it | What to observe |
| --- | --- | --- |
| Antimatter | Charge trap; prepare with iron for positrons/antiprotons, or blue ice for antihydrogen; then obtain and insert the corresponding capsule | Positive masses, finite support time, and bounded annihilation accounting based on both reacting masses. Shift-stick deliberately disables trap containment. |
| Dark matter | Produce a calibration card, charge detector, right-click a nearby surface with the card, then read detector empty-handed | Consumed Survival control for an invisible/non-colliding SPECULATIVE model cloud; no identified dark-matter manufacture. |
| Strange matter / strangelets | Charge quark chamber; prepare with iron; then obtain and insert `strange_matter_sample` or `strangelet_sample` | SPECULATIVE finite baryon sample that relaxes safely to a hadronic outcome, with no world conversion. |
| Quark-gluon plasma | Charge the same chamber; prepare with blaze powder; only then obtain `quark_gluon_plasma_sample` | An established physical state represented with expanded time and speculative containment; it hadronizes outside supported conditions. |
| Muons / antimuons | Charge spectrometer, select free beam with iron, then obtain `muon_sample` or `antimuon_sample` | Distinct decay products. Default free-muon mean life is expanded to 40 ticks, so the active population falls quickly. |
| Muonic atom / water | Prepare empty spectrometer with a protium cell or water bucket, then insert fresh negative muons | Competing decay/capture outcomes; captured muons do not all become electrons. Muonic water is a SPECULATIVE transient experiment, not a stable liquid. |

Capsules and sample IDs use the `marsmodterra:` namespace in `/give` commands.
Do not use expired sample cells as a test of fresh containment. A spent cell or
residue is an expected outcome, not a way to mint another charge.

For precise controls, defaults, evidence labels, configuration and limits:
[Antimatter](ANTIMATTER.md) · [Dark matter](DARK_MATTER.md) ·
[Quark matter](QUARK_MATTER.md) · [Muons](MUONS.md).

## Troubleshooting

- **The item is missing:** confirm both matching Forge mods loaded, restart after
  rebuilding, and search the MarsModTerra tab. Do not install this on Fabric.
- **Right-click does not do the expected action:** check the held item, hand,
  empty/occupied state and selected mode. Controls differ between instruments.
- **The quantum or dense state switches off:** check power first, then cooling,
  pressure preset, trap/field state and sample lifetime. Reloading does not pause
  timers or restore unpaid containment.
- **A high-pressure reference will not load:** many icons are creative references;
  use an ordinary water/isotope input and the actual chamber preparation.
- **No dark-matter block is visible:** that is intentional; use the detector and a
  dropped-item demonstration.
- **A nuclear reference is rejected:** select neutron-rich mode and run the
  powered preset before inserting it.
- **Terrain looks unchanged:** old chunks keep their old terrain. Use a new Mars
  world or newly generated chunks.

## Reproduce the screenshots

The opt-in development runner creates **a fresh, isolated** tutorial save under
`build/tutorial-client/`, constructs the creative scenes, captures Minecraft's
real framebuffer, writes these PNGs, and closes its client. It is excluded from
the normal release jar and ordinary client run:

```powershell
.\gradlew.bat runClient -PtutorialCapture
```

Source: `src/tutorial/java/com/tantalus/marsmodterra/tutorial/TutorialCapture.java`.
The output is `docs/images/tutorial/`. The overlay is solely for tutorial
legibility. The runner never opens your normal launcher profile or existing
player saves.
