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
public final class AntimatterTests {
    @GameTest(template="empty",batch="mars")
    public static void massChargeAndContact(GameTestHelper h) {
        for(var species:AntimatterPhysics.Species.values()) {
            h.assertTrue(species.massKg>0,"Antimatter has positive gravitational/rest mass");
            var result=AntimatterPhysics.contact(species,100,species.counterpart,40);
            h.assertTrue(result.pairs()==40,"Only matched available particles react");
            double expected=80*species.massKg*AntimatterPhysics.C*AntimatterPhysics.C;
            h.assertTrue(Math.abs(result.releasedJ()/expected-1)<1e-12,"Both masses counted");
            h.assertTrue(Math.abs((result.depositedJ()+result.escapedJ())/expected-1)<1e-12,"Energy partition conserved");
            h.assertTrue(AntimatterPhysics.contact(species,100,"incompatible",100).pairs()==0,"Incompatible particles do not react");
            h.assertTrue(!AntimatterPhysics.contained(species,101325,.1,true,true),"Vacuum required");
            h.assertTrue(!AntimatterPhysics.contained(species,1e-9,.1,false,true),"Field support required");
        }
        h.assertTrue(AntimatterPhysics.Species.POSITRON.chargeE==1 && AntimatterPhysics.Species.ANTIPROTON.chargeE==-1
                && AntimatterPhysics.Species.ANTIHYDROGEN.chargeE==0,"Correct antiparticle charge");
        h.assertTrue(!AntimatterPhysics.contained(AntimatterPhysics.Species.ANTIHYDROGEN,1e-9,.1,true,false),
                "Neutral antihydrogen needs specialized trap");
        h.assertTrue(!AntimatterPhysics.contained(AntimatterPhysics.Species.ANTIHYDROGEN,1e-9,300,true,true),
                "Hot antihydrogen cannot be trapped by shallow neutral trap");
        h.succeed();
    }

    @GameTest(template="empty",batch="mars")
    public static void trapTransferAndFailurePersist(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(0,2,0)); var level=h.getLevel();
        level.setBlockAndUpdate(pos,AntimatterContent.TRAP.get().defaultBlockState());
        var trap=(AntimatterTrapBlockEntity)level.getBlockEntity(pos);
        h.assertTrue(!trap.insert(AntimatterPhysics.Species.ANTIHYDROGEN,100),"Unprepared trap rejects charge");
        trap.charge(20000); trap.prepare(false);
        h.assertTrue(!trap.insert(AntimatterPhysics.Species.ANTIHYDROGEN,100),"Charged-particle trap rejects neutral antiatom");
        trap.prepare(true);
        h.assertTrue(trap.insert(AntimatterPhysics.Species.ANTIHYDROGEN,100),"Prepared neutral trap accepts");
        h.assertTrue(!trap.insert(AntimatterPhysics.Species.POSITRON,100),"Occupied trap rejects overwrite");
        int before=trap.energy(); ItemStack capsule=trap.extract();
        h.assertTrue(!capsule.isEmpty() && trap.particles()==0 && trap.extract().isEmpty(),"Extraction transfers exactly once");
        h.assertTrue(trap.energy()<before,"Transfer support prepaid");
        var item=(AntimatterCapsuleItem)capsule.getItem();
        h.assertTrue(item.particles(capsule)==100,"Exact transferred particle count");
        h.assertTrue(item.settle(capsule,level,pos),"Transfer capsule initially supported");
        h.assertTrue(trap.insert(item.species(),item.particles(capsule)),"Reinsert");
        capsule.getOrCreateTag().putLong("Particles",0);
        var saved=trap.saveWithoutMetadata();
        saved.putLong("LastChargeTick",AntimatterCapsuleItem.clock(level)-1000000);
        trap.load(saved); trap.settle();
        h.assertTrue(trap.particles()==0 && trap.eventCount()==1,"Expired unloaded support causes one contact event");
        double energy=trap.releasedJ();
        h.assertTrue(energy>0 && trap.ordinaryKg()>0,"Failure records ordinary wall matter and energy");
        trap.load(trap.saveWithoutMetadata()); trap.settle(); trap.fail();
        h.assertTrue(trap.eventCount()==1 && trap.releasedJ()==energy,"Reload cannot replay reaction");
        var cap=trap.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
        h.assertTrue(cap.extractEnergy(200000,false)==0,"No FE output or free-energy loop");
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    @GameTest(template="empty",batch="mars")
    public static void capsuleContactExpiryAndSafeMode(GameTestHelper h) {
        var level=h.getLevel(); var pos=h.absolutePos(new BlockPos(0,3,0));
        level.setBlockAndUpdate(pos,Blocks.IRON_BLOCK.defaultBlockState());
        var stack=AntimatterContent.capsule(AntimatterPhysics.Species.ANTIPROTON,100);
        var item=(AntimatterCapsuleItem)stack.getItem();
        item.settle(stack,level,pos);
        var restored=ItemStack.of(stack.save(new CompoundTag()));
        h.assertTrue(item.particles(restored)==100 && restored.getTag().contains("SupportUntil"),"Capsule reload");
        restored.getOrCreateTag().putLong("SupportUntil",AntimatterCapsuleItem.clock(level)-1);
        h.assertTrue(!item.settle(restored,level,pos) && item.particles(restored)==0,"Expired capsule contacts its wall");
        double released=restored.getTag().getDouble("ReleasedJ");
        h.assertTrue(released>0,"Capsule energy recorded");
        item.settle(restored,level,pos);
        h.assertTrue(restored.getTag().getDouble("ReleasedJ")==released,"Expiry not repeated");
        var contact=AntimatterContent.capsule(AntimatterPhysics.Species.POSITRON,10);
        item=(AntimatterCapsuleItem)contact.getItem();
        item.wallContact(contact,level,pos,true);
        h.assertTrue(item.particles(contact)==0,"Actual exposed charge consumed");
        h.assertTrue(level.getBlockState(pos).is(Blocks.IRON_BLOCK),"Default safe mode protects world");
        h.assertTrue(!AntimatterConfig.ENTITY_DAMAGE.get() && !AntimatterConfig.BLOCK_DAMAGE.get(),"Safe config defaults");
        var destroyed=AntimatterContent.capsule(AntimatterPhysics.Species.ANTIHYDROGEN,20);
        var entity=new net.minecraft.world.entity.item.ItemEntity(level,pos.getX(),pos.getY(),pos.getZ(),destroyed);
        ((AntimatterCapsuleItem)destroyed.getItem()).onDestroyed(entity,level.damageSources().lava());
        h.assertTrue(((AntimatterCapsuleItem)destroyed.getItem()).particles(destroyed)==0,"Destroyed capsule contacts its wall");
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState()); h.succeed();
    }
}
