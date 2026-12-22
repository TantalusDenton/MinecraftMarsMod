package com.tantalus.biomod;

import com.mojang.logging.LogUtils;
import com.tantalus.biomod.content.BioBlocks;
import com.tantalus.biomod.content.BioFluids;
import com.tantalus.biomod.content.BioItems;
import com.tantalus.biomod.reactor.ReactorContent;
import com.tantalus.biomod.world.BioTravel;
import com.tantalus.biomod.world.BioWorldgen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

/** Biomod: cells, organelles and tissues as blocks, driven by atom-balanced biochemistry. */
@Mod(Biomod.MODID)
public final class Biomod {
    public static final String MODID = "biomod";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("biomod", () -> CreativeModeTab.builder()
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .title(Component.translatable("itemGroup.biomod"))
            .icon(() -> ForgeRegistries.ITEMS.getValue(id("red_blood_cell")).getDefaultInstance())
            .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    public Biomod(FMLJavaModLoadingContext context) {
        IEventBus bus = context.getModEventBus();
        context.registerConfig(ModConfig.Type.SERVER, BioConfig.SPEC);
        BioBlocks.register(bus);
        BioFluids.register(bus);
        ReactorContent.register(bus);
        BioItems.init();
        BioWorldgen.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        BioTravel.register();
    }

    public static ResourceLocation id(String path) { return new ResourceLocation(MODID, path); }
}
