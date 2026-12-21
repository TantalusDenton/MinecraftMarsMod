package com.tantalus.marsmodterra.matter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraft.core.Direction;
public final class DarkMatterDetectorBlockEntity extends BlockEntity {
    private boolean enabled=true;
    private double measuredMass,referenceAcceleration;
    private int signals;
    private final EnergyStorage energy=new EnergyStorage(20000,2000,0) {
        @Override public int receiveEnergy(int amount,boolean simulate) {
            int accepted=super.receiveEnergy(amount,simulate); if(!simulate && accepted>0) setChanged(); return accepted;
        }
    };
    private LazyOptional<net.minecraftforge.energy.IEnergyStorage> capability=LazyOptional.of(()->energy);
    public DarkMatterDetectorBlockEntity(BlockPos pos,BlockState state) {
        super(DarkMatterContent.DETECTOR_ENTITY.get(),pos,state);
    }
    public void charge(int fe) { energy.receiveEnergy(fe,false); }
    public void toggle() { enabled=!enabled; clear(); }
    public double measuredMass() { return measuredMass; }
    public double acceleration() { return referenceAcceleration; }
    public int signal() { return signals; }
    private void clear() {
        measuredMass=0; referenceAcceleration=0; signals=0; setChanged();
        if(level!=null) level.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
    }
    public void sample() {
        clear();
        if(!enabled || energy.getEnergyStored()<20 || !(level instanceof ServerLevel server)) return;
        energy.deserializeNBT(IntTag.valueOf(energy.getEnergyStored()-20));
        Vec3 detector=Vec3.atCenterOf(worldPosition);
        DarkMatterCloud selected=null; double nearest=Double.POSITIVE_INFINITY;
        // Query loaded local entity sections only. Do not force-load chunks.
        for(var cloud:server.getEntitiesOfClass(DarkMatterCloud.class,new AABB(worldPosition).inflate(6))) {
            double distance=detector.distanceToSqr(cloud.position());
            if(cloud.active() && distance<=36 && distance<nearest) { nearest=distance; selected=cloud; }
        }
        if(selected==null) return;
        measuredMass=selected.massKg(); referenceAcceleration=DarkMatterModel.acceleration(measuredMass,Math.sqrt(nearest));
        signals=referenceAcceleration>0?Math.min(15,Math.max(1,(int)Math.ceil(referenceAcceleration/1e-11))):0;
        setChanged(); server.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
        if(DarkMatterConfig.GRAVITY.get()) {
            int processed=0;
            for(var item:server.getEntitiesOfClass(ItemEntity.class,new AABB(selected.position(),selected.position()).inflate(6))) {
                if(processed>=16) break;
                if(applyImpulse(item,selected.position(),selected.massKg(),server.getGameTime())) processed++;
            }
        }
    }
    /** Shared per-target bucket prevents overlapping detectors from multiplying forces. */
    public static boolean applyImpulse(ItemEntity item,Vec3 source,double mass,long tick) {
        long bucket=tick/20;
        var tag=item.getPersistentData();
        if(tag.contains("DarkMatterImpulseBucket") && tag.getLong("DarkMatterImpulseBucket")==bucket) return false;
        Vec3 impulse=DarkMatterModel.impulse(source.subtract(item.position()),mass,DarkMatterConfig.GAIN.get());
        if(impulse.lengthSqr()==0) return false;
        tag.putLong("DarkMatterImpulseBucket",bucket);
        item.setDeltaMovement(item.getDeltaMovement().add(impulse)); item.hurtMarked=true;
        return true;
    }
    public String readout() {
        return String.format(java.util.Locale.ROOT,
            "SPECULATIVE cold neutral candidate | model M=%.6g kg | reference a=%.6g m/s² | demonstration gain=%.3g | %d FE | %s",
            measuredMass,referenceAcceleration,DarkMatterConfig.GAIN.get(),energy.getEnergyStored(),enabled?"enabled":"disabled");
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag); tag.putInt("FE",energy.getEnergyStored()); tag.putBoolean("Enabled",enabled);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag); energy.deserializeNBT(IntTag.valueOf(Math.max(0,Math.min(20000,tag.getInt("FE")))));
        enabled=!tag.contains("Enabled") || tag.getBoolean("Enabled");
        measuredMass=0; referenceAcceleration=0; signals=0; // Never retain stale detections after reload.
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side) {
        return cap==ForgeCapabilities.ENERGY?capability.cast():super.getCapability(cap,side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); capability.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); capability=LazyOptional.of(()->energy); }
}
