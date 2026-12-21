package com.tantalus.marsmodterra.matter;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
public final class DenseChamberBlock extends Block implements EntityBlock {
    public static final BooleanProperty ACTIVE=BooleanProperty.create("active");
    public DenseChamberBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(ACTIVE,false)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(ACTIVE); }
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s) { return new DenseChamberBlockEntity(p,s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type) {
        if(l.isClientSide || type!=DenseMatterContent.ENTITY.get()) return null;
        return (level,pos,state,be)-> { if(level.getGameTime()%5==0) ((DenseChamberBlockEntity)be).settle(); };
    }
    @Override public boolean hasAnalogOutputSignal(BlockState s) { return true; }
    @Override public int getAnalogOutputSignal(BlockState s,Level l,BlockPos p) {
        return l.getBlockEntity(p) instanceof DenseChamberBlockEntity c?c.signal():0;
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if(level.isClientSide) return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof DenseChamberBlockEntity c)) return InteractionResult.PASS;
        c.settle(); var held=player.getItemInHand(hand); boolean consume=false;
        if(held.is(Items.REDSTONE)) { c.charge(20000); consume=true; }
        else if(held.is(Items.QUARTZ)) c.nextMode();
        else if(held.is(Items.DIAMOND)) consume=c.runPreset();
        else if(held.is(Items.LEVER)) c.disableContainment();
        else if(held.is(Items.SNOWBALL)) { c.vent(); consume=true; }
        else if(held.isEmpty() && player.isShiftKeyDown()) {
            var result=c.extract(); if(!player.addItem(result)) player.drop(result,false);
        } else if(!held.is(Items.STICK)) c.insert(held);
        if(consume && !player.isCreative()) held.shrink(1);
        player.displayClientMessage(Component.literal(c.readout()),false); return InteractionResult.CONSUME;
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if(!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof DenseChamberBlockEntity c)
            popResource(level,pos,c.extract());
        super.onRemove(state,level,pos,next,moving);
    }
}
