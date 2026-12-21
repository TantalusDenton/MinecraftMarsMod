package com.tantalus.marsmodterra.matter;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
public final class QuantumBenchBlock extends Block implements EntityBlock {
    public static final BooleanProperty ACTIVE=BooleanProperty.create("active");
    public QuantumBenchBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(ACTIVE,false)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(ACTIVE); }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new QuantumBenchBlockEntity(pos,state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        if(level.isClientSide || type!=QuantumContent.ENTITY.get()) return null;
        return (l,p,s,be)-> { if(l.getGameTime()%5==0) ((QuantumBenchBlockEntity)be).settle(); };
    }
    @Override public boolean hasAnalogOutputSignal(BlockState s) { return true; }
    @Override public int getAnalogOutputSignal(BlockState s,Level l,BlockPos p) {
        return l.getBlockEntity(p) instanceof QuantumBenchBlockEntity bench?bench.signal():0;
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(level.isClientSide) return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof QuantumBenchBlockEntity bench)) return InteractionResult.PASS;
        bench.settle(); var held=player.getItemInHand(hand); boolean consume=false;
        if(held.is(Items.REDSTONE)) { bench.charge(2000); consume=true; }
        else if(held.is(Items.SNOWBALL)) consume=bench.cool();
        else if(held.is(Items.BLAZE_POWDER)) { bench.warm(); consume=true; }
        else if(held.is(Items.GLASS)) bench.toggleTrap();
        else if(held.is(Items.COPPER_INGOT)) bench.cycleField();
        else if(held.is(Items.STICK)) bench.pulse(player.isShiftKeyDown());
        else if(held.isEmpty() && player.isShiftKeyDown()) {
            var sample=bench.extract(); if(!player.addItem(sample)) player.drop(sample,false);
        } else if(!held.isEmpty()) bench.insert(held);
        if(consume && !player.isCreative()) held.shrink(1);
        player.displayClientMessage(Component.literal(bench.readout()),false); return InteractionResult.CONSUME;
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if(!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof QuantumBenchBlockEntity bench)
            popResource(level,pos,bench.extract());
        super.onRemove(state,level,pos,next,moving);
    }
}
