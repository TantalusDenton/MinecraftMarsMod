# Ice and isotope implementation

This extends the first-slice audit in EXOTIC_MATTER.md. The external Elementarium
jar is unchanged. MaterialRegistry and PtContent/MaterialEntry/FluidHolder supply
element identities and the actual registered helium gas bucket. No duplicate elements,
scripting runtime, fusion engine, world-scanning tick loop or new loader is introduced.

## Ice

All requested ice phases now have distinct registered sample references and functional
chamber states: Ih, II, III, V, VI, VII, VIII, IX, XI, Ic, low-density amorphous ice,
and superionic ice. Water vapor is also registered for hot decompression.
They are contained samples, not placeable cubic-metre blocks.

Right-click the chamber with redstone to advance through these laboratory presets:

| Order | State | K | Pressure |
|---|---|---|---|
| 1 | II | 220 | 0.3 GPa |
| 2 | III | 250 | 0.3 GPa |
| 3 | IX, from previous III | 140 | 0.3 GPa |
| 4 | V | 250 | 0.5 GPa |
| 5 | VI | 270 | 1.1 GPa |
| 6 | VII | 300 | 3 GPa |
| 7 | VIII | 240 | 3 GPa |
| 8 | XI, ordering preparation | 60 | atmospheric |
| 9 | Ic, cubic preparation | 150 | atmospheric |
| 10 | amorphous, quench preparation | 80 | atmospheric |
| 11 | superionic | 2500 | 150 GPa |

Ranges are validated JSON operating windows, not exact equilibrium boundaries.
The model intentionally returns unresolved outside supported windows.
IX is a metastable III cooling product, not the equilibrium replacement for II.
XI ordering and amorphous/cubic preparation are explicit experimental protocols;
these buttons stand in for laboratory preparation, not spontaneous atmospheric conversion.
Real doping, deposition, kinetic rates and proton ordering times are not simulated.
Preparation, previous phase and preset index survive save/reload.

Superionic ice has mobile hydrogen ions in an oxygen lattice; the measurement proxy
is 10000 S/m, a representative order/lower-bound scale, not a universal material constant.
A comparator reads 15 only for a loaded superionic sample. Cooling or extraction
removes the signal. It is a sensor output, not free electrical energy.
At atmospheric pressure, water above 373.15 K is classified as vapor; hot molecular
dissociation and plasma are outside this model. No vapor is released into the world.
Recovered low-pressure samples can be loaded again; high-pressure references cannot.

Reference densities in JSON are approximate condition-specific values; unknowns remain
null rather than using invented values. VIII density, in particular, must not be
treated as a constant across pressure. No new fluid-flow or optical simulation is claimed.
The chamber now accepts 40–4000 K and atmospheric pressure to 250 GPa.

## Isotopes

Nine registered isotope cells reference existing Elementarium elements:

| Cell ID prefix | Protons | Neutrons | Half-life (years) | First daughter |
|---|---|---|---|---|
| helium_3 | 2 | 1 | stable | none |
| helium_4 | 2 | 2 | stable | none |
| protium | 1 | 0 | stable | none |
| deuterium | 1 | 1 | stable | none |
| tritium | 1 | 2 | 12.32 | helium_3 |
| carbon_12 | 6 | 6 | stable | none |
| carbon_14 | 6 | 8 | 5730 | nitrogen_14 |
| uranium_235 | 92 | 143 | 703800000 | thorium_231 |
| uranium_238 | 92 | 146 | 4468000000 | thorium_234 |

All IDs are marsmodterra:<prefix>_sample. Atomic masses in Da (not bare-nucleus
masses) are independently defined in isotopes.json. These isotopes are experimentally
established; helium-3 is rare, stable and nonradioactive.

Cells are nonstacking finite atom-count containers. Radioactive cells track expected
parent/daughter populations with exponential decay. Beta-minus includes an emitted
electron and electron antineutrino; alpha decay includes a helium-4 nucleus.
Only the first decay step is modeled. Daughter populations and emitted particles are
analysis/accounting readouts, not separately extractable items or a complete decay chain.
No fission, fusion, radiation damage, energy generation or weapon mechanics are added.

