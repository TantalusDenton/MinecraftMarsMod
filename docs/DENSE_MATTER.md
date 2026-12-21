# Dense matter — metallic hydrogen and stellar reference samples

This stage implements metallic **fluid** hydrogen, a carbon-12/electron-degenerate
white-dwarf-like reference, and a neutron-star-like neutron-rich nuclear profile.
All active states exist only in a specialized stellar containment chamber.
No cubic-metre dense-matter blocks, portable pieces of a neutron star, negative
mass, self-gravity, black holes, neighboring-block conversion or free-energy
generators are registered.

## Architecture reused and new registrations

The project remains Minecraft 1.20.1, Forge 47.4.10, Java 17 and the existing
Gradle/GameTest setup. Elementarium 1.0.1 supplies hydrogen/carbon identities;
the existing isotope registry supplies protium and carbon-12 sample cells.
The existing `MatterDefinition` schema is reused for composition, SI references,
unknown/null properties, optics, evidence and provenance. Nuclear composition
keys denote particles (neutron/proton/electron), not new chemical elements.
Startup validates Elementarium identities and all model presets.

The existing block-entity/Forge Energy pattern is extended with one local
temperature/pressure/density environment. No scripting framework or new loader
is introduced, and no existing machines/terrain/content are replaced.

New Minecraft registrations:

- `stellar_containment_chamber`: ordinary machine block, item and block entity.
- `nuclear_matter_reference`: finite creative initial-condition card.
- `nuclear_relaxation_record`: inert outcome ledger with neutron beta-decay history.

The three active matter profiles are in
`data/marsmodterra/matter/dense_matter.json`:
`metallic_hydrogen`, `electron_degenerate_matter`, `neutron_star_matter`.
Hydrogen/carbon sample items reuse existing isotope registrations.
Profiles do not add chemical elements to Elementarium's periodic table.

## Start and exercise the content

Select Java 17 and run:

    ./gradlew.bat runClient

In game:

    /give @s marsmodterra:stellar_containment_chamber
    /give @s marsmodterra:protium_sample
    /give @s marsmodterra:carbon_12_sample
    /give @s marsmodterra:nuclear_matter_reference

The survival chamber recipe is iron/diamond/iron;
netherite scrap/pressure chamber/netherite scrap;
iron/redstone block/iron. It builds on the existing pressure chamber.
Obtaining it unlocks an advancement. Protium and carbon-12 reuse existing isotope
sample access; this stage does not introduce new elemental processing recipes.
The neutron-rich card has **no survival manufacturing recipe**: it specifies an
externally prepared finite laboratory initial condition, not a claim that
Minecraft iron or compressed ordinary hydrogen cheaply makes stellar matter.

| Control | Effect |
| --- | --- |
| Redstone dust | Adds up to 20000 FE; consumed outside creative. Forge Energy input also works. |
| Protium or carbon-12 cell | Transfers exactly one finite cell, even in creative. Selects the matching material mode. |
| Quartz | Cycles mode while empty: metallic hydrogen → electron-degenerate → neutron-rich. Reusable control. |
| Diamond | Consumed outside creative after a successful 2000-FE calibrated compression preset. |
| Nuclear reference card | Admitted only in an already armed, powered neutron-rich mode; consumed once, even in creative. |
| Lever | Disables containment and decompresses. Reusable emergency control; it does not switch containment back on. |
| Snowball | Vents/cools/decompresses; consumed outside creative. |
| Stick or empty hand | Reports state, SI conditions, active mass/volume, response and finite model energy ledger. |
| Shift-empty hand | Decompresses and extracts the one ordinary sample or outcome record. |

For hydrogen or carbon, insert the isotope cell, charge the machine, then run the
diamond preset. For nuclear matter, charge it, cycle quartz twice from the
default mode, run the preset, then insert the reference card.

The diamonds and redstone operate an abstract experimental apparatus. They do
not physically generate stellar pressure or pay a measured SI compression-work
cost. Stellar confinement and preparation are marked **SPECULATIVE**.
The machine cannot substitute material walls or magnets for actual gravity in a
real neutron star.

