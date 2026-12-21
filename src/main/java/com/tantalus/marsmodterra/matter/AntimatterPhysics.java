package com.tantalus.marsmodterra.matter;
/** Rest-mass bookkeeping; no FE output and no annihilation energy multiplier. */
public final class AntimatterPhysics {
    public static final long MAX_PARTICLES=1_000_000_000_000L;
    public static final double C=299792458.0, ELECTRON_KG=9.1093837139e-31, PROTON_KG=1.67262192595e-27;
    public enum Species {
        POSITRON(ELECTRON_KG,1,"electron","gamma photons"),
        ANTIPROTON(PROTON_KG,-1,"proton","mesons → photons, leptons, neutrinos"),
        ANTIHYDROGEN(PROTON_KG+ELECTRON_KG-13.5984346*1.602176634e-19/(C*C),0,
                "hydrogen","baryon annihilation products and positron/electron photons");
        public final double massKg; public final int chargeE; public final String counterpart,products;
        Species(double mass,int charge,String counterpart,String products) {
            this.massKg=mass; this.chargeE=charge; this.counterpart=counterpart; this.products=products;
        }
    }
    public record Reaction(long pairs,double antimatterKg,double ordinaryMatterKg,
            double releasedJ,double depositedJ,double escapedJ,String products) {}
    public static long count(long n) { return Math.max(0,Math.min(MAX_PARTICLES,n)); }
    public static Reaction contact(Species species,long anti,String ordinary,long available) {
        if(anti<0 || available<0 || anti>MAX_PARTICLES) throw new IllegalArgumentException("Invalid particle budget");
        long pairs=species.counterpart.equals(ordinary)?Math.min(anti,available):0;
        double mass=pairs*species.massKg, energy=(mass+mass)*C*C;
        // Simplified calorimeter coupling, not a claim about microscopic branching fractions.
        return new Reaction(pairs,mass,mass,energy,energy*0.25,energy*0.75,species.products);
    }
    public static boolean contained(Species species,double vacuumPa,double kelvin,boolean field,boolean neutralTrap) {
        return Double.isFinite(vacuumPa) && vacuumPa>=0 && vacuumPa<=1e-7 && field
                && Double.isFinite(kelvin) && kelvin>0
                && (species!=Species.ANTIHYDROGEN || (neutralTrap && kelvin<=0.5));
    }
    private AntimatterPhysics() {}
}
