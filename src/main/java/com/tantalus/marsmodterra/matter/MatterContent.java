package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import java.util.Map;
import java.util.LinkedHashMap;
public final class MatterContent {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
        DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,MarsModTerra.MODID);
    public static final RegistryObject<Block> CHAMBER=MarsModTerra.BLOCKS.register("pressure_chamber",
        () -> new ChamberBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(4)));
    public static final RegistryObject<Item> CHAMBER_ITEM=MarsModTerra.ITEMS.register("pressure_chamber",
        () -> new BlockItem(CHAMBER.get(),new Item.Properties()));
    public static final RegistryObject<BlockEntityType<ChamberBlockEntity>> CHAMBER_ENTITY=ENTITIES.register(
        "pressure_chamber",() -> BlockEntityType.Builder.of(ChamberBlockEntity::new,CHAMBER.get()).build(null));
    public static final Map<String,RegistryObject<Item>> SAMPLES=new LinkedHashMap<>();
    static {
        for (String id : MatterCatalog.ids())
            SAMPLES.put(id,MarsModTerra.ITEMS.register(id+"_sample",() -> new Item(new Item.Properties().stacksTo(1)) {
                @Override public void appendHoverText(ItemStack stack,net.minecraft.world.level.Level level,
                        java.util.List<Component> lines,TooltipFlag flag) {
                    var d=MatterCatalog.get(id);
                    lines.add(Component.literal("1 kg H₂O reference • "+d.evidence()));
                    lines.add(Component.literal(d.crystalStructure()+" • "+d.opticalBehavior()));
                    lines.add(Component.literal("Reference density: "+d.si().get("densityKgM3")+" kg/m³"));
                    lines.add(Component.literal("Capture this phase on paper in a loaded pressure chamber."));
                    if(stack.hasTag() && stack.getTag().getBoolean("PhaseReport"))
                        lines.add(Component.literal("Non-material report: "+stack.getTag().getDouble("RecordedK")+" K / "+stack.getTag().getDouble("RecordedPa")+" Pa; analyze it offhand."));
                    lines.add(Component.literal("Actual phase conversion occurs inside the chamber."));
                }
            }));
    }
    public static void register(IEventBus bus) {
        IsotopeContent.init();
        AntimatterContent.register(bus);
        DarkMatterContent.register(bus);
        QuarkMatterContent.register(bus);
        MuonContent.register(bus);
        QuantumContent.register(bus);
        DenseMatterContent.register(bus);
        ResearchContent.register(bus);
        ENTITIES.register(bus);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            MatterCatalog.validateChemistry(); IsotopeCatalog.validate();
            MuonModel.validateChemistry();
            QuantumModel.validateChemistry();
            DenseMatterModel.validateChemistry();
            ResearchPrograms.validate();
        }));
    }
    public static void display(CreativeModeTab.Output out) {
        out.accept(CHAMBER_ITEM.get()); SAMPLES.values().forEach(item -> out.accept(item.get()));
        AntimatterContent.display(out);
        DarkMatterContent.display(out);
        QuarkMatterContent.display(out);
        MuonContent.display(out);
        QuantumContent.display(out);
        DenseMatterContent.display(out);
        ResearchContent.display(out);
        out.accept(IsotopeContent.ANALYZER.get()); out.accept(IsotopeContent.MIXTURE.get());
        IsotopeContent.ITEMS.values().forEach(item -> out.accept(item.get()));
    }
    private MatterContent() {}
}