The chamber spends 4 FE per elapsed server tick while armed. It has 200000 FE
capacity, up to 20000 FE input per call, and no FE extraction. Simulation runs
every five server ticks and before interactions, not through world-wide scans.
It accounts for unloaded elapsed time before accepting a recharge. Once reserve
power becomes insufficient, the state relaxes, even if power is supplied later.
A world-clock rollback also releases the confined state.

## Evidence, controlled conditions and measured responses

| Profile | Evidence for this representation | Calibrated preset / response |
| --- | --- | --- |
| Metallic hydrogen | EXPERIMENTALLY_ESTABLISHED metallic **fluid** under dynamic compression; not a confirmed ambient metastable solid | 3000 K, 150 GPa, 600 kg/m³; conductivity reference 200000 S/m, comparator 12 |
| Electron-degenerate matter | THEORETICALLY_SUPPORTED specific fully ionized C-12/electron reference; electron degeneracy and white dwarfs have strong observational/physical support | 10^7 K, 10^23 Pa, 10^9 kg/m³; positive density-dependent ideal Fermi pressure and degeneracy comparator |
| Neutron-star-like nuclear matter | THEORETICALLY_SUPPORTED 95% neutron / 5% proton plus neutralizing-electron profile; exact composition/EOS are not measured | 10^8 K, 10^34 Pa, 2.8×10^17 kg/m³; neutron/electron/proton Fermi-gas pressure proxy and degeneracy comparator |

These evidence labels describe the **specific model**, separately from the
existence of neutron stars or white dwarfs. A tabletop sample of neutron-star
interior matter has not been produced. Actual neutron-star proton fractions,
strong-interaction EOS, superfluid phases and phase changes are not established
by this simple fixed-composition fixture.

Hydrogen admission is limited to 140–180 GPa, 2600–4000 K and a 500–1000 kg/m³
reference-density interval. These are conservative **instrument windows**, not
rectangular claims about the true phase boundary. The conductivity is one
literature-grounded reference, not a fitted function over that whole window.
Outside calibration, the experiment disables its metallic response.
Decompression always returns ordinary hydrogen at 293.15 K / 101325 Pa; there is
no invented permanently stable metallic hydrogen or automatic superconductivity.

The electron fixture permits 10^8–10^10 kg/m³ and the nuclear fixture
2×10^17–4×10^17 kg/m³. They require containment, low T relative to the dominant
Fermi temperature (T ≤ 0.1 TF), and external pressure at least the ideal
support-pressure estimate, as well as each profile's pressure/temperature window.
These windows are gameplay admission limits, not full astrophysical phase
diagrams. The nuclear 10^33 Pa lower cutoff is a fixture choice, not a measured
universal neutron-star boundary.

Both degenerate states expose the pressure needed to balance their ideal gas.
The comparator reports a bounded function of TF/T, falling to zero when the
state is lost. The active display is original instrument art; it is not a claim
that the material emits visible golden light. There are no gravity forces on
players, chunks or neighboring blocks.

## Fermi gas, size and energy accounting

The instrument evaluates a zero-temperature, noninteracting relativistic Fermi
gas, including its nonrelativistic limit:

    pF = hbar (3 pi² n)^(1/3)
    EF = sqrt(pF² c² + m² c^4) - m c²
    TF = EF / kB
    P = (1 / (3 pi² hbar³)) integral[0,pF] p^4 c² / sqrt(p² c² + m² c^4) dp

Closed forms are used outside a small-momentum nonrelativistic branch.
At low momentum P ∝ n^(5/3), kinetic energy density = 3P/2.
At ultrarelativistic momentum P ∝ n^(4/3), kinetic energy density approaches 3P.
Rest energy is excluded from this kinetic-energy ledger.
Electrons use n = rho/(2 u) for fully ionized C-12, plus classical ion pressure.
The nuclear model adds separate ideal neutron, proton and electron pressures;
its fixed proton fraction is not a solved beta-equilibrium condition.
Strong interactions, finite-T Fermi corrections, nuclear binding, Coulomb effects,
electron capture, crystallization and general relativity are outside scope.

