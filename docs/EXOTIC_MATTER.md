# Exotic Matter Expansion — implementation ledger

Version 1.1.0: [Survival production](SURVIVAL.md) supersedes the older
creative-only/production backlog statements in the historical stage notes.
The research fabricator supplies finite paid samples, direct timed beams,
quantum fixtures and funded nuclear preparation. Containment and evidence limits
still apply; full real-world accelerator/stellar physics is not claimed.

Dense-matter stage: [DENSE_MATTER.md](DENSE_MATTER.md) supersedes Family H's
metallic-hydrogen, electron-degenerate and neutron-star-like matter backlog.
It adds microscopic contained-state experiments and finite safe decompression,
not macroscopic stellar matter or real laboratory stellar confinement.
Optional field demonstrations, the Jovian addendum and optional degenerate Fermi
gas remain outstanding; detailed stellar EOS and survival nuclear preparation
are not implemented.

Quantum stage: [QUANTUM_MATTER.md](QUANTUM_MATTER.md) supersedes Family G's
required-state backlog with He-3/He-4 superfluid flow, a trapped Rb-87 condensate,
and Pb/Nb superconducting-loop/Meissner experiments. These are local calibrated
instruments, with documented phase/field limits, not global fluid/circuit solvers.
Family H, the Jovian addendum, and optional degenerate Fermi gas remain outstanding.

Muon stage: [MUONS.md](MUONS.md) supersedes Family F's sample/decay/capture backlog.
It adds scaled-lifetime muons/antimuons, muonic hydrogen, an experimental muon-in-water
state, and a spectrometer. Beam production, full molecular chemistry and fusion
remain unimplemented. Families G–H and the Jovian addendum remain unfinished.

Quark-matter stage: [QUARK_MATTER.md](QUARK_MATTER.md) supersedes the Family E
backlog with speculative strange-matter/strangelet samples and a distinct
time-expanded QGP state, specialized containment, and bounded residue transitions.
Full QCD, survival accelerators and real-world containment are not claimed.
Families F–H and the Jovian addendum remain unfinished.

Dark-matter stage: [DARK_MATTER.md](DARK_MATTER.md) supersedes the Family D
backlog with an explicitly speculative candidate cloud, a specialized detector
and a bounded item-gravity demonstration. No capture of identified dark-matter
particles is claimed. Families E–H and the Jovian addendum remain unfinished.

Antimatter stage: [ANTIMATTER.md](ANTIMATTER.md) supersedes the Family C backlog
below with contained samples, powered traps, reaction accounting and bounded effects.
Antiparticle production, global radiation transport and particle-beam simulation
are not implemented. Families D–H and the Jovian addendum remain unfinished.

Update: the ice and isotope stage is documented in [ICE_ISOTOPES.md](ICE_ISOTOPES.md).
It supersedes the original first-slice scope, control ranges and A/B backlog below.
All requested ice states and nine isotope cells are now registered; important
limits on phase windows, kinetic preparation, survival availability and decay
accounting are documented there. Families C–H and the Jovian addendum remain unfinished.

## Repository audit

The sections below preserve the original first-slice audit and test results.
Use [the current player tutorial](TUTORIAL.md) and the stage links above for the
current content, controls, coverage and limitations.

This checkout is MarsModTerra, not Elementarium's source repository. Minecraft Java 1.20.1,
Forge 47.4.10, Java 17, ForgeGradle 6, Gradle wrapper 8.8, official Mojang mappings.
Elementarium 1.0.1 (mod ID ptmaterials, CurseForge file 8434005) is an external dependency.
KubeJS, CraftTweaker, JEI and REI are not installed. Elementarium contains optional
KubeJS/JEI adapters, but that does not install those frameworks.

The installed jar was inspected with jar/javap. MaterialJson.Entry accepts name, displayName,
symbol, atomicNumber, category, state, style, color, secondaryColor and forms.
MaterialRegistry exposes get/all/put/freeze; PtContent and PtRegistries generate items,
blocks, fluids, recipes, tags, assets, and periodic-table advancements.
Material is an immutable record with identity, colors, forms and state. It has no
temperature, pressure, nuclear, reaction, radiation or energy fields.
The jar has no machine/block-entity, pressure, heat, energy or world-tick simulation.
MarsModTerra has block/item/carver registration, CO2 random ticks and Forge GameTests.
No general asset-generation script exists in this checkout.

## Implemented scope

This is a first playable slice, not the full requested expansion.

- MatterDefinition is a validated immutable SI-reference record with composition,
  category, state, optical/crystal descriptions, evidence and provenance.
- Bundled JSON defines ice_ih, ice_ii, ice_iii, liquid_water and unresolved_water.
  Unknown reference values remain null. The unresolved entry is a model sentinel,
  not a discovered substance. The schema is intentionally preliminary: nuclear,
  magnetic, reaction and phase-boundary records remain future work.
- The Elementarium MaterialRegistry supplies hydrogen and oxygen identities; startup
  validates these references. No duplicate elements are registered. The external jar
  is used without modification. The addon uses its own namespace for its machine and
  sample references because Elementarium's generated material forms cannot simulate phases.