Scaling is explicit: 24000 server game ticks = one simulated year. Real half-lives
remain unchanged in the data. Inventory updates are limited to once per second;
the analyzer also settles elapsed time. Server overworld time is used across dimensions.
Age, clock and atom quantity are serialized on the stack. Time spent in a chest/unloaded
chunk is settled on the next inventory tick or analysis; real time while the server is
off is not simulated. Repeated reads at the same time do not repeat decay.
No entities, blocks or explosions are spawned by decay.

## Analyzer and helium separation

Craft isotope_analyzer using glass above iron/redstone/iron above copper, or use:

    /give @s marsmodterra:isotope_analyzer
    /give @s marsmodterra:tritium_sample
    /give @s marsmodterra:helium_3_sample

Hold the analyzer in one hand, the isotope cell in the other, and right-click to
read nuclear identity, atomic mass, remaining atoms and daughter/radiation accounting.
Tritium gradually becomes helium-3 inside its sealed cell; the item ID continues to
name the original parent so its provenance is preserved.

To obtain helium isotopes in survival, put Elementarium's helium GAS bucket in the
offhand and right-click the analyzer. It consumes the gas, returns the empty bucket
and yields one 10^12-atom model helium mixture. Bulk excess gas is discarded, not
recovered as another filled bucket. This is a deliberately lossy sampling abstraction;
Elementarium's elemental helium has no measured isotope composition.

Shift-right-click the analyzer with that mixture in the other hand. It consumes the
mixture and partitions it into 1370000 helium-3 atoms and 999998630000 helium-4 atoms.
This models atmospheric abundance (~1.37 ppm), not every geological helium source.
It does not create two full-sized charges. Sampling/separation are instantaneous
gameplay abstractions; no real centrifuge, cryogenic isotope-separation physics,
enrichment cascades or industrial throughput are simulated.

Other isotope cells are creative laboratory references; survival production of
deuterium, tritium, carbon and uranium isotope cells is not yet implemented.
No isotope-aware fluid tanks or fuel recipes are claimed.

## Sources

- Ice structure, phase identities and approximate densities:
  https://vitroid.github.io/water-science/water/ice_phases.html
- Water phase constraints:
  https://vitroid.github.io/water-science/water/water_phase_diagram.html
- XI ordering and preparation:
  https://vitroid.github.io/water-science/water/ice_xi.html
- Amorphous ice and preparation dependence:
  https://vitroid.github.io/water-science/water/amorphous_ice.html
- Superionic oxygen lattice/mobile protons:
  https://doi.org/10.1038/s41586-019-1114-6
- Helium isotope masses/abundance:
  https://ciaaw.org/helium.htm
- Tritium half-life and helium-3 production:
  https://www.energy.gov/documents/doe-hdbk-1129-07pdf
- Carbon-14 dating and uranium half-life context:
  https://www.nist.gov/how-do-you-measure-it/how-do-you-know-age-fossils-and-other-old-things
- Radioisotope half-lives/first daughters:
  https://www.reed.edu/ehs/assets/downloads/radioactive-materials-policy-procedure-manual.pdf
- Uranium-238 evaluated half-life reference:
  https://hmis.hanford.gov/files.cfm/DOE-RL-2024-10_-_Rev_00_FULLREPORT.pdf

Mass values are rounded reference metadata; no isotope mass defects or nuclear
reaction energies are inferred from the rounded numbers.

## Verification results

The ice stage passed build and all six GameTests. The isotope stage passed build
and seven tests; the final interaction coverage passed build and all eight tests.
Commands: ./gradlew.bat build runGameTestServer --offline --console=plain.
Logs: build/ice-stage.log, build/isotope-stage.log, build/isotope-final.log.
The final tests include the actual analyzer interaction with Elementarium's registered
helium bucket and repeated-use conservation, isotope metadata, half-life evolution,
serialization, phase/history persistence, conductivity loss and hot decompression.
All resource JSON was parsed, and sample model/language-key presence was checked.
The preexisting four Mars tests also passed. A new client session was not launched
for this stage; restart the development client to load the new content.
