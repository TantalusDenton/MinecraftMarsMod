package com.tantalus.marsmodterra.matter;
import net.minecraftforge.common.ForgeConfigSpec;
public final class MuonConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue MEAN_TICKS,FE_COST;
    static {
        var b=new ForgeConfigSpec.Builder();
        MEAN_TICKS=b.comment("Ticks representing ONE FREE-MUON MEAN lifetime, not a half-life. Frozen into new cells.")
            .defineInRange("freeMuonMeanLifeTicks",40,1,200);
        FE_COST=b.comment("Operating cost per second; no fusion or energy output.")
            .defineInRange("spectrometerFEPerSecond",100,1,10000);
        SPEC=b.build();
    }
    private MuonConfig() {}
}
