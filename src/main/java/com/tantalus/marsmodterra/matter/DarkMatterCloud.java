package com.tantalus.marsmodterra.matter;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
public final class DarkMatterCloud extends Entity {
    private double massKg;
    private long expires;
    public DarkMatterCloud(EntityType<? extends DarkMatterCloud> type,Level level) {
        super(type,level); noPhysics=true; setNoGravity(true); setInvisible(true);
    }
    public void initialize(double mass,long expiresAt) {
        massKg=DarkMatterModel.mass(mass); expires=expiresAt;
    }
    public double massKg() { return massKg; }
    public boolean active() {
        return !isRemoved() && massKg>0 && level() instanceof ServerLevel server
            && AntimatterCapsuleItem.clock(server)<expires;
    }
    @Override public void tick() {
        if(!level().isClientSide && !active()) discard();
        // No collision, fluid motion, luminous particles, gravity impulses or global scans here.
    }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source,float amount) { return false; }
    @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) { return true; }
    @Override protected void defineSynchedData() {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putDouble("CloudMassKg",massKg); tag.putLong("ExpiresAt",expires);
        tag.putString("Candidate",DarkMatterModel.CANDIDATE.id());
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        initialize(tag.getDouble("CloudMassKg"),tag.getLong("ExpiresAt"));
        if(!tag.getString("Candidate").equals(DarkMatterModel.CANDIDATE.id())) massKg=0;
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return net.minecraftforge.network.NetworkHooks.getEntitySpawningPacket(this);
    }
}
