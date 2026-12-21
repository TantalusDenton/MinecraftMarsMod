# Antimatter implementation

This addon uses the existing Forge registries, creative tab, block-entity patterns,
item NBT, resource conventions and GameTest infrastructure. Elementarium has no
antimatter, trap or energy machine API; the extension uses standard Forge Energy.
Existing Elementarium content, ice and isotopes remain unchanged.

## Registered content

- marsmodterra:positron_capsule
- marsmodterra:antiproton_capsule
- marsmodterra:antihydrogen_capsule
- marsmodterra:antimatter_sample — configurable charge, antihydrogen species
- marsmodterra:antimatter_trap — craftable powered vacuum trap

The four items represent sealed supported vacuum transfer vessels, not antiparticles
touching a material container wall. They cannot place solid antimatter blocks.
Charged particles use electromagnetic confinement. Neutral antihydrogen needs a
magnetic-minimum trap, vacuum and cryogenic conditions. No ordinary field is
treated as sufficient just because an antiatom is present.

All species are EXPERIMENTALLY_ESTABLISHED. Particle masses are positive; no
antigravity is implemented. The capsule has ordinary Minecraft item gravity.

## Try it

Start ./gradlew.bat runClient with Java 17. Creative laboratory samples:

    /give @s marsmodterra:antimatter_trap
    /give @s marsmodterra:positron_capsule
    /give @s marsmodterra:antiproton_capsule
    /give @s marsmodterra:antihydrogen_capsule

Place the trap. Right-click with redstone to add 10000 FE (consumes dust in survival).
Right-click with iron to run the charged-particle vacuum preparation preset.
For antihydrogen, use blue ice instead to run the specialized neutral-trap/cryogenic
preparation preset, then insert a capsule by right-clicking the trap.
Preparation cannot be changed while occupied.
Read trap status with an empty-hand right-click.
Shift-right-click empty-handed to transfer the charge back to a supported capsule.
Transfer is rejected if there is not enough FE to prepay its full support duration.
Shift-right-click with a stick deliberately disables containment and triggers wall contact.

A capsule shift-used on a solid block exposes its charge to matter in that block.
Otherwise it stays supported: merely holding it alongside ordinary inventory items
does not count as contact through the vacuum trap.
The capsule timer starts on its first server inventory/dropped-item tick or use.
Support defaults to 1200 server game ticks. Expiry causes contact with its own vessel
wall, consumes the charge and leaves an empty vessel with its recorded energy.
Fire/explosion destruction of an item entity also triggers vessel-wall contact.
Ordinary Minecraft item despawn/deletion is not a physical process and is not
modeled as a recoverable annihilation event.

The trap recipe is iron/glass/iron; redstone/lodestone/redstone; iron/copper/iron.
The trap accepts Forge Energy on all sides and never outputs FE. There is no
survival antiparticle production recipe: a future accelerator must account for
production and capture costs before this can become a survival production chain.

## Physical quantities versus gameplay

c = 299792458 m/s exactly. Positron mass = electron mass,
9.1093837139e-31 kg; antiproton mass = proton mass, 1.67262192595e-27 kg.
Charges in units of e are +1, -1, and 0 respectively.
Antihydrogen ground-state mass is approximated as proton + electron mass minus
13.5984346 eV/c² of binding energy. Same positive mass is assigned to its counterpart.
These rounded reference masses do not model collision kinetic energy or detailed
atomic/nuclear binding corrections in arbitrary target materials.

For n matched particle/counterparticle pairs:

    antimatter mass = n m
    ordinary mass consumed = n m
    released rest energy = (n m + n m) c²

Insufficient counterpart counts cause only the available pairs to react;
incompatible elementary targets do not react. Solid wall contact assumes enough
matching electrons/nucleons, with a microscopic equal ordinary-mass budget.
This is a subvoxel mass ledger, not removal of a whole cubic-metre block.
For antiatoms, the wall is treated as an equivalent electron/nucleon reservoir;
this is not a claim that every wall contains free hydrogen atoms.
No reactions with dark matter or arbitrary nonmaterial fields are registered.

