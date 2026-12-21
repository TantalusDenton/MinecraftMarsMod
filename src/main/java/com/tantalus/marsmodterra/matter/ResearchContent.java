package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.extensions.IForgeMenuType;
public final class ResearchContent {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,MarsModTerra.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(ForgeRegistries.MENU_TYPES,MarsModTerra.MODID);
    public static final RegistryObject<Block> FABRICATOR=MarsModTerra.BLOCKS.register("research_fabricator",
        ()->new ResearchBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(5)));
    public static final RegistryObject<Item> FABRICATOR_ITEM=MarsModTerra.ITEMS.register("research_fabricator",
        ()->new BlockItem(FABRICATOR.get(),new Item.Properties()));
    public static final RegistryObject<BlockEntityType<ResearchBlockEntity>> ENTITY=ENTITIES.register("research_fabricator",
        ()->BlockEntityType.Builder.of(ResearchBlockEntity::new,FABRICATOR.get()).build(null));
    public static final RegistryObject<MenuType<ResearchMenu>> MENU=MENUS.register("research_fabricator",
        ()->IForgeMenuType.create((id,inv,data)->new ResearchMenu(id,inv,(ResearchBlockEntity)inv.player.level().getBlockEntity(data.readBlockPos()))));
    public static final RegistryObject<Item> VIAL=MarsModTerra.ITEMS.register("specimen_vial",()->new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> CORE=MarsModTerra.ITEMS.register("accelerator_core",()->new Item(new Item.Properties().stacksTo(1)));
    public static void register(IEventBus bus) { ENTITIES.register(bus); MENUS.register(bus); }
    public static void display(CreativeModeTab.Output out) { out.accept(FABRICATOR_ITEM.get()); out.accept(VIAL.get()); out.accept(CORE.get()); }
    private ResearchContent() {}
}
