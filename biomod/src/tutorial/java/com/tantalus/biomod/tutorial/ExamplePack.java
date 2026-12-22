package com.tantalus.biomod.tutorial;

import com.tantalus.biomod.Biomod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.file.Path;

/** Loads examples/leaf-world the way a player's datapack would load, so the guide's example is really tested. */
@Mod.EventBusSubscriber(modid = Biomod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ExamplePack {
    private ExamplePack() {}

    @SubscribeEvent public static void add(AddPackFindersEvent event) {
        String examples = System.getProperty("biomod.examples");
        if (event.getPackType() != PackType.SERVER_DATA || examples == null) return;
        event.addRepositorySource(accept -> accept.accept(Pack.readMetaAndCreate("leaf-world", Component.literal("Leaf World"), true,
                id -> new PathPackResources(id, Path.of(examples, "leaf-world"), false), PackType.SERVER_DATA, Pack.Position.TOP, PackSource.BUILT_IN)));
    }
}
