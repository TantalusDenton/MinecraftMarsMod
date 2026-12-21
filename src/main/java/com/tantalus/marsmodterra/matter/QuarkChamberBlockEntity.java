package com.tantalus.marsmodterra.matter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
public final class QuarkChamberBlockEntity extends BlockEntity {
    private QuarkMatterModel.Kind kind=QuarkMatterModel.Kind.STRANGELET;
    private long baryons,deadline,lastPayment;
    private double kelvin=293.15,pressure=101325,energyDensity,settledJ,storedThermalJ;
    private boolean field,hadronized;
    private int transitions;
    private final EnergyStorage energy=new EnergyStorage(200000,20000,0) {
        @Override public int receiveEnergy(int n,boolean simulate) {
            int accepted=super.receiveEnergy(n,simulate); if(!simulate && accepted>0) setChanged(); return accepted;
        }
    };
    private LazyOptional<net.minecraftforge.energy.IEnergyStorage> capability=LazyOptional.of(()->energy);
    public QuarkChamberBlockEntity(BlockPos pos,BlockState state) { super(QuarkMatterContent.CHAMBER_ENTITY.get(),pos,state); }
    public long baryons() { return baryons; }
    public boolean hadronized() { return hadronized; }
    public int transitions() { return transitions; }
    public double settledJ() { return settledJ; }
    public int energy() { return energy.getEnergyStored(); }
    public void charge(int n) { energy.receiveEnergy(n,false); }
    public void conditions(double k,double p,double u,boolean confinement) {
        if(!Double.isFinite(k) || k<=0 || k>4e12 || !Double.isFinite(p) || p<0 || p>1e36
            || !Double.isFinite(u) || u<0 || u>1e37) throw new IllegalArgumentException("Invalid experimental environment");
        kelvin=k; pressure=p; energyDensity=u; field=confinement; setChanged();
        if(baryons>0 && !hadronized && !ready(kind)) relax();
    }
    public void prepare(QuarkMatterModel.Kind mode) {
        if(baryons>0) return;
        kind=mode;
        conditions(mode==QuarkMatterModel.Kind.QUARK_GLUON_PLASMA?2.5e12:1e8,
                mode==QuarkMatterModel.Kind.QUARK_GLUON_PLASMA?6e34:1e34,
                mode==QuarkMatterModel.Kind.QUARK_GLUON_PLASMA?2e35:0,true);
    }
    public boolean ready(QuarkMatterModel.Kind mode) {
        return energy()>0 && QuarkMatterModel.supported(mode,kelvin,pressure,energyDensity,field);
    }
    public boolean insert(QuarkMatterModel.Kind mode,long n,long expires) {
        settle();
        long now=level instanceof ServerLevel server?AntimatterCapsuleItem.clock(server):0;
        if(baryons!=0 || n<=0 || n>QuarkMatterModel.get(mode).maximumBaryons() || expires<=now || !ready(mode)) return false;
        kind=mode; baryons=n; hadronized=false;
        storedThermalJ=QuarkMatterModel.thermalBudgetJ(kind,n,energyDensity);
        deadline=Math.min(expires,now+QuarkMatterConfig.lifetime(mode)); lastPayment=now; settledJ=0;
        setChanged(); return true;
    }
    public void settle() {
        if(baryons==0 || hadronized || !(level instanceof ServerLevel server)) return;
        long now=AntimatterCapsuleItem.clock(server);
        long seconds=Math.max(0,now-lastPayment)/20;
        long cost=Math.min(Integer.MAX_VALUE,seconds*QuarkMatterConfig.FE_PER_SECOND.get());
        if(now>=deadline || !ready(kind) || cost>energy()) { relax(); return; }
        if(cost>0) { energy.deserializeNBT(IntTag.valueOf(energy()-(int)cost)); lastPayment+=seconds*20; setChanged(); }
    }
    public void relax() {
        if(baryons==0 || hadronized) return;
        // Keep exactly the same baryon budget; no rest-mass annihilation or neighbor conversion.
        hadronized=true; transitions++;
        settledJ=storedThermalJ;
        field=false; kelvin=293.15; pressure=101325; energyDensity=0; setChanged();
        if(level instanceof ServerLevel server)
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                worldPosition.getX()+.5,worldPosition.getY()+1,worldPosition.getZ()+.5,4,.15,.1,.15,.005);
    }
    public ItemStack extract() {
        settle();
        if(baryons==0) return ItemStack.EMPTY;
        ItemStack result;
        if(hadronized) result=QuarkMatterContent.residue(baryons,settledJ);
        else {
            int cost=QuarkMatterConfig.FE_PER_SECOND.get();
            if(energy()<cost) return ItemStack.EMPTY;
            energy.deserializeNBT(IntTag.valueOf(energy()-cost));
            result=QuarkMatterContent.sample(kind,baryons,deadline);
        }
        baryons=0; setChanged(); return result;
    }
    public String readout() {
        return String.format(java.util.Locale.ROOT,
                "%s [%s; containment SPECULATIVE] | %s | %d baryons | %.4g kg proxy | %.4g K | %.4g Pa | %.4g J/m³ | %d FE | settled %.4g J",
                kind,QuarkMatterModel.get(kind).evidence(),hadronized?"hadronic residue":"transient",
                baryons,QuarkMatterModel.massKg(baryons),kelvin,pressure,energyDensity,energy(),settledJ);
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("Kind",kind.name()); tag.putLong("Baryons",baryons); tag.putLong("Deadline",deadline);
        tag.putLong("LastPayment",lastPayment); tag.putBoolean("Hadronized",hadronized); tag.putBoolean("Field",field);
        tag.putDouble("Kelvin",kelvin); tag.putDouble("Pressure",pressure); tag.putDouble("EnergyDensity",energyDensity);
        tag.putDouble("SettledJ",settledJ); tag.putInt("Transitions",transitions); tag.putInt("FE",energy());
        tag.putDouble("StoredThermalJ",storedThermalJ);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        try { kind=QuarkMatterModel.Kind.valueOf(tag.getString("Kind")); }
        catch(IllegalArgumentException e) { kind=QuarkMatterModel.Kind.STRANGELET; }
        baryons=QuarkMatterModel.baryons(kind,tag.getLong("Baryons"));
        deadline=tag.getLong("Deadline"); lastPayment=tag.getLong("LastPayment");
        hadronized=tag.getBoolean("Hadronized"); field=tag.getBoolean("Field");
        kelvin=tag.getDouble("Kelvin"); pressure=tag.getDouble("Pressure"); energyDensity=tag.getDouble("EnergyDensity");
        settledJ=Double.isFinite(tag.getDouble("SettledJ"))?Math.max(0,tag.getDouble("SettledJ")):0;
        storedThermalJ=Double.isFinite(tag.getDouble("StoredThermalJ"))?Math.max(0,Math.min(1,tag.getDouble("StoredThermalJ"))):0;
        transitions=Math.max(0,tag.getInt("Transitions"));
        energy.deserializeNBT(IntTag.valueOf(Math.max(0,Math.min(200000,tag.getInt("FE")))));
        if(!Double.isFinite(kelvin) || kelvin<=0 || kelvin>4e12 || !Double.isFinite(pressure) || pressure<0 || pressure>1e36
                || !Double.isFinite(energyDensity) || energyDensity<0 || energyDensity>1e37) {
            kelvin=293.15; pressure=101325; energyDensity=0; field=false;
        }
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side) {
        return cap==ForgeCapabilities.ENERGY?capability.cast():super.getCapability(cap,side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); capability.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); capability=LazyOptional.of(()->energy); }
}
