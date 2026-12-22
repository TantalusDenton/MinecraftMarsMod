package com.tantalus.biomod.content;

import com.tantalus.biomod.Biomod;
import com.tantalus.biomod.cell.CellBlock;
import com.tantalus.biomod.cell.CellBlockEntity;
import com.tantalus.biomod.cell.CellKind;
import com.tantalus.biomod.world.MicroscopeBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

public final class BioBlocks {
    private BioBlocks() {}

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Biomod.MODID);
    public static final Map<CellKind, RegistryObject<Block>> CELLS = new EnumMap<>(CellKind.class);

    static {
        for (CellKind kind : CellKind.values()) CELLS.put(kind, block(kind.id(), () -> new CellBlock(kind, shape(kind), cellProperties(kind))));
    }

    // Structural materials. They have no metabolism of their own.
    public static final RegistryObject<Block> PHOSPHOLIPID_MEMBRANE = block("phospholipid_membrane",
            () -> new HalfTransparentBlock(soft(MapColor.COLOR_YELLOW, .6f).noOcclusion().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    public static final RegistryObject<Block> CYTOPLASM = block("cytoplasm", () -> new Block(soft(MapColor.COLOR_LIGHT_BLUE, .4f)));
    public static final RegistryObject<Block> NUCLEAR_ENVELOPE = block("nuclear_envelope", () -> new Block(soft(MapColor.COLOR_PURPLE, .8f)));
    public static final RegistryObject<Block> CHROMATIN = block("chromatin", () -> new Block(soft(MapColor.COLOR_MAGENTA, .8f)));
    public static final RegistryObject<Block> ROUGH_ER = block("rough_er", () -> new Block(soft(MapColor.COLOR_CYAN, .6f)));
    public static final RegistryObject<Block> GOLGI_APPARATUS = block("golgi_apparatus", () -> new Block(soft(MapColor.COLOR_ORANGE, .6f)));
    public static final RegistryObject<Block> CELLULOSE_WALL = block("cellulose_wall", () -> new Block(soft(MapColor.COLOR_LIGHT_GREEN, 2).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> COLLAGEN_MATRIX = block("collagen_matrix", () -> new Block(soft(MapColor.TERRACOTTA_WHITE, 1.5f).sound(SoundType.WOOL)));
    public static final RegistryObject<Block> BONE_MATRIX = block("bone_matrix", () -> new Block(soft(MapColor.SAND, 3).sound(SoundType.BONE_BLOCK)));
    public static final RegistryObject<Block> MYELIN = block("myelin", () -> new Block(soft(MapColor.TERRACOTTA_YELLOW, .8f)));
    public static final RegistryObject<Block> FIBRIN_CLOT = block("fibrin_clot", () -> new Block(soft(MapColor.COLOR_RED, 1).sound(SoundType.WOOL)));
    public static final RegistryObject<Block> MICROSCOPE = block("microscope",
            () -> new MicroscopeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2).sound(SoundType.METAL).noOcclusion()));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<CellBlockEntity>> CELL_ENTITY = ENTITIES.register("cell", () ->
            BlockEntityType.Builder.of(CellBlockEntity::new, CELLS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    public static Block cell(CellKind kind) { return CELLS.get(kind).get(); }

    public static RegistryObject<Block> block(String name, Supplier<Block> factory) {
        RegistryObject<Block> block = Biomod.BLOCKS.register(name, factory);
        Biomod.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static BlockBehaviour.Properties soft(MapColor color, float strength) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(strength).sound(SoundType.SLIME_BLOCK).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties cellProperties(CellKind kind) {
        MapColor color = switch (kind) {
            case RED_BLOOD_CELL, MUSCLE_FIBER, HEPATOCYTE -> MapColor.COLOR_RED;
            case PLANT_CELL, CHLOROPLAST -> MapColor.PLANT;
            case ADIPOCYTE, YEAST_CELL -> MapColor.COLOR_YELLOW;
            case BACTERIUM -> MapColor.COLOR_GREEN;
            case MITOCHONDRION -> MapColor.COLOR_ORANGE;
            default -> MapColor.COLOR_PINK;
        };
        var p = soft(color, kind == CellKind.PLANT_CELL ? 1.5f : .8f).isRedstoneConductor((s, l, pos) -> false);
        return shape(kind) == Shapes.block() ? p : p.noOcclusion();
    }

    /** Red cells are biconcave discs, bacteria are rods, platelets are flat fragments; tissue cells are packed full. */
    public static VoxelShape shape(CellKind kind) {
        return switch (kind) {
            case RED_BLOOD_CELL -> Block.box(1, 5, 1, 15, 11, 15);
            case PLATELET -> Block.box(3, 6, 3, 13, 10, 13);
            case BACTERIUM -> Block.box(2, 4, 5, 14, 10, 11);
            case MITOCHONDRION -> Block.box(0, 3, 3, 16, 13, 13);
            case NEUTROPHIL, MACROPHAGE, HELPER_T_CELL, B_CELL, YEAST_CELL, LYSOSOME -> Block.box(1, 1, 1, 15, 15, 15);
            default -> Shapes.block();
        };
    }

    public static void register(IEventBus bus) { ENTITIES.register(bus); }
}
