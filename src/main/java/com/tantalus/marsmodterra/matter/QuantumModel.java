package com.tantalus.marsmodterra.matter;
import java.util.*;
/** SI reference thresholds and deliberately bounded, machine-local experiments. */
public final class QuantumModel {
    public enum Kind { SUPERFLUID_HELIUM_3, SUPERFLUID_HELIUM_4, RUBIDIUM_87_BEC, LEAD_SUPERCONDUCTOR, NIOBIUM_SUPERCONDUCTOR }
    public record Definition(String id,String element,MatterDefinition.Evidence evidence,
            double criticalTemperatureK,double lowFieldLimitTesla,double maximumPressurePa,String provenance) {
        public Definition {
            if(id==null || element==null || evidence!=MatterDefinition.Evidence.EXPERIMENTALLY_ESTABLISHED
                || !Double.isFinite(criticalTemperatureK) || criticalTemperatureK<=0
                || !Double.isFinite(lowFieldLimitTesla) || lowFieldLimitTesla<0
                || !Double.isFinite(maximumPressurePa) || maximumPressurePa<0 || provenance==null || provenance.isBlank())
                throw new IllegalArgumentException("Invalid quantum profile");
        }
    }
    private static final Map<Kind,Definition> DEFINITIONS=load();
    private static Map<Kind,Definition> load() {
        try(var stream=QuantumModel.class.getResourceAsStream("/data/marsmodterra/matter/quantum.json")) {
            if(stream==null) throw new IllegalStateException("Missing quantum profiles");
            var values=new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(stream,
                java.nio.charset.StandardCharsets.UTF_8),Definition[].class);
            var result=new EnumMap<Kind,Definition>(Kind.class);
            for(var d:values) if(result.put(Kind.valueOf(d.id().toUpperCase(Locale.ROOT)),d)!=null)
                throw new IllegalArgumentException("Duplicate quantum profile");
            if(result.size()!=Kind.values().length) throw new IllegalArgumentException("Missing quantum profile");
            return Collections.unmodifiableMap(result);
        } catch(java.io.IOException e) { throw new IllegalStateException(e); }
    }
    public static Definition get(Kind kind) { return DEFINITIONS.get(kind); }
    public static boolean helium(Kind k) { return k==Kind.SUPERFLUID_HELIUM_3 || k==Kind.SUPERFLUID_HELIUM_4; }
    public static boolean conductor(Kind k) { return k==Kind.LEAD_SUPERCONDUCTOR || k==Kind.NIOBIUM_SUPERCONDUCTOR; }
    /** Pb type-I law; Nb is restricted to a conservative low-field Meissner fixture, NOT Hc2. */
    public static double fieldLimit(Kind kind,double temperatureK) {
        var d=get(kind);
        return Math.max(0,d.lowFieldLimitTesla()*(1-Math.pow(temperatureK/d.criticalTemperatureK(),2)));
    }
    public static boolean active(Kind kind,double t,double p,double b,boolean trapped) {
        if(kind==null || !Double.isFinite(t) || t<=0 || !Double.isFinite(p) || p<0 || !Double.isFinite(b)) return false;
        var d=get(kind);
        if(t>=d.criticalTemperatureK() || p>d.maximumPressurePa()) return false;
        if(conductor(kind)) return Math.abs(b)<fieldLimit(kind,t);
        return kind!=Kind.RUBIDIUM_87_BEC || trapped;
    }
    /** Ideal harmonically trapped gas approximation, not the helium superfluid fraction. */
    public static double condensateFraction(double t) {
        return Math.max(0,Math.min(1,1-Math.pow(t/get(Kind.RUBIDIUM_87_BEC).criticalTemperatureK(),3)));
    }
    public static double coldPreset(Kind k) {
        return switch(k) {
            case SUPERFLUID_HELIUM_3 -> 0.0005;
            case SUPERFLUID_HELIUM_4 -> 1.0;
            case RUBIDIUM_87_BEC -> 50e-9;
            default -> 4.0;
        };
    }
    public static void validateChemistry() {
        for(var d:DEFINITIONS.values())
            if(com.ptmaterials.material.MaterialRegistry.get(d.element())==null)
                throw new IllegalStateException("Missing Elementarium identity "+d.element());
    }
    private QuantumModel() {}
}
