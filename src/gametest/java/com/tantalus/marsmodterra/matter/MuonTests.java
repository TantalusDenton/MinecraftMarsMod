package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
@GameTestHolder(MarsModTerra.MODID)
@PrefixGameTestTemplate(false)
public final class MuonTests {
    @GameTest(template="empty",batch="mars")
    public static void decayAndCaptureProducts(GameTestHelper h) {
        MuonModel.validateChemistry();
        for(var kind:MuonModel.Kind.values()) {
            var state=new MuonState(kind,1000,0,40); state.advance(40);
            h.assertTrue(Math.abs(state.remaining()+state.decays()+state.hydrogenCaptures()+state.oxygenCaptures()-1000)<1e-8,
                    "Finite population accounting "+kind);
            if(kind==MuonModel.Kind.MUON || kind==MuonModel.Kind.ANTIMUON)
                h.assertTrue(Math.abs(state.remaining()-1000/Math.E)<1e-8,"Mean lifetime, not half-life");
        }
        var mu=new MuonState(MuonModel.Kind.MUON,1000,0,40); mu.advance(40);
        var anti=new MuonState(MuonModel.Kind.ANTIMUON,1000,0,40); anti.advance(40);
        h.assertTrue(mu.electronEvents()>0 && mu.positronEvents()==0,"Negative muon emits electron");
        h.assertTrue(anti.positronEvents()>0 && anti.electronEvents()==0 && anti.captureNeutrinoEvents()==0,
                "Antimuon emits positron and cannot use negative-muon nuclear capture");
        h.assertTrue(MuonModel.get(MuonModel.Kind.MUON).decayProducts().contains("electron antineutrino")
            && MuonModel.get(MuonModel.Kind.ANTIMUON).decayProducts().contains("muon antineutrino"),"Correct neutrino conjugation");
        var atom=new MuonState(MuonModel.Kind.MUONIC_ATOM,1000,0,40); atom.advance(480);
        h.assertTrue(atom.hydrogenCaptures()>0 && atom.remaining()==0,"Competing proton capture and decay");
        h.assertTrue(atom.electronEvents()==atom.decays() && atom.electronEvents()<1000,
                "Captured muons do NOT all become electrons");
        var water=new MuonState(MuonModel.Kind.MUONIC_WATER,1000,0,40); water.advance(480);
        h.assertTrue(water.oxygenCaptures()>atom.hydrogenCaptures() && water.hydrogenCaptures()==0,
                "Water target uses oxygen capture, not all proton capture");
        h.assertTrue(MuonModel.get(MuonModel.Kind.MUONIC_WATER).evidence()==MatterDefinition.Evidence.SPECULATIVE,
                "No claimed stable established muonic water species");
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void formationPreservesAgeAndReload(GameTestHelper h) {
        var mu=new MuonState(MuonModel.Kind.MUON,1000,100,40); mu.advance(120);
        double remaining=mu.remaining(); long age=mu.ageTicks();
        h.assertTrue(!mu.bind(MuonModel.Kind.MUONIC_WATER,1),"Cannot bind without enough host units");
        h.assertTrue(mu.bind(MuonModel.Kind.MUONIC_ATOM,1000),"Negative muon binds proton target");
        h.assertTrue(mu.remaining()==remaining && mu.ageTicks()==age,"Binding does not renew muon lifetime");
        var copy=MuonState.load(mu.save());
        copy.advance(120);
        h.assertTrue(copy.remaining()==mu.remaining() && copy.ageTicks()==age,"Save/reload and repeated observation do not duplicate decay");
        copy.advance(1000);
        h.assertTrue(copy.remaining()==0 && copy.hydrogenCaptures()>0,"Unloaded elapsed time settles outcomes");
        var bad=mu.save(); bad.putDouble("Remaining",Double.NaN);
        h.assertTrue(MuonState.load(bad).initial()==0,"Corrupt accounting fails closed");
        var anti=new MuonState(MuonModel.Kind.ANTIMUON,10,0,40);
        h.assertTrue(!anti.bind(MuonModel.Kind.MUONIC_ATOM,100),"No antimuon substitution for electron in muonic hydrogen");
        h.succeed();
    }
    @GameTest(template="empty",batch="mars",timeoutTicks=100)
    public static void spectrometerTicksAndFiniteTransfers(GameTestHelper h) {
        var level=h.getLevel(); var pos=h.absolutePos(new BlockPos(0,2,0));
        level.setBlockAndUpdate(pos,MuonContent.CHAMBER.get().defaultBlockState());
        level.setBlockAndUpdate(pos.east(),Blocks.STONE.defaultBlockState());
        var chamber=(MuonChamberBlockEntity)level.getBlockEntity(pos);
        var source=new MuonState(MuonModel.Kind.MUON,1000,AntimatterCapsuleItem.clock(level),40);
        h.assertTrue(!chamber.insert(source),"Unpowered admission rejected");
        chamber.charge(2000); chamber.prepare(MuonModel.Kind.MUONIC_WATER,1000);
        h.assertTrue(chamber.insert(source) && source.initial()==0,"Successful admission transfers, never clones");
        h.assertTrue(chamber.state().kind()==MuonModel.Kind.MUONIC_WATER,"Water target creates molecular experiment");
        h.runAfterDelay(10,()-> {
            h.assertTrue(chamber.state().remaining()<1000 && chamber.state().oxygenCaptures()>0,"Actual server tick decay/capture");
            var cell=chamber.extract();
            h.assertTrue(!cell.isEmpty() && chamber.extract().isEmpty(),"Extract exactly once");
            var saved=ItemStack.of(cell.save(new net.minecraft.nbt.CompoundTag()));
            var item=(MuonSampleItem)saved.getItem(); var state=item.settle(saved,level);
            h.assertTrue(state.ageTicks()>=10,"Transfer/reload preserves age");
            h.assertTrue(level.getBlockState(pos.east()).is(Blocks.STONE),"No environmental damage");
            var cap=chamber.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
            h.assertTrue(cap.extractEnergy(10000,false)==0,"No free power or fusion output");
            level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.east(),Blocks.AIR.defaultBlockState()); h.succeed();
        });
    }
}