The ledger assigns 25% of release to deposited heat/radiation proxy and 75% to
escaping energy. This is a calorimeter gameplay coupling, not a measured universal
branching ratio. Positron annihilation is labeled gamma photons; baryon annihilation
is labeled mesons followed by photons/leptons/neutrinos. Daughter particles are not
spawned as persistent entities. Neither deposited nor escaping joules become FE.
The heat and ordinary-mass ledgers are visible in the trap readout; no global
temperature/radiation transport or nuclear reaction cascade is simulated.

Default charge is 10^6 particles. Counts are configurable but hard-capped at 10^12.
These correspond to tiny masses, never cubic metres of nuclear-density matter.
Maximum rest-energy release for antihydrogen at the hard cap is about 301 J,
approximately half from the target. Default charge gives about 0.000301 J.
Small particle flashes are a visibility aid, not a realistic human-eye brightness.

Vacuum <=1e-7 Pa is required; the preparation proxy supplies 1e-9 Pa.
Neutral trapping additionally requires <=0.5 K and the specialized field mode.
The neutral preset is 0.1 K. Consuming blue ice is a recipe abstraction for running
cryogenic equipment; vanilla blue ice does not physically produce subkelvin cooling.
FE costs and redstone charging are gameplay scales, not SI production work.

## Server safety, persistence and limits

SERVER configuration is saved in each world's serverconfig/marsmodterra-server.toml:
defaultParticles, capsuleTicks, containmentFEPerSecond, entityDamage,
contactBlockDamage, maximumEntityDamage.
Default entity and block damage are both false.

Each event has at most 24 smoke particles and one flash. There are no explosions,
fire placement, persistent radiation entities, scheduled reaction chains or area
block scans. Opt-in entity damage affects at most 16 living entities within three
blocks, capped at eight health points by configuration and proportional to deposited
joules/1000. At the charge cap this is a small effect.
Opt-in block damage removes only the explicit contact block, with no drops, only
above 1000 deposited J; it cannot currently reach that threshold with the charge cap.
It never removes block entities or unbreakable blocks. Explicit player contact obeys
build/spawn protection and Forge's cancellable BreakEvent. Vessel failure never
destroys blocks even if that option is enabled.

Both item and machine clear the charge before applying effects. Failure counters and
energy records survive reload. Repeated settle/fail calls on an empty vessel do
nothing. Broken machines annihilate the charge rather than dropping a duplicated
filled trap. Ordinary machine loot contains no charge or energy.

Loaded traps settle once per second. Their last accounting time is serialized,
so unpaid support time during chunk unloading is charged on the next active tick
or interaction. Insufficient reserve leads to one wall-contact event, not a replay
for every missed second. Capsule deadlines likewise do not reset on save/reload.
Time is server overworld game time; real time while the server is off is not counted.
Chest-contained capsules settle on next use/tick, not by scanning every inventory.
Transfer deducts support FE immediately; repeated insertion/extraction cannot renew
a capsule for free. Input-only FE also prevents annihilation/containment power loops.
As with normal Minecraft inventories, process crashes before a world save can roll
back recent state; this is not an external transactional persistence system.

## Tests

AntimatterTests covers positive masses/charges, matched and incompatible contacts,
both reacting masses, conserved energy partition, vacuum and neutral-field conditions,
actual trap insertion/extraction, prepaid support, input-only FE, elapsed unloaded
support failure, save/reload and repeated-failure protection, capsule expiry, contact,
item-entity destruction and default world protection. Existing eight tests remain.
Run ./gradlew.bat build runGameTestServer --offline --console=plain.

Actual result: build and all eleven required GameTests passed, including the existing
eight regression tests. The final run also covers destroyed-capsule contact.
Log: build/antimatter-final.log. Resource JSON, language keys and capsule model
presence validated. A fresh client session/manual GUI test was not run for this stage.

## Sources

- CERN overview of charged traps and neutral antihydrogen:
  https://home.cern/science/physics/antimatter/
- Neutral magnetic-minimum trapping:
  https://alpha.web.cern.ch/2-trapping-antihydrogen/
- ALPHA-g observed antihydrogen falling under gravity:
  https://home.cern/alpha-experiment-at-cern-observes-the-influence-of-gravity-on-antimatter/
- CODATA 2022 constants:
  https://physics.nist.gov/cuu/pdf/wallet_2022.pdf

Trap threshold, calorimeter coupling and support lifetime are explicitly gameplay
parameters rather than claims about particular laboratory trap designs.
