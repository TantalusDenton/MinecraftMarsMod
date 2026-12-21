# Quantum matter — local cryogenic experiments

This stage adds five named, experimentally established states, not a new chemical
element. It reuses Elementarium's helium, rubidium, lead and niobium identities,
its actual registered lead/niobium ingots, the addon's finite helium isotope
cells, Forge Energy input, block entities, creative tab and GameTest setup.
Elementarium 1.0.1 has no thermal-machine or quantum simulation API; the extension
is one local bench, not a replacement material registry or global fluid simulator.
Minecraft 1.20.1 / Forge 47.4.10 / Java 17 remain unchanged.

## Play it

With Java 17 selected, start the development client:

    ./gradlew.bat runClient

Give yourself the instrument and initial reference samples:

    /give @s marsmodterra:quantum_bench
    /give @s marsmodterra:helium_3_sample
    /give @s marsmodterra:helium_4_sample
    /give @s marsmodterra:rubidium_87_reference
    /give @s marsmodterra:lead_loop_reference
    /give @s marsmodterra:niobium_loop_reference

The bench has a survival crafting recipe: iron/glass/iron;
quartz/diamond/quartz; iron/copper/iron. Obtaining it unlocks an advancement.
Helium can also come from the existing Elementarium gas-bucket sampling/isotope
analyzer progression. Actual Elementarium lead/niobium ingots work directly;
no guessed IDs or duplicate metal elements are registered. Each ingot is held as
one ordinary fixture and returned unchanged. Version 1.1.0 adds [Survival
fabricator programs](SURVIVAL.md) for the 2000-atom Rb-87 reference and ordinary
Pb/Nb loop fixtures, using declared trace-mineral sampling assumptions.
Detailed mineral chemistry and laser-cooling plant engineering remain abstracted.

Right-click the bench with a helium isotope cell, Rb-87 reference, or metal
ingot/loop. It consumes exactly one source even in creative and returns that same
ordinary sample on extraction. It cannot copy charges between reservoirs.

| Control | Effect |
| --- | --- |
| Redstone dust | Adds up to 2000 FE, consuming dust outside creative. Forge Energy input also works. |
| Snowball | Consumed outside creative; pays 200 FE to run the loaded sample's calibrated cooling preset. |
| Blaze powder | Warms to 293.15 K; immediately dissipates loop energy as heat. Consumed outside creative. |
| Glass | Toggles the instrument's atom trap (reusable control). |
| Copper ingot | Cycles external field 0 → 0.01 → 0.1 → 0 T (reusable control). |
| Stick | Pays 50 FE for a finite flow pulse or an external current seed; shift-stick reverses helium flow. |
| Empty hand | Reports conditions, reservoirs, condensate fraction and loop energy accounting. |
| Shift-empty hand | Extracts the one ordinary sample; releases quantum state and dissipates remaining loop energy. |

Cooling presets: He-3 0.0005 K; He-4 1 K; Rb-87 50 nK; metal loops 4 K.
These controls operate an abstract refrigerator/trap/field supply: a snowball
itself does not physically produce nanokelvin temperatures. Calibration presets
are the available P/T controls; arbitrary phase-diagram exploration is not exposed.

The bench spends 1 FE per server tick while occupied, including elapsed unloaded
time. An exhausted reserve warms it and disables the trap. State is recomputed
every five server ticks and before interactions. Recharging first settles unpaid
elapsed time, so it cannot resurrect a previously cold state. A new cold/trap
preparation is needed. The active instrument has an original cyan display;
a comparator reads its measured response.

## Registered states and observable interactions

| State/profile ID | Real reference | Observable bench behavior |
| --- | --- | --- |
| superfluid_helium_3 | Stable He-3, paired fermion superfluid; near-SVP transition about 0.93 mK | Low-temperature channel moves 10% of finite atoms per pressure-head pulse, versus 1% for a normal reference. |
| superfluid_helium_4 | Stable He-4; rounded low-pressure lambda transition 2.17 K | Same zero-viscosity-channel demonstration at much higher temperature than He-3. |
| rubidium_87_bec | 2000 Rb-87 atoms, calibrated harmonic trap with 170 nK onset | Requires trap, T below onset and vacuum ≤1e-8 Pa. Comparator measures condensate fraction; warming or trap loss removes it. |
| lead_superconductor | Type-I Pb, Tc 7.193 K; Bc(0) 0.0803 T | Persistent seeded DC current, internal-field exclusion in the subcritical regime; field/heating quench. |
| niobium_superconductor | Type-II Nb, Tc 9.25 K | Same circuit demonstration within a conservative low-field Meissner fixture; no modeled vortex regime. |

