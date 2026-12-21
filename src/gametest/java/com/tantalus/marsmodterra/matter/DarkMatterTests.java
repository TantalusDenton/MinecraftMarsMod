package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
@GameTestHolder(MarsModTerra.MODID)
@PrefixGameTestTemplate(false)
public final class DarkMatterTests {
    @GameTest(template="empty",batch="mars")
    public static void speculativeModelAndBounds(GameTestHelper h) {
        var candidate=DarkMatterModel.CANDIDATE;
        h.assertTrue(candidate.evidence()==MatterDefinition.Evidence.SPECULATIVE,"Candidate must be speculative");
        h.assertTrue(candidate.chargeE()==0 && !candidate.luminous() && !candidate.chemicallyReactive(),"Default candidate properties");
        h.assertTrue(candidate.particleMassKg()==null && candidate.densityKgM3()==null,"Unknowns stay unknown");
        h.assertTrue(DarkMatterModel.mass(-1)==0 && DarkMatterModel.mass(Double.NaN)==0,"Invalid source mass rejected");
        h.assertTrue(Math.abs(DarkMatterModel.acceleration(1,2)-DarkMatterModel.G/4)<1e-20,"Reference inverse-square gravity");
        h.assertTrue(DarkMatterModel.impulse(new Vec3(1,0,0),1,1e8).x>0,"Attractive acceleration");
        h.assertTrue(DarkMatterModel.impulse(Vec3.ZERO,1,1e8).equals(Vec3.ZERO),"No zero-distance singularity");
        h.assertTrue(DarkMatterModel.impulse(new Vec3(7,0,0),1,1e8).equals(Vec3.ZERO),"Hard radius limit");
        h.assertTrue(DarkMatterModel.impulse(new Vec3(.00001,0,0),Double.MAX_VALUE,Double.MAX_VALUE).length()<=DarkMatterModel.MAX_IMPULSE,
                "Bounded mass/gain and softened impulse");
        h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void detectorAndStackingProtection(GameTestHelper h) {
        var level=h.getLevel(); var pos=h.absolutePos(new BlockPos(0,2,0));
        level.setBlockAndUpdate(pos,DarkMatterContent.DETECTOR.get().defaultBlockState());
        var detector=(DarkMatterDetectorBlockEntity)level.getBlockEntity(pos);
        var cloud=DarkMatterContent.CLOUD.get().create(level);
        cloud.setPos(pos.getX()+2.5,pos.getY()+.5,pos.getZ()+.5);
        cloud.initialize(1,AntimatterCapsuleItem.clock(level)+1000); level.addFreshEntity(cloud);
        detector.sample(); h.assertTrue(detector.signal()==0,"Unpowered detector has no reading");
        detector.charge(1000); detector.sample();
        h.assertTrue(detector.measuredMass()==1 && detector.signal()>0,"Powered detector sees candidate");
        var item=new ItemEntity(level,cloud.getX()+1,cloud.getY(),cloud.getZ(),new ItemStack(Items.COBBLESTONE));
        item.setDeltaMovement(Vec3.ZERO); item.setNoGravity(true); level.addFreshEntity(item);
        detector.sample();
        Vec3 first=item.getDeltaMovement();
        h.assertTrue(first.x<0 && first.length()<=DarkMatterModel.MAX_IMPULSE,"Item pulled toward source within cap");
        detector.sample();
        h.assertTrue(item.getDeltaMovement().equals(first),"Detector overlap cannot stack impulses in same bucket");
        var copy=new DarkMatterDetectorBlockEntity(pos,detector.getBlockState());
        copy.load(detector.saveWithoutMetadata());
        h.assertTrue(copy.signal()==0 && copy.measuredMass()==0,"Reload clears stale readings");
        var cap=detector.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
        h.assertTrue(cap.extractEnergy(10000,false)==0,"Detector does not produce energy");
        cloud.initialize(1,AntimatterCapsuleItem.clock(level)-1);
        detector.sample(); h.assertTrue(detector.signal()==0,"Expired source is not detected");
        cloud.tick(); h.assertTrue(cloud.isRemoved(),"Expired cloud disperses");
        item.discard(); level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState()); h.succeed();
    }
    @GameTest(template="empty",batch="mars")
    public static void cloudPersistenceAndNonInteraction(GameTestHelper h) {
        var level=h.getLevel(); var cloud=DarkMatterContent.CLOUD.get().create(level);
        cloud.initialize(.5,AntimatterCapsuleItem.clock(level)+1000);
        h.assertTrue(cloud.noPhysics && cloud.isInvisible() && !cloud.isPickable() && !cloud.isPushable(),
                "No opaque collidable matter cube");
        h.assertTrue(!cloud.hurt(level.damageSources().lava(),100)
                && !cloud.hurt(level.damageSources().magic(),100),"Ordinary heat/electricity proxies do not react");
        var nbt=cloud.saveWithoutId(new CompoundTag());
        var restored=DarkMatterContent.CLOUD.get().create(level); restored.load(nbt);
        h.assertTrue(restored.massKg()==.5 && restored.active(),"Mass/lifetime persist");
        h.assertTrue(AntimatterPhysics.contact(AntimatterPhysics.Species.ANTIPROTON,100,
                DarkMatterModel.CANDIDATE.id(),100).pairs()==0,"No arbitrary antimatter annihilation");
        var item=new ItemEntity(level,0,0,0,new ItemStack(Items.COBBLESTONE));
        h.assertTrue(DarkMatterDetectorBlockEntity.applyImpulse(item,new Vec3(1,0,0),1,100),"First impulse");
        var persisted=item.saveWithoutId(new CompoundTag());
        var restoredItem=new ItemEntity(level,0,0,0,new ItemStack(Items.COBBLESTONE)); restoredItem.load(persisted);
        h.assertTrue(!DarkMatterDetectorBlockEntity.applyImpulse(restoredItem,new Vec3(1,0,0),1,100),
                "Reload cannot bypass per-target budget");
        h.succeed();
    }
}
