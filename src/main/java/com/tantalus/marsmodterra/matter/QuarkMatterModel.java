package com.tantalus.marsmodterra.matter;
import java.util.*;
public final class QuarkMatterModel {
    public enum Kind { STRANGE_MATTER, STRANGELET, QUARK_GLUON_PLASMA }
    public record Definition(String id,MatterDefinition.Evidence evidence,Double measuredDensityKgM3,
            Double halfLifeSeconds,long maximumBaryons,double modelDensityKgM3,
            double minPressurePa,double minKelvin,double maxKelvin,double minEnergyDensityJm3,String composition,String provenance) {
        public Definition {
            if(id==null || evidence==null || composition==null || composition.isBlank() || provenance==null || maximumBaryons<1 || maximumBaryons>1000000
                    || !Double.isFinite(modelDensityKgM3) || modelDensityKgM3<=0
                    || !Double.isFinite(minPressurePa) || minPressurePa<0
                    || !Double.isFinite(minKelvin) || minKelvin<=0 || !Double.isFinite(maxKelvin) || maxKelvin<minKelvin
                    || !Double.isFinite(minEnergyDensityJm3) || minEnergyDensityJm3<0
                    || (measuredDensityKgM3!=null && (!Double.isFinite(measuredDensityKgM3) || measuredDensityKgM3<=0))
                    || (halfLifeSeconds!=null && (!Double.isFinite(halfLifeSeconds) || halfLifeSeconds<=0)))
                throw new IllegalArgumentException("Invalid quark matter definition");
        }
    }
    private static final Map<Kind,Definition> DATA=load();
    private static Map<Kind,Definition> load() {
        try(var stream=QuarkMatterModel.class.getResourceAsStream("/data/marsmodterra/matter/quark_matter.json")) {
            if(stream==null) throw new IllegalStateException("Missing quark matter definitions");
            var definitions=new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(stream,
                    java.nio.charset.StandardCharsets.UTF_8),Definition[].class);
            var result=new EnumMap<Kind,Definition>(Kind.class);
            for(var d:definitions) if(result.put(Kind.valueOf(d.id().toUpperCase(Locale.ROOT)),d)!=null)
                throw new IllegalArgumentException("Duplicate definition");
            if(result.size()!=Kind.values().length) throw new IllegalArgumentException("Missing quark matter state");
            if(result.get(Kind.QUARK_GLUON_PLASMA).evidence()!=MatterDefinition.Evidence.EXPERIMENTALLY_ESTABLISHED
                || result.get(Kind.STRANGELET).evidence()!=MatterDefinition.Evidence.SPECULATIVE
                || result.get(Kind.STRANGE_MATTER).evidence()!=MatterDefinition.Evidence.SPECULATIVE)
                throw new IllegalArgumentException("Incorrect evidence labels");
            return Collections.unmodifiableMap(result);
        } catch(java.io.IOException e) { throw new IllegalStateException(e); }
    }
    public static Definition get(Kind kind) { return DATA.get(kind); }
    public static long baryons(Kind kind,long n) { return Math.max(0,Math.min(get(kind).maximumBaryons(),n)); }
    /** Baryon rest-mass proxy only, not the unknown binding energy of a strangelet. */
    public static double massKg(long baryons) {
        if(baryons<0 || baryons>1000000) throw new IllegalArgumentException("Invalid baryon budget");
        return baryons*AntimatterPhysics.PROTON_KG;
    }
    public static boolean supported(Kind kind,double kelvin,double pressure,double energyDensity,boolean field) {
        var d=get(kind);
        return field && Double.isFinite(kelvin) && kelvin>=d.minKelvin() && kelvin<=d.maxKelvin()
                && Double.isFinite(pressure) && pressure>=d.minPressurePa()
                && Double.isFinite(energyDensity) && energyDensity>=d.minEnergyDensityJm3();
    }
    public static double thermalBudgetJ(Kind kind,long n,double energyDensity) {
        if(!Double.isFinite(energyDensity) || energyDensity<0 || energyDensity>1e37) throw new IllegalArgumentException("Invalid energy density");
        return kind==Kind.QUARK_GLUON_PLASMA?energyDensity*massKg(n)/get(kind).modelDensityKgM3():0;
    }
    private QuarkMatterModel() {}
}
