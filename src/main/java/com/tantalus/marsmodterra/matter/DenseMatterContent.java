package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.*;
import net.minecraftforge.eventbus.api.IEventBus;
import java.util.List;
public final class DenseMatterContent {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,MarsModTerra.MODID);
    public static final RegistryObject<Block> CHAMBER=MarsModTerra.BLOCKS.register("stellar_containment_chamber",
        ()->new DenseChamberBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(5)));
    public static final RegistryObject<Item> CHAMBER_ITEM=MarsModTerra.ITEMS.register("stellar_containment_chamber",
        ()->new BlockItem(CHAMBER.get(),new Item.Properties()) {
            @Override public void appendHoverText(ItemStack stack,net.minecraft.world.level.Level level,List<Component> lines,TooltipFlag flag) {
                lines.add(Component.literal("Microscopic samples only; stellar containment is SPECULATIVE"));
                lines.add(Component.literal("Quartz: select empty mode; diamond: run calibrated compression preset"));
                lines.add(Component.literal("Redstone: FE; lever: containment; snowball: vent; stick: measure"));
                lines.add(Component.literal("Shift-empty: decompress and extract; no portable stellar-density blocks"));
            }
        });
    public static final RegistryObject<BlockEntityType<DenseChamberBlockEntity>> ENTITY=ENTITIES.register(
        "stellar_containment_chamber",()->BlockEntityType.Builder.of(DenseChamberBlockEntity::new,CHAMBER.get()).build(null));
    public static final RegistryObject<Item> NUCLEAR_REFERENCE=MarsModTerra.ITEMS.register("nuclear_matter_reference",
        ()->new Item(new Item.Properties().stacksTo(1)) {
            @Override public void appendHoverText(ItemStack stack,net.minecraft.world.level.Level level,List<Component> lines,TooltipFlag flag) {
                lines.add(Component.literal("Finite laboratory INITIAL-CONDITION card, not portable nuclear matter"));
                lines.add(Component.literal(referenceBaryons(stack)+" baryons: 95% neutron / 5% proton + neutralizing electrons proxy"));
                lines.add(Component.literal("THEORETICALLY_SUPPORTED matter profile; SPECULATIVE preparation and containment"));
                lines.add(Component.literal("Funded preparation card: research fabricator; consume in an armed nuclear-mode chamber"));
            }
        });
    public static final RegistryObject<Item> OUTCOME=MarsModTerra.ITEMS.register("nuclear_relaxation_record",NuclearOutcomeItem::new);
    public static long referenceBaryons(ItemStack s) {
        return s.hasTag() && s.getTag().contains("Baryons")?Math.max(0,Math.min(1000000,s.getTag().getLong("Baryons"))):10000;
    }
    public static ItemStack outcome(NuclearOutcome outcome) {
        var s=new ItemStack(OUTCOME.get()); s.getOrCreateTag().put("NuclearOutcome",outcome.save()); return s;
    }
    public static void register(IEventBus bus) { ENTITIES.register(bus); }
    public static void display(CreativeModeTab.Output out) { out.accept(CHAMBER_ITEM.get()); out.accept(NUCLEAR_REFERENCE.get()); out.accept(OUTCOME.get()); }
    private DenseMatterContent() {}
}
