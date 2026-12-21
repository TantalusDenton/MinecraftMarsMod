package com.tantalus.marsmodterra.matter;
import net.minecraft.world.phys.Vec3;
/** A hypothetical cold, neutral, nonluminous candidate, not a confirmed element. */
public final class DarkMatterModel {
    public record Candidate(String id,MatterDefinition.Evidence evidence,Double particleMassKg,
            Double densityKgM3,double chargeE,boolean luminous,boolean chemicallyReactive,String provenance) {
        public Candidate {
            if(id==null || provenance==null || evidence!=MatterDefinition.Evidence.SPECULATIVE
                || chargeE!=0 || luminous || chemicallyReactive
                || (particleMassKg!=null && (!Double.isFinite(particleMassKg) || particleMassKg<=0))
                || (densityKgM3!=null && (!Double.isFinite(densityKgM3) || densityKgM3<=0)))
                throw new IllegalArgumentException("Invalid neutral dark-matter candidate");
        }
    }
    public static final Candidate CANDIDATE=load();
    public static final double G=6.67430e-11, MAX_MASS_KG=1, MAX_IMPULSE=.002;
    private static Candidate load() {
        try(var stream=DarkMatterModel.class.getResourceAsStream("/data/marsmodterra/matter/dark_matter.json")) {
            if(stream==null) throw new IllegalStateException("Missing dark matter profile");
            return new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(stream,
                java.nio.charset.StandardCharsets.UTF_8),Candidate.class);
        } catch(java.io.IOException e) { throw new IllegalStateException(e); }
    }
    public static double mass(double value) { return Double.isFinite(value)?Math.max(0,Math.min(MAX_MASS_KG,value)):0; }
    /** Softened Newtonian acceleration. This is not general relativity or a physical detector prediction. */
    public static double acceleration(double massKg,double distance) {
        if(!Double.isFinite(distance) || distance<0) return 0;
        return G*mass(massKg)/Math.max(1,distance*distance);
    }
    public static Vec3 impulse(Vec3 toward,double massKg,double gain) {
        double distance=toward.length();
        if(!Double.isFinite(distance) || distance<1e-9 || distance>6 || !Double.isFinite(gain)) return Vec3.ZERO;
        double magnitude=Math.min(MAX_IMPULSE,acceleration(massKg,distance)*Math.max(0,Math.min(1e8,gain))/20);
        return toward.scale(magnitude/distance);
    }
    private DarkMatterModel() {}
}
