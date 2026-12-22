package com.tantalus.biomod.cell;

/** Pure physiological formulas, kept free of Minecraft classes so tests can check them directly. */
public final class Physiology {
    private Physiology() {}

    public static final double BODY_TEMPERATURE = 37;
    /** Oxygen pool of a cell in equilibrium with lung air, taken as 100 mmHg. */
    public static final int AIR_OXYGEN = 40;

    /** Hill equation for haemoglobin: n = 2.7, P50 = 26.6 mmHg, shifted right by CO2 (Bohr effect). */
    public static double hemoglobinSaturation(double oxygenMmHg, double carbonDioxide) {
        double p50 = 26.6 * (1 + Math.max(0, carbonDioxide) / 100.0);
        double x = Math.pow(Math.max(0, oxygenMmHg), 2.7);
        return x / (x + Math.pow(p50, 2.7));
    }

    public static double oxygenMmHg(int pool) { return pool * 100.0 / AIR_OXYGEN; }

    /** Enzyme rate relative to 37 C: Q10 of 2 below the optimum, unfolding above about 42 C. */
    public static double enzymeTemperatureFactor(double celsius) {
        double rate = Math.pow(2, (Math.min(celsius, 42) - BODY_TEMPERATURE) / 10);
        if (celsius > 42) rate *= Math.max(0.02, 1 - (celsius - 42) / 18);
        return rate;
    }

    /** Approximate air temperature of a vanilla biome: snowy 0.0 is 0 C, plains 0.8 is 18 C, desert 2.0 is 45 C. */
    public static double biomeCelsius(double biomeTemperature) { return 22.5 * biomeTemperature; }
}
