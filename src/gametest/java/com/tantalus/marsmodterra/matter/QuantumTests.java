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
public final class QuantumTests {
    private static QuantumBenchBlockEntity bench(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(0,2,0));
        h.getLevel().setBlockAndUpdate(pos,QuantumContent.BENCH.get().defaultBlockState());
        return (QuantumBenchBlockEntity)h.getLevel().getBlockEntity(pos);
    }
    @GameTest(template="empty",batch="mars")
    public static void profilesAndCriticalBoundaries(GameTestHelper h) {
        QuantumModel.validateChemistry();
        for(var k:QuantumModel.Kind.values()) {
            var d=QuantumModel.get(k);
            h.assertTrue(d.evidence()==MatterDefinition.Evidence.EXPERIMENTALLY_ESTABLISHED,"Established named state "+k);
            h.assertTrue(QuantumModel.active(k,QuantumModel.coldPreset(k),0,0,true),"Cold calibration "+k);
            h.assertTrue(!QuantumModel.active(k,d.criticalTemperatureK(),0,0,true),"Critical boundary "+k);
            h.assertTrue(!QuantumModel.active(k,QuantumModel.coldPreset(k),d.maximumPressurePa()+1,0,true),"Outside pressure window "+k);
            h.assertTrue(!QuantumModel.active(k,Double.NaN,0,0,true),"Reject nonfinite conditions");
        }
        h.assertTrue(!QuantumModel.active(QuantumModel.Kind.RUBIDIUM_87_BEC,50e-9,1e-9,0,false),"BEC needs trap");
        h.assertTrue(!QuantumModel.active(QuantumModel.Kind.LEAD_SUPERCONDUCTOR,4,101325,0.1,true),"Lead field quench");
        h.assertTrue(!QuantumModel.active(QuantumModel.Kind.NIOBIUM_SUPERCONDUCTOR,4,101325,0.1,true),"Nb fixture rejects high fields, not an Hc2 claim");
        h.assertTrue(Math.abs(QuantumModel.condensateFraction(85e-9)-0.875)<1e-12,"Harmonic trap fraction");
        boolean rejected=false;
        try { new QuantumModel.Definition("bad","helium",MatterDefinition.Evidence.SPECULATIVE,1,0,1,"test"); }
        catch(IllegalArgumentException e) { rejected=true; }
        h.assertTrue(rejected,"Profile evidence validation");
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void heliumFlowConservesBothIsotopes(GameTestHelper h) {
        var b=bench(h);
        for(String isotope:new String[]{"helium_3","helium_4"}) {
            var cell=IsotopeContent.cell(isotope,10000);
            h.assertTrue(b.insert(cell) && cell.isEmpty(),"Transfer finite cell, never clone");
            b.charge(2000); b.pulse(false); long normal=b.right();
            h.assertTrue(normal==100 && b.signal()==1,"Normal reference conductance");
            h.assertTrue(b.cool() && b.active(),"Correct isotope-specific cooling");
            b.pulse(false);
            h.assertTrue(b.right()-normal==10*normal && b.signal()==10,"Enhanced zero-viscosity channel response");
            b.pulse(true);
            h.assertTrue(b.left()+b.right()==b.atoms() && b.atoms()==10000,"Two reservoir conservation");
            b.warm(); h.assertTrue(!b.active(),"Warm helium loses superfluid state");
            var output=b.extract();
            h.assertTrue(output.is(IsotopeContent.ITEMS.get(isotope).get()) && IsotopeSampleItem.atoms(output)==10000,"Exact original isotope charge recovered");
            h.assertTrue(b.extract().isEmpty(),"No repeated extraction");
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void condensateRequiresTrapAndCold(GameTestHelper h) {
        var b=bench(h); var ref=new ItemStack(QuantumContent.REFERENCES.get(QuantumModel.Kind.RUBIDIUM_87_BEC).get());
        h.assertTrue(b.insert(ref),"Rb-87 reference admitted");
        b.charge(2000); b.cool();
        h.assertTrue(b.atoms()==2000 && b.condensateFraction()==0,"Cold gas without trap is not condensate");
        b.toggleTrap();
        h.assertTrue(b.condensateFraction()>0.97 && b.signal()==14 && b.active(),"Trapped cold gas has measurable condensate");
        h.assertTrue(h.getLevel().getBlockState(b.getBlockPos()).getValue(QuantumBenchBlock.ACTIVE),"Instrument state renders on server");
        b.toggleTrap(); h.assertTrue(b.signal()==0 && !b.active(),"Trap loss removes condensate");
        b.toggleTrap(); b.warm(); h.assertTrue(b.condensateFraction()==0,"Heating removes condensate");
        var saved=ItemStack.of(b.extract().save(new CompoundTag()));
        h.assertTrue(!saved.hasTag() && !saved.isEmpty() && b.extract().isEmpty(),"Only ordinary finite reference leaves bench");
        h.succeed();
    }
    @GameTest(template="empty",batch="mars",timeoutTicks=100)
    public static void persistentCurrentAndMeissnerQuench(GameTestHelper h) {
        var b=bench(h);
        b.insert(new ItemStack(QuantumContent.REFERENCES.get(QuantumModel.Kind.LEAD_SUPERCONDUCTOR).get()));
        b.charge(2000); b.cool(); b.pulse(false); b.cycleField();
        double seeded=b.storedJ();
        h.assertTrue(seeded==0.0005 && b.internalFieldTesla()==0,"External seed and Meissner screening");
        h.runAfterDelay(10,()-> {
            h.assertTrue(b.currentA()==1 && b.heatJ()==0,"Actual server ticks preserve zero-DC-resistance current");
            b.cycleField();
            h.assertTrue(!b.active() && b.internalFieldTesla()==0.1 && b.currentA()==0,"High field quenches screening and current");
            h.assertTrue(Math.abs(b.heatJ()-seeded)<1e-12 && Math.abs(b.inputJ()-seeded)<1e-12,"Quench converts only stored finite energy to heat");
            b.pulse(false);
            h.runAfterDelay(10,()-> {
                h.assertTrue(b.currentA()>0 && b.currentA()<1,"Normal loop has resistive RL decay");
                h.assertTrue(Math.abs(b.storedJ()+b.heatJ()-b.inputJ())<1e-12,"Loop energy conservation");
                var cap=b.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
                h.assertTrue(cap.extractEnergy(20000,false)==0,"No energy generation/export loop");
                h.succeed();
            });
        });
    }
    @GameTest(template="empty",batch="mars")
    public static void reloadPowerLossAndCorruptData(GameTestHelper h) {
        var b=bench(h);
        b.insert(new ItemStack(QuantumContent.REFERENCES.get(QuantumModel.Kind.NIOBIUM_SUPERCONDUCTOR).get()));
        b.charge(2000); b.cool(); b.pulse(false);
        var saved=b.saveWithoutMetadata(); b.load(saved); b.settle();
        h.assertTrue(b.active() && b.currentA()==1,"Reload preserves valid cold loop");
        saved.putLong("LastTick",Math.max(0,AntimatterCapsuleItem.clock(h.getLevel())-20));
        saved.putInt("FE",1); b.load(saved);
        var cap=b.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
        cap.receiveEnergy(2000,false);
        h.assertTrue(!b.active() && b.temperatureK()==293.15 && b.currentA()<1,"Unloaded unpaid interval cannot preserve cold state");
        h.assertTrue(Math.abs(b.storedJ()+b.heatJ()-b.inputJ())<1e-12,"Offline loss conserves loop budget");
        b.cool(); b.pulse(false);
        var future=b.saveWithoutMetadata(); future.putLong("LastTick",AntimatterCapsuleItem.clock(h.getLevel())+1000);
        b.load(future); b.settle();
        h.assertTrue(!b.active() && b.currentA()==0,"Clock rollback cannot suspend cold maintenance");
        saved.putDouble("TemperatureK",Double.NaN); saved.putDouble("CurrentA",Double.POSITIVE_INFINITY);
        saved.putDouble("HeatJ",-1); saved.putDouble("InputJ",-1); b.load(saved);
        h.assertTrue(!b.active() && b.currentA()==0 && b.inputJ()==0 && b.heatJ()==0,"Corrupt SI/energy fails safely");
        h.assertTrue(!b.extract().isEmpty() && b.extract().isEmpty(),"Reload cannot duplicate original source");
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void removalDropsOneFiniteSample(GameTestHelper h) {
        var b=bench(h); var pos=b.getBlockPos();
        b.insert(IsotopeContent.cell("helium_3",10000)); b.charge(2000); b.cool(); b.pulse(false);
        h.assertTrue(b.active(),"Removal exercises active display");
        h.getLevel().setBlockAndUpdate(pos,Blocks.STONE.defaultBlockState());
        h.assertTrue(h.getLevel().getBlockState(pos).is(Blocks.STONE),"Removing active instrument cannot restore its block");
        var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            new net.minecraft.world.phys.AABB(pos).inflate(1),e->e.getItem().is(IsotopeContent.ITEMS.get("helium_3").get()));
        h.assertTrue(drops.size()==1 && IsotopeSampleItem.atoms(drops.get(0).getItem())==10000,"Exactly one finite isotope drop");
        h.assertTrue(b.extract().isEmpty(),"Removal already relinquished ownership");
        drops.forEach(net.minecraft.world.entity.Entity::discard);
        h.getLevel().setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState()); h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void registeredFormsRecipesAndResources(GameTestHelper h) throws Exception {
        for(var k:new QuantumModel.Kind[]{QuantumModel.Kind.LEAD_SUPERCONDUCTOR,QuantumModel.Kind.NIOBIUM_SUPERCONDUCTOR}) {
            var d=QuantumModel.get(k);
            var entry=com.ptmaterials.registry.PtContent.entries().stream().filter(e->e.material().name().equals(d.element())).findFirst().orElseThrow();
            var ingot=entry.items().get(com.ptmaterials.material.MaterialForm.INGOT);
            h.assertTrue(ingot!=null && QuantumBenchBlockEntity.identify(new ItemStack(ingot.get()))==k,"Real Elementarium ingot integration "+k);
        }
        var recipe=new net.minecraft.resources.ResourceLocation(MarsModTerra.MODID,"quantum_bench");
        h.assertTrue(h.getLevel().getRecipeManager().byKey(recipe).isPresent(),"Crafting recipe loaded");
        var manager=h.getLevel().getServer().getResourceManager();
        h.assertTrue(manager.getResource(new net.minecraft.resources.ResourceLocation(MarsModTerra.MODID,"advancements/quantum_bench.json")).isPresent(),"Advancement resource");
        for(String path:new String[]{"blockstates/quantum_bench.json","models/block/quantum_bench.json","models/block/quantum_bench_active.json",
                "models/item/quantum_bench.json","models/item/rubidium_87_reference.json","models/item/lead_loop_reference.json","models/item/niobium_loop_reference.json","lang/en_us.json"}) {
            try(var stream=QuantumTests.class.getResourceAsStream("/assets/marsmodterra/"+path)) {
                h.assertTrue(stream!=null,"Asset exists "+path);
                com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8));
            }
        }
        for(String path:new String[]{"block/quantum_bench_top","block/quantum_bench_front","block/quantum_bench_active",
                "item/rubidium_87_reference","item/lead_loop_reference","item/niobium_loop_reference"}) {
            try(var stream=QuantumTests.class.getResourceAsStream("/assets/marsmodterra/textures/"+path+".png")) {
                h.assertTrue(stream!=null && stream.read()==137 && stream.read()==80,"Original PNG texture "+path);
            }
        }
        h.succeed();
    }
}