Only a microscopic portion is confined: at most 10^6 hydrogen atoms, 83333 C-12
ions (999996 baryons), or 10^6 nuclear baryons. If a cell holds more atoms, the
remaining atoms stay in an ordinary buffer. Extraction returns the **entire same
isotope cell**, once, after the active portion is relaxed. Counts and isotope
identity are preserved; ordinary buffers are never counted as dense volume.

Mass comes from the existing protium atomic mass, exactly 12 u per carbon-12
atom, or a free-neutron/proton/electron mass proxy for the nuclear profile.
All masses are positive. Even the maximum nuclear sample has mass only about
1.7×10^-21 kg; the profile density maps that to about 6×10^-39 m³, not a one-metre
Minecraft cube. The finite-size/continuum stellar-EOS experiment itself is an
approximation, not a stable gravitationally bound miniature star.

The model stores an externally supplied calibration energy: P V for the hydrogen
fixture, or the ideal fermion kinetic-energy density times sample volume for
stellar profiles. P V is an **energy scale, not the integrated real compression
work**. Unknown nuclear binding/interaction energies and actual preparation costs
are not fabricated. Each activation adds its finite calibration budget; release
moves that budget to the inert dissipated-energy ledger exactly once.

    stored model joules + dissipated model joules = supplied model joules

FE is a separate gameplay currency with no asserted joule conversion. There is no
energy output, harvesting of compression heat, rest-mass annihilation, fusion or
unlimited reactivation of a nuclear reference. Recompressing ordinary H/C requires
another externally powered preset. Records cannot be reinserted as material.

## Safe nuclear decompression and decay

A neutron-rich profile relaxes irreversibly into an **inert outcome record**.
Its declared SPECULATIVE decompression channel is free nucleons, initially
floor(B/20) protons, B-floor(B/20) neutrons and neutralizing electrons.
Actual decompression could form nuclei and involve complex nucleosynthesis:
this is not an r-process calculation, a claim that all neutron-star material
decompresses into free neutrons, or a recipe for ordinary matter creation.

Within that channel, subsequent free-neutron beta decay is established:

    n -> p + e- + electron antineutrino

The ledger uses the PDG-2024 reference mean life 878.4 s (about ±0.5 s; beam/bottle
measurements differ), not a half-life. One server second equals one decay-model
second: one mean life is 17568 ticks. Its expected remaining neutron population
is N0 exp(-t/tau). Proton/electron and antineutrino outcome counts increase by the
same decay count, preserving baryon number and net charge. Counts after decay
are ensemble expectations, not random integer particle entities.

The beta Q budget is computed from the neutron-minus-proton-minus-electron rest
mass difference, about 0.782 MeV per event. It is recorded separately from the
compression budget and is not harvested or deposited as heat. Electron/neutrino/
recoil energy partition, recombination energy and escaping spectra are unresolved.
Nothing converts the full baryon rest mass into an explosion.

When power fails while unloaded, decay starts at the first unpaid containment
interval, not at the later observation or recharge. Records retain accumulated
age across transfers, dropped-item/inventory updates, save/reload and world-clock
rollback. Observing a record twice at the same time cannot repeat its decay.

There is no radiation damage, entity damage, block destruction, explosion,
contagious conversion, gravitational cascade or free neutron entity spawning.
Safe behavior is unconditional in this implementation. Breaking an active
chamber releases one ordinary cell or record and leaves the replacement block
in place. Unknown/corrupt SI or energy fields disable the experiment; invalid
nuclear accounting cannot restore a fresh confined population.

## Sources and unknowns

