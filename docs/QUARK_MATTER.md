# Strange matter, strangelets and quark-gluon plasma

## Implemented content and evidence

The addon now registers:

- marsmodterra:strange_matter_sample — SPECULATIVE microscopic quark-matter candidate.
- marsmodterra:strangelet_sample — SPECULATIVE small up/down/strange quark droplet.
- marsmodterra:quark_gluon_plasma_sample — EXPERIMENTALLY_ESTABLISHED physical state,
  represented by a time-expanded experimental cell.
- marsmodterra:quark_containment_chamber — specialized machine with input-only Forge Energy.
- marsmodterra:hadronic_residue — finite outcome ledger; not macroscopic ore or fuel.

Strange matter's absolute stability is an open hypothesis. Neither strangelet
existence nor stable bulk strange matter is asserted as experimentally established.
Their quark fractions, measured density, binding energy and half-life are unknown.
The JSON leaves measured density and half-life null. Qualitative composition and
evidence labels appear in tooltips.

QGP is experimentally established in heavy-ion collisions. That does NOT establish
the possibility of a portable long-lived QGP bottle. The chamber's containment is
explicitly marked SPECULATIVE even when the physical state is established.
None of these states is a freely placeable block, naturally generated mineral,
ordinary fluid tank content, chemical element or permanently stable ingot.

This stage reuses the existing Forge registrations, item NBT, creative tab,
local-machine patterns, input-only Forge Energy and GameTests. Elementarium has
no quark phase, nuclear containment, accelerator or reaction-machine abstraction.
Its existing elements and material forms are preserved; no fictional chemical
element called strange matter is added to its periodic table.

## Play instructions

Restart ./gradlew.bat runClient to load this stage.

    /give @s marsmodterra:quark_containment_chamber

Place the chamber and right-click with redstone to add 20000 FE per dust.
Iron ingots apply the high-pressure strange-candidate preparation preset.
Blaze powder applies the high-energy-density QGP preset. Presets can only be set
when the machine is empty; their reagent is consumed outside creative.

Prepare the machine BEFORE obtaining a transient sample:

    /give @s marsmodterra:strangelet_sample
    /give @s marsmodterra:strange_matter_sample
    /give @s marsmodterra:quark_gluon_plasma_sample

Right-click the chamber with the cell to transfer its finite charge. Empty-hand
right-click reads state, evidence, baryon count, mass proxy, conditions, FE and
settled thermal budget. Shift-empty-hand extracts a supported cell or settled residue.
Extracting a still-active sample costs an additional one-second support charge.
Transfer never renews its absolute deadline.

Snowballs set ordinary ambient conditions and disable the specialized field:
an occupied chamber immediately relaxes/hadronizes and retains the charge as residue.
Shift-use a sample on another surface to deliberately abandon support; the cell
becomes a hadronic-residue record. Samples also settle automatically when their
deadline passes in a player inventory or as a dropped item.

Survival chamber recipe: iron/glass/iron; redstone/lodestone/redstone;
iron/blast-furnace/iron. Version 1.1.0 adds [Survival beam production](SURVIVAL.md)
with finite feed, paid energy and direct delivery into a prepared adjacent chamber.
Detailed accelerator transport and identified-hadron extraction remain abstracted.

## Sample scale, physical conditions and approximations

Strangelet and QGP cells contain at most 1000 net-baryon equivalents.
The larger strange-matter candidate contains at most 1000000.
The rest-mass proxy is count × proton mass (~1.67e-27 kg per baryon).
The largest charge is therefore only ~1.67e-21 kg, never a cubic metre of
nuclear-density material. Binding-energy corrections, meson populations,
quark/antiquark pair counts and individual hadron yields are not resolved.
The conserved quantity in this abstraction is net baryon number, not total particle
count or exact rest mass. The code does not claim a full QCD conservation model.

The JSON uses an assumed nuclear-scale model density of 4e17 kg/m³ solely to
define a microscopic sample-volume proxy. This is not a measured constant for
strangelets or QGP. Actual measured density remains unknown in the schema.

The strange-candidate machine window requires pressure >=1e34 Pa, 1–1e10 K,
a specialized support field and available operating FE. The preset is 1e8 K and
1e34 Pa. These are conservative GAMEPLAY HYPOTHESES for an extreme-condition
experiment, not measured phase boundaries, a real engineering design, or a claim
that strangelets require those exact conditions if they exist.

The QGP window requires 2e12–4e12 K, energy density >=1.6e35 J/m³ (roughly
1 GeV/fm³), a support field and available FE. Its preset is 2.5e12 K,
2e35 J/m³ and 6e34 Pa. Temperature and energy density are independently checked;
pressure alone cannot turn an ordinary sample into QGP. The operating window is
an educational approximation near heavy-ion/QCD scales, not an exact equation
of state. The field/pressure apparatus is fictional; it is not ordinary magnetic
confinement of individual quark color charge.

