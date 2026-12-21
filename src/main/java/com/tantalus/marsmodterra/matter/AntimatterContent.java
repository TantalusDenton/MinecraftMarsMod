package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.*;
import net.minecraftforge.eventbus.api.IEventBus;
import java.util.*;
public final class AntimatterContent {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(
        ForgeRegistries.BLOCK_ENTITY_TYPES,MarsModTerra.MODID);
    public static final RegistryObject<Block> TRAP=MarsModTerra.BLOCKS.register("antimatter_trap",
        ()->new AntimatterTrapBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(5)));
    public static final RegistryObject<Item> TRAP_ITEM=MarsModTerra.ITEMS.register("antimatter_trap",
        ()->new BlockItem(TRAP.get(),new Item.Properties()));
    public static final RegistryObject<BlockEntityType<AntimatterTrapBlockEntity>> TRAP_ENTITY=ENTITIES.register(
        "antimatter_trap",()->BlockEntityType.Builder.of(AntimatterTrapBlockEntity::new,TRAP.get()).build(null));
    public static final Map<AntimatterPhysics.Species,RegistryObject<Item>> CAPSULES=new EnumMap<>(AntimatterPhysics.Species.class);
    static {
        for(var species:AntimatterPhysics.Species.values()) CAPSULES.put(species,MarsModTerra.ITEMS.register(
            species.name().toLowerCase(java.util.Locale.ROOT)+"_capsule",()->new AntimatterCapsuleItem(species)));
    }
    public static final RegistryObject<Item> SAMPLE=MarsModTerra.ITEMS.register("antimatter_sample",
        ()->new AntimatterCapsuleItem(AntimatterPhysics.Species.ANTIHYDROGEN));
    public static ItemStack capsule(AntimatterPhysics.Species species,long particles) {
        if(particles<0 || particles>AntimatterPhysics.MAX_PARTICLES) throw new IllegalArgumentException("Invalid charge");
        var stack=new ItemStack(CAPSULES.get(species).get()); stack.getOrCreateTag().putLong("Particles",particles); return stack;
    }
    public static void register(IEventBus bus) { ENTITIES.register(bus); }
    public static void display(CreativeModeTab.Output out) {
        out.accept(TRAP_ITEM.get()); CAPSULES.values().forEach(item->out.accept(item.get())); out.accept(SAMPLE.get());
    }
    private AntimatterContent() {}
}
