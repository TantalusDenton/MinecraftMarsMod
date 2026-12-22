package com.tantalus.biomod.world;

import com.tantalus.biomod.Biomod;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The two feature types that datapacks can configure to furnish a microscopic world. */
public final class BioWorldgen {
    private BioWorldgen() {}

    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, Biomod.MODID);

    public static final RegistryObject<Feature<EllipsoidFeature.Config>> ELLIPSOID = FEATURES.register("ellipsoid", EllipsoidFeature::new);
    public static final RegistryObject<Feature<ScatterFeature.Config>> SCATTER = FEATURES.register("scatter", ScatterFeature::new);

    public static void register(IEventBus bus) { FEATURES.register(bus); }
}
