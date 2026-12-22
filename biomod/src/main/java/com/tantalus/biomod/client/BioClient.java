package com.tantalus.biomod.client;

import com.tantalus.biomod.Biomod;
import com.tantalus.biomod.content.BioFluids;
import com.tantalus.biomod.reactor.ReactorContent;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Biomod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BioClient {
    private BioClient() {}

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ReactorContent.MENU.get(), BioreactorScreen::new);
            for (var fluid : new BioFluids.Holder[]{BioFluids.PLASMA, BioFluids.GASTRIC_JUICE, BioFluids.CYTOSOL}) {
                ItemBlockRenderTypes.setRenderLayer(fluid.source().get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(fluid.flowing().get(), RenderType.translucent());
            }
        });
    }
}