These five states are profiles in `data/marsmodterra/matter/quantum.json`, validated
at startup. Only the bench and three ordinary reference items are new Minecraft
registrations; helium uses the existing two isotope items. A quantum state
exists inside the prepared instrument, not as a freely placeable block, bucket,
permanently cold inventory item or new element. All profiles carry
EXPERIMENTALLY_ESTABLISHED evidence for the named physical state; the bench's
numerical transfer rates and apparatus controls are gameplay approximations.

Helium has two finite reservoirs. A pulse transfers at most the available atoms,
and reversing a pulse reverses the direction. Their sum always equals the input
cell's atom count; extraction merges the reservoirs into the original cell
without changing isotope identity. Flow comparator signal is 10 for a nonzero
superfluid response, 1 for a nonzero normal response, 0 for no transfer.
It reports the last pulse; a warm/unpowered reset clears it.
This is a calibrated conductance demonstration, not a fitted viscosity curve.
The superfluid component is approximated as inviscid; the normal component,
critical velocity, turbulence, fountain effect and detailed He-3 A/B structure
are not simulated. Warm helium is a normal reference; liquid/gas coexistence is
not resolved. Both fixtures use 1000 Pa and accept only the low-pressure
0–10000 Pa reference window; Tc's pressure variation inside that narrow window
is neglected. This is not a helium equation of state or universal phase boundary.

The finite helium count (up to 10^12 atoms) represents a microscopic reference,
not a cubic metre of liquid. Continuum channel flow is an instrumentation
approximation at that sample scale. Rb-87 means Z=37, N=50, not natural-isotope
rubidium asserted to be pure. No other rubidium isotopes are silently separated.

BEC fraction uses the ideal harmonically trapped-gas expression
N0/N = max(0, 1 - (T/Tc)^3), not a claim that Tc is universal or that superfluid
helium's condensate fraction is the same. Tc is a calibration of the chosen
2000-atom trap. At 50 nK the readout is about 0.975, comparator 14/15.
No collision halo, laser optics, atom loss, many-body dynamics, coherence-based
communication or entanglement transport is simulated. Disabling the trap removes
the modeled coherent state immediately; the reference holder retains its finite
atom inventory under the apparatus's separate ordinary-sample capture abstraction.

## Electrical and magnetic accounting

The loop fixture has L = 0.001 H, a normal-state R = 0.001 ohm and a maximum
externally seeded I = 1 A. These are apparatus choices, not intrinsic material
conductivity, hardness, critical-current density or wire geometry measurements.
No current above the fixture's 1 A range can be injected.

In the admitted superconducting regime, modeled DC R is zero: current persists.
Outside it, I(t) = I0 exp(-Rt/L). The change in stored energy L I² / 2 is
accumulated as heat. Heating/extraction or a field-control quench dissipates all
remaining stored energy once. Repeated seed pulses supply only the deficit to
1 A, recording that additional external energy; they do not repeatedly multiply
the current. A full initial seed stores 0.0005 J.

The ledger enforces stored joules + accumulated heat joules = external seed
joules (within rounding). NBT contains the finite source, reservoirs,
conditions, timestamp, current and energy ledger. Nonfinite/out-of-range values
are rejected/clamped; a forged invalid energy budget cannot initialize current.
Save/reload and deferred unloaded-time settlement preserve these invariants.

The seed's joules belong to an externally powered calibrated experiment. FE is a
separate gameplay unit with **no asserted SI-joule conversion**. Maintaining cold
conditions, operating field/trap controls and refrigeration efficiency are not a
complete thermodynamic/Carnot model. The bench exports no FE or heat-derived power.

Pb uses Bc(T) = Bc(0)[1-(T/Tc)^2]. Nb uses the same fixture-envelope shape with
a deliberately conservative 0.05 T zero-temperature cutoff: this is NOT Nb's
measured Hc1, Hc2 or complete superconducting boundary. Leaving that fixture
envelope deliberately disables the experiment and dissipates its loop current;
it does not claim Nb must become an ordinary metal at 0.1 T.

Meissner behavior is a bounded internal-field measurement: internal B = 0 in the
admitted superconducting regime, external B otherwise. No full Maxwell solver,
flux pinning, magnetic levitation, remote entity forces or ideal shielding of an
entire Minecraft chunk is claimed. No environmental radiation, block damage or
explosions occur, so this feature introduces no new grief hazard.

