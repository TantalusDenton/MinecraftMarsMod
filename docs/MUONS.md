# Muons, antimuons and transient muonic matter

## Content and integration

Registered IDs:

- marsmodterra:muon_sample — negative muon, EXPERIMENTALLY_ESTABLISHED.
- marsmodterra:antimuon_sample — positive antimuon, EXPERIMENTALLY_ESTABLISHED.
- marsmodterra:muonic_atom_sample — specifically muonic hydrogen, EXPERIMENTALLY_ESTABLISHED.
- marsmodterra:muonic_water_sample — SPECULATIVE experimental molecular-state
  abstraction for a stopped negative muon in water, NOT stable bulk muonic water.
- marsmodterra:muon_spectrometer — craftable decay/capture observation machine.

Spent cells retain their original registry ID and provenance but display the name
Settled Muon Decay/Capture Record. They are records of finite outcomes, not new
permanent room-temperature matter. No muonic water block/fluid is registered.

This stage reuses Forge registries, creative inventory, samples and item NBT,
machine-local block entities, input-only Forge Energy, localization/resources,
and the existing GameTest source set. Existing Elementarium hydrogen/oxygen
identities and the earlier protium isotope cells are reused for host preparation.
No new chemical element called muon is put into Elementarium's periodic table.
Its installed version has no beam-source, capture, or decay-machine API to extend.

## How to use

Restart ./gradlew.bat runClient.

    /give @s marsmodterra:muon_spectrometer
    /give @s marsmodterra:muon_sample
    /give @s marsmodterra:antimuon_sample
    /give @s marsmodterra:muonic_atom_sample
    /give @s marsmodterra:muonic_water_sample

Prepare the spectrometer before obtaining short-lived samples.
Right-click redstone into it to add 2000 FE; dust is consumed outside creative.
Forge Energy input is also supported. A spectrometer recipe is
iron/glass/iron; redstone/copper/redstone; iron/quartz/iron.

Select an empty machine's target:

- Iron ingot: free-beam observation mode (no host).
- Protium isotope cell: hydrogen target for forming muonic hydrogen from negative muons.
- Water bucket: water/oxygen target for the experimental muonic molecular-state model.

Preparation consumes its reagent outside creative. A water bucket returns its empty
bucket; up to 10^6 target units are retained in the local model, with the bulk excess
excluded/discarded. A protium cell supplies at most 10^6 of its actual stored atoms.
Unused target material cannot be recovered as extra cells or buckets.
These are sample preparation abstractions, not exact macroscopic host-fluid simulation.

Right-click the machine with a muon cell to transfer the charge.
Only negative FREE muons can bind to the prepared hydrogen/water target.
An antimuon is not substituted for an electron in a muonic hydrogen atom.
Positive-muon/electron muonium is a different species and is not implemented here.
Already bound reference samples may be observed in free-beam mode.
Preparing a different target while a charge is inside is rejected.

Empty-hand right-click reads active population and decay/capture outcomes.
Shift-empty-hand transfers the finite charge/record out once. Reloading and transfer
preserve age and outcomes; they never provide a fresh lifetime or new muons.
Breaking the ordinary instrument drops its one finite sample/record.

Version 1.1.0 adds [paid Survival muon/antimuon beams](SURVIVAL.md). The fabricator
delivers directly into an adjacent prepared spectrometer, funding opposite-charge
pair rest energy and assigning the partner to a beam dump. Detailed accelerator
efficiency and transport remain abstracted. Creative references still initialize
1000 muons for debugging; they are not required for Survival.

## Mean lifetimes and time scaling

The free muon/antimuon mean lifetime is 2.1969811e-6 s (~2.197 microseconds);
it is NOT a half-life. The corresponding half-life is mean lifetime × ln(2).
Muon mass reference is 105.6583755 MeV/c², positive for both particle and antiparticle.
Their charges are -e and +e. These reference properties are separate from gameplay.

Default scaling: 40 server ticks represent one FREE mean lifetime. This expands
2.197 microseconds to two server seconds, a factor of about 910000.
World serverconfig/marsmodterra-muons.toml configures freeMuonMeanLifeTicks
(1–200) and spectrometerFEPerSecond. Each cell freezes its lifetime scale into NBT
when initialized, so changing config or transferring it cannot reset its history.

The code tracks a finite EXPECTED-POPULATION ensemble, not stochastic trajectories
of individually simulated particles:

    lambda_decay = 1 / real mean lifetime
    lambda_total = lambda_decay + lambda_capture
    elapsed_real_seconds = elapsed_game_ticks × free_mean_lifetime / frozen_mean_ticks
    removed = active × (1 - exp(-lambda_total × elapsed_real_seconds))
    captures = removed × lambda_capture / lambda_total
    decays = removed - captures

Remaining + decayed + hydrogen-captured + oxygen-captured equals the initial count
within floating-point precision. Counts may therefore be fractional.
After twelve free mean lifetimes, the very small remaining tail is settled using
the same competing-process fractions. This is an explicit finite-runtime cutoff,
not a claim that every actual muon decays at a fixed deadline.

