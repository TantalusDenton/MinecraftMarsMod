package com.tantalus.marsmodterra.matter;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraft.core.Direction;
/** Machine-local trap: receive-only FE, finite charge, no global radiation simulator. */
public final class AntimatterTrapBlockEntity extends BlockEntity {
    private AntimatterPhysics.Species species=AntimatterPhysics.Species.POSITRON;
    private long particles, lastChargeTick=-1;
    private boolean vacuum,neutral;
    private double kelvin=293.15,releasedJ,ordinaryKg,heatJ,escapedJ;
    private int events;
    private final EnergyStorage energy=new EnergyStorage(200000,20000,0) {
        @Override public int receiveEnergy(int amount,boolean simulate) {
            int received=super.receiveEnergy(amount,simulate); if(!simulate && received>0) setChanged(); return received;
        }
    };
    private LazyOptional<net.minecraftforge.energy.IEnergyStorage> energyCap=LazyOptional.of(()->energy);
    public AntimatterTrapBlockEntity(BlockPos pos,BlockState state) { super(AntimatterContent.TRAP_ENTITY.get(),pos,state); }
    public long particles() { return particles; }
    public int eventCount() { return events; }
    public double releasedJ() { return releasedJ; }
    public double ordinaryKg() { return ordinaryKg; }
    public int energy() { return energy.getEnergyStored(); }
    public void prepare(boolean neutralMode) { vacuum=true; neutral=neutralMode; kelvin=neutralMode?0.1:293.15; setChanged(); }
    public void charge(int amount) { energy.receiveEnergy(amount,false); }
    public boolean ready(AntimatterPhysics.Species s) {
        return AntimatterPhysics.contained(s,vacuum?1e-9:101325,kelvin,energy()>0,neutral);
    }
    public boolean insert(AntimatterPhysics.Species s,long n) {
        settle();
        if(particles!=0 || n<=0 || n>AntimatterPhysics.MAX_PARTICLES || !ready(s)) return false;
        species=s; particles=n;
        lastChargeTick=level instanceof ServerLevel server?AntimatterCapsuleItem.clock(server):0;
        setChanged(); return true;
    }
    public ItemStack extract() {
        settle();
        if(particles==0) return ItemStack.EMPTY;
        int supportCost=(int)Math.min(Integer.MAX_VALUE,
                ((AntimatterConfig.CAPSULE_TICKS.get()+19L)/20)*AntimatterConfig.FE_PER_SECOND.get());
        if(energy()<supportCost) return ItemStack.EMPTY;
        energy.deserializeNBT(net.minecraft.nbt.IntTag.valueOf(energy()-supportCost));
        var capsule=AntimatterContent.capsule(species,particles);
        if(level instanceof ServerLevel server) capsule.getOrCreateTag().putLong("SupportUntil",
                AntimatterCapsuleItem.clock(server)+AntimatterConfig.CAPSULE_TICKS.get());
        particles=0; setChanged(); return capsule;
    }
    /** At most one settlement event, also accounts for server time spent unloaded. */
    public void settle() {
        if(particles==0 || !(level instanceof ServerLevel server)) return;
        long now=AntimatterCapsuleItem.clock(server);
        long elapsed=Math.max(0,now-lastChargeTick);
        long seconds=elapsed/20;
        long cost=Math.min(Integer.MAX_VALUE,seconds*AntimatterConfig.FE_PER_SECOND.get());
        if(!ready(species) || cost>energy()) { fail(); return; }
        if(cost>0) {
            energy.deserializeNBT(net.minecraft.nbt.IntTag.valueOf(energy()-(int)cost));
            lastChargeTick+=seconds*20; setChanged();
        }
    }
    public void fail() {
        if(particles==0) return;
        var result=AntimatterPhysics.contact(species,particles,species.counterpart,particles);
        particles=0; events++; releasedJ=result.releasedJ(); ordinaryKg=result.ordinaryMatterKg();
        heatJ=result.depositedJ(); escapedJ=result.escapedJ(); setChanged();
        if(level instanceof ServerLevel server) AntimatterEffects.apply(server,worldPosition,result,false);
    }
    public String readout() {
        return String.format(java.util.Locale.ROOT,
            "%s: %d particles | %d FE | vacuum=%s neutral=%s T=%.2f K | release=%.9g J (heat %.9g, escape %.9g) | wall mass %.9g kg",
            species,particles,energy(),vacuum,neutral,kelvin,releasedJ,heatJ,escapedJ,ordinaryKg);
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("Species",species.name()); tag.putLong("Particles",particles); tag.putInt("FE",energy());
        tag.putBoolean("Vacuum",vacuum); tag.putBoolean("Neutral",neutral); tag.putDouble("Kelvin",kelvin);
        tag.putLong("LastChargeTick",lastChargeTick); tag.putInt("Events",events);
        tag.putDouble("ReleasedJ",releasedJ); tag.putDouble("OrdinaryKg",ordinaryKg);
        tag.putDouble("HeatJ",heatJ); tag.putDouble("EscapedJ",escapedJ);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        try { species=AntimatterPhysics.Species.valueOf(tag.getString("Species")); }
        catch(IllegalArgumentException e) { species=AntimatterPhysics.Species.POSITRON; }
        particles=AntimatterPhysics.count(tag.getLong("Particles"));
        energy.deserializeNBT(net.minecraft.nbt.IntTag.valueOf(Math.max(0,Math.min(200000,tag.getInt("FE")))));
        vacuum=tag.getBoolean("Vacuum"); neutral=tag.getBoolean("Neutral"); kelvin=tag.getDouble("Kelvin");
        lastChargeTick=tag.getLong("LastChargeTick"); events=Math.max(0,tag.getInt("Events"));
        releasedJ=safe(tag.getDouble("ReleasedJ")); ordinaryKg=safe(tag.getDouble("OrdinaryKg"));
        heatJ=safe(tag.getDouble("HeatJ")); escapedJ=safe(tag.getDouble("EscapedJ"));
    }
    private static double safe(double d) { return Double.isFinite(d)?Math.max(0,d):0; }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side) {
        return cap==ForgeCapabilities.ENERGY?energyCap.cast():super.getCapability(cap,side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); energyCap.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); energyCap=LazyOptional.of(()->energy); }
}
