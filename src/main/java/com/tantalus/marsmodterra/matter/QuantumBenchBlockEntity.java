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
import java.util.Locale;
/** One finite sample, two flow reservoirs, one calibrated electrical loop; no global simulation. */
public final class QuantumBenchBlockEntity extends BlockEntity {
    public static final double INDUCTANCE_H=0.001, NORMAL_RESISTANCE_OHM=0.001;
    private ItemStack source=ItemStack.EMPTY;
    private QuantumModel.Kind kind;
    private long atoms,left,right,lastTick;
    private double temperatureK=293.15,pressurePa=101325,fieldTesla,currentA,heatJ,inputJ;
    private boolean trap;
    private int flowSignal;
    private final EnergyStorage energy=new EnergyStorage(20000,2000,0) {
        @Override public int receiveEnergy(int n,boolean simulate) {
            if(!simulate) settle();
            int received=super.receiveEnergy(n,simulate); if(!simulate && received>0) setChanged(); return received;
        }
    };
    private LazyOptional<net.minecraftforge.energy.IEnergyStorage> capability=LazyOptional.of(()->energy);
    public QuantumBenchBlockEntity(BlockPos pos,BlockState state) { super(QuantumContent.ENTITY.get(),pos,state); }
    public QuantumModel.Kind kind() { return kind; }
    public long atoms() { return atoms; }
    public long left() { return left; }
    public long right() { return right; }
    public double temperatureK() { return temperatureK; }
    public double currentA() { return currentA; }
    public double heatJ() { return heatJ; }
    public double inputJ() { return inputJ; }
    public double storedJ() { return 0.5*INDUCTANCE_H*currentA*currentA; }
    public int energy() { return energy.getEnergyStored(); }
    public boolean active() { return kind!=null && energy()>0 && QuantumModel.active(kind,temperatureK,pressurePa,fieldTesla,trap); }
    public double condensateFraction() { return kind==QuantumModel.Kind.RUBIDIUM_87_BEC && active()?QuantumModel.condensateFraction(temperatureK):0; }
    public double internalFieldTesla() { return kind!=null && QuantumModel.conductor(kind) && active()?0:fieldTesla; }
    public void charge(int n) { settle(); energy.receiveEnergy(n,false); }
    private boolean pay(int n) {
        if(energy()<n) return false;
        energy.deserializeNBT(IntTag.valueOf(energy()-n)); return true;
    }
    /** Determine actual registered Elementarium forms, never guessed item IDs. */
    public static QuantumModel.Kind identify(ItemStack stack) {
        if(stack.getItem() instanceof IsotopeSampleItem isotope) {
            return switch(isotope.definition().id()) {
                case "helium_3" -> QuantumModel.Kind.SUPERFLUID_HELIUM_3;
                case "helium_4" -> QuantumModel.Kind.SUPERFLUID_HELIUM_4;
                default -> null;
            };
        }
        for(var entry:QuantumContent.REFERENCES.entrySet()) if(stack.is(entry.getValue().get())) return entry.getKey();
        for(var entry:com.ptmaterials.registry.PtContent.entries()) {
            var name=entry.material().name();
            if(!name.equals("lead") && !name.equals("niobium")) continue;
            var ingot=entry.items().get(com.ptmaterials.material.MaterialForm.INGOT);
            if(ingot!=null && stack.is(ingot.get())) return name.equals("lead")?
                QuantumModel.Kind.LEAD_SUPERCONDUCTOR:QuantumModel.Kind.NIOBIUM_SUPERCONDUCTOR;
        }
        return null;
    }
    /** Consumes exactly one source cell/fixture, including in creative; extraction is its inverse. */
    public boolean insert(ItemStack held) {
        settle();
        var next=identify(held);
        if(!source.isEmpty() || held.isEmpty() || next==null) return false;
        long count=QuantumModel.helium(next)?IsotopeSampleItem.atoms(held):next==QuantumModel.Kind.RUBIDIUM_87_BEC?2000:0;
        if(QuantumModel.helium(next) && count<=0) return false;
        source=held.copy(); source.setCount(1); held.shrink(1);
        kind=next; atoms=count; left=count; right=0; currentA=heatJ=inputJ=0; flowSignal=0;
        temperatureK=293.15; pressurePa=101325; trap=false; fieldTesla=0;
        lastTick=clock(); changed(); return true;
    }
    private long clock() { return level instanceof ServerLevel s?AntimatterCapsuleItem.clock(s):0; }
    public boolean cool() {
        settle(); if(kind==null || !pay(200)) return false;
        temperatureK=QuantumModel.coldPreset(kind);
        // Liquid helium uses a sealed saturated-vapour-reference fixture. BEC uses ultra-high vacuum.
        pressurePa=QuantumModel.helium(kind)?1000:kind==QuantumModel.Kind.RUBIDIUM_87_BEC?1e-9:101325;
        changed(); return true;
    }
    public void warm() { settle(); temperatureK=293.15; quench(); flowSignal=0; changed(); }
    public void toggleTrap() { settle(); trap=!trap; changed(); }
    public void cycleField() {
        settle(); fieldTesla=fieldTesla==0?0.01:fieldTesla<0.05?0.1:0;
        if(kind!=null && QuantumModel.conductor(kind) && !active()) quench();
        changed();
    }
    /** Fixed finite pressure-head pulse, or external 1 A current seed. No energy output. */
    public boolean pulse(boolean reverse) {
        settle(); if(kind==null || !pay(50)) return false;
        if(QuantumModel.helium(kind)) {
            long available=reverse?right:left;
            long n=Math.min(available,Math.max(1,atoms/(active()?10:100)));
            if(reverse) { right-=n; left+=n; } else { left-=n; right+=n; }
            flowSignal=n==0?0:active()?10:1;
        } else if(QuantumModel.conductor(kind) && currentA<1) {
            double before=storedJ(); currentA=1; inputJ+=storedJ()-before;
        }
        changed(); return true;
    }
    private void quench() { heatJ+=storedJ(); currentA=0; }
    public int signal() {
        if(kind==null) return 0;
        if(QuantumModel.helium(kind)) return flowSignal;
        if(kind==QuantumModel.Kind.RUBIDIUM_87_BEC) return (int)Math.floor(15*condensateFraction());
        return currentA>0?(int)Math.ceil(15*Math.min(1,currentA)):0;
    }
    public void settle() {
        if(!(level instanceof ServerLevel) || source.isEmpty()) return;
        long now=clock();
        if(now<lastTick) {
            // A restored/rolled-back world clock must not grant free cold maintenance.
            temperatureK=293.15; trap=false; flowSignal=0; quench(); lastTick=now; changed(); return;
        }
        long elapsed=now-lastTick;
        if(elapsed==0) return;
        long powered=Math.min(elapsed,energy()); // 1 FE per tick; cold maintenance includes unloaded elapsed time.
        energy.deserializeNBT(IntTag.valueOf(energy()-(int)powered));
        boolean cold=active();
        if(powered<elapsed || energy()==0) { temperatureK=293.15; trap=false; flowSignal=0; cold=false; }
        if(kind!=null && QuantumModel.conductor(kind) && !cold) {
            // Conservative lumped RL decay; unpowered elapsed time never preserves a cold loop.
            double before=storedJ();
            currentA*=Math.exp(-NORMAL_RESISTANCE_OHM*(elapsed/20.0)/INDUCTANCE_H);
            if(currentA<1e-12) currentA=0;
            heatJ+=before-storedJ();
        }
        lastTick=now; changed();
    }
    public ItemStack extract() {
        settle(); if(source.isEmpty()) return ItemStack.EMPTY;
        quench(); var result=source; source=ItemStack.EMPTY; kind=null;
        atoms=left=right=0; flowSignal=0; temperatureK=293.15; trap=false; changed();
        return result;
    }
    private void changed() {
        setChanged();
        if(level!=null) {
            // During onRemove the world already contains the replacement; never restore this bench.
            var s=level.getBlockState(worldPosition);
            if(!s.is(QuantumContent.BENCH.get())) return;
            if(s.getValue(QuantumBenchBlock.ACTIVE)!=active())
                level.setBlock(worldPosition,s.setValue(QuantumBenchBlock.ACTIVE,active()),3);
            level.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
        }
    }
    public String readout() {
        return String.format(Locale.ROOT,"%s | %s | %.9g K / %.4g Pa / %.3g T | %d FE | flow %d:%d | condensate %.3f | I %.5g A / internal B %.3g T | loop %.6g J + heat %.6g J = input %.6g J",
            kind==null?"Empty quantum bench":kind,active()?"QUANTUM STATE":"response off / normal or outside calibration",temperatureK,pressurePa,fieldTesla,
            energy(),left,right,condensateFraction(),currentA,internalFieldTesla(),storedJ(),heatJ,inputJ);
    }
    @Override protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t); t.put("Source",source.save(new CompoundTag()));
        t.putLong("Atoms",atoms); t.putLong("Left",left); t.putLong("Right",right); t.putLong("LastTick",lastTick);
        t.putDouble("TemperatureK",temperatureK); t.putDouble("PressurePa",pressurePa); t.putDouble("FieldTesla",fieldTesla);
        t.putDouble("CurrentA",currentA); t.putDouble("HeatJ",heatJ); t.putDouble("InputJ",inputJ);
        t.putBoolean("Trap",trap); t.putInt("FlowSignal",flowSignal); t.putInt("FE",energy());
    }
    private static double finite(CompoundTag t,String key,double fallback,double min,double max) {
        double n=t.getDouble(key); return Double.isFinite(n)&&n>=min&&n<=max?n:fallback;
    }
    @Override public void load(CompoundTag t) {
        super.load(t); source=ItemStack.of(t.getCompound("Source")); if(!source.isEmpty()) source.setCount(1);
        kind=identify(source);
        if(kind==null) source=ItemStack.EMPTY;
        atoms=kind==null?0:QuantumModel.helium(kind)?IsotopeSampleItem.atoms(source):kind==QuantumModel.Kind.RUBIDIUM_87_BEC?2000:0;
        left=t.getLong("Left"); right=t.getLong("Right");
        if(left<0 || right<0 || left>atoms || right>atoms || left+right!=atoms) { left=atoms; right=0; }
        lastTick=Math.max(0,t.getLong("LastTick"));
        temperatureK=finite(t,"TemperatureK",293.15,1e-12,1e6);
        pressurePa=finite(t,"PressurePa",101325,0,1e12); fieldTesla=finite(t,"FieldTesla",0,0,10);
        currentA=finite(t,"CurrentA",0,0,1);
        inputJ=finite(t,"InputJ",0,0,1e100); heatJ=finite(t,"HeatJ",0,0,inputJ);
        if(storedJ()+heatJ>inputJ+1e-12) { currentA=0; heatJ=inputJ; }
        trap=t.getBoolean("Trap"); flowSignal=Math.max(0,Math.min(10,t.getInt("FlowSignal")));
        energy.deserializeNBT(IntTag.valueOf(Math.max(0,Math.min(20000,t.getInt("FE")))));
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side) {
        return cap==ForgeCapabilities.ENERGY?capability.cast():super.getCapability(cap,side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); capability.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); capability=LazyOptional.of(()->energy); }
}
