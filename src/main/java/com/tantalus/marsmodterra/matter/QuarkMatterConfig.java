package com.tantalus.marsmodterra.matter;
import net.minecraftforge.common.ForgeConfigSpec;
public final class QuarkMatterConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue STRANGE_TICKS,PLASMA_TICKS,FE_PER_SECOND;
    static {
        var b=new ForgeConfigSpec.Builder();
        STRANGE_TICKS=b.comment("Simulation support lifetime for hypothetical strange samples; NOT a measured half-life.")
                .defineInRange("strangeSampleTicks",600,20,2000);
        PLASMA_TICKS=b.comment("Time-expanded QGP pulse length; laboratory lifetime is of order 10^-23 seconds.")
                .defineInRange("plasmaPulseTicks",40,1,200);
        FE_PER_SECOND=b.comment("Gameplay operating cost, not SI energy density or accelerator production cost.")
                .defineInRange("containmentFEPerSecond",1000,1,10000);
        SPEC=b.build();
    }
    public static int lifetime(QuarkMatterModel.Kind kind) {
        return kind==QuarkMatterModel.Kind.QUARK_GLUON_PLASMA?PLASMA_TICKS.get():STRANGE_TICKS.get();
    }
    private QuarkMatterConfig() {}
}
