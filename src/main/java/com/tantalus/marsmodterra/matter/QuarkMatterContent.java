package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraft.network.chat.Component;
import java.util.*;
public final class QuarkMatterContent {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,MarsModTerra.MODID);
    public static final RegistryObject<Block> CHAMBER=MarsModTerra.BLOCKS.register("quark_containment_chamber",
        ()->new QuarkChamberBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(5)));
    public static final RegistryObject<Item> CHAMBER_ITEM=MarsModTerra.ITEMS.register("quark_containment_chamber",
        ()->new BlockItem(CHAMBER.get(),new Item.Properties()));
    public static final RegistryObject<BlockEntityType<QuarkChamberBlockEntity>> CHAMBER_ENTITY=ENTITIES.register(
        "quark_containment_chamber",()->BlockEntityType.Builder.of(QuarkChamberBlockEntity::new,CHAMBER.get()).build(null));
    public static final Map<QuarkMatterModel.Kind,RegistryObject<Item>> SAMPLES=new EnumMap<>(QuarkMatterModel.Kind.class);
    static {
        for(var kind:QuarkMatterModel.Kind.values()) SAMPLES.put(kind,MarsModTerra.ITEMS.register(
            kind.name().toLowerCase(Locale.ROOT)+"_sample",()->new QuarkSampleItem(kind)));
    }
    public static final RegistryObject<Item> RESIDUE=MarsModTerra.ITEMS.register("hadronic_residue",
        ()->new Item(new Item.Properties().stacksTo(1)) {
            @Override public void appendHoverText(ItemStack stack,net.minecraft.world.level.Level level,List<Component> lines,TooltipFlag flag) {
                lines.add(Component.literal("Finite hadronic outcome ledger, not macroscopic ore"));
                lines.add(Component.literal((stack.hasTag()?stack.getTag().getLong("Baryons"):0)+" baryon equivalents"));
                lines.add(Component.literal("No fuel, catalytic conversion, or nuclear energy output"));
            }
        });
    public static ItemStack residue(long n,double thermalJ) {
        if(n<0 || n>1000000 || !Double.isFinite(thermalJ) || thermalJ<0) throw new IllegalArgumentException("Invalid residue");
        var stack=new ItemStack(RESIDUE.get()); stack.getOrCreateTag().putLong("Baryons",n);
        stack.getOrCreateTag().putDouble("SettledJ",thermalJ); return stack;
    }
    public static ItemStack sample(QuarkMatterModel.Kind kind,long n,long deadline) {
        if(n<=0 || n>QuarkMatterModel.get(kind).maximumBaryons()) throw new IllegalArgumentException("Invalid sample");
        var stack=new ItemStack(SAMPLES.get(kind).get()); stack.getOrCreateTag().putLong("Baryons",n);
        stack.getOrCreateTag().putLong("Deadline",deadline); return stack;
    }
    public static void register(IEventBus bus) { ENTITIES.register(bus); }
    public static void display(CreativeModeTab.Output out) {
        out.accept(CHAMBER_ITEM.get()); SAMPLES.values().forEach(item->out.accept(item.get())); out.accept(RESIDUE.get());
    }
    private QuarkMatterContent() {}
}
