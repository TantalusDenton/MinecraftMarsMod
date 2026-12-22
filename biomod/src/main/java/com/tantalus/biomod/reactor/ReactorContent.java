package com.tantalus.biomod.reactor;

import com.tantalus.biomod.Biomod;
import com.tantalus.biomod.content.BioBlocks;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Comparator;
import java.util.List;

public final class ReactorContent {
    private ReactorContent() {}

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Biomod.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, Biomod.MODID);
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, Biomod.MODID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, Biomod.MODID);

    public static final RegistryObject<Block> BIOREACTOR = BioBlocks.block("bioreactor", () -> new BioreactorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3).sound(SoundType.METAL)
                    .lightLevel(s -> s.getValue(BioreactorBlock.RUNNING) ? 7 : 0)));
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<BioreactorBlockEntity>> ENTITY = ENTITIES.register("bioreactor",
            () -> BlockEntityType.Builder.of(BioreactorBlockEntity::new, BIOREACTOR.get()).build(null));
    public static final RegistryObject<MenuType<BioreactorMenu>> MENU = MENUS.register("bioreactor",
            () -> IForgeMenuType.create((id, inventory, data) -> new BioreactorMenu(id, inventory, null)));
    public static final RegistryObject<RecipeType<BioreactionRecipe>> RECIPE_TYPE = TYPES.register("bioreaction",
            () -> RecipeType.simple(Biomod.id("bioreaction")));
    public static final RegistryObject<RecipeSerializer<BioreactionRecipe>> SERIALIZER = SERIALIZERS.register("bioreaction",
            BioreactionRecipe.Serializer::new);

    /** All reactions in a stable order that is the same on the server and on clients. */
    public static List<BioreactionRecipe> reactions(Level level) {
        return level.getRecipeManager().getAllRecipesFor(RECIPE_TYPE.get()).stream()
                .sorted(Comparator.comparing(r -> r.getId().toString())).toList();
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        MENUS.register(bus);
        TYPES.register(bus);
        SERIALIZERS.register(bus);
    }
}