- [Nellis, Weir and Mitchell, Physical Review B 59, 3434 (1999)](https://journals.aps.org/prb/abstract/10.1103/PhysRevB.59.3434):
  metallic fluid conductivity near 140–180 GPa; 2000 inverse ohm-centimetres
  converts to 200000 S/m. No ambient metastability is inferred.
- [Metallization of fluid hydrogen by shock compression](https://www.tandfonline.com/doi/abs/10.1080/08957950008201431):
  reference density about 0.6 g/cm³, temperature about 3000 K.
- [NASA: White dwarfs](https://imagine.gsfc.nasa.gov/science/objects/dwarfs2.html):
  representative 10^9 kg/m³ density and electron degeneracy.
- [David Tong: Quantum gases](https://www.damtp.cam.ac.uk/user/tong/statphys/statmechhtml/S3.html):
  ideal Fermi-gas statistical mechanics.
- [Arovas: Ideal Fermi Gas](https://phys.libretexts.org/Bookshelves/Thermodynamics_and_Statistical_Mechanics_(Arovas)/05%3A_Noninteracting_Quantum_Systems/5.08%3A_The_Ideal_Fermi_Gas):
  relativistic momentum, kinetic energy and pressure integrals.
- [NASA NICER science, 5 June 2025](https://heasarc.gsfc.nasa.gov/docs/nicer/science_nuggets/20250605.html):
  neutron-star EOS constraints and uncertainties, not a unique measured substance.
- [NASA: Neutron-star interiors](https://www.nasa.gov/universe/new-nasa-mission-to-study-mysterious-neutron-stars-aid-in-deep-space-navigation/):
  real stellar conditions beyond Earth laboratory reproduction.
- [PDG neutron properties, 2025 table quoting PDG 2024](https://pdg.lbl.gov/2025/AtomicNuclearProperties/neutron.html):
  free-neutron mean-life calibration.
- [Fermilab: Neutrinos from beta decay](https://neutrinos.fnal.gov/sources/beta-decay/):
  neutron, proton, electron and electron-antineutrino products.

Unspecified heat capacities, thermal conductivity, half-lives of the confined
bulk profiles, detailed optics, nuclear binding and measured stellar-sample
densities remain null/unknown. The three model densities and selected composition
are explicitly reference assumptions. Unknown values are not used as precise
measured material properties.

## Implementation and validation

New Java files: `DenseMatterModel` (validated profiles and Fermi physics),
`DenseMatterContent` (registrations/reference items), `DenseChamberBlock`
(server controls/comparator/removal), `DenseChamberBlockEntity`
(local conditions/finite budgets/save-load), `NuclearOutcome` and
`NuclearOutcomeItem` (safe decay ledger). `MatterContent` wires them into existing
registration, startup validation and the creative tab. Resource additions:
profiles, models, active/inactive blockstates, English localization, recipe,
advancement, loot, pickaxe tag and five original PNGs. Reproduce art with
`scripts/Generate-DenseMatterTextures.ps1`. README and the expansion ledger link
this stage without replacing earlier documentation.

Run:

    ./gradlew.bat build runGameTestServer --offline --console=plain

Seven `DenseMatterTests` cover evidence/schema validation, calibrated and rejected
environments, Fermi-gas asymptotes, positive microscopic mass/energy, hydrogen
conductivity, carbon degeneracy, buffered isotope conservation, decompression,
finite nuclear outcomes and correct beta products, real server upkeep,
unloaded-time failure before recharge, energy input-only capability,
save/reload/clock rollback/corrupt data, active removal, recipes/advancement,
language/model JSON and PNG assets. The full suite retains all prior expansion
and Mars regression tests.

Actual run: `build runGameTestServer --offline --console=plain` completed with
**BUILD SUCCESSFUL in 1m 15s** and **all 35 required GameTests passed**, including
the seven dense-matter tests. Log: `build/dense-matter-tests.log`.
The build compiled client sources and produced the reobfuscated distribution
`build/libs/marsmodterra-1.0.0.jar`. Its new classes, profiles, recipe,
advancement, models and PNGs were checked in the archive. Gradle's ordinary
`test` task is NO-SOURCE; actual automated simulation tests are Forge GameTests.

Client smoke test: `runClient --offline --console=plain` also finished with
**BUILD SUCCESSFUL in 1m 26s** after the Minecraft window, sound engine and block
texture atlas initialized. No model/texture loading errors were reported. The
test client was then closed normally. Log: `build/dense-matter-client.log`.
The development-token Realms authorization notice and vanilla shader sampler
warning were nonfatal; no claim of an authenticated multiplayer check is made.

Manual in-world visual/gameplay exploration remains separate from the client
startup and dedicated-server GameTests. Survival nuclear preparation, real stellar
confinement, full astrophysical/nuclear EOS and r-process transport remain
unimplemented. Optional axion/vacuum/dark-energy field demonstrations, the Jovian
addendum and optional degenerate Fermi gas remain outstanding.
