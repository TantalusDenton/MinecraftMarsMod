package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.*;
import net.minecraftforge.eventbus.api.IEventBus;
import java.util.*;
public final class MuonContent {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,MarsModTerra.MODID);
    public static final RegistryObject<Block> CHAMBER=MarsModTerra.BLOCKS.register("muon_spectrometer",
        ()->new MuonChamberBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(4)));
    public static final RegistryObject<Item> CHAMBER_ITEM=MarsModTerra.ITEMS.register("muon_spectrometer",
        ()->new BlockItem(CHAMBER.get(),new Item.Properties()));
    public static final RegistryObject<BlockEntityType<MuonChamberBlockEntity>> CHAMBER_ENTITY=ENTITIES.register(
        "muon_spectrometer",()->BlockEntityType.Builder.of(MuonChamberBlockEntity::new,CHAMBER.get()).build(null));
    public static final Map<MuonModel.Kind,RegistryObject<Item>> SAMPLES=new EnumMap<>(MuonModel.Kind.class);
    static {
        for(var kind:MuonModel.Kind.values()) SAMPLES.put(kind,MarsModTerra.ITEMS.register(
            kind.name().toLowerCase(Locale.ROOT)+"_sample",()->new MuonSampleItem(kind)));
    }
    public static ItemStack sample(MuonState state) {
        var result=new ItemStack(SAMPLES.get(state.kind()).get());
        result.getOrCreateTag().put("MuonState",state.save()); return result;
    }
    public static void register(IEventBus bus) { ENTITIES.register(bus); }
    public static void display(CreativeModeTab.Output out) { out.accept(CHAMBER_ITEM.get()); SAMPLES.values().forEach(item->out.accept(item.get())); }
    private MuonContent() {}
}
