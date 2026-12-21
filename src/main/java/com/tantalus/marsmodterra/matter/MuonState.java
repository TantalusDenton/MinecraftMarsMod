package com.tantalus.marsmodterra.matter;
import net.minecraft.nbt.CompoundTag;
/** Finite expected-population ensemble with competing decay/capture. No random tick rerolls. */
public final class MuonState {
    private MuonModel.Kind kind;
    private long initial,lastTick,ageTicks;
    private int meanTicks;
    private double remaining,decays,hydrogenCaptures,oxygenCaptures,hostUnits;
    public MuonState(MuonModel.Kind kind,long count,long now,int meanTicks) {
        if(count<0 || count>MuonModel.MAX_MUONS || meanTicks<1 || meanTicks>200)
            throw new IllegalArgumentException("Invalid muon cell");
        this.kind=java.util.Objects.requireNonNull(kind); initial=count; remaining=count;
        this.lastTick=now; this.meanTicks=meanTicks;
        hostUnits=(kind==MuonModel.Kind.MUONIC_ATOM || kind==MuonModel.Kind.MUONIC_WATER)?count:0;
    }
    public MuonModel.Kind kind() { return kind; }
    public long initial() { return initial; }
    public double remaining() { return remaining; }
    public double decays() { return decays; }
    public double hydrogenCaptures() { return hydrogenCaptures; }
    public double oxygenCaptures() { return oxygenCaptures; }
    public double hostUnits() { return hostUnits; }
    public int meanTicks() { return meanTicks; }
    public long ageTicks() { return ageTicks; }
    public void clearTransferredCharge() {
        initial=0; remaining=0; decays=0; hydrogenCaptures=0; oxygenCaptures=0; hostUnits=0;
    }
    public double electronEvents() { return MuonModel.get(kind).muonChargeE()<0?decays:0; }
    public double positronEvents() { return MuonModel.get(kind).muonChargeE()>0?decays:0; }
    public double captureNeutrinoEvents() { return hydrogenCaptures+oxygenCaptures; }
    public void advance(long now) {
        long elapsed=now>=lastTick?Math.min(1000000,now-lastTick):0;
        lastTick=Math.max(now,lastTick);
        if(elapsed==0 || remaining<=0) return;
        ageTicks=Math.min(1000000,ageTicks+elapsed);
        var profile=MuonModel.get(kind);
        double decayRate=1/profile.meanLifeSeconds(),captureRate=profile.captureRatePerSecond();
        double seconds=elapsed*MuonModel.FREE_MEAN_LIFE_SECONDS/meanTicks;
        double removed=remaining*(-Math.expm1(-(decayRate+captureRate)*seconds));
        if(ageTicks>=12L*meanTicks) removed=remaining; // finite tail cutoff, not a stable residual muon.
        double captured=removed*captureRate/(decayRate+captureRate);
        remaining=Math.max(0,remaining-removed); decays+=removed-captured;
        if(kind==MuonModel.Kind.MUONIC_ATOM) hydrogenCaptures+=captured;
        if(kind==MuonModel.Kind.MUONIC_WATER) oxygenCaptures+=captured;
    }
    /** Formation changes the environment, never restarts the muon's elapsed age. */
    public boolean bind(MuonModel.Kind target,long availableHostUnits) {
        if(kind!=MuonModel.Kind.MUON || remaining<=0 || availableHostUnits<remaining
            || (target!=MuonModel.Kind.MUONIC_ATOM && target!=MuonModel.Kind.MUONIC_WATER)) return false;
        kind=target; hostUnits=remaining; return true;
    }
    public String readout() {
        var d=MuonModel.get(kind);
        return String.format(java.util.Locale.ROOT,
            "%s [%s] | active %.6g / %d | decays %.6g | H captures %.6g | O captures %.6g | %.9g real s mean reference / %d simulated ticks",
            kind,d.evidence(),remaining,initial,decays,hydrogenCaptures,oxygenCaptures,d.meanLifeSeconds(),meanTicks)
            +" | decay: "+d.decayProducts()+" | capture: "+d.captureProducts();
    }
    public CompoundTag save() {
        var t=new CompoundTag(); t.putString("Kind",kind.name()); t.putLong("Initial",initial);
        t.putLong("LastTick",lastTick); t.putLong("AgeTicks",ageTicks); t.putInt("MeanTicks",meanTicks);
        t.putDouble("Remaining",remaining); t.putDouble("Decays",decays);
        t.putDouble("HydrogenCaptures",hydrogenCaptures); t.putDouble("OxygenCaptures",oxygenCaptures);
        t.putDouble("HostUnits",hostUnits); return t;
    }
    public static MuonState load(CompoundTag t) {
        try {
            var result=new MuonState(MuonModel.Kind.valueOf(t.getString("Kind")),t.getLong("Initial"),
                t.getLong("LastTick"),t.getInt("MeanTicks"));
            double r=t.getDouble("Remaining"),d=t.getDouble("Decays"),h=t.getDouble("HydrogenCaptures"),
                o=t.getDouble("OxygenCaptures"),host=t.getDouble("HostUnits");
            if(!Double.isFinite(r+d+h+o+host) || r<0 || d<0 || h<0 || o<0 || host<0
                || host>result.initial || Math.abs(r+d+h+o-result.initial)>1e-5
                || (result.kind==MuonModel.Kind.ANTIMUON && (h!=0 || o!=0)))
                throw new IllegalArgumentException("Invalid muon accounting");
            result.remaining=r; result.decays=d; result.hydrogenCaptures=h; result.oxygenCaptures=o;
            result.hostUnits=host; result.ageTicks=Math.max(0,Math.min(1000000,t.getLong("AgeTicks"))); return result;
        } catch(IllegalArgumentException e) {
            return new MuonState(MuonModel.Kind.MUON,0,0,40); // fail closed, never mint a replacement charge.
        }
    }
}
