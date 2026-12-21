package com.tantalus.marsmodterra.matter;
import net.minecraftforge.common.ForgeConfigSpec;
public final class DarkMatterConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue GRAVITY;
    public static final ForgeConfigSpec.DoubleValue GAIN,MASS;
    public static final ForgeConfigSpec.IntValue LIFETIME;
    static {
        var b=new ForgeConfigSpec.Builder();
        GRAVITY=b.comment("Bounded visualization experiment: affects dropped items only, never players, blocks or inventory.")
            .define("itemGravityDemonstration",true);
        GAIN=b.comment("Gameplay amplification of SI reference acceleration. This is not a measured property.")
            .defineInRange("gravityDemonstrationGain",100000000.0,0.0,1e8);
        MASS=b.comment("Total mass of a debug calibration cloud, kg; NOT an identified particle mass.")
            .defineInRange("calibrationCloudMassKg",1.0,0.000001,1.0);
        LIFETIME=b.comment("Cloud disperses out of the modeled region after this many server game ticks.")
            .defineInRange("calibrationCloudLifetimeTicks",6000,100,72000);
        SPEC=b.build();
    }
    private DarkMatterConfig() {}
}
