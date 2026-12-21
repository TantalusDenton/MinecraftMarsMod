package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.gametest.framework.*;
import net.minecraftforge.gametest.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
@GameTestHolder(MarsModTerra.MODID)
@PrefixGameTestTemplate(false)
public final class DenseMatterTests {
    private static DenseChamberBlockEntity chamber(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(0,2,0));
        h.getLevel().setBlockAndUpdate(pos,DenseMatterContent.CHAMBER.get().defaultBlockState());
        return (DenseChamberBlockEntity)h.getLevel().getBlockEntity(pos);
    }
    @GameTest(template="empty",batch="mars")
    public static void profilesEvidenceAndConditions(GameTestHelper h) {
        DenseMatterModel.validateChemistry();
        for(var kind:DenseMatterModel.Kind.values()) {
            var d=DenseMatterModel.get(kind);
            h.assertTrue(DenseMatterModel.supported(kind,d.presetKelvin(),d.presetPressurePa(),d.modelDensityKgM3(),true),"Calibrated state "+kind);
            h.assertTrue(!DenseMatterModel.supported(kind,d.presetKelvin(),101325,d.modelDensityKgM3(),true),"No ambient-pressure exotic state "+kind);
            h.assertTrue(!DenseMatterModel.supported(kind,d.presetKelvin(),d.presetPressurePa(),d.modelDensityKgM3(),false),"Special containment required "+kind);
            h.assertTrue(!DenseMatterModel.supported(kind,Double.NaN,d.presetPressurePa(),d.modelDensityKgM3(),true),"Nonfinite temperature rejected");
            h.assertTrue(!DenseMatterModel.supported(kind,d.presetKelvin(),d.presetPressurePa(),Double.POSITIVE_INFINITY,true),"Nonfinite density rejected");
            h.assertTrue(DenseMatterModel.massKg(kind,d.maximumUnits())<1e-19,"Microscopic mass, never cubic-metre nuclear matter");
            h.assertTrue(Double.isFinite(DenseMatterModel.storedModelJ(kind,d.maximumUnits())),"Finite model energy "+kind);
        }
        h.assertTrue(DenseMatterModel.get(DenseMatterModel.Kind.METALLIC_HYDROGEN).material().evidence()==MatterDefinition.Evidence.EXPERIMENTALLY_ESTABLISHED,"Fluid metallization is established");
        h.assertTrue(DenseMatterModel.get(DenseMatterModel.Kind.NEUTRON_STAR_MATTER).material().evidence()==MatterDefinition.Evidence.THEORETICALLY_SUPPORTED,"Specific n/p/e proxy is not a measured laboratory substance");
        h.assertTrue(DenseMatterModel.get(DenseMatterModel.Kind.NEUTRON_STAR_MATTER).material().si().get("densityKgM3")==null,"No fabricated measured density");
        var e=DenseMatterModel.Kind.ELECTRON_DEGENERATE_MATTER;
        h.assertTrue(!DenseMatterModel.supported(e,1e8,1e23,1e8,true),"Thermally nondegenerate low-density sample rejected");
        boolean rejected=false;
        try { new DenseMatterModel.Definition(DenseMatterModel.get(e).material(),1,2,3,1,2,1,2,1,1,1,null); }
        catch(IllegalArgumentException ex) { rejected=true; }
        h.assertTrue(rejected,"Schema rejects density calibration outside range");
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void fermiGasLimitsAndPositiveEnergy(GameTestHelper h) {
        double m=AntimatterPhysics.ELECTRON_KG;
        var low=DenseMatterModel.fermiGas(1e25,m); var twice=DenseMatterModel.fermiGas(2e25,m);
        h.assertTrue(Math.abs(twice.pressurePa()/low.pressurePa()-Math.pow(2,5.0/3))<1e-10,"Nonrelativistic n^(5/3) pressure");
        h.assertTrue(Math.abs(low.kineticEnergyDensityJm3()/low.pressurePa()-1.5)<1e-12,"Nonrelativistic kinetic energy is 3P/2");
        var high=DenseMatterModel.fermiGas(1e47,m); var high2=DenseMatterModel.fermiGas(2e47,m);
        h.assertTrue(Math.abs(high2.pressurePa()/high.pressurePa()-Math.pow(2,4.0/3))<0.0001,"Ultrarelativistic n^(4/3) limit");
        h.assertTrue(Math.abs(high.kineticEnergyDensityJm3()/high.pressurePa()-3)<0.01,"Ultrarelativistic kinetic energy approaches 3P");
        for(var kind:new DenseMatterModel.Kind[]{DenseMatterModel.Kind.ELECTRON_DEGENERATE_MATTER,DenseMatterModel.Kind.NEUTRON_STAR_MATTER}) {
            var d=DenseMatterModel.get(kind); var gas=DenseMatterModel.dominantGas(kind,d.modelDensityKgM3());
            h.assertTrue(gas.pressurePa()>0 && gas.kineticEnergyDensityJm3()>0 && gas.fermiTemperatureK()>10*d.presetKelvin(),"Cold degenerate fixture "+kind);
        }
        boolean rejected=false; try { DenseMatterModel.fermiGas(Double.NaN,m); } catch(IllegalArgumentException e) { rejected=true; }
        h.assertTrue(rejected,"Invalid fermion density rejected"); h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void isotopeCompressionConservationAndDecompression(GameTestHelper h) {
        var c=chamber(h);
        for(String isotope:new String[]{"protium","carbon_12"}) {
            var source=IsotopeContent.cell(isotope,IsotopeSampleItem.DEFAULT_ATOMS);
            h.assertTrue(c.insert(source) && source.isEmpty(),"Exactly one source cell transferred");
            h.assertTrue(!c.active() && c.signal()==0,"Ordinary input alone is not exotic");
            c.charge(20000);
            h.assertTrue(c.runPreset() && c.active(),"Controlled pressure/temperature activates sample");
            h.assertTrue(c.units()==DenseMatterModel.get(c.kind()).maximumUnits(),"Only capped microscopic portion compressed");
            if(isotope.equals("protium")) h.assertTrue(c.conductivitySm()==200000,"Metallic fluid conductivity reference");
            else h.assertTrue(c.supportPressurePa()>1e21 && c.conductivitySm()==0,"Electron degeneracy measurement, no invented conductivity");
            var pos=c.getBlockPos(); var block=h.getLevel().getBlockState(pos);
            h.assertTrue(block.getValue(DenseChamberBlock.ACTIVE) && block.getAnalogOutputSignal(h.getLevel(),pos)>0,"Rendered/comparator state");
            double supplied=c.inputJ(); c.disableContainment(); c.vent();
            h.assertTrue(!c.active() && c.storedJ()==0 && c.dissipatedJ()==supplied,"Safe relaxation occurs once, not repeatedly");
            var restored=ItemStack.of(c.extract().save(new CompoundTag()));
            h.assertTrue(restored.is(IsotopeContent.ITEMS.get(isotope).get()) && IsotopeSampleItem.atoms(restored)==IsotopeSampleItem.DEFAULT_ATOMS,
                "Active and buffered atoms all return once, with isotope identity");
            h.assertTrue(c.extract().isEmpty(),"No duplication on repeated extraction");
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void nuclearOutcomeChargeBaryonsAndDecay(GameTestHelper h) {
        var c=chamber(h); var ref=new ItemStack(DenseMatterContent.NUCLEAR_REFERENCE.get());
        h.assertTrue(!c.insert(ref) && ref.getCount()==1,"Unprepared reference cannot create nuclear matter");
        c.charge(20000); c.select(DenseMatterModel.Kind.NEUTRON_STAR_MATTER);
        h.assertTrue(c.runPreset() && c.insert(ref) && ref.isEmpty() && c.active(),"Powered nuclear fixture consumes one initial condition");
        h.assertTrue(c.units()==10000,"Default reference is a finite baryon charge");
        c.vent(); h.assertTrue(!c.runPreset(),"Relaxed nuclear record cannot regenerate its initial state");
        var item=c.extract();
        h.assertTrue(item.is(DenseMatterContent.OUTCOME.get()) && c.extract().isEmpty(),"Only inert outcome leaves chamber");
        h.assertTrue(!c.insert(item),"No record-to-fuel loop");
        var state=NuclearOutcome.load(item.getTag().getCompound("NuclearOutcome"));
        long now=AntimatterCapsuleItem.clock(h.getLevel());
        state.advance(now+(long)NuclearOutcome.MEAN_TICKS);
        h.assertTrue(Math.abs(state.neutrons()-9500/Math.E)<1e-8,"Correct free-neutron mean lifetime, not half-life");
        h.assertTrue(Math.abs(state.neutrons()+state.protons()-10000)<1e-8,"Baryon conservation");
        h.assertTrue(state.protons()==state.electrons() && state.antineutrinos()==state.decays(),"Charge neutrality and electron-antineutrino channel");
        h.assertTrue(state.betaEnergyJ()>0 && state.betaEnergyJ()<=9500*NuclearOutcome.BETA_Q_J,"Finite mass-defect Q ledger");
        var restored=NuclearOutcome.load(state.save()); restored.advance(now+(long)NuclearOutcome.MEAN_TICKS);
        h.assertTrue(restored.decays()==state.decays(),"Reload/read cannot repeat decay");
        var corrupt=state.save(); corrupt.putDouble("AgeTicks",Double.NaN);
        h.assertTrue(NuclearOutcome.load(corrupt).baryons()==0,"Corrupt outcome fails closed");
        h.succeed();
    }
    @GameTest(template="empty",batch="mars",timeoutTicks=100)
    public static void serverTicksOfflineFailureAndRecharge(GameTestHelper h) {
        var c=chamber(h); c.charge(20000); c.select(DenseMatterModel.Kind.NEUTRON_STAR_MATTER); c.runPreset();
        c.insert(new ItemStack(DenseMatterContent.NUCLEAR_REFERENCE.get()));
        int start=c.energy();
        h.runAfterDelay(10,()-> {
            c.settle();
            h.assertTrue(c.active() && c.energy()<=start-40,"Actual server upkeep ticks");
            var saved=c.saveWithoutMetadata(); c.load(saved); c.settle();
            h.assertTrue(c.active() && c.units()==10000,"Valid state survives reload");
            long now=AntimatterCapsuleItem.clock(h.getLevel());
            saved=c.saveWithoutMetadata(); saved.putInt("FE",4); saved.putLong("LastTick",Math.max(0,now-100)); c.load(saved);
            var cap=c.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
            cap.receiveEnergy(20000,false);
            h.assertTrue(!c.active() && c.outcome()!=null && c.outcome().ageTicks()>=99,"Recharge settles failure at unpaid interval, not observation time");
            h.assertTrue(c.storedJ()==0 && Math.abs(c.dissipatedJ()-c.inputJ())<1e-18,"Compression ledger dissipates once after offline failure");
            h.assertTrue(cap.extractEnergy(200000,false)==0,"No external energy loop");
            saved=c.saveWithoutMetadata(); double age=c.outcome().ageTicks(); c.load(saved); c.settle();
            h.assertTrue(c.outcome().ageTicks()==age,"Outcome reload preserves decay history");
            var record=c.extract(); var itemState=NuclearOutcomeItem.settle(record,h.getLevel());
            h.assertTrue(itemState.ageTicks()==age && itemState.baryons()==10000,"Item transfer preserves finite outcomes");
            h.succeed();
        });
    }
    @GameTest(template="empty",batch="mars")
    public static void corruptionClockRollbackAndActiveRemoval(GameTestHelper h) {
        var c=chamber(h); c.insert(IsotopeContent.cell("protium",10000)); c.charge(20000); c.runPreset();
        var saved=c.saveWithoutMetadata(); saved.putLong("LastTick",AntimatterCapsuleItem.clock(h.getLevel())+1000);
        c.load(saved); c.settle();
        h.assertTrue(!c.active() && c.storedJ()==0,"Clock rollback never provides free confinement");
        c.runPreset(); saved=c.saveWithoutMetadata(); saved.putDouble("Kelvin",Double.NaN); saved.putDouble("InputJ",Double.POSITIVE_INFINITY);
        c.load(saved); c.settle();
        h.assertTrue(!c.active() && Double.isFinite(c.inputJ()),"Malformed environment/ledger fails safely");
        h.assertTrue(IsotopeSampleItem.atoms(c.extract())==10000,"Corruption cannot add matter");
        c.insert(IsotopeContent.cell("protium",10000)); c.runPreset();
        var pos=c.getBlockPos();
        h.assertTrue(c.active(),"Removal exercises active instrument");
        h.getLevel().setBlockAndUpdate(pos,Blocks.STONE.defaultBlockState());
        h.assertTrue(h.getLevel().getBlockState(pos).is(Blocks.STONE),"Removal cannot restore active chamber");
        var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(1),
            e->e.getItem().is(IsotopeContent.ITEMS.get("protium").get()));
        h.assertTrue(drops.size()==1 && IsotopeSampleItem.atoms(drops.get(0).getItem())==10000 && c.extract().isEmpty(),"Exactly one ordinary sample drop");
        drops.forEach(net.minecraft.world.entity.Entity::discard); h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState()); h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void registrationsRecipesAndAssets(GameTestHelper h) throws Exception {
        h.assertTrue(h.getLevel().getRecipeManager().byKey(new net.minecraft.resources.ResourceLocation(MarsModTerra.MODID,"stellar_containment_chamber")).isPresent(),"Survival chamber recipe");
        h.assertTrue(h.getLevel().getServer().getResourceManager().getResource(new net.minecraft.resources.ResourceLocation(MarsModTerra.MODID,"advancements/stellar_containment.json")).isPresent(),"Advancement resource");
        for(String path:new String[]{"blockstates/stellar_containment_chamber.json","models/block/stellar_containment_chamber.json","models/block/stellar_containment_chamber_active.json",
                "models/item/stellar_containment_chamber.json","models/item/nuclear_matter_reference.json","models/item/nuclear_relaxation_record.json","lang/en_us.json"}) {
            try(var stream=DenseMatterTests.class.getResourceAsStream("/assets/marsmodterra/"+path)) {
                h.assertTrue(stream!=null,"Asset exists "+path);
                var json=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8));
                if(path.equals("lang/en_us.json")) h.assertTrue(json.getAsJsonObject().has("block.marsmodterra.stellar_containment_chamber"),"English language key");
            }
        }
        for(String path:new String[]{"block/stellar_chamber_front","block/stellar_chamber_active","block/stellar_chamber_top","item/nuclear_matter_reference","item/nuclear_relaxation_record"}) {
            try(var stream=DenseMatterTests.class.getResourceAsStream("/assets/marsmodterra/textures/"+path+".png")) {
                h.assertTrue(stream!=null && stream.read()==137 && stream.read()==80,"Original PNG "+path);
            }
        }
        h.succeed();
    }
}
