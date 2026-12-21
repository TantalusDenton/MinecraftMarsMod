# Dark matter: hypothetical candidate and detector

## Scope and evidence

Dark matter's particle identity has not been experimentally established. This addon
therefore implements a SPECULATIVE cold, neutral, nonluminous, chemically inert
candidate. It is not a new confirmed chemical element or an Elementarium material.
The unknown particle mass and density remain null in the JSON profile.

Registered IDs:

- marsmodterra:dark_matter_cloud — invisible, non-colliding experimental source entity.
- marsmodterra:dark_matter_detector — craftable ordinary instrument block.
- marsmodterra:dark_matter_calibration_card — consumable Survival calibration control.

The detector block is made of ordinary material and has normal collision. The
candidate itself has no block, voxel collision, visible renderer, pickup/drop,
glowing texture or emitted light. The paper card is an instrument control, not
dark matter stored in paper. There is no chemical conversion, antimatter interaction,
fire reaction, energy generation or hypothetical electromagnetic bottle.

This stage reuses Forge registries, block entities, input-only Forge Energy,
item/block models, localization and the existing GameTest source set. No loader,
Elementarium registry or prior matter system is replaced.

## Play

Restart ./gradlew.bat runClient to load the new content.

    /give @s marsmodterra:dark_matter_detector
    /give @s marsmodterra:dark_matter_calibration_card

Survival detector recipe: iron/glass/iron; redstone/compass/redstone;
iron/quartz/iron. The calibration card is produced by the [research fabricator](SURVIVAL.md).

Place the detector and right-click with redstone to add 2000 FE (dust is consumed
outside creative). Forge Energy cables may also supply the instrument.
Right-click a nearby surface with the card to initialize a reference
cloud above it; Survival use consumes the card. At most four calibration clouds may be initialized within eight
blocks of that location. The cloud is intentionally invisible. This is a chosen
experimental initial condition, not collection or manufacture of identified matter.

Right-click the detector empty-handed to measure. The chat readout says SPECULATIVE,
shows the model cloud mass in kg, reference acceleration in m/s², demonstration gain,
energy reserve, and instrument status. A comparator outputs a bounded 1–15 signal
for a supported reading. Shift-right-click empty-handed enables/disables it.

Drop a cobblestone item near the reference cloud to see a weak attraction.
Only dropped items are affected: players, mobs, blocks, inventories, fluids and
other machines are never moved or damaged by this system. Turning off the gravity
demonstration in configuration retains detector readings.

## Physics and scaling

The assumed cloud mass is positive and defaults to 1 kg, capped at 1 kg. This is
total mass for a hypothetical calibration distribution, NOT a measured candidate
particle mass or a claim that a portable kilogram of dark matter has been captured.
The chosen cloud persists for 6000 server ticks by default, then disperses out of
the modeled region. It is neither annihilated nor converted into ordinary matter.

The reference model uses softened Newtonian acceleration:

    a_reference = G M / max(r², 1 m²)
    G = 6.67430 × 10^-11 m³ kg^-1 s^-2

One block is treated as one metre. It is a static local-field approximation, not
full general relativity, self-consistent gravitational clustering, a measured
dark-matter density distribution, or an instrument sensitivity prediction.
The idealized instrument knows the simulated candidate source; it does not
identify unknown real particles or claim an actual discovery.

An optional visible gameplay effect multiplies reference acceleration by a
gain capped at 10^8. With one one-second update, the velocity increment in
blocks/tick is a_reference × gain / 20. This is capped again at 0.002 blocks/tick.
Direction is toward the source. Zero distance gives zero impulse rather than a
singularity. Outside six blocks there is no impulse.
The gain is explicitly a demonstration scale, not a physical dark-matter property.
Comparator output is an instrument signal, not produced electrical energy.
No kinetic-energy harvesting or FE-output API is provided.

Each powered detector samples loaded candidate entities within six blocks once
per second, with instrument phases distributed by position. Interacting performs
an additional paid observation. A reading costs 20 FE. No global world/block scan
or forced chunk load occurs. Each sample changes at most 16 dropped items.
Each dropped item also stores a shared one-second impulse budget: multiple
detectors/sources or repeated interaction cannot stack forces in the same bucket.
The budget survives item save/reload. Other mods' forces are not clamped or erased.
Local entity-list queries still cost more in areas containing extremely many
entities; no constant-time performance guarantee is claimed.

## Noninteraction and persistence

The cloud bypasses voxel and fluid physics and does not run ordinary fluid-pushing
or fire logic. Its damage handler ignores explosions, fire and ordinary damage
sources. There are no chemical/reaction hooks. Default dark matter is not a target
for the antimatter reaction model. Destroying the ordinary detector is separate
from interacting with its hypothetical candidate.

Cloud mass, profile identity and absolute expiry time are saved. An expired cloud
cannot be detected, even before its next entity tick; its next active tick removes
it. Expiry is based on server overworld game time and does not advance while the
server is off. Chunk unloading does not restart its lifetime.
Changing to an incompatible candidate ID invalidates saved calibration clouds.
No offline observations or impulse debt accumulate.

Detector energy/status persist but readings are deliberately cleared on reload,
so no removed or expired source produces a stale signal. The detector has no
matter inventory, capture, extract, or reproduction operation.
Vanilla administrator deletion commands remain available for calibration entities.

## Configuration

World serverconfig/marsmodterra-dark-matter.toml:

- itemGravityDemonstration — default true; dropped-item demonstration only.
- gravityDemonstrationGain — 0 to 10^8, default 10^8.
- calibrationCloudMassKg — 10^-6 to 1 kg, default 1.
- calibrationCloudLifetimeTicks — 100 to 72000, default 6000.

The bundled data/marsmodterra/matter/dark_matter.json describes the one supported
candidate. Charged, luminous or chemically reactive profiles are rejected.
Alternative self-interacting and axion-like candidates are not implemented.

## Tests

DarkMatterTests checks speculative labels and unknown properties, positive/bounded
source mass, inverse-square reference acceleration, softening/radius/impulse limits,
actual powered detection and comparator signal, actual item attraction and stacking
protection, input-only FE, unpowered behavior, stale-reading removal,
cloud expiry, entity serialization, non-collision/invisibility, heat/damage immunity,
absence of antimatter annihilation, and persistent per-item force budgets.
Existing Mars, ice, isotope and antimatter tests remain regression coverage.

Actual verification: build and all fourteen required GameTests passed, including
the prior eleven regression tests. Resource JSON and dark-matter localization keys
validated. Log: build/dark-matter-tests.log. A fresh client/manual GUI session was
not run for this stage; client renderer registration was compiled with the build.

## Sources and remaining limits

- CERN, dark matter and indirect gravitational evidence:
  https://home.cern/science/physics/dark-matter/
- NIST/CODATA gravitational constant:
  https://physics.nist.gov/cgi-bin/cuu/Value?bg

No direct recoil detector, capture mechanism, real particle cross section,
self-interacting profile, axion field, cosmological simulation, astronomical
world generation or lensing renderer is claimed. The machine is a specialized
detector for an explicitly initialized hypothetical gravitational calibration source.
