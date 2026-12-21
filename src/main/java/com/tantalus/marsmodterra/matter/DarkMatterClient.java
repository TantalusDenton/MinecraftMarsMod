package com.tantalus.marsmodterra.matter;
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=com.tantalus.marsmodterra.MarsModTerra.MODID,
    bus=net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD,value=net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class DarkMatterClient {
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void renderers(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DarkMatterContent.CLOUD.get(),net.minecraft.client.renderer.entity.NoopRenderer::new);
    }
    private DarkMatterClient() {}
}
