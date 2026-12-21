package com.tantalus.marsmodterra.matter;
import net.minecraft.nbt.CompoundTag;
/** An inert outcome ledger. Free-nucleon channel is a declared approximation, not r-process nucleosynthesis. */
public final class NuclearOutcome {
    public static final double MEAN_LIFE_SECONDS=878.4;
    public static final double MEAN_TICKS=20*MEAN_LIFE_SECONDS;
    public static final double BETA_Q_J=(DenseMatterModel.NEUTRON_KG-AntimatterPhysics.PROTON_KG-AntimatterPhysics.ELECTRON_KG)
        *AntimatterPhysics.C*AntimatterPhysics.C;
    private final long baryons,start;
    private long lastTick;
    private double ageTicks;
    public NuclearOutcome(long baryons,long start) {
        this.baryons=Math.max(0,Math.min(1000000,baryons)); this.start=Math.max(0,start); lastTick=this.start;
    }
    public long baryons() { return baryons; }
    public long initialProtons() { return baryons/20; }
    public double initialNeutrons() { return baryons-initialProtons(); }
    public double ageTicks() { return ageTicks; }
    public double neutrons() { return initialNeutrons()*Math.exp(-ageTicks/MEAN_TICKS); }
    public double decays() { return initialNeutrons()-neutrons(); }
    public double protons() { return initialProtons()+decays(); }
    public double electrons() { return protons(); }
    public double antineutrinos() { return decays(); }
    public double betaEnergyJ() { return decays()*BETA_Q_J; }
    public void advance(long now) {
        if(now>=lastTick) ageTicks=Math.min(1e15,ageTicks+(double)(now-lastTick));
        // A clock rollback rebases observation without renewing already accumulated decay.
        lastTick=Math.max(0,now);
    }
    public CompoundTag save() {
        var t=new CompoundTag(); t.putLong("Baryons",baryons); t.putLong("Start",start);
        t.putLong("LastTick",lastTick); t.putDouble("AgeTicks",ageTicks); return t;
    }
    public static NuclearOutcome load(CompoundTag t) {
        long n=t.getLong("Baryons"); double age=t.getDouble("AgeTicks");
        if(n<0 || n>1000000 || !Double.isFinite(age) || age<0 || age>1e15) return new NuclearOutcome(0,0);
        var result=new NuclearOutcome(n,t.getLong("Start")); result.ageTicks=age; result.lastTick=Math.max(0,t.getLong("LastTick"));
        return result;
    }
    public String readout() {
        return String.format(java.util.Locale.ROOT,
            "%d baryons | expected n %.6g / p %.6g / e- %.6g / electron antineutrinos %.6g | beta Q %.6g J (not harvested)",
            baryons,neutrons(),protons(),electrons(),antineutrinos(),betaEnergyJ());
    }
}
