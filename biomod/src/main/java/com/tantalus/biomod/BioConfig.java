package com.tantalus.biomod;

import net.minecraftforge.common.ForgeConfigSpec;

public final class BioConfig {
    private BioConfig() {}
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue BACTERIAL_GENERATIONS;
    public static final ForgeConfigSpec.BooleanValue STARVATION_KILLS;

    static {
        var b = new ForgeConfigSpec.Builder();
        BACTERIAL_GENERATIONS = b.comment("How many times a bacterial line may divide. Each step can double the colony; 0 stops all spread.")
                .defineInRange("bacterialGenerations", 5, 0, 12);
        STARVATION_KILLS = b.comment("When true, cells that stay without ATP for a minute die. Off by default so buildings last.")
                .define("starvationKillsCells", false);
        SPEC = b.build();
    }
}