## Sources and unknowns

- [NIST Technical Note 1334](https://nvlpubs.nist.gov/nistpubs/Legacy/TN/nbstechnicalnote1334.pdf):
  helium-4 liquid properties; lambda reference 2.1768 K at 5041.8 Pa. The mod
  deliberately uses the rounded low-pressure 2.17 K calibration.
- [Manchester, Liquid Helium chapter](https://pure.manchester.ac.uk/ws/portalfiles/portal/283104133/FULL_TEXT.PDF):
  helium-3 near-SVP transition approximately 0.92 mK; 0.93 mK is the rounded
  calibration here, with pressure-dependent phases outside scope.
- [Nobel Prize 1996](https://www.nobelprize.org/prizes/physics/1996/summary/):
  experimentally discovered superfluidity in helium-3.
- [NIST, BEC: First 70 Years](https://www.nist.gov/publications/bose-einstein-condensation-dilute-gas-first-70-years-and-some-recent-experiments):
  experimental onset near 170 nK and an approximately 2000-atom condensate.
- [NIST, dressed rubidium-87](https://www.nist.gov/news-events/news/2009/02/dressed-rubidium-atoms-may-reveal-clues-exotic-computing):
  Rb-87 condensates.
- [NASA superconductivity supplement](https://ntrs.nasa.gov/api/citations/19960021632/downloads/19960021632.pdf):
  tabulated Pb critical temperature and field.
- [High-purity niobium measurements](https://arxiv.org/abs/physics/0403045):
  measured Tc around 9.26 K and type-II fields.
- [Meissner screening in niobium](https://pmc.ncbi.nlm.nih.gov/articles/PMC11401876/):
  distinction between Meissner, mixed state, Hc1 and higher fields.

These values are reference calibrations, not high-precision universal fits.
Actual measured density, heat capacity, optical response, viscosity/normal
conductivity curves, loop dimensions and parameter uncertainties are not supplied
by Elementarium's identity API and are **unknown/unmodeled here**, rather than
fabricated measurements. The low-field cutoff, pressure admission windows and
instrument resistance/inductance are explicitly fixture choices.

## Verification

Run the established build and dedicated-server GameTests with Java 17:

    ./gradlew.bat build runGameTestServer --offline --console=plain

Seven quantum GameTests cover all profile thresholds/evidence and invalid values,
both isotope flow/atom conservation and extraction, trap/heating BEC response,
actual server-ticked persistent/resistive current, Meissner quench and joule
accounting, save/reload and unpaid elapsed time, malformed NBT, Elementarium
ingot identities, recipe/advancement loading, model/language JSON and original PNG
assets, and removal of an active bench with exactly one finite sample drop.
The full suite also exercises the earlier ice/isotope, antimatter,
dark-matter, quark/muon and Mars systems.

Actual final run: `build runGameTestServer --offline --console=plain` completed
with **BUILD SUCCESSFUL in 1m 49s** and **all 28 required GameTests passed**,
including these seven quantum tests. Log: `build/quantum-tests-final.log`.
`build` also compiled client sources and produced the reobfuscated distribution
`build/libs/marsmodterra-1.0.0.jar`; its quantum classes, profiles, recipe,
advancement, models and PNGs were checked in the archive. Gradle's ordinary
`test` task is NO-SOURCE; the actual automated simulation tests are Forge GameTests.

Implementation files: `QuantumModel.java` plus `matter/quantum.json` hold the
validated reference profiles; `QuantumContent.java` registers the bench and
ordinary reference items; `QuantumBenchBlock.java` handles server interactions,
comparator output and extraction on removal; `QuantumBenchBlockEntity.java`
owns conditions, finite material and the electrical ledger. `MatterContent.java`
wires them into startup and the creative tab. `QuantumTests.java` contains the
seven dedicated-server tests. Resource additions provide the crafting recipe,
advancement, loot, pickaxe tag, localization, active/inactive models and six PNGs.
`scripts/Generate-QuantumTextures.ps1` reproducibly generates the original art.
The README and implementation ledger link this stage's controls and limitations.

Fresh interactive client rendering and player exploration are a separate manual
check; compiling the client and running a dedicated test server cannot establish
those passed. No JEI/REI integration exists in this checkout. Full thermodynamic
simulation, production lasers/dilution refrigerators, global superfluid fluids,
real circuit networks and the optional degenerate Fermi gas remain outside this
stage. Family H and the Jovian addendum remain outstanding.
