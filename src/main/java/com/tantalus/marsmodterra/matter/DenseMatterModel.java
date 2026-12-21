package com.tantalus.marsmodterra.matter;
import java.util.*;
/** Reference profiles plus a zero-temperature, noninteracting relativistic Fermi-gas instrument. */
public final class DenseMatterModel {
    public enum Kind { METALLIC_HYDROGEN, ELECTRON_DEGENERATE_MATTER, NEUTRON_STAR_MATTER }
    public static final double HBAR=1.054571817e-34, KB=1.380649e-23, U=1.66053906660e-27;
    public static final double NEUTRON_KG=1.67492750056e-27;
    public record Definition(MatterDefinition material,double modelDensityKgM3,double minDensityKgM3,
            double maxDensityKgM3,double minPressurePa,double maxPressurePa,double minKelvin,double maxKelvin,
            double presetKelvin,double presetPressurePa,long maximumUnits,Double conductivitySm) {
        public Definition {
            if(material==null || !positive(modelDensityKgM3) || !positive(minDensityKgM3)
                || !positive(maxDensityKgM3) || minDensityKgM3>modelDensityKgM3 || modelDensityKgM3>maxDensityKgM3
                || !positive(minPressurePa) || !positive(maxPressurePa) || maxPressurePa<minPressurePa
                || !positive(minKelvin) || !positive(maxKelvin) || maxKelvin<minKelvin
                || !positive(presetKelvin) || presetKelvin<minKelvin || presetKelvin>maxKelvin
                || !positive(presetPressurePa) || presetPressurePa<minPressurePa || presetPressurePa>maxPressurePa
                || maximumUnits<1 || maximumUnits>1000000 || (conductivitySm!=null && !positive(conductivitySm)))
                throw new IllegalArgumentException("Invalid dense-matter profile");
        }
    }
    private static boolean positive(double n) { return Double.isFinite(n) && n>0; }
    private static final Map<Kind,Definition> DATA=load();
    private static Map<Kind,Definition> load() {
        try(var stream=DenseMatterModel.class.getResourceAsStream("/data/marsmodterra/matter/dense_matter.json")) {
            if(stream==null) throw new IllegalStateException("Missing dense-matter profiles");
            var values=new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8),Definition[].class);
            var result=new EnumMap<Kind,Definition>(Kind.class);
            for(var d:values) if(result.put(Kind.valueOf(d.material().id().toUpperCase(Locale.ROOT)),d)!=null)
                throw new IllegalArgumentException("Duplicate dense-matter profile");
            if(result.size()!=Kind.values().length
                || result.get(Kind.METALLIC_HYDROGEN).material().evidence()!=MatterDefinition.Evidence.EXPERIMENTALLY_ESTABLISHED
                || result.get(Kind.ELECTRON_DEGENERATE_MATTER).material().evidence()!=MatterDefinition.Evidence.THEORETICALLY_SUPPORTED
                || result.get(Kind.NEUTRON_STAR_MATTER).material().evidence()!=MatterDefinition.Evidence.THEORETICALLY_SUPPORTED)
                throw new IllegalArgumentException("Missing state or incorrect evidence");
            return Collections.unmodifiableMap(result);
        } catch(java.io.IOException e) { throw new IllegalStateException(e); }
    }
    public static Definition get(Kind kind) { return DATA.get(kind); }
    public record FermiGas(double pressurePa,double kineticEnergyDensityJm3,double fermiTemperatureK) {}
    public static FermiGas fermiGas(double n,double mass) {
        if(!positive(n) || n>1e48 || !positive(mass) || mass>1) throw new IllegalArgumentException("Invalid fermion gas");
        double c=AntimatterPhysics.C, x=HBAR*Math.cbrt(3*Math.PI*Math.PI*n)/(mass*c);
        double rest=n*mass*c*c, root=Math.sqrt(1+x*x);
        double tf=mass*c*c*(x*x/(root+1))/KB;
        if(x<0.01) return new FermiGas(rest*x*x/5,0.3*rest*x*x,tf);
        double asinh=Math.log(x+root), cube=x*x*x;
        double pressure=rest/(8*cube)*(x*(2*x*x-3)*root+3*asinh);
        double kinetic=rest*(3/(8*cube)*(x*(1+2*x*x)*root-asinh)-1);
        return new FermiGas(pressure,kinetic,tf);
    }
    public static double massKg(Kind kind,long units) {
        if(units<0 || units>get(kind).maximumUnits()) throw new IllegalArgumentException("Invalid sample count");
        return switch(kind) {
            case METALLIC_HYDROGEN -> units*IsotopeCatalog.get("protium").atomicMassDa()*U;
            case ELECTRON_DEGENERATE_MATTER -> units*12*U;
            case NEUTRON_STAR_MATTER -> (units-units/20)*NEUTRON_KG+(units/20)*(AntimatterPhysics.PROTON_KG+AntimatterPhysics.ELECTRON_KG);
        };
    }
    public static FermiGas dominantGas(Kind kind,double density) {
        if(!positive(density) || density>1e20) throw new IllegalArgumentException("Invalid density");
        if(kind==Kind.ELECTRON_DEGENERATE_MATTER)
            return fermiGas(density/(2*U),AntimatterPhysics.ELECTRON_KG);
        if(kind==Kind.NEUTRON_STAR_MATTER)
            return fermiGas(0.95*density/NEUTRON_KG,NEUTRON_KG);
        throw new IllegalArgumentException("Hydrogen fluid is not this degenerate-gas model");
    }
    public static double supportPressurePa(Kind kind,double density,double kelvin) {
        if(!positive(kelvin) || kelvin>1e13) throw new IllegalArgumentException("Invalid temperature");
        if(kind==Kind.METALLIC_HYDROGEN) return get(kind).minPressurePa();
        double pressure=dominantGas(kind,density).pressurePa();
        if(kind==Kind.ELECTRON_DEGENERATE_MATTER) return pressure+density/(12*U)*KB*kelvin;
        // Free n/p/e proxy only; strong-interaction pressure and beta equilibrium are NOT solved.
        double n=0.05*density/NEUTRON_KG;
        return pressure+fermiGas(n,AntimatterPhysics.ELECTRON_KG).pressurePa()+fermiGas(n,AntimatterPhysics.PROTON_KG).pressurePa();
    }
    public static boolean supported(Kind kind,double k,double p,double density,boolean field) {
        if(kind==null || !field || !positive(k) || !positive(p) || !positive(density)) return false;
        var d=get(kind);
        if(k<d.minKelvin() || k>d.maxKelvin() || p<d.minPressurePa() || p>d.maxPressurePa()
                || density<d.minDensityKgM3() || density>d.maxDensityKgM3()) return false;
        return kind==Kind.METALLIC_HYDROGEN ||
            (k<=0.1*dominantGas(kind,density).fermiTemperatureK() && p>=supportPressurePa(kind,density,k));
    }
    /** A bounded, externally supplied calibration energy, not a complete compression work integral. */
    public static double storedModelJ(Kind kind,long units) {
        var d=get(kind); double volume=massKg(kind,units)/d.modelDensityKgM3();
        if(kind==Kind.METALLIC_HYDROGEN) return d.presetPressurePa()*volume;
        double u=dominantGas(kind,d.modelDensityKgM3()).kineticEnergyDensityJm3();
        if(kind==Kind.NEUTRON_STAR_MATTER) {
            double n=0.05*d.modelDensityKgM3()/NEUTRON_KG;
            u+=fermiGas(n,AntimatterPhysics.ELECTRON_KG).kineticEnergyDensityJm3()+fermiGas(n,AntimatterPhysics.PROTON_KG).kineticEnergyDensityJm3();
        }
        return u*volume;
    }
    public static void validateChemistry() {
        for(String name:new String[]{"hydrogen","carbon"})
            if(com.ptmaterials.material.MaterialRegistry.get(name)==null) throw new IllegalStateException("Missing Elementarium identity "+name);
        for(var kind:Kind.values()) {
            var d=get(kind);
            if(!supported(kind,d.presetKelvin(),d.presetPressurePa(),d.modelDensityKgM3(),true))
                throw new IllegalStateException("Invalid dense-matter preset "+kind);
        }
    }
    private DenseMatterModel() {}
}
