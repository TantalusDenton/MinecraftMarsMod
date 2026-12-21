package com.tantalus.marsmodterra.matter;
import com.tantalus.marsmodterra.MarsModTerra;
import net.minecraft.world.item.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.*;
import net.minecraftforge.eventbus.api.IEventBus;
import java.util.*;
public final class QuantumContent {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,MarsModTerra.MODID);
    public static final RegistryObject<Block> BENCH=MarsModTerra.BLOCKS.register("quantum_bench",
        ()->new QuantumBenchBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).strength(4)));
    public static final RegistryObject<Item> BENCH_ITEM=MarsModTerra.ITEMS.register("quantum_bench",
        ()->new BlockItem(BENCH.get(),new Item.Properties()) {
            @Override public void appendHoverText(ItemStack stack,net.minecraft.world.level.Level level,List<Component> lines,TooltipFlag flag) {
                lines.add(Component.literal("Local cryogenic flow / BEC / superconducting-loop experiments"));
                lines.add(Component.literal("Redstone: power; snowball: cold preset; blaze powder: warm"));
                lines.add(Component.literal("Glass: trap; copper: field; stick: pulse; empty hand: read"));
                lines.add(Component.literal("Shift-empty: extract ordinary sample; comparator: instrument signal"));
            }
        });
    public static final RegistryObject<BlockEntityType<QuantumBenchBlockEntity>> ENTITY=ENTITIES.register(
        "quantum_bench",()->BlockEntityType.Builder.of(QuantumBenchBlockEntity::new,BENCH.get()).build(null));
    public static final Map<QuantumModel.Kind,RegistryObject<Item>> REFERENCES=new EnumMap<>(QuantumModel.Kind.class);
    static {
        for(var kind:QuantumModel.Kind.values()) if(!QuantumModel.helium(kind)) {
            String id=switch(kind) {
                case RUBIDIUM_87_BEC -> "rubidium_87_reference";
                case LEAD_SUPERCONDUCTOR -> "lead_loop_reference";
                default -> "niobium_loop_reference";
            };
            REFERENCES.put(kind,MarsModTerra.ITEMS.register(id,()->new Item(new Item.Properties().stacksTo(1)) {
                @Override public void appendHoverText(ItemStack stack,net.minecraft.world.level.Level level,List<Component> lines,TooltipFlag flag) {
                    var d=QuantumModel.get(kind);
                    lines.add(Component.literal(d.evidence()+" • "+d.element()+" reference"));
                    lines.add(Component.literal(kind==QuantumModel.Kind.RUBIDIUM_87_BEC
                        ?"2000 separated Rb-87 atoms; prepare with the research fabricator"
                        :"Ordinary metal loop fixture; 1 mH calibrated inductance"));
                    lines.add(Component.literal("Critical reference: "+d.criticalTemperatureK()+" K; see quantum bench"));
                    lines.add(Component.literal("No quantum state retained outside powered instrument"));
                }
            }));
        }
    }
    public static void register(IEventBus bus) { ENTITIES.register(bus); }
    public static void display(CreativeModeTab.Output out) { out.accept(BENCH_ITEM.get()); REFERENCES.values().forEach(r->out.accept(r.get())); }
    private QuantumContent() {}
}
