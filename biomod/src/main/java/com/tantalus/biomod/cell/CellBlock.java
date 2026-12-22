package com.tantalus.biomod.cell;

import com.tantalus.biomod.content.BioFluids;
import com.tantalus.biomod.content.BioItems;
import com.tantalus.biomod.content.BioBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A living cell. World generation places it dormant (no block entity, no ticking cost); placing it by hand,
 * feeding it or stimulating it starts its metabolism.
 */
public final class CellBlock extends Block implements EntityBlock {
    public static final BooleanProperty METABOLIZING = BooleanProperty.create("metabolizing");
    /** Meaning depends on the cell: oxygenated, firing, contracted, presenting antigen, secreting antibody, opsonized. */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    /** Set for cells suspended in plasma, so that the fluid surrounds them instead of leaving an air pocket. */
    public static final BooleanProperty IN_PLASMA = BooleanProperty.create("in_plasma");
    public final CellKind kind;
    private final VoxelShape shape;

    public CellBlock(CellKind kind, VoxelShape shape, Properties properties) {
        super(properties);
        this.kind = kind;
        this.shape = shape;
        registerDefaultState(stateDefinition.any().setValue(METABOLIZING, false).setValue(ACTIVE, false).setValue(IN_PLASMA, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(METABOLIZING, ACTIVE, IN_PLASMA);
    }

    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return suspendedIn(defaultBlockState().setValue(METABOLIZING, true), context.getLevel().getBlockState(context.getClickedPos()));
    }

    /** The given cell as it looks after replacing a block: free-floating shapes keep the plasma around them. */
    public static BlockState suspendedIn(BlockState cell, BlockState replaced) {
        if (!(cell.getBlock() instanceof CellBlock block)) return cell;
        return cell.setValue(IN_PLASMA, block.shape != Shapes.block() && isPlasma(replaced) && replaced.getFluidState().isSource());
    }

    @Override public FluidState getFluidState(BlockState state) {
        return state.getValue(IN_PLASMA) ? BioFluids.PLASMA.source().get().defaultFluidState() : super.getFluidState(state);
    }

    @Override public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos from) {
        if (state.getValue(IN_PLASMA)) level.scheduleTick(pos, BioFluids.PLASMA.source().get(), 10);
        return super.updateShape(state, side, neighbor, level, pos, from);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(METABOLIZING) ? new CellBlockEntity(pos, state) : null;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != BioBlocks.CELL_ENTITY.get() ? null
                : (l, p, s, be) -> ((CellBlockEntity) be).tick();
    }

    /** Wakes a dormant cell and returns its metabolism, or null when the block is not a living cell. */
    public static CellBlockEntity wake(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CellBlock)) return null;
        if (!state.getValue(METABOLIZING)) level.setBlock(pos, state.setValue(METABOLIZING, true), 3);
        return level.getBlockEntity(pos) instanceof CellBlockEntity be ? be : null;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        boolean growth = held.is(BioItems.GROWTH_FACTOR.get());
        boolean clotting = kind == CellKind.PLATELET && held.is(BioItems.CALCIUM_SOURCES);
        var feed = CellFeed.of(held);
        if (!growth && !clotting && feed == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        CellBlockEntity cell = wake(level, pos);
        if (cell == null) return InteractionResult.PASS;
        if (clotting) {
            int sealed = ImmuneBehavior.clot((ServerLevel) level, pos);
            if (!player.isCreative()) held.shrink(1);
            say(player, Component.translatable("message.biomod.clot", sealed));
        } else if (growth) {
            var result = cell.divide(hit.getDirection());
            if (result == CellBlockEntity.Division.DIVIDED && !player.isCreative()) held.shrink(1);
            say(player, Component.translatable("message.biomod.division." + result.name().toLowerCase(java.util.Locale.ROOT)));
        } else {
            int accepted = cell.add(feed.metabolite(), feed.amount());
            if (accepted == 0) {
                say(player, Component.translatable("message.biomod.full"));
                return InteractionResult.CONSUME;
            }
            if (!player.isCreative()) {
                ItemStack rest = held.getCraftingRemainingItem();
                held.shrink(1);
                if (!rest.isEmpty() && !player.addItem(rest)) player.drop(rest, false);
            }
            say(player, Component.translatable("message.biomod.fed", accepted, Formula.pretty(feed.metabolite().formula)));
        }
        level.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.6f, 1.2f);
        return InteractionResult.CONSUME;
    }

    private static void say(Player player, Component text) { player.displayClientMessage(text, true); }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block source, BlockPos from, boolean moving) {
        super.neighborChanged(state, level, pos, source, from, moving);
        if (level.isClientSide || kind != CellKind.NEURON && kind != CellKind.MUSCLE_FIBER) return;
        if (!state.getValue(ACTIVE) && level.hasNeighborSignal(pos) && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            wake(level, pos);
            level.scheduleTick(pos, this, 2);
        }
    }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof CellBlockEntity cell) cell.stimulated();
    }

    @Override public boolean isSignalSource(BlockState state) { return kind == CellKind.NEURON; }

    @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return kind == CellKind.NEURON && state.getValue(ACTIVE) ? 15 : 0;
    }

    /** Comparators read the cell's ATP level. */
    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CellBlockEntity cell ? cell.atp() * 15 / CellBlockEntity.ATP_MAX : 0;
    }

    static boolean isPlasma(BlockState state) {
        return state.getFluidState().getFluidType() == BioFluids.PLASMA.type().get();
    }
}
