package com.tantalus.marsmodterra.matter;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
public final class MuonChamberBlockEntity extends BlockEntity {
    private MuonState state;
    private MuonModel.Kind target=MuonModel.Kind.MUON;
    private long hostUnits,lastPayment;
    private final EnergyStorage energy=new EnergyStorage(20000,2000,0) {
        @Override public int receiveEnergy(int n,boolean simulate) {
            int accepted=super.receiveEnergy(n,simulate); if(!simulate && accepted>0) setChanged(); return accepted;
        }
    };
    private LazyOptional<net.minecraftforge.energy.IEnergyStorage> capability=LazyOptional.of(()->energy);
    public MuonChamberBlockEntity(BlockPos pos,BlockState block) { super(MuonContent.CHAMBER_ENTITY.get(),pos,block); }
    public MuonState state() { return state; }
    public int energy() { return energy.getEnergyStored(); }
    public void charge(int n) { energy.receiveEnergy(n,false); }
    public boolean prepare(MuonModel.Kind target,long hosts) {
        if(state!=null || hosts<0 || hosts>MuonModel.MAX_MUONS || target==MuonModel.Kind.ANTIMUON) return false;
        this.target=target; hostUnits=hosts; setChanged(); return true;
    }
    public boolean insert(MuonState source) {
        settle();
        if(state!=null || source.remaining()<=0 || energy()==0 || !(level instanceof ServerLevel server)) return false;
        var copy=MuonState.load(source.save()); copy.advance(AntimatterCapsuleItem.clock(server));
        if(copy.remaining()<=0) return false;
        if(target!=MuonModel.Kind.MUON) {
            if(!copy.bind(target,hostUnits)) return false;
            hostUnits-=Math.min(hostUnits,(long)Math.ceil(copy.remaining()));
        }
        state=copy; source.clearTransferredCharge();
        lastPayment=AntimatterCapsuleItem.clock(server); setChanged(); return true;
    }
    public void settle() {
        if(state==null || !(level instanceof ServerLevel server)) return;
        long now=AntimatterCapsuleItem.clock(server);
        // Intrinsic decay/capture continues even without FE; energy only powers observation.
        state.advance(now);
        long seconds=Math.max(0,now-lastPayment)/20;
        if(seconds>0) {
            long cost=Math.min(Integer.MAX_VALUE,seconds*MuonConfig.FE_COST.get());
            energy.deserializeNBT(IntTag.valueOf(Math.max(0,energy()-(int)cost)));
            lastPayment+=seconds*20;
        }
        setChanged();
    }
    public ItemStack extract() {
        settle();
        if(state==null) return ItemStack.EMPTY;
        var result=MuonContent.sample(state); state=null; setChanged(); return result;
    }
    public String readout() {
        return (state==null?"Empty muon spectrometer":state.readout())+" | host="+target+" ("+hostUnits+") | "+energy()+" FE";
    }
    @Override protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t); t.putString("Target",target.name()); t.putLong("HostUnits",hostUnits);
        t.putLong("LastPayment",lastPayment); t.putInt("FE",energy()); if(state!=null) t.put("MuonState",state.save());
    }
    @Override public void load(CompoundTag t) {
        super.load(t);
        try { target=MuonModel.Kind.valueOf(t.getString("Target")); }
        catch(IllegalArgumentException e) { target=MuonModel.Kind.MUON; }
        if(target==MuonModel.Kind.ANTIMUON) target=MuonModel.Kind.MUON;
        hostUnits=Math.max(0,Math.min(MuonModel.MAX_MUONS,t.getLong("HostUnits"))); lastPayment=t.getLong("LastPayment");
        energy.deserializeNBT(IntTag.valueOf(Math.max(0,Math.min(20000,t.getInt("FE")))));
        state=t.contains("MuonState")?MuonState.load(t.getCompound("MuonState")):null;
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side) {
        return cap==ForgeCapabilities.ENERGY?capability.cast():super.getCapability(cap,side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); capability.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); capability=LazyOptional.of(()->energy); }
}
