package com.tantalus.marsmodterra.matter;
import java.util.*;
public final class MuonModel {
    public enum Kind { MUON, ANTIMUON, MUONIC_ATOM, MUONIC_WATER }
    public record Definition(String id,MatterDefinition.Evidence evidence,int muonChargeE,
            double meanLifeSeconds,double captureRatePerSecond,String composition,
            String decayProducts,String captureProducts,String provenance) {
        public Definition {
            if(id==null || evidence==null || Math.abs(muonChargeE)!=1 || !Double.isFinite(meanLifeSeconds)
                || meanLifeSeconds<=0 || !Double.isFinite(captureRatePerSecond) || captureRatePerSecond<0
                || (muonChargeE>0 && captureRatePerSecond!=0) || composition==null || decayProducts==null
                || captureProducts==null || provenance==null) throw new IllegalArgumentException("Invalid muonic definition");
        }
    }
    public static final double MASS_KG=105.6583755e6*1.602176634e-19/(AntimatterPhysics.C*AntimatterPhysics.C);
    public static final long MAX_MUONS=1000000;
    public static final double FREE_MEAN_LIFE_SECONDS=2.1969811e-6;
    private static final Map<Kind,Definition> DEFINITIONS=load();
    private static Map<Kind,Definition> load() {
        try(var stream=MuonModel.class.getResourceAsStream("/data/marsmodterra/matter/muons.json")) {
            if(stream==null) throw new IllegalStateException("Missing muon profiles");
            var values=new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(stream,
                java.nio.charset.StandardCharsets.UTF_8),Definition[].class);
            var result=new EnumMap<Kind,Definition>(Kind.class);
            for(var d:values) if(result.put(Kind.valueOf(d.id().toUpperCase(Locale.ROOT)),d)!=null)
                throw new IllegalArgumentException("Duplicate muonic state");
            if(result.size()!=Kind.values().length) throw new IllegalArgumentException("Missing muonic state");
            return Collections.unmodifiableMap(result);
        } catch(java.io.IOException e) { throw new IllegalStateException(e); }
    }
    public static Definition get(Kind kind) { return DEFINITIONS.get(kind); }
    public static double captureFraction(Kind kind) {
        var d=get(kind); return d.captureRatePerSecond()/(1/d.meanLifeSeconds()+d.captureRatePerSecond());
    }
    public static void validateChemistry() {
        if(com.ptmaterials.material.MaterialRegistry.get("hydrogen")==null
            || com.ptmaterials.material.MaterialRegistry.get("oxygen")==null)
            throw new IllegalStateException("Elementarium host identities missing");
    }
    private MuonModel() {}
}
