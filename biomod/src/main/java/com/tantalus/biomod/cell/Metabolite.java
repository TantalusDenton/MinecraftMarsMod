package com.tantalus.biomod.cell;

import java.util.Locale;

/** Molecules tracked inside living cells. One pool unit is one stoichiometric unit of the reaction equations. */
public enum Metabolite {
    GLUCOSE("C6H12O6", true),
    OXYGEN("O2", true),
    CARBON_DIOXIDE("CO2", true),
    WATER("H2O", true),
    PYRUVATE("C3H4O3", true),
    LACTATE("C3H6O3", true),
    ETHANOL("C2H6O", true),
    AMINO_ACID("C3H7NO2", true),       // alanine stands in for the twenty amino acids
    AMMONIA("NH3", true),
    UREA("CH4N2O", true),
    FATTY_ACID("C16H32O2", true),      // palmitic acid
    GLYCEROL("C3H8O3", true),
    TRIGLYCERIDE("C51H98O6", false),   // tripalmitin
    GLYCOGEN("C6H10O5", false),        // one glucose residue of starch or glycogen
    PROTEIN("C3H5NO", false),          // one alanine residue of a polypeptide
    PEROXIDE("H2O2", false),
    SALT("NaCl", false),
    BICARBONATE("NaHCO3", false),
    HYDROCHLORIC_ACID("HCl", false),
    HYPOCHLOROUS_ACID("HClO", false);

    public final String formula;
    /** Crosses membranes between neighbouring cells, by itself or through common transporters. */
    public final boolean diffuses;

    Metabolite(String formula, boolean diffuses) {
        this.formula = formula;
        this.diffuses = diffuses;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    public static Metabolite byId(String id) { return valueOf(id.toUpperCase(Locale.ROOT)); }
}
