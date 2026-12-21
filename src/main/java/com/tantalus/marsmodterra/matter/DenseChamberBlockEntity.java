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
/** Machine-local pressure/temperature/density fixture. Only ordinary samples or inert records leave. */
public final class DenseChamberBlockEntity extends BlockEntity {
    public static final int FE_PER_TICK=4, PREPARATION_FE=2000;
    private DenseMatterModel.Kind kind=DenseMatterModel.Kind.METALLIC_HYDROGEN;
    private ItemStack source=ItemStack.EMPTY;
    private long units,lastTick;
    private double kelvin=293.15,pressurePa=101325,densityKgM3,storedJ,dissipatedJ,inputJ;
    private boolean field,compressed;
    private NuclearOutcome outcome;
    private final EnergyStorage energy=new EnergyStorage(200000,20000,0) {
        @Override public int receiveEnergy(int n,boolean simulate) {
            if(!simulate) settle();
            int received=super.receiveEnergy(Math.max(0,n),simulate);
            if(!simulate && received>0) setChanged(); return received;
        }
    };
    private LazyOptional<net.minecraftforge.energy.IEnergyStorage> capability=LazyOptional.of(()->energy);
    public DenseChamberBlockEntity(BlockPos pos,BlockState state) { super(DenseMatterContent.ENTITY.get(),pos,state); }
    public DenseMatterModel.Kind kind() { return kind; }
    public long units() { return units; }
    public int energy() { return energy.getEnergyStored(); }
    public double storedJ() { return storedJ; }
    public double dissipatedJ() { return dissipatedJ; }
    public double inputJ() { return inputJ; }
    public NuclearOutcome outcome() { return outcome; }
    public boolean active() { return compressed && ready(); }
    public double conductivitySm() {
        var conductivity=DenseMatterModel.get(kind).conductivitySm();
        return active() && conductivity!=null?conductivity:0;
    }
    public double supportPressurePa() {
        return active()?DenseMatterModel.supportPressurePa(kind,densityKgM3,kelvin):0;
    }
    public int signal() {
        if(!active()) return 0;
        if(kind==DenseMatterModel.Kind.METALLIC_HYDROGEN) return 12;
        double ratio=0.1*DenseMatterModel.dominantGas(kind,densityKgM3).fermiTemperatureK()/kelvin;
        return Math.max(1,Math.min(15,(int)Math.floor(5*Math.log10(1+ratio))));
    }
    private long clock() { return level instanceof ServerLevel s?AntimatterCapsuleItem.clock(s):0; }
    public void charge(int n) { energy.receiveEnergy(n,false); }
    private boolean pay(int n) {
        if(energy()<n) return false;
        energy.deserializeNBT(IntTag.valueOf(energy()-n)); return true;
    }
    public static DenseMatterModel.Kind identify(ItemStack stack) {
        if(stack.is(DenseMatterContent.NUCLEAR_REFERENCE.get())) return DenseMatterModel.Kind.NEUTRON_STAR_MATTER;
        if(stack.getItem() instanceof IsotopeSampleItem isotope) return switch(isotope.definition().id()) {
            case "protium" -> DenseMatterModel.Kind.METALLIC_HYDROGEN;
            case "carbon_12" -> DenseMatterModel.Kind.ELECTRON_DEGENERATE_MATTER;
            default -> null;
        };
        return null;
    }
    public boolean select(DenseMatterModel.Kind next) {
        settle(); if(!source.isEmpty()) return false;
        ventAt(clock()); kind=next; changed(); return true;
    }
    public void nextMode() { select(DenseMatterModel.Kind.values()[(kind.ordinal()+1)%DenseMatterModel.Kind.values().length]); }
    /** A finite sub-sample is compressed; the rest of an isotope cell remains an ordinary buffer. */
    public boolean insert(ItemStack held) {
        settle(); var next=identify(held);
        if(!source.isEmpty() || held.isEmpty() || next==null) return false;
        long count=next==DenseMatterModel.Kind.NEUTRON_STAR_MATTER?DenseMatterContent.referenceBaryons(held):IsotopeSampleItem.atoms(held);
        if(count<=0) return false;
        if(next==DenseMatterModel.Kind.NEUTRON_STAR_MATTER && (kind!=next || !ready())) return false;
        if(kind!=next) { ventAt(clock()); kind=next; }
        source=held.copy(); source.setCount(1); held.shrink(1);
        units=Math.min(count,DenseMatterModel.get(kind).maximumUnits());
        outcome=null; storedJ=dissipatedJ=inputJ=0; compressed=false;
        lastTick=clock(); activate(); changed(); return true;
    }
    private boolean ready() { return energy()>=FE_PER_TICK && DenseMatterModel.supported(kind,kelvin,pressurePa,densityKgM3,field); }
    public boolean runPreset() {
        settle(); if(compressed || outcome!=null || !pay(PREPARATION_FE)) return false;
        var d=DenseMatterModel.get(kind);
        kelvin=d.presetKelvin(); pressurePa=d.presetPressurePa(); densityKgM3=d.modelDensityKgM3(); field=true;
        lastTick=clock(); activate(); changed(); return true;
    }
    private void activate() {
        if(source.isEmpty() || compressed || outcome!=null || !ready()) return;
        compressed=true; storedJ=DenseMatterModel.storedModelJ(kind,units); inputJ+=storedJ;
    }
    public void vent() { settle(); ventAt(clock()); changed(); }
    public void disableContainment() { vent(); }
    private void ventAt(long when) {
        if(compressed) { dissipatedJ+=storedJ; storedJ=0; compressed=false; }
        if(!source.isEmpty() && kind==DenseMatterModel.Kind.NEUTRON_STAR_MATTER && outcome==null)
            outcome=new NuclearOutcome(units,when);
        if(outcome!=null) outcome.advance(clock());
        field=false; kelvin=293.15; pressurePa=101325; densityKgM3=0;
    }
    public void settle() {
        if(!(level instanceof ServerLevel) || (!field && !compressed && outcome==null)) return;
        long now=clock();
        if(outcome!=null) { outcome.advance(now); lastTick=now; changed(); return; }
        if(now<lastTick || !ready()) { ventAt(Math.min(now,lastTick)); lastTick=now; changed(); return; }
        long elapsed=now-lastTick,available=energy()/FE_PER_TICK;
        if(elapsed==0) return;
        long paid=Math.min(elapsed,available);
        energy.deserializeNBT(IntTag.valueOf(energy()-(int)(paid*FE_PER_TICK)));
        if(elapsed>=available) ventAt(lastTick+available);
        lastTick=now; changed();
    }
    public ItemStack extract() {
        settle(); if(source.isEmpty()) return ItemStack.EMPTY;
        ventAt(clock());
        var result=outcome==null?source:DenseMatterContent.outcome(outcome);
        source=ItemStack.EMPTY; units=0; outcome=null; changed(); return result;
    }
    public String readout() {
        var d=DenseMatterModel.get(kind);
        return String.format(Locale.ROOT,
            "%s [%s; containment SPECULATIVE] | %s | %d active units, %.5g kg / %.5g m^3 proxy | %.5g K / %.5g Pa / %.5g kg/m^3 | sigma %.5g S/m / ideal support %.5g Pa | %d FE | model %.5g J + dissipated %.5g J = supplied %.5g J%s",
            kind,d.material().evidence(),active()?"CONFINED":"ordinary/outcome reference",units,
            DenseMatterModel.massKg(kind,units),DenseMatterModel.massKg(kind,units)/d.modelDensityKgM3(),
            kelvin,pressurePa,densityKgM3,conductivitySm(),supportPressurePa(),energy(),storedJ,dissipatedJ,inputJ,
            outcome==null?"":" | "+outcome.readout());
    }
    private void changed() {
        setChanged(); if(level==null) return;
        var actual=level.getBlockState(worldPosition);
        if(!actual.is(DenseMatterContent.CHAMBER.get())) return; // Removal must never restore this machine.
        if(actual.getValue(DenseChamberBlock.ACTIVE)!=active()) level.setBlock(worldPosition,actual.setValue(DenseChamberBlock.ACTIVE,active()),3);
        level.updateNeighbourForOutputSignal(worldPosition,actual.getBlock());
    }
    @Override protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putString("Kind",kind.name()); t.put("Source",source.save(new CompoundTag())); t.putLong("LastTick",lastTick);
        t.putDouble("Kelvin",kelvin); t.putDouble("PressurePa",pressurePa); t.putDouble("DensityKgM3",densityKgM3);
        t.putBoolean("Field",field); t.putBoolean("Compressed",compressed); t.putInt("FE",energy());
        t.putDouble("StoredJ",storedJ); t.putDouble("DissipatedJ",dissipatedJ); t.putDouble("InputJ",inputJ);
        if(outcome!=null) t.put("Outcome",outcome.save());
    }
    private static boolean finite(double n,double min,double max) { return Double.isFinite(n) && n>=min && n<=max; }
    @Override public void load(CompoundTag t) {
        super.load(t);
        try { kind=DenseMatterModel.Kind.valueOf(t.getString("Kind")); } catch(IllegalArgumentException e) { kind=DenseMatterModel.Kind.METALLIC_HYDROGEN; }
        source=ItemStack.of(t.getCompound("Source"));
        var sourceKind=identify(source);
        if(!source.isEmpty() && sourceKind==null) source=ItemStack.EMPTY;
        if(!source.isEmpty()) { source.setCount(1); kind=sourceKind; }
        units=source.isEmpty()?0:Math.min(DenseMatterModel.get(kind).maximumUnits(),
            kind==DenseMatterModel.Kind.NEUTRON_STAR_MATTER?DenseMatterContent.referenceBaryons(source):IsotopeSampleItem.atoms(source));
        lastTick=Math.max(0,t.getLong("LastTick"));
        kelvin=t.getDouble("Kelvin"); pressurePa=t.getDouble("PressurePa"); densityKgM3=t.getDouble("DensityKgM3");
        field=t.getBoolean("Field"); compressed=!source.isEmpty() && t.getBoolean("Compressed");
        energy.deserializeNBT(IntTag.valueOf(Math.max(0,Math.min(200000,t.getInt("FE")))));
        storedJ=t.getDouble("StoredJ"); dissipatedJ=t.getDouble("DissipatedJ"); inputJ=t.getDouble("InputJ");
        outcome=kind==DenseMatterModel.Kind.NEUTRON_STAR_MATTER && !source.isEmpty() && t.contains("Outcome")?NuclearOutcome.load(t.getCompound("Outcome")):null;
        boolean invalid=!finite(kelvin,1e-9,1e13) || !finite(pressurePa,0,1e36) || !finite(densityKgM3,0,1e20)
            || !finite(storedJ,0,1e6) || !finite(dissipatedJ,0,1e6) || !finite(inputJ,0,1e6)
            || Math.abs(storedJ+dissipatedJ-inputJ)>1e-15*Math.max(1,inputJ)
            || (compressed && (units==0 || Math.abs(storedJ-DenseMatterModel.storedModelJ(kind,units))>1e-20))
            || (outcome!=null && (outcome.baryons()!=units || compressed));
        if(invalid) {
            field=false; kelvin=293.15; pressurePa=101325; densityKgM3=0; compressed=false;
            storedJ=dissipatedJ=inputJ=0;
            if(kind==DenseMatterModel.Kind.NEUTRON_STAR_MATTER && !source.isEmpty()) {
                outcome=new NuclearOutcome(units,0); outcome.advance(1000000000000000L);
            }
        }
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side) {
        return cap==ForgeCapabilities.ENERGY?capability.cast():super.getCapability(cap,side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); capability.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); capability=LazyOptional.of(()->energy); }
}