Laboratory collision QGP persists for order 10^-23 s. Its default game pulse is
40 ticks (two server seconds): an explicit enormous time expansion for observation,
not a physical lifetime or radioactive half-life. Strange candidates default to
600 support ticks; this is an assumed simulation validity period, not an inferred
decay measurement. The conservative default settles them to hadrons rather than
assuming indefinite stable strange matter.

QGP cooling or loss of energy-density/support requirements immediately hadronizes.
Cold strange candidates also relax if their model support is lost. QGP is never
automatically converted into stable strangelets. No hypothesis of universal
ordinary-matter conversion is implemented.

## Energy, safety and persistence

The chamber receives FE but cannot output it. FE and consumed reagents are gameplay
operating costs. The Survival fabricator separately records its declared
production-joule calibration and creation budget; chamber operating FE does not
redefine that ledger. No machine outputs harvested FE or manufactures unbounded mass.

On QGP insertion, a finite thermal proxy is recorded:

    E_thermal_proxy = initial energy density × (mass proxy / model density)

Cooling retains that initial proxy in a settled-energy ledger; changing the
readout's temperature does not erase it. The ledger is transferred to residue.
This is not conversion of the entire sample rest mass through E=mc².
Strange-candidate binding/decay energy is unknown and no release is assigned.
Transfer may recompute the educational QGP proxy from the receiving environment;
the model does not simulate compression/heating work or calorimetric measurements.
No ledger joules are recoverable as FE, heat engines or fuel, so this cannot form
an energy-producing cycle.

Failure emits four local smoke particles. There are no explosions, damaging
radiation entities, block edits, fluid spread or scans of neighboring matter.
No cascading conversion, gravitational collapse or strangelet catalyst exists.
Surrounding stone and other blocks remain ordinary. Machine breaking settles its
one charge first and drops one finite residue; ordinary machine loot has no
stored sample or FE. Destroying a dropped cell marks it settled before deletion;
Minecraft item deletion/despawn is not a recoverable physical process.

Each capsule and machine serializes its baryon budget, state and absolute deadline.
Machines also store conditions, FE, initial thermal proxy, settled energy and
transition count. A transfer clears the donor budget before the receiver item is
returned. Expired cells cannot be admitted as active samples. Repeated settlement
and extraction do not duplicate residues or repeat transitions.

The chamber checks only itself, every five ticks, and on interaction. No global
simulation, force-loading or offline tick-replay exists. Server game time spent
unloaded is accounted for when next observed; real time while the server is off
does not advance the sample. Repeated insertion/extraction cannot extend a pulse.

World serverconfig/marsmodterra-quark-matter.toml sets strangeSampleTicks,
plasmaPulseTicks and containmentFEPerSecond. These tune observation/support scales
only. All world-damage effects remain disabled unconditionally for this family.

## Tests

QuarkMatterTests checks evidence/unknown-property distinctions, microscopic mass
limits, atmospheric rejection, field/temperature/energy-density requirements,
cooling to residue, exact baryon-budget preservation, finite thermal bookkeeping,
no neighboring conversion, input-only energy, transfer deadlines/costs, reload
and repeated-extraction protection, capsule expiry, and an actual server-ticked
short QGP pulse. Previous Mars, ice, isotope, antimatter and dark-matter tests remain.
Run ./gradlew.bat build runGameTestServer --offline --console=plain.

Actual verification: the initial run failed definition validation after the
composition schema changed. The aligned final build passed all eighteen required
GameTests, including the prior fourteen regressions and the real server-ticked
QGP pulse. Log: build/quark-matter-final.log. Resource JSON, sample model presence
and English language keys validated. A fresh client/manual GUI session was not
run for this stage; client-side models are resource-validated rather than visually inspected.

## Sources

- CERN, heavy ions and QGP:
  https://home.cern/science/physics/heavy-ions-and-quark-gluon-plasma
- CERN ALICE:
  https://home.cern/science/experiments/alice/
- CERN, collision QGP lifetime:
  https://home.cern/atlas-observes-top-quarks-lead-lead-collisions/
- CERN, measured QGP effective temperature:
  https://home.cern/hearing-sound-quark-gluon-plasma/
- Brookhaven, QGP energy-density scale:
  https://www.phenix.bnl.gov/phenix/WWW/publish/frawley/new_grad_students_2006.pdf
- Theoretical strangelet/hypermatter discussion and unproven stability:
  https://www.star.bnl.gov/~jberger/publications/PASI_2002/hstoecker_pasi2002.pdf

This implementation does not establish strangelet existence, compute a QCD
equation of state, conserve every particle species, or provide a real-world
containment blueprint. Those limitations are reflected in evidence and provenance.