Each machine updates only its own state. Item cells settle in inventories, as dropped
items, and on use; unloaded elapsed SERVER game time is settled on next observation.
The server-off real clock is not simulated. No offline tick queues or global scans
are used. Intrinsic decay/capture does not stop when machine FE runs out.
FE powers observation/admission, not prevention of weak decay.

## Correctly separated outcomes

Dominant free negative-muon decay:

    mu- -> electron + electron antineutrino + muon neutrino

Positive-antimuon decay:

    mu+ -> positron + electron neutrino + muon antineutrino

Bound negative muons can decay in orbit, leaving the host nucleus, or be captured.
The hydrogen target uses an idealized singlet capture-rate reference of 714.9 s^-1:

    mu- + proton -> neutron + muon neutrino

That process produces NO electron. Electron counts come only from negative-muon
decay events. Positive-antimuon decay produces positrons, not electrons, and the
ordinary negative-muon nuclear-capture channel is disabled for it.

For the water-target experiment, the effective stopped-muon lifetime is modeled
as approximately 1.795 microseconds. An aggregate capture proxy is derived as
1/1.795e-6 minus the free decay rate. This assumes approximately free in-orbit decay;
spin, detailed bound-state corrections and molecular transfer kinetics are omitted.
It is a target-averaged proxy, not proof of an identified stable muonic H2O species.

Negative muons in water preferentially associate with oxygen. The capture bookkeeping
therefore records an oxygen capture:

    O-16 + mu- -> excited N-16 residual + muon neutrino

The residual may emit neutrons/gammas and populate N-15/N-14 or other channels.
Branch fractions and exact final isotope yields are deliberately unresolved.
The code does not force all outcomes to a ground-state N-16 atom, a single neutron,
an electron, or an unchanged water molecule. The post-event chemistry is disrupted
and is not simulated as an ordinary persistent water cube.

Muon substitution and capture are different: in muonic hydrogen the orbital muon
replaces the electron, samples the nucleus at much smaller length scales, then
decays or captures. Merely calling an item water does not give it normal H2O chemistry.

## Safety, accounting and limitations

No neutron, electron, positron, gamma or neutrino entities are spawned.
All products are local spectrometer/cell bookkeeping, not collectible matter yields.
There is no radiation damage, explosion, block conversion, cascade, or fluid release.
No FE can be extracted. No muon-catalyzed fusion or positive-energy cycle exists.
Future fusion work would have to account for production cost, sticking, decay,
reaction rates and losses; this stage does not pretend to implement those systems.

Host preparation reserves a finite number of atom/molecule units, and admission
requires enough units for the active expected muon population. Muonic hydrogen/
water reference cells already include their microscopic host bookkeeping.
The model tracks muon event counts and host capture counts; it does not resolve
all host electrons, molecular fragments, neutron transport, exact final isotope
branches, binding energy or a complete nuclear mass-energy ledger.

Sample NBT stores current kind, initial/active population, decay/capture populations,
host units, frozen time scale, last server time and elapsed age. Invalid population
data fail closed to an empty record. Successful machine insertion drains the source
state and extraction removes the machine charge. Repeated observation at the same
time does not reroll or repeat events. Binding changes the capture environment
without renewing the existing muons' elapsed age.

## Tests and sources

MuonTests covers mean-versus-half-life behavior, population accounting, charge-conjugate
decay/neutrino products, proton versus oxygen capture, capture without automatic
electron production, evidence labels, finite host admission, age-preserving formation,
serialization, corrupt-data rejection, donor consumption, actual server-ticked
decay/capture, transfer/extraction limits, nearby block protection and input-only FE.
The earlier eighteen tests remain regression coverage.
Run ./gradlew.bat build runGameTestServer --offline --console=plain.

Actual verification: build and all twenty-one required GameTests passed, including
the earlier eighteen regressions. Log: build/muon-tests.log. Resource JSON, sample
model presence and English language keys validated. A fresh client/manual GUI
session was not run for this stage.

- PDG free-muon mass and mean lifetime:
  https://pdg.lbl.gov/2025/listings/rpp2025-list-muon.pdf
- PSI, muonic hydrogen and orbital substitution:
  https://www.psi.ch/en/ltp-muon-physics/lamb-shift-experiment-introduction
- PSI, decay versus proton capture:
  https://www.psi.ch/en/news/media-releases/the-weak-side-of-the-proton
- PSI MuCap capture-rate reference:
  https://www.psi.ch/en/cnm/2013
- Water-target capture/lifetime context, Super-Kamiokande thesis appendix:
  https://www-sk.icrr.u-tokyo.ac.jp/sk/_pdf/articles/2025/miki_dthesis.pdf
- Oxygen capture neutron-emission branches:
  https://inspirehep.net/literature/189196

No coherent stable muonic-water material, muonium chemistry, particle source,
beam transport, polarization, nuclear cross-section solver, fusion reactor or
complete particle-energy simulation is claimed.