- pressure_chamber is a craftable, persistent block entity containing at most one
  water charge. No continuous tick, block scan, global simulation, radiation or explosions.
- Ice II and III are separate registered sample references; actual water charges
  acquire these distinct phases inside the machine. They are not placeable high-pressure
  blocks or standalone generated fluid types. Their item icons are debug references.
- English names, tooltips, vanilla-texture composite machine model, sample models,
  crafting recipe and chamber loot are included. Original raster art, GUI, dynamic
  phase renderer, JEI integration and achievements are not implemented.

## Play instructions

Launch with ./gradlew.bat runClient (Java 17 in JAVA_HOME).
Find the Experimental Water Pressure Chamber in the MarsModTerra creative tab,
or /give @s marsmodterra:pressure_chamber.
Survival recipe: iron/glass/iron; redstone/bucket/redstone; iron/piston/iron.

Right-click with a water bucket to load one charge; survival returns the empty bucket.
Right-click with redstone to apply the laboratory preset: 220 K, 300 MPa (Ice II).
Six blaze-powder clicks raise it to 250 K (Ice III).
Snowballs cool by 5 K; blaze powder heats by 5 K.
Iron ingots raise pressure by 50 MPa; shift-right-click with iron decompresses to 101325 Pa.
Each adjustment consumes one reagent outside creative. Empty-hand right-click reads conditions.
Shift-right-click with an empty hand extracts the charge after decompression.
At 250 K it becomes a 1 kg Ice Ih sample. At 293.15 K it becomes liquid water.
Recovered Ih/water samples can be loaded again. II/III reference items cannot be loaded.
Breaking the chamber also returns its one charge after decompression, exactly once.

One Minecraft water bucket is treated as one litre / one kg nominal water.
All sample items represent small capsules, never cubic metres of high-density matter.
The nominal mass stays one kg throughout. Reference density sets nominal volume
(mass/density); it is not an equation of state or an exact density at every condition.
The machine maintains pressure without simulated continuous work; consumed reagents
are gameplay costs, not joules. No energy is generated or recoverable.

## Physics references and limits

Sources:

- Journaux et al., 2020, thermodynamics and water phases to 2300 MPa:
  https://doi.org/10.1029/2019JE006176
- IAPWS revised water melting/sublimation release (2011):
  https://iapws.org/public/documents/MdUFK/MeltSub2011.pdf
- Water structure reference, Ice II:
  https://vitroid.github.io/water-science/water/ice_ii.html
- Water structure reference, Ice III:
  https://vitroid.github.io/water-science/water/ice_iii.html

Ice II is proton-ordered, rhombohedral; Ice III is tetragonal and proton-disordered.
Both are experimentally established. Representative density is approximately
1160 kg/m3, strongly condition-dependent. Ih density near melting is about 916.7 kg/m3;
liquid water at 293.15 K is about 998.2 kg/m3. Transparency is a bulk qualitative property;
the item icons do not simulate refractive index or birefringence.

The current model identifies II only at 250–350 MPa, 210–230 K and III only at
250–350 MPa, 245–250 K. These are coarse operating windows near known experimental
conditions, not literature-exact stability tables. Kinetics, metastability, hysteresis,
latent heat and compression work are omitted. Unsupported high-pressure conditions
explicitly return unresolved. At near-atmospheric pressure the simplified model uses
273.15 K for melting. Bounds are 180–350 K, 101325–500000000 Pa.
Extraction immediately relaxes to ambient-pressure ice/water; no metastable persistence.
World depth and block stacks never supply pressure.

## Unfinished requirements

Family A: ice V, VI, VII, VIII, IX, XI, Ic, amorphous and superionic ice; full phase
diagram, accurate density equations, mechanical properties and optical rendering.
Family B: all requested isotopes including helium-3, decay, separation, tanks and labels.
Family C: all antimatter, annihilation accounting, traps, protection/configuration.
Family D: dark-matter candidates/detectors and bounded gravity.
Family E: strangelets, strange/quark matter and quark-gluon plasma.
Family F: muons/antimuons, capture, muonic chemistry and event-scaled decay.
Family G: superfluids, BEC, superconductors and magnetic responses.
Family H: metallic hydrogen, degenerate/nuclear matter and speculative fields.
Addendum: all Jovian mixture thermodynamics, helium rain, metallic helium, helium-3
magnetism, Jovian chamber, dynamo, electrical measurements and visualization.
No unimplemented family is represented as a working feature or a verified discovery.

## Verification

./gradlew.bat build
./gradlew.bat runGameTestServer

MatterTests checks SI rejection, schema validation, Elementarium identities, II/III
conversion, melting/decompression, unsupported conditions, serialization, and repeated
extraction. Existing world-generation and CO2 tests are retained.
The GameTest server exercises server loading in an isolated save, not a normal
dedicated-server networking session. Client startup is a separate smoke check.

Actual verification for this implementation: build and runGameTestServer completed
successfully; all five required tests passed, including the four existing Mars tests.
The client loaded all 118 Elementarium materials and the addon without missing
dependencies. Interactive chamber controls have not been manually exercised in the GUI;
the automated tests exercise the underlying chamber state and persistence.
