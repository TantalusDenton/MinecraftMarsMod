package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
@GameTestHolder(MarsModTerra.MODID)
@PrefixGameTestTemplate(false)
public final class QuarkMatterTests {
    @GameTest(template="empty",batch="mars")
    public static void quarkEvidenceAndPhysicalLimits(GameTestHelper h) {
        for(var kind:QuarkMatterModel.Kind.values()) {
            var d=QuarkMatterModel.get(kind);
            h.assertTrue(d.measuredDensityKgM3()==null && d.halfLifeSeconds()==null,"Unknown properties stay unknown");
            h.assertTrue(d.evidence()==(kind==QuarkMatterModel.Kind.QUARK_GLUON_PLASMA
                    ?MatterDefinition.Evidence.EXPERIMENTALLY_ESTABLISHED:MatterDefinition.Evidence.SPECULATIVE),
                    "Distinct physical evidence status");
            h.assertTrue(QuarkMatterModel.massKg(d.maximumBaryons())<1e-20,"Microscopic samples, never cubic metres");
            h.assertTrue(!QuarkMatterModel.supported(kind,293.15,101325,0,true),"No ambient exotic state");
            h.assertTrue(!QuarkMatterModel.supported(kind,2.5e12,1e34,2e35,false),"Specialized confinement required");
        }
        h.assertTrue(!QuarkMatterModel.supported(QuarkMatterModel.Kind.QUARK_GLUON_PLASMA,300,1e34,2e35,true),
                "Pressure alone cannot make QGP");
        h.assertTrue(!QuarkMatterModel.supported(QuarkMatterModel.Kind.QUARK_GLUON_PLASMA,2.5e12,1e34,0,true),
                "Temperature label alone is insufficient");
        boolean rejected=false;
        try { QuarkMatterModel.massKg(1000001); } catch(IllegalArgumentException e) { rejected=true; }
        h.assertTrue(rejected,"Reject macroscopic budget");
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void coolingConservesBudgetAndNoCascade(GameTestHelper h) {
        var level=h.getLevel(); var pos=h.absolutePos(new BlockPos(0,2,0));
        level.setBlockAndUpdate(pos,QuarkMatterContent.CHAMBER.get().defaultBlockState());
        level.setBlockAndUpdate(pos.east(),Blocks.STONE.defaultBlockState());
        var c=(QuarkChamberBlockEntity)level.getBlockEntity(pos);
        h.assertTrue(!c.insert(QuarkMatterModel.Kind.STRANGELET,100,AntimatterCapsuleItem.clock(level)+100),"Unprepared rejection");
        c.charge(20000); c.prepare(QuarkMatterModel.Kind.QUARK_GLUON_PLASMA);
        h.assertTrue(c.insert(QuarkMatterModel.Kind.QUARK_GLUON_PLASMA,100,AntimatterCapsuleItem.clock(level)+40),"QGP admission");
        c.conditions(293.15,101325,0,false);
        h.assertTrue(c.hadronized() && c.baryons()==100 && c.transitions()==1,"Cooling hadronizes once");
        h.assertTrue(c.settledJ()>0 && c.settledJ()<1,"Finite initial thermal budget, not rest-mass annihilation");
        c.relax(); c.settle();
        h.assertTrue(c.transitions()==1,"No repeated transition/energy event");
        var residue=c.extract();
        h.assertTrue(residue.is(QuarkMatterContent.RESIDUE.get()) && residue.getTag().getLong("Baryons")==100,"Finite residue");
        h.assertTrue(c.extract().isEmpty(),"No duplicate extraction");
        h.assertTrue(level.getBlockState(pos.east()).is(Blocks.STONE),"No neighboring matter conversion");
        var cap=c.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
        h.assertTrue(cap.extractEnergy(1000,false)==0,"No FE output");
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.east(),Blocks.AIR.defaultBlockState()); h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void transfersCannotRenewAndReloadCannotReplay(GameTestHelper h) {
        var level=h.getLevel(); var pos=h.absolutePos(new BlockPos(0,2,0));
        level.setBlockAndUpdate(pos,QuarkMatterContent.CHAMBER.get().defaultBlockState());
        var c=(QuarkChamberBlockEntity)level.getBlockEntity(pos);
        c.charge(20000); c.prepare(QuarkMatterModel.Kind.STRANGELET);
        long deadline=AntimatterCapsuleItem.clock(level)+100;
        h.assertTrue(c.insert(QuarkMatterModel.Kind.STRANGELET,50,deadline),"Strangelet insert");
        int energy=c.energy(); var cell=c.extract();
        h.assertTrue(cell.getTag().getLong("Deadline")==deadline && c.energy()<energy,"Transfer preserves deadline and costs FE");
        h.assertTrue(c.insert(QuarkMatterModel.Kind.STRANGELET,50,cell.getTag().getLong("Deadline")),"Reinsert");
        cell.getOrCreateTag().putLong("Baryons",0);
        var saved=c.saveWithoutMetadata(); saved.putLong("Deadline",AntimatterCapsuleItem.clock(level)-1);
        c.load(saved); c.settle();
        h.assertTrue(c.hadronized() && c.baryons()==50 && c.transitions()==1,"Expired unloaded sample relaxes");
        c.load(c.saveWithoutMetadata()); c.settle();
        h.assertTrue(c.transitions()==1,"Reload does not replay");
        h.assertTrue(c.extract().getTag().getLong("Baryons")==50 && c.extract().isEmpty(),"Reload cannot duplicate residue");
        for(var kind:QuarkMatterModel.Kind.values()) {
            var stack=QuarkMatterContent.sample(kind,10,AntimatterCapsuleItem.clock(level)-1);
            var copy=ItemStack.of(stack.save(new CompoundTag()));
            var item=(QuarkSampleItem)copy.getItem();
            h.assertTrue(!item.settle(copy,level) && item.hadronized(copy) && item.baryons(copy)==10,"Capsule expiry preserves budget");
        }
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState()); h.succeed();
    }
    @GameTest(template="empty",batch="mars",timeoutTicks=150)
    public static void plasmaActuallyExpiresOnServerTicks(GameTestHelper h) {
        var level=h.getLevel(); var pos=h.absolutePos(new BlockPos(0,2,0));
        level.setBlockAndUpdate(pos,QuarkMatterContent.CHAMBER.get().defaultBlockState());
        var c=(QuarkChamberBlockEntity)level.getBlockEntity(pos);
        c.charge(20000); c.prepare(QuarkMatterModel.Kind.QUARK_GLUON_PLASMA);
        h.assertTrue(c.insert(QuarkMatterModel.Kind.QUARK_GLUON_PLASMA,25,AntimatterCapsuleItem.clock(level)+10),"Short pulse insert");
        h.runAfterDelay(20,()-> {
            h.assertTrue(c.hadronized() && c.baryons()==25 && c.transitions()==1,"Actual ticker hadronizes pulse");
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState()); h.succeed();
        });
    }
}
