package com.tantalus.marsmodterra.matter;
import net.minecraftforge.common.ForgeConfigSpec;
/** Server-side gameplay limits. They never alter SI particle masses or c. */
public final class AntimatterConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.LongValue DEFAULT_PARTICLES;
    public static final ForgeConfigSpec.IntValue CAPSULE_TICKS, FE_PER_SECOND;
    public static final ForgeConfigSpec.BooleanValue ENTITY_DAMAGE, BLOCK_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue MAX_DAMAGE;
    static {
        var b=new ForgeConfigSpec.Builder();
        DEFAULT_PARTICLES=b.comment("Particles in a new creative reference capsule; maximum is also the hard charge limit.")
                .defineInRange("defaultParticles",1000000L,1L,AntimatterPhysics.MAX_PARTICLES);
        CAPSULE_TICKS=b.comment("Finite transfer-capsule support duration, in server game ticks.")
                .defineInRange("capsuleTicks",1200,20,72000);
        FE_PER_SECOND=b.comment("Containment operating cost; FE is gameplay energy, not SI joules.")
                .defineInRange("containmentFEPerSecond",100,1,10000);
        ENTITY_DAMAGE=b.comment("Opt-in bounded radiation/heat proxy. Off by default.")
                .define("entityDamage",false);
        BLOCK_DAMAGE=b.comment("Opt-in removal of the single contact block only; never block entities, no explosions.")
                .define("contactBlockDamage",false);
        MAX_DAMAGE=b.defineInRange("maximumEntityDamage",4.0,0.0,8.0);
        SPEC=b.build();
    }
    private AntimatterConfig() {}
}
