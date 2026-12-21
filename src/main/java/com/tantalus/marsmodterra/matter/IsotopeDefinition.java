package com.tantalus.marsmodterra.matter;
public record IsotopeDefinition(String id,String element,int protons,int neutrons,double atomicMassDa,
        Double halfLifeYears,String daughter,String radiation,String provenance) {
    public IsotopeDefinition {
        if(id==null || element==null || protons<1 || neutrons<0 || !Double.isFinite(atomicMassDa) || atomicMassDa<=0
            || (halfLifeYears!=null && (!Double.isFinite(halfLifeYears) || halfLifeYears<=0)))
            throw new IllegalArgumentException("Invalid isotope");
        if(halfLifeYears!=null && (daughter==null || radiation==null)) throw new IllegalArgumentException("Missing decay products");
    }
    public boolean stable() { return halfLifeYears==null; }
    public double remaining(double years) {
        if(!Double.isFinite(years) || years<0) throw new IllegalArgumentException("Invalid age");
        return stable()?1:Math.exp(-Math.log(2)*years/halfLifeYears);
    }
}
