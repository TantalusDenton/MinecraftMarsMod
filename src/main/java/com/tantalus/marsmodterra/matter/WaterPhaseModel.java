package com.tantalus.marsmodterra.matter;
/** Conservative calibrated operating windows, not a complete equilibrium equation of state. */
public final class WaterPhaseModel {
    private record Window(String phase,double minK,double maxK,double minPa,double maxPa) {}
    private static final Window[] WINDOWS=loadWindows();
    private static Window[] loadWindows() {
        try (var stream=WaterPhaseModel.class.getResourceAsStream("/data/marsmodterra/matter/water_windows.json")) {
            if (stream==null) throw new IllegalStateException("Missing phase windows");
            var windows=new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(
                    stream,java.nio.charset.StandardCharsets.UTF_8),Window[].class);
            for (var w : windows) {
                validate(w.minK,w.minPa); validate(w.maxK,w.maxPa);
                MatterCatalog.get(w.phase);
                if (w.minK>w.maxK || w.minPa>w.maxPa) throw new IllegalArgumentException("Reversed window");
            }
            return windows;
        } catch(java.io.IOException e) { throw new IllegalStateException(e); }
    }
    public enum Preparation { EQUILIBRIUM, ORDERED, QUENCHED, CUBIC }
    public static String phase(double k,double p) { return phase(k,p,"ice_ih",Preparation.EQUILIBRIUM); }
    public static String phase(double k,double p,String previous,Preparation preparation) {
        validate(k,p);
        if (p < 1e6) {
            if (k>=373.15) return "water_vapor";
            if (k>=273.15) return "liquid_water";
            if (k<=70 && preparation==Preparation.ORDERED) return "ice_xi";
            if (k<120 && preparation==Preparation.QUENCHED) return "amorphous_ice";
            if (k>=130 && k<=180 && preparation==Preparation.CUBIC) return "ice_ic";
            return "ice_ih";
        }
        if (p>=250e6 && p<=350e6 && k>=100 && k<=160
                && (previous.equals("ice_iii") || previous.equals("ice_ix"))) return "ice_ix";
        for (var w : WINDOWS) if (p>=w.minPa && p<=w.maxPa && k>=w.minK && k<=w.maxK) return w.phase;
        return "unresolved_water";
    }
    public static void validate(double k,double p) {
        if (!Double.isFinite(k) || !Double.isFinite(p) || k < 40 || k > 4000 || p < 101325 || p > 250e9)
            throw new IllegalArgumentException("Chamber range: 40–4000 K, 101325–250000000000 Pa");
    }
    private WaterPhaseModel() {}
}
